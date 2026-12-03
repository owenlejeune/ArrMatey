package com.dnfapps.arrmatey.instances.repository

import com.dnfapps.arrmatey.arr.api.client.HttpClientFactory
import com.dnfapps.arrmatey.arr.api.model.ArrMedia
import com.dnfapps.arrmatey.database.CredentialMigrationUseCase
import com.dnfapps.arrmatey.database.InstanceRepository
import com.dnfapps.arrmatey.instances.model.Instance
import com.dnfapps.arrmatey.instances.model.InstanceType
import com.dnfapps.arrmatey.utils.MokoStrings
import com.dnfapps.networking.asSuccess
import dev.shivathapaa.logger.api.Logger
import io.ktor.client.HttpClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class InstanceManager(
    private val instanceRepository: InstanceRepository,
    private val httpClientFactory: HttpClientFactory,
    private val credentialMigrationUseCase: CredentialMigrationUseCase,
    private val logger: Logger,
    private val mokoStrings: MokoStrings,
) {
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    private val _instanceRepositories =
        MutableStateFlow<Map<Long, InstanceScopedRepository>>(emptyMap())
    val instanceRepositories: StateFlow<Map<Long, InstanceScopedRepository>> = _instanceRepositories

    init {
        scope.launch {
            credentialMigrationUseCase()
            ensureFirstSelectedIfNone()
        }
        observeInstances()
    }

    private suspend fun ensureFirstSelectedIfNone() {
        InstanceType.entries.forEach { type ->
            instanceRepository.ensureFirstSelectedIfNone(type)
        }
    }

    private var lastTrustUserCertificates: Boolean? = null

    private fun observeInstances() {
        scope.launch {
            combine(
                instanceRepository.observeAllInstances(),
                httpClientFactory.trustUserCertificates,
            ) { instances, trustUserCerts ->
                instances to trustUserCerts
            }.collect { (instances, trustUserCerts) ->
                val forceRebuild = lastTrustUserCertificates != null && lastTrustUserCertificates != trustUserCerts
                lastTrustUserCertificates = trustUserCerts
                updateRepositories(instances, forceRebuild)
            }
        }
    }

    private fun hasConnectionConfigChanged(
        old: Instance,
        new: Instance,
    ): Boolean = old.type != new.type ||
        old.url != new.url ||
        old.apiKey != new.apiKey ||
        old.noApiKeyRequired != new.noApiKeyRequired ||
        old.enabled != new.enabled ||
        old.slowInstance != new.slowInstance ||
        old.customTimeout != new.customTimeout ||
        old.headers != new.headers ||
        old.localNetworkEnabled != new.localNetworkEnabled ||
        old.localNetworkSsids != new.localNetworkSsids ||
        old.localNetworkEndpoint != new.localNetworkEndpoint ||
        old.seerrAuthType != new.seerrAuthType ||
        old.sessionToken != new.sessionToken ||
        old.tlsTrustMode != new.tlsTrustMode ||
        old.customCaCertificate != new.customCaCertificate

    private fun updateRepositories(
        instances: List<Instance>,
        forceRebuild: Boolean = false,
    ) {
        val currentRepos = _instanceRepositories.value.toMutableMap()
        val instanceIds = instances.map { it.id }.toSet()

        currentRepos.keys
            .filterNot { it in instanceIds }
            .forEach { instanceId ->
                val removed = currentRepos.remove(instanceId)
                removed?.close()
            }

        instances.forEach { instance ->
            val existingRepo = currentRepos[instance.id]
            if (existingRepo == null) {
                try {
                    val httpClient = httpClientFactory.create(instance)
                    val newRepo = createScopedRepository(instance, httpClient, logger)
                    currentRepos[instance.id] = newRepo
                    refreshRepositoryStatus(newRepo)
                } catch (e: Exception) {
                    logger.error(e) { "Failed to create repository for instance ${instance.id} (${instance.type}): ${instance.label}" }
                }
            } else if (forceRebuild || hasConnectionConfigChanged(existingRepo.instance, instance)) {
                try {
                    existingRepo.close()
                    val httpClient = httpClientFactory.create(instance)
                    val newRepo = createScopedRepository(instance, httpClient, logger)
                    currentRepos[instance.id] = newRepo
                    refreshRepositoryStatus(newRepo)
                } catch (e: Exception) {
                    logger.error(e) { "Failed to update repository for instance ${instance.id} (${instance.type}): ${instance.label}" }
                }
            } else if (existingRepo.instance != instance) {
                existingRepo.instance = instance
            }
        }

        _instanceRepositories.value = currentRepos
    }

    private fun refreshRepositoryStatus(repository: InstanceScopedRepository) {
        scope.launch {
            try {
                when (repository) {
                    is ArrInstanceRepository -> repository.refreshInstanceStatuses()
                    is ProwlarrInstanceRepository -> {
                        repository.refreshStatus()
                        repository.getIndexers()
                        repository.getIndexerStatus()
                    }
                    is BazarrInstanceRepository -> {
                        repository.getSystemStatus()
                        repository.refreshBadges()
                    }
                    is PlaybackMonitoringRepository -> {
                        when (repository) {
                            is TracearrRepository -> {
                                repository.getTodayStats()
                                repository.getPublicStreams()
                            }
                            is TautulliRepository -> {
                                repository.refreshStreams()
                            }
                        }
                    }
                    is SeerrInstanceRepository -> repository.refreshCounts()
                }
            } catch (e: Exception) {
                logger.error(e) { "Error refreshing status for instance ${repository.instance.id} (${repository.instance.label})" }
            }
        }
    }

    suspend fun getOrCreateRepository(instanceId: Long): InstanceScopedRepository? {
        _instanceRepositories.value[instanceId]?.let { return it }

        val instance = instanceRepository.getInstanceById(instanceId) ?: return null
        val httpClient = httpClientFactory.create(instance)
        val repo = createScopedRepository(instance, httpClient, logger)

        _instanceRepositories.value += (instanceId to repo)
        refreshRepositoryStatus(repo)
        return repo
    }

    private fun createScopedRepository(
        instance: Instance,
        httpClient: HttpClient,
        logger: Logger,
    ): InstanceScopedRepository = when (instance.type) {
        InstanceType.Seerr -> SeerrInstanceRepository(instance, httpClient)
        InstanceType.Prowlarr -> ProwlarrInstanceRepository(instance, httpClient)
        InstanceType.Bazarr -> BazarrInstanceRepository(instance, httpClient)
        InstanceType.Tracearr -> TracearrRepository(instance, httpClient)
        InstanceType.Tautulli -> TautulliRepository(instance, httpClient)

        InstanceType.Sonarr -> SonarrRepository(instance, httpClient, logger, mokoStrings)

        InstanceType.Radarr -> RadarrRepository(instance, httpClient, logger, mokoStrings)

        InstanceType.Lidarr -> LidarrRepository(instance, httpClient, logger, mokoStrings)

        InstanceType.Bookshelf -> ReadarrRepository(instance, httpClient, logger, mokoStrings)

        InstanceType.Listenarr -> ListenarrRepository(instance, httpClient, logger, mokoStrings)

        InstanceType.Chaptarr -> ReadarrRepository(instance, httpClient, logger, mokoStrings)

        InstanceType.Kapowarr -> KapowarrRepository(instance, httpClient, logger, mokoStrings)
    }

    fun getArrRepository(instanceId: Long): ArrInstanceRepository? = _instanceRepositories.value[instanceId] as? ArrInstanceRepository?

    fun getSeerrRepository(instanceId: Long): SeerrInstanceRepository? = _instanceRepositories.value[instanceId] as? SeerrInstanceRepository

    fun getSonarrRepository(instanceId: Long): SonarrRepository? = _instanceRepositories.value[instanceId] as? SonarrRepository

    fun getRadarrRepository(instanceId: Long): RadarrRepository? = _instanceRepositories.value[instanceId] as? RadarrRepository

    fun getLidarrRepository(instanceId: Long): LidarrRepository? = _instanceRepositories.value[instanceId] as? LidarrRepository

    fun getReadarrRepository(instanceId: Long): ReadarrRepository? = _instanceRepositories.value[instanceId] as? ReadarrRepository

    fun getListenarrRepository(instanceId: Long): ListenarrRepository? = _instanceRepositories.value[instanceId] as? ListenarrRepository

    fun getProwlarrRepository(instanceId: Long): ProwlarrInstanceRepository? = _instanceRepositories.value[instanceId] as? ProwlarrInstanceRepository

    fun getBazarrRepository(instanceId: Long): BazarrInstanceRepository? = _instanceRepositories.value[instanceId] as? BazarrInstanceRepository

    fun getTracearrRepository(instanceId: Long): TracearrRepository? = _instanceRepositories.value[instanceId] as? TracearrRepository

    fun getKapowarrRepository(instanceId: Long): KapowarrRepository? = _instanceRepositories.value[instanceId] as? KapowarrRepository

    fun getRepository(instanceId: Long): InstanceScopedRepository? = _instanceRepositories.value[instanceId]

    fun getSelectedArrRepository(type: InstanceType): Flow<ArrInstanceRepository?> = getSelectedArrRepositoryTyped<ArrInstanceRepository>(type)

    fun getSelectedArrRepository(types: List<InstanceType>): Flow<ArrInstanceRepository?> = instanceRepository
        .observeSelectedInstanceByTypes(types)
        .flatMapLatest { instance ->
            if (instance == null) {
                _instanceRepositories.map { repos ->
                    repos.values.filterIsInstance<ArrInstanceRepository>().firstOrNull { it.instance.type in types }
                }
            } else {
                _instanceRepositories.map { repos ->
                    val repo = repos[instance.id] as? ArrInstanceRepository
                    if (repo != null && repo.instance.type in types) {
                        repo
                    } else {
                        repos.values.filterIsInstance<ArrInstanceRepository>().firstOrNull { it.instance.type in types }
                    }
                }
            }
        }

    fun getSelectedSonarrRepository(): Flow<SonarrRepository?> = getSelectedArrRepositoryTyped<SonarrRepository>(InstanceType.Sonarr)

    fun getSelectedRadarrRepository(): Flow<RadarrRepository?> = getSelectedArrRepositoryTyped<RadarrRepository>(InstanceType.Radarr)

    fun getSelectedLidarrRepository(): Flow<LidarrRepository?> = getSelectedArrRepositoryTyped<LidarrRepository>(InstanceType.Lidarr)

    fun getSelectedReadarrRepository(): Flow<ReadarrRepository?> = getSelectedArrRepositoryTyped<ReadarrRepository>(InstanceType.Bookshelf)

    fun getSelectedListenarrRepository(): Flow<ListenarrRepository?> = getSelectedArrRepositoryTyped<ListenarrRepository>(InstanceType.Listenarr)

    fun getSelectedChaptarrRepository(): Flow<ReadarrRepository?> = getSelectedArrRepositoryTyped<ReadarrRepository>(InstanceType.Chaptarr)

    fun getSelectedKapowarrRepository(): Flow<KapowarrRepository?> = getSelectedArrRepositoryTyped<KapowarrRepository>(InstanceType.Kapowarr)

    private inline fun <reified T : ArrInstanceRepository> getSelectedArrRepositoryTyped(type: InstanceType): Flow<T?> = instanceRepository
        .observeSelectedInstance(type)
        .flatMapLatest { instance ->
            if (instance == null) {
                _instanceRepositories.map { repos ->
                    repos.values.filterIsInstance<T>().firstOrNull { it.instance.type == type }
                }
            } else {
                _instanceRepositories.map { repos ->
                    val repo = repos[instance.id] as? T
                    if (repo != null && repo.instance.type == type) {
                        repo
                    } else {
                        repos.values.filterIsInstance<T>().firstOrNull { it.instance.type == type }
                    }
                }
            }
        }

    fun getSelectedSeerrRepository(): Flow<SeerrInstanceRepository?> = instanceRepository
        .observeSelectedInstance(InstanceType.Seerr)
        .flatMapLatest { instance ->
            if (instance == null) {
                _instanceRepositories.map { repos ->
                    repos.values.filterIsInstance<SeerrInstanceRepository>().firstOrNull { it.instance.type == InstanceType.Seerr }
                }
            } else {
                _instanceRepositories.map { repos ->
                    val repo = repos[instance.id] as? SeerrInstanceRepository
                    if (repo != null && repo.instance.type == InstanceType.Seerr) {
                        repo
                    } else {
                        repos.values.filterIsInstance<SeerrInstanceRepository>().firstOrNull { it.instance.type == InstanceType.Seerr }
                    }
                }
            }
        }

    fun getSelectedProwlarrRepository(): Flow<ProwlarrInstanceRepository?> = instanceRepository
        .observeSelectedInstance(InstanceType.Prowlarr)
        .flatMapLatest { instance ->
            if (instance == null) {
                _instanceRepositories.map { repos ->
                    repos.values.filterIsInstance<ProwlarrInstanceRepository>().firstOrNull { it.instance.type == InstanceType.Prowlarr }
                }
            } else {
                _instanceRepositories.map { repos ->
                    val repo = repos[instance.id] as? ProwlarrInstanceRepository
                    if (repo != null && repo.instance.type == InstanceType.Prowlarr) {
                        repo
                    } else {
                        repos.values.filterIsInstance<ProwlarrInstanceRepository>().firstOrNull { it.instance.type == InstanceType.Prowlarr }
                    }
                }
            }
        }

    fun getSelectedBazarrRepository(): Flow<BazarrInstanceRepository?> = instanceRepository
        .observeSelectedInstance(InstanceType.Bazarr)
        .flatMapLatest { instance ->
            if (instance == null) {
                _instanceRepositories.map { repos ->
                    repos.values.filterIsInstance<BazarrInstanceRepository>().firstOrNull { it.instance.type == InstanceType.Bazarr }
                }
            } else {
                _instanceRepositories.map { repos ->
                    val repo = repos[instance.id] as? BazarrInstanceRepository
                    if (repo != null && repo.instance.type == InstanceType.Bazarr) {
                        repo
                    } else {
                        repos.values.filterIsInstance<BazarrInstanceRepository>().firstOrNull { it.instance.type == InstanceType.Bazarr }
                    }
                }
            }
        }

    fun getSelectedTracearrRepository(): Flow<TracearrRepository?> = instanceRepository
        .observeSelectedInstance(InstanceType.Tracearr)
        .flatMapLatest { instance ->
            if (instance == null) {
                _instanceRepositories.map { r ->
                    r.values.filterIsInstance<TracearrRepository>().firstOrNull { it.instance.type == InstanceType.Tracearr }
                }
            } else {
                _instanceRepositories.map { r ->
                    val repo = r[instance.id] as? TracearrRepository
                    if (repo != null && repo.instance.type == InstanceType.Tracearr) {
                        repo
                    } else {
                        r.values.filterIsInstance<TracearrRepository>().firstOrNull { it.instance.type == InstanceType.Tracearr }
                    }
                }
            }
        }

    fun getTautulliRepository(instanceId: Long): TautulliRepository? = _instanceRepositories.value[instanceId] as? TautulliRepository

    fun getSelectedTautulliRepository(): Flow<TautulliRepository?> = instanceRepository
        .observeSelectedInstance(InstanceType.Tautulli)
        .flatMapLatest { instance ->
            if (instance == null) {
                _instanceRepositories.map { r ->
                    r.values.filterIsInstance<TautulliRepository>().firstOrNull { it.instance.type == InstanceType.Tautulli }
                }
            } else {
                _instanceRepositories.map { r ->
                    val repo = r[instance.id] as? TautulliRepository
                    if (repo != null && repo.instance.type == InstanceType.Tautulli) {
                        repo
                    } else {
                        r.values.filterIsInstance<TautulliRepository>().firstOrNull { it.instance.type == InstanceType.Tautulli }
                    }
                }
            }
        }

    fun getSelectedPlaybackMonitoringRepository(): Flow<PlaybackMonitoringRepository?> {
        val monitoringTypes = listOf(InstanceType.Tracearr, InstanceType.Tautulli)
        return instanceRepository
            .observeSelectedInstanceByTypes(monitoringTypes)
            .flatMapLatest { instance ->
                if (instance == null) {
                    _instanceRepositories.map { r ->
                        r.values.filterIsInstance<PlaybackMonitoringRepository>().firstOrNull { it.instance.type in monitoringTypes }
                    }
                } else {
                    _instanceRepositories.map { r ->
                        val repo = r[instance.id] as? PlaybackMonitoringRepository
                        if (repo != null && repo.instance.type in monitoringTypes) {
                            repo
                        } else {
                            r.values.filterIsInstance<PlaybackMonitoringRepository>().firstOrNull { it.instance.type in monitoringTypes }
                        }
                    }
                }
            }
    }

    fun getAllRepositories(): List<InstanceScopedRepository> = _instanceRepositories.value.values.toList()

    fun getAllArrRepositories(): List<ArrInstanceRepository> = _instanceRepositories.value.values.filterIsInstance<ArrInstanceRepository>()

    suspend fun awaitAllArrRepositories(): List<ArrInstanceRepository> {
        val configuredInstances = instanceRepository.observeAllInstances().first()
        val arrInstanceIds =
            configuredInstances
                .filter { instance ->
                    instance.type in InstanceType.arrs()
                }.map { it.id }
                .toSet()

        if (arrInstanceIds.isEmpty()) return emptyList()

        return _instanceRepositories
            .first { repos ->
                val loadedIds =
                    repos.values
                        .filterIsInstance<ArrInstanceRepository>()
                        .map { it.instance.id }
                        .toSet()
                loadedIds.containsAll(arrInstanceIds)
            }.values
            .filterIsInstance<ArrInstanceRepository>()
    }

    fun getAllSeerrRepositories(): List<SeerrInstanceRepository> = _instanceRepositories.value.values.filterIsInstance<SeerrInstanceRepository>()

    fun getAllBazarrRepositories(): List<BazarrInstanceRepository> = _instanceRepositories.value.values.filterIsInstance<BazarrInstanceRepository>()

    fun getAllTracearrRepositories(): List<TracearrRepository> = _instanceRepositories.value.values.filterIsInstance<TracearrRepository>()

    fun getAllTautulliRepositories(): List<TautulliRepository> = _instanceRepositories.value.values.filterIsInstance<TautulliRepository>()

    fun getAllPlaybackMonitoringRepositories(): List<PlaybackMonitoringRepository> = _instanceRepositories.value.values.filterIsInstance<PlaybackMonitoringRepository>()

    fun observeAllPlaybackMonitoringRepositories(): Flow<List<PlaybackMonitoringRepository>> = _instanceRepositories.map { it.values.filterIsInstance<PlaybackMonitoringRepository>() }

    fun repositoriesByType(type: InstanceType): Flow<List<InstanceScopedRepository>> = instanceRepository
        .observeInstancesByType(type)
        .combine(_instanceRepositories) { instances, repos ->
            instances.mapNotNull { repos[it.id] }
        }

    fun observeAllArrLibraries(): Flow<List<ArrMedia>> {
        return _instanceRepositories.flatMapLatest { repos ->
            val arrRepos = repos.values.filterIsInstance<ArrInstanceRepository>()
            if (arrRepos.isEmpty()) return@flatMapLatest flowOf(emptyList())
            arrRepos.forEach { repo ->
                if (repo.library.value == null) {
                    scope.launch { repo.refreshLibrary() }
                }
            }
            val libraries = arrRepos.map { it.library }
            combine(libraries) { results ->
                results.flatMap { it?.asSuccess()?.data ?: emptyList() }
            }
        }
    }

    fun observeArrLibrariesByInstanceId(): Flow<Map<Long, List<ArrMedia>>> {
        return _instanceRepositories.flatMapLatest { repos ->
            val arrRepos = repos.values.filterIsInstance<ArrInstanceRepository>()
            if (arrRepos.isEmpty()) return@flatMapLatest flowOf(emptyMap())
            arrRepos.forEach { repo ->
                if (repo.library.value == null) {
                    scope.launch { repo.refreshLibrary() }
                }
            }
            val libraries = arrRepos.map { it.library }
            combine(libraries) { results ->
                arrRepos.indices.associate { index ->
                    arrRepos[index].instance.id to (results[index]?.asSuccess()?.data ?: emptyList())
                }
            }
        }
    }

    fun getRepositoriesByType(type: InstanceType): List<InstanceScopedRepository> = _instanceRepositories.value.values
        .filter { it.instance.type == type }

    fun observeAllInstances(): Flow<List<Instance>> = instanceRepository.observeAllInstances()

    fun cleanup() {
        scope.cancel()
    }
}
