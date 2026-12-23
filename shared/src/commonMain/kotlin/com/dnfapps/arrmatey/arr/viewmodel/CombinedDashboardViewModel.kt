package com.dnfapps.arrmatey.arr.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dnfapps.arrmatey.arr.api.model.ArrMedia
import com.dnfapps.arrmatey.arr.api.model.QueueItem
import com.dnfapps.arrmatey.arr.api.model.groupByTask
import com.dnfapps.arrmatey.arr.api.model.hasDownloadedFiles
import com.dnfapps.arrmatey.arr.service.CalendarService
import com.dnfapps.arrmatey.arr.state.ArrInstanceDashboardState
import com.dnfapps.arrmatey.arr.state.BazarrDashboardState
import com.dnfapps.arrmatey.arr.state.CombinedDashboardState
import com.dnfapps.arrmatey.arr.state.DashboardCalendarItem
import com.dnfapps.arrmatey.arr.state.DownloadClientDashboardState
import com.dnfapps.arrmatey.arr.state.InstanceNetworkStatus
import com.dnfapps.arrmatey.arr.state.NetworkStatusState
import com.dnfapps.arrmatey.arr.state.PlaybackDashboardState
import com.dnfapps.arrmatey.arr.state.ProwlarrDashboardState
import com.dnfapps.arrmatey.arr.state.SeerrDashboardState
import com.dnfapps.arrmatey.arr.state.TracearrDashboardState
import com.dnfapps.arrmatey.arr.usecase.DeleteQueueItemUseCase
import com.dnfapps.arrmatey.compose.DashboardCards
import com.dnfapps.arrmatey.compose.DashboardManager
import com.dnfapps.arrmatey.datastore.DiscoverSectionPreferences
import com.dnfapps.arrmatey.datastore.PreferencesStore
import com.dnfapps.arrmatey.discover.model.CLEAN_TITLE_REGEX
import com.dnfapps.arrmatey.discover.mapper.toDiscoverResultResponse
import com.dnfapps.arrmatey.discover.model.DiscoverCategory
import com.dnfapps.arrmatey.discover.model.DiscoverLibraryIndex
import com.dnfapps.arrmatey.discover.model.DiscoverMediaServerIndex
import com.dnfapps.arrmatey.downloadclient.model.DownloadItem
import com.dnfapps.arrmatey.downloadclient.model.DownloadTransferInfo
import com.dnfapps.arrmatey.downloadclient.repository.DownloadClientManager
import com.dnfapps.arrmatey.downloadclient.service.DownloadQueueService
import com.dnfapps.arrmatey.downloadclient.state.DownloadQueueBundle
import com.dnfapps.arrmatey.instances.model.InstanceType
import com.dnfapps.arrmatey.instances.repository.ArrInstanceRepository
import com.dnfapps.arrmatey.instances.repository.BazarrInstanceRepository
import com.dnfapps.arrmatey.instances.repository.InstanceManager
import com.dnfapps.arrmatey.instances.repository.PlaybackMonitoringRepository
import com.dnfapps.arrmatey.instances.repository.ProwlarrInstanceRepository
import com.dnfapps.arrmatey.instances.repository.SeerrInstanceRepository
import com.dnfapps.arrmatey.tmdb.repository.TmdbRepository
import com.dnfapps.arrmatey.instances.repository.TracearrRepository
import com.dnfapps.arrmatey.mediaserver.model.MediaType
import com.dnfapps.arrmatey.mediaserver.model.UnifiedMediaItem
import com.dnfapps.arrmatey.mediaserver.repository.MediaServerManager
import com.dnfapps.arrmatey.mediaserver.repository.MediaServerRepository
import com.dnfapps.arrmatey.model.OperationStatus
import com.dnfapps.arrmatey.monitoring.model.PlaybackStreamSession
import com.dnfapps.arrmatey.seerr.api.model.ApprovalStatus
import com.dnfapps.arrmatey.seerr.api.model.DiscoverResult
import com.dnfapps.arrmatey.seerr.api.model.RequestType
import com.dnfapps.arrmatey.utils.getNetworkUtils
import com.dnfapps.arrmatey.wol.model.WolDevice
import com.dnfapps.arrmatey.wol.repository.WolDeviceRepository
import com.dnfapps.arrmatey.wol.sendWolPacket
import com.dnfapps.networking.NetworkResult
import dev.shivathapaa.logger.api.Logger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class CombinedDashboardViewModel(
    private val instanceManager: InstanceManager,
    private val downloadClientManager: DownloadClientManager,
    private val downloadQueueService: DownloadQueueService,
    private val calendarService: CalendarService,
    private val dashboardManager: DashboardManager,
    private val preferencesStore: PreferencesStore,
    private val deleteQueueItemUseCase: DeleteQueueItemUseCase,
    private val wolDeviceRepository: WolDeviceRepository,
    private val logger: Logger,
    private val tmdbRepository: TmdbRepository,
    private val mediaServerManager: MediaServerManager? = null,
) : ViewModel() {
    private val _removeItemState = MutableStateFlow<OperationStatus>(OperationStatus.Idle)
    val removeItemState: StateFlow<OperationStatus> = _removeItemState.asStateFlow()
    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _continueWatching = MutableStateFlow<List<UnifiedMediaItem>>(emptyList())
    val continueWatching: StateFlow<List<UnifiedMediaItem>> = _continueWatching.asStateFlow()

    private val _cardLoadingStates = MutableStateFlow<Map<DashboardCards, Boolean>>(emptyMap())
    val cardLoadingStates: StateFlow<Map<DashboardCards, Boolean>> = _cardLoadingStates.asStateFlow()

    private val _state = MutableStateFlow<CombinedDashboardState>(CombinedDashboardState.Initial)
    val state: StateFlow<CombinedDashboardState> = _state.asStateFlow()

    private val _isEditing = MutableStateFlow(false)
    val isEditing: StateFlow<Boolean> = _isEditing.asStateFlow()

    val cards =
        dashboardManager.cardsOrder
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList(),
            )

    val showFirstLaunchToast: StateFlow<Boolean> =
        preferencesStore.isFirstLaunch
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = false,
            )

    val discoverSectionPreferences: StateFlow<DiscoverSectionPreferences> =
        preferencesStore.discoverSectionPreferences
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = DiscoverSectionPreferences(),
            )

    private val arrInstancesFlow =
        instanceManager.instanceRepositories
            .flatMapLatest { repoMap ->
                val arrRepos = repoMap.values.filterIsInstance<ArrInstanceRepository>()
                if (arrRepos.isEmpty()) {
                    flowOf(emptyList())
                } else {
                    val flows =
                        arrRepos.map { repo ->
                            combine(
                                repo.softwareStatus,
                                repo.diskSpace,
                                repo.health,
                                repo.activityTasks.debounce(500.milliseconds),
                                repo.library,
                            ) { software, disks, health, activity, library ->
                                val libraryData = (library as? NetworkResult.Success)?.data ?: emptyList()
                                val totalItems = libraryData.size
                                val sizeOnDisk = libraryData.sumOf { it.fileSize ?: 0L }

                                ArrInstanceDashboardState(
                                    instance = repo.instance,
                                    softwareStatus = software,
                                    disks = disks,
                                    healthItems = health,
                                    library = libraryData,
                                    activityTasks = activity,
                                    activeCount = activity.size,
                                    totalItems = totalItems,
                                    sizeOnDisk = sizeOnDisk,
                                )
                            }
                        }
                    combine(flows) { it.toList() }
                }
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList(),
            )

    private val seerrInstancesFlow =
        instanceManager.instanceRepositories
            .flatMapLatest { repoMap ->
                val seerrRepos = repoMap.values.filterIsInstance<SeerrInstanceRepository>()
                if (seerrRepos.isEmpty()) {
                    flowOf(emptyList())
                } else {
                    val flows =
                        seerrRepos.map { repo ->
                            combine(
                                combine(repo.pendingRequestsCount, repo.openIssuesCount, repo.requests) { p, i, r -> Triple(p, i, r) },
                                combine(repo.openIssues, repo.isOnline, repo.loggedInUser) { issues, online, user -> Triple(issues, online, user) },
                            ) { (pendingCount, issuesCount, requests), (issues, isOnline, user) ->
                                SeerrDashboardState(
                                    instance = repo.instance,
                                    pendingRequestsCount = pendingCount,
                                    openIssuesCount = issuesCount,
                                    requests = requests,
                                    issues = issues,
                                    isOnline = isOnline,
                                    user = user,
                                )
                            }
                        }
                    combine(flows) { it.toList() }
                }
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList(),
            )

    private val prowlarrInstancesFlow =
        instanceManager.instanceRepositories
            .flatMapLatest { repoMap ->
                val prowlarrRepos = repoMap.values.filterIsInstance<ProwlarrInstanceRepository>()
                if (prowlarrRepos.isEmpty()) {
                    flowOf(emptyList())
                } else {
                    val flows =
                        prowlarrRepos.map { repo ->
                            combine(
                                repo.softwareStatus,
                                repo.indexerStatus,
                                repo.indexers,
                            ) { software, status, indexers ->
                                val failureCount = status.count { it.hasFailure }
                                ProwlarrDashboardState(
                                    instance = repo.instance,
                                    softwareStatus = software,
                                    totalIndexers = indexers.size,
                                    healthyIndexers = indexers.size - failureCount,
                                    failingIndexers = failureCount,
                                )
                            }
                        }
                    combine(flows) { it.toList() }
                }
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList(),
            )

    private val bazarrInstancesFlow =
        instanceManager.instanceRepositories
            .flatMapLatest { repoMap ->
                val bazarrRepos = repoMap.values.filterIsInstance<BazarrInstanceRepository>()
                if (bazarrRepos.isEmpty()) {
                    flowOf(emptyList())
                } else {
                    val flows =
                        bazarrRepos.map { repo ->
                            combine(repo.wantedEpisodesCount, repo.wantedMoviesCount, repo.systemStatus) { episodes, movies, status ->
                                BazarrDashboardState(
                                    instance = repo.instance,
                                    wantedEpisodesCount = episodes,
                                    wantedMoviesCount = movies,
                                    isOnline = status != null,
                                )
                            }
                        }
                    combine(flows) { it.toList() }
                }
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList(),
            )

    private val tracearrInstancesFlow =
        instanceManager.instanceRepositories
            .flatMapLatest { repoMap ->
                val tracearrRepos = repoMap.values.filterIsInstance<TracearrRepository>()
                if (tracearrRepos.isEmpty()) {
                    flowOf(emptyList())
                } else {
                    val flows =
                        tracearrRepos.map { repo ->
                            combine(
                                repo.todayStats,
                                repo.activeStreams,
                            ) { stats, streams ->
                                TracearrDashboardState(
                                    instance = repo.instance,
                                    stats = stats,
                                    activeStreams = streams,
                                )
                            }
                        }
                    combine(flows) { it.toList() }
                }
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList(),
            )

    private val playbackInstancesFlow =
        instanceManager.instanceRepositories
            .flatMapLatest { repoMap ->
                val playbackRepos = repoMap.values.filterIsInstance<PlaybackMonitoringRepository>()
                if (playbackRepos.isEmpty()) {
                    flowOf(emptyList())
                } else {
                    val flows =
                        playbackRepos.map { repo ->
                            combine(
                                repo.summaryStats,
                                repo.streamSessions,
                            ) { stats, streams ->
                                PlaybackDashboardState(
                                    instance = repo.instance,
                                    stats = stats,
                                    activeStreams = streams,
                                )
                            }
                        }
                    combine(flows) { it.toList() }
                }
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList(),
            )

    private val downloadsFlow =
        downloadQueueService.allTransfers
            .debounce(500.milliseconds)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = DownloadQueueBundle(),
            )

    private val calendarFlow =
        calendarService.items
            .map { itemsByDate ->
                val today =
                    Clock.System
                        .now()
                        .toLocalDateTime(TimeZone.currentSystemDefault())
                        .date
                val todayItems = (itemsByDate[today] ?: emptyList()).map { DashboardCalendarItem(it, today) }
                val upcomingItems =
                    (1..7).flatMap { offset ->
                        val date = today.plus(offset, DateTimeUnit.DAY)
                        (itemsByDate[date] ?: emptyList()).map { DashboardCalendarItem(it, date) }
                    }
                todayItems to upcomingItems
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList<DashboardCalendarItem>() to emptyList(),
            )

    private val recentlyAddedFlow =
        arrInstancesFlow
            .map { instances -> instances.flatMap { it.library } }
            .distinctUntilChangedBy { it.size }
            .flowOn(Dispatchers.Default)
            .map { library ->
                library
                    .asSequence()
                    .filter { it.added != null }
                    .sortedByDescending { it.added }
                    .take(10)
                    .toList()
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList(),
            )

    private val recentActivityFlow =
        arrInstancesFlow
            .map { instances -> instances.flatMap { it.activityTasks } }
            .distinctUntilChanged()
            .flowOn(Dispatchers.Default)
            .map { tasks -> tasks.groupByTask().sortedByDescending { it.added } }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList(),
            )

    private val _downloadClientStatuses = MutableStateFlow<Map<Long, Boolean>>(emptyMap())

    private val downloadClientsFlow =
        combine(
            downloadsFlow,
            downloadClientManager.downloadClientApis,
            _downloadClientStatuses,
        ) { downloads, clientApis, statuses ->
            clientApis.keys.mapNotNull { clientId ->
                val client = downloadClientManager.getDownloadClientById(clientId) ?: return@mapNotNull null
                val transfer = downloads.transferInfo.firstOrNull { it.client.id == clientId }
                val clientItems = downloads.queueItems.filter { it.client.id == clientId }
                val isOnline = statuses[clientId] ?: (transfer != null || clientItems.isNotEmpty())

                DownloadClientDashboardState(
                    client = client,
                    transferInfo = transfer,
                    isOnline = isOnline,
                    activeDownloadsCount =
                    clientItems.count {
                        (it.downloadSpeed > 0) || (it.uploadSpeed > 0) || (it.progress < 1.0)
                    },
                )
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )

    private val _activeDownloadsFlow =
        downloadsFlow
            .map { downloads ->
                downloads.queueItems.sortedByDescending { it.progress }
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList(),
            )

    private val _trendingDiscover = MutableStateFlow<List<DiscoverResult>>(emptyList())
    private val _popularMoviesDiscover = MutableStateFlow<List<DiscoverResult>>(emptyList())
    private val _popularTvDiscover = MutableStateFlow<List<DiscoverResult>>(emptyList())
    private val _upcomingMoviesDiscover = MutableStateFlow<List<DiscoverResult>>(emptyList())
    private val _upcomingTvDiscover = MutableStateFlow<List<DiscoverResult>>(emptyList())
    private val _quickPickItem = MutableStateFlow<DiscoverResult?>(null)

    private val discoverPageMap = mutableMapOf<DiscoverCategory, Int>()
    private val discoverHasMoreMap = mutableMapOf<DiscoverCategory, Boolean>()
    private val _isDiscoverLoadingMore = MutableStateFlow<Map<DiscoverCategory, Boolean>>(emptyMap())

    private var previouslyVisibleCards = emptySet<DashboardCards>()

    init {
        observeDashboard()
        viewModelScope.launch {
            cards.collect { currentCards ->
                val currentSet = currentCards.toSet()
                val newlyAdded = currentSet - previouslyVisibleCards
                previouslyVisibleCards = currentSet

                if (newlyAdded.isNotEmpty()) {
                    coroutineScope {
                        if (newlyAdded.any { it in setOf(DashboardCards.ArrOverview, DashboardCards.InstanceDashboard, DashboardCards.Network) }) {
                            launch { refreshArrData(currentSet) }
                        }
                        if (DashboardCards.RecentlyAdded in newlyAdded) {
                            launch { refreshRecentlyAddedData(currentSet) }
                        }
                        if (DashboardCards.ActivityQueue in newlyAdded) {
                            launch { refreshActivityQueueData(currentSet) }
                        }
                        if (newlyAdded.any { it in setOf(DashboardCards.OnToday, DashboardCards.UpcomingReleases) }) {
                            launch { refreshCalendarData(currentSet) }
                        }
                        if (newlyAdded.any { it in setOf(DashboardCards.SeerrOverview, DashboardCards.PendingRequests, DashboardCards.PendingIssues) }) {
                            launch { refreshSeerrData(currentSet) }
                        }
                        if (newlyAdded.any { it in setOf(DashboardCards.DiscoverFeed, DashboardCards.DiscoverSpotlight, DashboardCards.DiscoverQuickPick) }) {
                            launch { refreshDiscoverData(currentSet) }
                        }
                        if (DashboardCards.ProwlarrOverview in newlyAdded) {
                            launch { refreshProwlarrData(currentSet) }
                        }
                        if (DashboardCards.BazarrOverview in newlyAdded) {
                            launch { refreshBazarrData(currentSet) }
                        }
                        if (newlyAdded.any { it in setOf(DashboardCards.PlaybackOverview, DashboardCards.ActiveStreams) }) {
                            launch { refreshPlaybackData(currentSet) }
                        }
                        if (DashboardCards.DownloadClients in newlyAdded) {
                            launch { refreshDownloadClientsData(currentSet) }
                        }
                        if (DashboardCards.ContinueWatching in newlyAdded) {
                            launch { refreshContinueWatchingData(currentSet) }
                        }
                    }
                }
            }
        }
        viewModelScope.launch {
            mediaServerManager?.activeRepositories?.collect {
                val visible = cards.value.toSet()
                if (DashboardCards.ContinueWatching in visible) {
                    refreshContinueWatchingData(visible)
                }
            }
        }
        viewModelScope.launch {
            combine(
                instanceManager.instanceRepositories,
                preferencesStore.tmdbApiKey
                    .map { it?.trim()?.takeIf { key -> key.isNotBlank() } }
                    .distinctUntilChanged(),
            ) { _, _ -> Unit }
                .collect {
                    val visible = cards.value.toSet()
                    if (visible.any { it in setOf(DashboardCards.DiscoverFeed, DashboardCards.DiscoverSpotlight, DashboardCards.DiscoverQuickPick) }) {
                        refreshDiscoverData(visible)
                    }
                }
        }
        viewModelScope.launch {
            downloadClientManager.downloadClientApis.collect {
                val visible = cards.value.toSet()
                if (DashboardCards.DownloadClients in visible) {
                    refreshDownloadClientsData(visible)
                }
            }
        }
    }

    fun shuffleQuickPick() {
        val pool =
            (_trendingDiscover.value + _popularMoviesDiscover.value + _popularTvDiscover.value)
                .distinctBy { "${it.mediaType.name}_${it.id}" }
        if (pool.isNotEmpty()) {
            val current = _quickPickItem.value
            val available =
                if (pool.size > 1 && current != null) {
                    pool.filterNot { it.id == current.id && it.mediaType == current.mediaType }
                } else {
                    pool
                }
            _quickPickItem.value = available.random()
        }
    }

    private fun observeDashboard() {
        viewModelScope.launch {
            combine(
                listOf(
                    arrInstancesFlow,
                    seerrInstancesFlow,
                    prowlarrInstancesFlow,
                    bazarrInstancesFlow,
                    tracearrInstancesFlow,
                    downloadClientsFlow,
                    recentActivityFlow,
                    recentlyAddedFlow,
                    downloadsFlow.map { it.transferInfo },
                    _activeDownloadsFlow,
                    calendarFlow,
                    _trendingDiscover,
                    _popularMoviesDiscover,
                    _popularTvDiscover,
                    _upcomingMoviesDiscover,
                    _upcomingTvDiscover,
                    _quickPickItem,
                    _isRefreshing,
                    _isDiscoverLoadingMore,
                    playbackInstancesFlow,
                    wolDeviceRepository.getAllWolDevices(),
                    _cardLoadingStates,
                    _continueWatching,
                    mediaServerManager?.activeRepositories ?: MutableStateFlow(emptyList<MediaServerRepository>()),
                    preferencesStore.tmdbApiKey.map { !it.isNullOrBlank() }.distinctUntilChanged(),
                ),
            ) { args ->
                @Suppress("UNCHECKED_CAST")
                val instances = args[0] as List<ArrInstanceDashboardState>

                @Suppress("UNCHECKED_CAST")
                val seerrInstances = args[1] as List<SeerrDashboardState>

                @Suppress("UNCHECKED_CAST")
                val prowlarrStats = args[2] as List<ProwlarrDashboardState>

                @Suppress("UNCHECKED_CAST")
                val bazarrStats = args[3] as List<BazarrDashboardState>

                @Suppress("UNCHECKED_CAST")
                val tracearrStats = args[4] as List<TracearrDashboardState>

                @Suppress("UNCHECKED_CAST")
                val downloadClients = args[5] as List<DownloadClientDashboardState>

                @Suppress("UNCHECKED_CAST")
                val activityQueue = args[6] as List<QueueItem>

                @Suppress("UNCHECKED_CAST")
                val recentlyAdded = args[7] as List<ArrMedia>

                @Suppress("UNCHECKED_CAST")
                val downloadTransfers = args[8] as List<DownloadTransferInfo>

                @Suppress("UNCHECKED_CAST")
                val activeDownloads = args[9] as List<DownloadItem>

                @Suppress("UNCHECKED_CAST")
                val calendarPair = args[10] as Pair<List<DashboardCalendarItem>, List<DashboardCalendarItem>>
                val todayCalendar = calendarPair.first
                val upcomingCalendar = calendarPair.second

                @Suppress("UNCHECKED_CAST")
                val trending = args[11] as List<DiscoverResult>

                @Suppress("UNCHECKED_CAST")
                val popularMovies = args[12] as List<DiscoverResult>

                @Suppress("UNCHECKED_CAST")
                val popularTv = args[13] as List<DiscoverResult>

                @Suppress("UNCHECKED_CAST")
                val upcomingMovies = args[14] as List<DiscoverResult>

                @Suppress("UNCHECKED_CAST")
                val upcomingTv = args[15] as List<DiscoverResult>

                val quickPick = args[16] as DiscoverResult?

                val refreshing = args[17] as Boolean

                @Suppress("UNCHECKED_CAST")
                val isDiscoverLoadingMore = args[18] as Map<DiscoverCategory, Boolean>

                @Suppress("UNCHECKED_CAST")
                val playbackStats = (args[19] as? List<PlaybackDashboardState>) ?: emptyList()

                @Suppress("UNCHECKED_CAST")
                val wolDevices = (args[20] as? List<WolDevice>) ?: emptyList()

                @Suppress("UNCHECKED_CAST")
                val cardLoadingStates = (args[21] as? Map<DashboardCards, Boolean>) ?: emptyMap()

                @Suppress("UNCHECKED_CAST")
                val continueWatching = (args[22] as? List<UnifiedMediaItem>) ?: emptyList()

                @Suppress("UNCHECKED_CAST")
                val activeMediaServers = (args[23] as? List<MediaServerRepository>) ?: emptyList()

                val hasTmdbConfigured = (args[24] as? Boolean) ?: false

                val serverItems = mediaServerManager?.allMediaServerItems?.value ?: emptyList()
                val arrLibs = instances.flatMap { it.library }
                val libraryIndex = DiscoverLibraryIndex(arrLibs)
                val serverIndex = DiscoverMediaServerIndex(serverItems)

                val enrichItem: (DiscoverResult) -> DiscoverResult = { res ->
                    enrichDiscoverResultWithLibrary(res, serverIndex, libraryIndex)
                }

                CombinedDashboardState.Success(
                    instances = instances,
                    seerrInstances = seerrInstances,
                    downloadClients = downloadClients,
                    activityQueue = activityQueue,
                    recentlyAdded = recentlyAdded,
                    downloadTransfers = downloadTransfers,
                    activeDownloads = activeDownloads,
                    calendarItems = todayCalendar,
                    upcomingCalendarItems = upcomingCalendar,
                    prowlarrStats = prowlarrStats,
                    bazarrStats = bazarrStats,
                    tracearrStats = tracearrStats,
                    playbackStats = playbackStats,
                    trendingMedia = trending.map(enrichItem),
                    popularMovies = popularMovies.map(enrichItem),
                    popularTv = popularTv.map(enrichItem),
                    upcomingMovies = upcomingMovies.map(enrichItem),
                    upcomingTv = upcomingTv.map(enrichItem),
                    quickPickItem = quickPick?.let(enrichItem),
                    continueWatching = continueWatching,
                    hasMediaServers = activeMediaServers.isNotEmpty(),
                    hasTmdbConfigured = hasTmdbConfigured,
                    wolDevices = wolDevices,
                    networkStatus =
                    resolveNetworkStatus(
                        instances,
                        seerrInstances,
                        prowlarrStats,
                        bazarrStats,
                        downloadClients,
                        tracearrStats,
                        playbackStats,
                    ),
                    isRefreshing = refreshing,
                    isLoadingMoreDiscover = isDiscoverLoadingMore,
                    cardLoadingStates = cardLoadingStates,
                )
            }.collect { newState ->
                _state.value = newState
            }
        }
    }

    private suspend fun enrichDiscoverResult(
        seerrRepo: SeerrInstanceRepository?,
        item: DiscoverResult,
    ): DiscoverResult = try {
        if (seerrRepo != null) {
            when (item.mediaType) {
                RequestType.Movie -> {
                    val detailsRes = seerrRepo.client.getMovieDetails(item.id)
                    if (detailsRes is NetworkResult.Success) {
                        val details = detailsRes.data
                        item.copy(
                            keywords = details.keywords,
                            productionCompanies = details.productionCompanies,
                            contentRating =
                            details.getCertification("US") ?: details.releases
                                ?.results
                                ?.firstOrNull()
                                ?.rating,
                        )
                    } else {
                        item
                    }
                }
                RequestType.Tv -> {
                    val detailsRes = seerrRepo.client.getTvDetails(item.id)
                    if (detailsRes is NetworkResult.Success) {
                        val details = detailsRes.data
                        item.copy(
                            keywords = details.keywords,
                            productionCompanies = details.productionCompanies,
                            networks = details.networks,
                            contentRating =
                            details.getCertification("US") ?: details.contentRatings
                                ?.results
                                ?.firstOrNull()
                                ?.rating,
                        )
                    } else {
                        item
                    }
                }
                else -> item
            }
        } else {
            when (item.mediaType) {
                RequestType.Movie -> {
                    val detailsRes = tmdbRepository.getMovieDetails(item.id)
                    if (detailsRes is NetworkResult.Success) {
                        val details = detailsRes.data
                        item.copy(
                            overview = item.overview ?: details.overview,
                        )
                    } else item
                }
                RequestType.Tv -> {
                    val detailsRes = tmdbRepository.getTvDetails(item.id)
                    if (detailsRes is NetworkResult.Success) {
                        val details = detailsRes.data
                        item.copy(
                            overview = item.overview ?: details.overview,
                        )
                    } else item
                }
                else -> item
            }
        }
    } catch (_: Exception) {
        item
    }

    private fun enrichDiscoverResultWithLibrary(
        item: DiscoverResult,
        serverIndex: DiscoverMediaServerIndex,
        libraryIndex: DiscoverLibraryIndex,
    ): DiscoverResult {
        val expectedMediaType = when (item.mediaType) {
            RequestType.Movie -> MediaType.MOVIE
            RequestType.Tv -> MediaType.SHOW
            RequestType.Person -> MediaType.UNKNOWN
        }
        val year = (item.releaseDate ?: item.firstAirDate)?.take(4)?.toIntOrNull()
        val mediaServerMatch = serverIndex.findMatch(
            tmdbId = item.id,
            tvdbId = item.mediaInfo?.tvdbId,
            title = item.title ?: item.name,
            year = year,
            mediaType = expectedMediaType,
        )
        val cleanTitle = (item.title ?: item.name)?.replace(CLEAN_TITLE_REGEX, "")?.lowercase()
        val arrMatch = when (item.mediaType) {
            RequestType.Movie -> {
                libraryIndex.findMovie(
                    tmdbId = item.id,
                    mediaInfoTmdbId = item.mediaInfo?.tmdbId,
                    cleanTitle = cleanTitle,
                )
            }
            RequestType.Tv -> {
                libraryIndex.findSeries(
                    tmdbId = item.id,
                    tvdbId = item.mediaInfo?.tvdbId,
                    mediaInfoTmdbId = item.mediaInfo?.tmdbId,
                    mediaInfoTvdbId = item.mediaInfo?.tvdbId,
                    cleanTitle = cleanTitle,
                )
            }
            RequestType.Person -> null
        }
        return item.copy(
            mediaServerItem = mediaServerMatch,
            inArrLibrary = arrMatch != null,
            hasArrFiles = arrMatch?.hasDownloadedFiles == true,
        )
    }

    private suspend fun fetchDiscoverData() {
        val seerrRepo = instanceManager.getAllSeerrRepositories().firstOrNull()
        discoverPageMap.clear()
        discoverHasMoreMap.clear()

        try {
            val trendingRes = if (seerrRepo != null) seerrRepo.client.getTrending(page = 1) else tmdbRepository.getTrending(page = 1).toDiscoverResultResponse()
            if (trendingRes is NetworkResult.Success) {
                discoverPageMap[DiscoverCategory.TRENDING] = 1
                discoverHasMoreMap[DiscoverCategory.TRENDING] = 1 < trendingRes.data.totalPages
                val enrichedTrending =
                    coroutineScope {
                        trendingRes.data.results
                            .mapIndexed { index, item ->
                                if (index < 10 && (seerrRepo != null || item.overview.isNullOrBlank())) {
                                    async { enrichDiscoverResult(seerrRepo, item) }
                                } else {
                                    async { item }
                                }
                            }.awaitAll()
                    }
                _trendingDiscover.value = enrichedTrending
            }
        } catch (e: Exception) {
            logger.error(e) { "Error fetching trending discover data" }
        }

        try {
            val moviesRes = if (seerrRepo != null) seerrRepo.client.getDiscoverMovies(page = 1) else tmdbRepository.getDiscoverMovies(page = 1).toDiscoverResultResponse(RequestType.Movie)
            if (moviesRes is NetworkResult.Success) {
                discoverPageMap[DiscoverCategory.POPULAR_MOVIES] = 1
                discoverHasMoreMap[DiscoverCategory.POPULAR_MOVIES] = 1 < moviesRes.data.totalPages
                val enrichedMovies =
                    coroutineScope {
                        moviesRes.data.results
                            .mapIndexed { index, item ->
                                if (index < 5 && (seerrRepo != null || item.overview.isNullOrBlank())) {
                                    async { enrichDiscoverResult(seerrRepo, item) }
                                } else {
                                    async { item }
                                }
                            }.awaitAll()
                    }
                _popularMoviesDiscover.value = enrichedMovies
            }
        } catch (e: Exception) {
            logger.error(e) { "Error fetching popular movies discover data" }
        }

        try {
            val tvRes = if (seerrRepo != null) seerrRepo.client.getDiscoverTv(page = 1) else tmdbRepository.getDiscoverTv(page = 1).toDiscoverResultResponse(RequestType.Tv)
            if (tvRes is NetworkResult.Success) {
                discoverPageMap[DiscoverCategory.POPULAR_SERIES] = 1
                discoverHasMoreMap[DiscoverCategory.POPULAR_SERIES] = 1 < tvRes.data.totalPages
                val enrichedTv =
                    coroutineScope {
                        tvRes.data.results
                            .mapIndexed { index, item ->
                                if (index < 5 && (seerrRepo != null || item.overview.isNullOrBlank())) {
                                    async { enrichDiscoverResult(seerrRepo, item) }
                                } else {
                                    async { item }
                                }
                            }.awaitAll()
                    }
                _popularTvDiscover.value = enrichedTv
            }
        } catch (e: Exception) {
            logger.error(e) { "Error fetching popular tv discover data" }
        }

        val today =
            Clock.System
                .now()
                .toLocalDateTime(TimeZone.currentSystemDefault())
                .date
                .toString()

        try {
            val upcomingMoviesRes = if (seerrRepo != null) seerrRepo.client.getUpcomingMovies(page = 1, today = today) else tmdbRepository.getUpcomingMovies(page = 1).toDiscoverResultResponse(RequestType.Movie)
            if (upcomingMoviesRes is NetworkResult.Success) {
                discoverPageMap[DiscoverCategory.UPCOMING_MOVIES] = 1
                discoverHasMoreMap[DiscoverCategory.UPCOMING_MOVIES] = 1 < upcomingMoviesRes.data.totalPages
                _upcomingMoviesDiscover.value = upcomingMoviesRes.data.results
            }
        } catch (e: Exception) {
            logger.error(e) { "Error fetching upcoming movies discover data" }
        }

        try {
            val upcomingTvRes = if (seerrRepo != null) seerrRepo.client.getUpcomingTv(page = 1, today = today) else tmdbRepository.getUpcomingTv(page = 1).toDiscoverResultResponse(RequestType.Tv)
            if (upcomingTvRes is NetworkResult.Success) {
                discoverPageMap[DiscoverCategory.UPCOMING_SERIES] = 1
                discoverHasMoreMap[DiscoverCategory.UPCOMING_SERIES] = 1 < upcomingTvRes.data.totalPages
                _upcomingTvDiscover.value = upcomingTvRes.data.results
            }
        } catch (e: Exception) {
            logger.error(e) { "Error fetching upcoming tv discover data" }
        }

        if (_quickPickItem.value == null) {
            val pool =
                (_trendingDiscover.value + _popularMoviesDiscover.value + _popularTvDiscover.value)
                    .distinctBy { "${it.mediaType.name}_${it.id}" }
            if (pool.isNotEmpty()) {
                _quickPickItem.value = pool.random()
            }
        }
    }

    fun loadNextDiscoverPage(category: DiscoverCategory) {
        if (_isDiscoverLoadingMore.value[category] == true) return
        if (discoverHasMoreMap[category] == false) return

        val seerrRepo = instanceManager.getAllSeerrRepositories().firstOrNull()
        val currentPage = discoverPageMap[category] ?: 1
        val nextPage = currentPage + 1

        viewModelScope.launch {
            _isDiscoverLoadingMore.value = _isDiscoverLoadingMore.value + (category to true)
            try {
                when (category) {
                    DiscoverCategory.TRENDING -> {
                        val res = if (seerrRepo != null) seerrRepo.client.getTrending(page = nextPage) else tmdbRepository.getTrending(page = nextPage).toDiscoverResultResponse()
                        if (res is NetworkResult.Success) {
                            discoverPageMap[category] = nextPage
                            discoverHasMoreMap[category] = nextPage < res.data.totalPages && res.data.results.isNotEmpty()
                            val currentList = _trendingDiscover.value
                            val existingKeys = currentList.map { "${it.id}_${it.mediaType.name}" }.toSet()
                            val newItems = res.data.results.filter { "${it.id}_${it.mediaType.name}" !in existingKeys }
                            _trendingDiscover.value = currentList + newItems
                        } else {
                            discoverHasMoreMap[category] = false
                        }
                    }
                    DiscoverCategory.POPULAR_MOVIES -> {
                        val res = if (seerrRepo != null) seerrRepo.client.getDiscoverMovies(page = nextPage) else tmdbRepository.getDiscoverMovies(page = nextPage).toDiscoverResultResponse(RequestType.Movie)
                        if (res is NetworkResult.Success) {
                            discoverPageMap[category] = nextPage
                            discoverHasMoreMap[category] = nextPage < res.data.totalPages && res.data.results.isNotEmpty()
                            val currentList = _popularMoviesDiscover.value
                            val existingKeys = currentList.map { "${it.id}_${it.mediaType.name}" }.toSet()
                            val newItems = res.data.results.filter { "${it.id}_${it.mediaType.name}" !in existingKeys }
                            _popularMoviesDiscover.value = currentList + newItems
                        } else {
                            discoverHasMoreMap[category] = false
                        }
                    }
                    DiscoverCategory.POPULAR_SERIES -> {
                        val res = if (seerrRepo != null) seerrRepo.client.getDiscoverTv(page = nextPage) else tmdbRepository.getDiscoverTv(page = nextPage).toDiscoverResultResponse(RequestType.Tv)
                        if (res is NetworkResult.Success) {
                            discoverPageMap[category] = nextPage
                            discoverHasMoreMap[category] = nextPage < res.data.totalPages && res.data.results.isNotEmpty()
                            val currentList = _popularTvDiscover.value
                            val existingKeys = currentList.map { "${it.id}_${it.mediaType.name}" }.toSet()
                            val newItems = res.data.results.filter { "${it.id}_${it.mediaType.name}" !in existingKeys }
                            _popularTvDiscover.value = currentList + newItems
                        } else {
                            discoverHasMoreMap[category] = false
                        }
                    }
                    DiscoverCategory.UPCOMING_MOVIES -> {
                        val today =
                            Clock.System
                                .now()
                                .toLocalDateTime(TimeZone.currentSystemDefault())
                                .date
                                .toString()
                        val res = if (seerrRepo != null) seerrRepo.client.getUpcomingMovies(page = nextPage, today = today) else tmdbRepository.getUpcomingMovies(page = nextPage).toDiscoverResultResponse(RequestType.Movie)
                        if (res is NetworkResult.Success) {
                            discoverPageMap[category] = nextPage
                            discoverHasMoreMap[category] = nextPage < res.data.totalPages && res.data.results.isNotEmpty()
                            val currentList = _upcomingMoviesDiscover.value
                            val existingKeys = currentList.map { "${it.id}_${it.mediaType.name}" }.toSet()
                            val newItems = res.data.results.filter { "${it.id}_${it.mediaType.name}" !in existingKeys }
                            _upcomingMoviesDiscover.value = currentList + newItems
                        } else {
                            discoverHasMoreMap[category] = false
                        }
                    }
                    DiscoverCategory.UPCOMING_SERIES -> {
                        val today =
                            Clock.System
                                .now()
                                .toLocalDateTime(TimeZone.currentSystemDefault())
                                .date
                                .toString()
                        val res = if (seerrRepo != null) seerrRepo.client.getUpcomingTv(page = nextPage, today = today) else tmdbRepository.getUpcomingTv(page = nextPage).toDiscoverResultResponse(RequestType.Tv)
                        if (res is NetworkResult.Success) {
                            discoverPageMap[category] = nextPage
                            discoverHasMoreMap[category] = nextPage < res.data.totalPages && res.data.results.isNotEmpty()
                            val currentList = _upcomingTvDiscover.value
                            val existingKeys = currentList.map { "${it.id}_${it.mediaType.name}" }.toSet()
                            val newItems = res.data.results.filter { "${it.id}_${it.mediaType.name}" !in existingKeys }
                            _upcomingTvDiscover.value = currentList + newItems
                        } else {
                            discoverHasMoreMap[category] = false
                        }
                    }
                }
            } catch (e: Exception) {
                logger.error(e) { "Error loading next page for discover category $category" }
            } finally {
                _isDiscoverLoadingMore.value += (category to false)
            }
        }
    }

    private fun resolveNetworkStatus(
        arrInstances: List<ArrInstanceDashboardState>,
        seerrInstances: List<SeerrDashboardState>,
        prowlarrInstances: List<ProwlarrDashboardState>,
        bazarrInstances: List<BazarrDashboardState>,
        downloadClients: List<DownloadClientDashboardState>,
        tracearrInstances: List<TracearrDashboardState> = emptyList(),
        playbackInstances: List<PlaybackDashboardState> = emptyList(),
    ): NetworkStatusState {
        val networkUtils = getNetworkUtils()
        val currentSsid =
            try {
                networkUtils.getCurrentWifiSsid()
            } catch (_: Exception) {
                null
            }
        val isWifi =
            try {
                networkUtils.isConnectedToWifi()
            } catch (_: Exception) {
                false
            }

        val instanceStatuses = mutableListOf<InstanceNetworkStatus>()

        arrInstances.forEach { state ->
            instanceStatuses.add(
                InstanceNetworkStatus(
                    instanceName = state.instance.label,
                    isLocal = state.instance.isUsingLocalNetwork(),
                    currentEndpoint = state.instance.getEffectiveBaseUrl(),
                    icon = state.instance.type.icon,
                    isOnline = state.softwareStatus != null,
                    isLocalSwitchingEnabled = state.instance.localNetworkEnabled,
                ),
            )
        }

        seerrInstances.forEach { state ->
            instanceStatuses.add(
                InstanceNetworkStatus(
                    instanceName = state.instance.label,
                    isLocal = state.instance.isUsingLocalNetwork(),
                    currentEndpoint = state.instance.getEffectiveBaseUrl(),
                    icon = state.instance.type.icon,
                    isOnline = state.isOnline,
                    isLocalSwitchingEnabled = state.instance.localNetworkEnabled,
                ),
            )
        }

        prowlarrInstances.forEach { state ->
            instanceStatuses.add(
                InstanceNetworkStatus(
                    instanceName = state.instance.label,
                    isLocal = state.instance.isUsingLocalNetwork(),
                    currentEndpoint = state.instance.getEffectiveBaseUrl(),
                    icon = state.instance.type.icon,
                    isOnline = state.softwareStatus != null,
                    isLocalSwitchingEnabled = state.instance.localNetworkEnabled,
                ),
            )
        }

        bazarrInstances.forEach { state ->
            instanceStatuses.add(
                InstanceNetworkStatus(
                    instanceName = state.instance.label,
                    isLocal = state.instance.isUsingLocalNetwork(),
                    currentEndpoint = state.instance.getEffectiveBaseUrl(),
                    icon = state.instance.type.icon,
                    isOnline = state.isOnline,
                    isLocalSwitchingEnabled = state.instance.localNetworkEnabled,
                ),
            )
        }

        tracearrInstances.forEach { state ->
            instanceStatuses.add(
                InstanceNetworkStatus(
                    instanceName = state.instance.label,
                    isLocal = state.instance.isUsingLocalNetwork(),
                    currentEndpoint = state.instance.getEffectiveBaseUrl(),
                    icon = state.instance.type.icon,
                    isOnline = state.stats != null,
                    isLocalSwitchingEnabled = state.instance.localNetworkEnabled,
                ),
            )
        }

        val otherMonitoring = playbackInstances.filter { it.instance.type != InstanceType.Tracearr }
        otherMonitoring.forEach { state ->
            instanceStatuses.add(
                InstanceNetworkStatus(
                    instanceName = state.instance.label,
                    isLocal = state.instance.isUsingLocalNetwork(),
                    currentEndpoint = state.instance.getEffectiveBaseUrl(),
                    icon = state.instance.type.icon,
                    isOnline = state.stats != null || state.activeStreams.isNotEmpty(),
                    isLocalSwitchingEnabled = state.instance.localNetworkEnabled,
                ),
            )
        }

        downloadClients.forEach { state ->
            instanceStatuses.add(
                InstanceNetworkStatus(
                    instanceName = state.client.label,
                    isLocal = state.client.isUsingLocalNetwork(),
                    currentEndpoint = state.client.getEffectiveBaseUrl(),
                    icon = state.client.type.icon,
                    isOnline = state.isOnline,
                    isLocalSwitchingEnabled = state.client.localNetworkEnabled,
                ),
            )
        }

        return NetworkStatusState(
            ssid = currentSsid,
            isWifi = isWifi,
            instanceStatuses = instanceStatuses.sortedBy { it.instanceName },
        )
    }

    private fun setCardsLoading(cardTypes: Set<DashboardCards>, loading: Boolean) {
        _cardLoadingStates.update { current ->
            current + cardTypes.associateWith { loading }
        }
    }

    private suspend fun refreshArrData(visibleCards: Set<DashboardCards>) {
        val targetCards = visibleCards.filter {
            it == DashboardCards.ArrOverview || it == DashboardCards.InstanceDashboard || it == DashboardCards.Network
        }.toSet()
        if (targetCards.isNotEmpty()) {
            setCardsLoading(targetCards, true)
            try {
                val repos = instanceManager.getAllArrRepositories()
                repos.forEach { repo ->
                    try {
                        repo.refreshInstanceStatuses()
                    } catch (e: Exception) {
                        logger.error(e) { "Error refreshing Arr instance status ${repo.instance.label}" }
                    }
                }
            } finally {
                setCardsLoading(targetCards, false)
            }
        }
    }

    private suspend fun refreshRecentlyAddedData(visibleCards: Set<DashboardCards>) {
        if (DashboardCards.RecentlyAdded in visibleCards) {
            setCardsLoading(setOf(DashboardCards.RecentlyAdded), true)
            try {
                val repos = instanceManager.getAllArrRepositories()
                repos.forEach { repo ->
                    try {
                        repo.refreshLibrary()
                    } catch (e: Exception) {
                        logger.error(e) { "Error refreshing library for ${repo.instance.label}" }
                    }
                }
            } finally {
                setCardsLoading(setOf(DashboardCards.RecentlyAdded), false)
            }
        }
    }

    private suspend fun refreshActivityQueueData(visibleCards: Set<DashboardCards>) {
        if (DashboardCards.ActivityQueue in visibleCards) {
            setCardsLoading(setOf(DashboardCards.ActivityQueue), true)
            try {
                val repos = instanceManager.getAllArrRepositories()
                repos.forEach { repo ->
                    try {
                        repo.refreshActivityTasks()
                    } catch (e: Exception) {
                        logger.error(e) { "Error refreshing activity tasks for ${repo.instance.label}" }
                    }
                }
            } finally {
                setCardsLoading(setOf(DashboardCards.ActivityQueue), false)
            }
        }
    }

    private suspend fun refreshCalendarData(visibleCards: Set<DashboardCards>) {
        val targetCards = visibleCards.filter {
            it == DashboardCards.OnToday || it == DashboardCards.UpcomingReleases
        }.toSet()
        if (targetCards.isNotEmpty()) {
            setCardsLoading(targetCards, true)
            try {
                calendarService.load()
            } catch (e: Exception) {
                logger.error(e) { "Error refreshing calendar" }
            } finally {
                setCardsLoading(targetCards, false)
            }
        }
    }

    private suspend fun refreshSeerrData(visibleCards: Set<DashboardCards>) {
        val targetCards = visibleCards.filter {
            it == DashboardCards.SeerrOverview || it == DashboardCards.PendingRequests || it == DashboardCards.PendingIssues
        }.toSet()
        if (targetCards.isNotEmpty()) {
            setCardsLoading(targetCards, true)
            try {
                val seerrRepos = instanceManager.getAllSeerrRepositories()
                seerrRepos.forEach { repo ->
                    try {
                        repo.refreshCounts()
                    } catch (e: Exception) {
                        logger.error(e) { "Error refreshing Seerr counts for ${repo.instance.label}" }
                    }
                }
            } finally {
                setCardsLoading(targetCards, false)
            }
        }
    }

    private suspend fun refreshDiscoverData(visibleCards: Set<DashboardCards>) {
        val targetCards = visibleCards.filter {
            it == DashboardCards.DiscoverFeed || it == DashboardCards.DiscoverSpotlight || it == DashboardCards.DiscoverQuickPick
        }.toSet()
        if (targetCards.isNotEmpty()) {
            setCardsLoading(targetCards, true)
            try {
                fetchDiscoverData()
            } catch (e: Exception) {
                logger.error(e) { "Error refreshing discover data" }
            } finally {
                setCardsLoading(targetCards, false)
            }
        }
    }

    private suspend fun refreshProwlarrData(visibleCards: Set<DashboardCards>) {
        if (DashboardCards.ProwlarrOverview in visibleCards) {
            setCardsLoading(setOf(DashboardCards.ProwlarrOverview), true)
            try {
                val prowlarrRepos = instanceManager.instanceRepositories.value.values.filterIsInstance<ProwlarrInstanceRepository>()
                prowlarrRepos.forEach { repo ->
                    try {
                        repo.refreshStatus()
                        repo.getIndexerStatus()
                        repo.getIndexers()
                    } catch (e: Exception) {
                        logger.error(e) { "Error refreshing Prowlarr instance ${repo.instance.label}" }
                    }
                }
            } finally {
                setCardsLoading(setOf(DashboardCards.ProwlarrOverview), false)
            }
        }
    }

    private suspend fun refreshBazarrData(visibleCards: Set<DashboardCards>) {
        if (DashboardCards.BazarrOverview in visibleCards) {
            setCardsLoading(setOf(DashboardCards.BazarrOverview), true)
            try {
                val bazarrRepos = instanceManager.instanceRepositories.value.values.filterIsInstance<BazarrInstanceRepository>()
                bazarrRepos.forEach { repo ->
                    try {
                        repo.getSystemStatus()
                        repo.refreshBadges()
                    } catch (e: Exception) {
                        logger.error(e) { "Error refreshing Bazarr instance ${repo.instance.label}" }
                    }
                }
            } finally {
                setCardsLoading(setOf(DashboardCards.BazarrOverview), false)
            }
        }
    }

    private suspend fun refreshPlaybackData(visibleCards: Set<DashboardCards>) {
        val targetCards = visibleCards.filter {
            it == DashboardCards.PlaybackOverview || it == DashboardCards.ActiveStreams
        }.toSet()
        if (targetCards.isNotEmpty()) {
            setCardsLoading(targetCards, true)
            try {
                val tracearrRepos = instanceManager.getAllTracearrRepositories()
                tracearrRepos.forEach { repo ->
                    try {
                        if (DashboardCards.PlaybackOverview in targetCards) repo.refreshStats()
                        if (DashboardCards.ActiveStreams in targetCards) repo.refreshStreams()
                    } catch (e: Exception) {
                        logger.error(e) { "Error refreshing Tracearr instance ${repo.instance.label}" }
                    }
                }
                val monitoringRepos = instanceManager.getAllPlaybackMonitoringRepositories()
                monitoringRepos.forEach { repo ->
                    try {
                        if (DashboardCards.PlaybackOverview in targetCards) repo.refreshPlaybackStats()
                        if (DashboardCards.ActiveStreams in targetCards) repo.refreshPlaybackStreams()
                    } catch (e: Exception) {
                        logger.error(e) { "Error refreshing monitoring instance ${repo.instance.label}" }
                    }
                }
            } finally {
                setCardsLoading(targetCards, false)
            }
        }
    }

    private suspend fun refreshDownloadClientsData(visibleCards: Set<DashboardCards>) {
        if (DashboardCards.DownloadClients in visibleCards) {
            setCardsLoading(setOf(DashboardCards.DownloadClients), true)
            try {
                checkDownloadClientStatuses()
                downloadQueueService.manualRefresh()
            } catch (e: Exception) {
                logger.error(e) { "Error refreshing download clients" }
            } finally {
                setCardsLoading(setOf(DashboardCards.DownloadClients), false)
            }
        }
    }

    private suspend fun refreshContinueWatchingData(visibleCards: Set<DashboardCards>) {
        if (DashboardCards.ContinueWatching !in visibleCards) return
        val manager = mediaServerManager ?: return
        setCardsLoading(setOf(DashboardCards.ContinueWatching), true)
        try {
            val items = manager.getContinueWatching(limit = 20)
            _continueWatching.value = items
        } catch (e: Exception) {
            logger.error(e) { "Error refreshing continue watching data" }
        } finally {
            setCardsLoading(setOf(DashboardCards.ContinueWatching), false)
        }
    }

    fun getPlayLinks(item: UnifiedMediaItem): Pair<String, String?>? {
        val repo = mediaServerManager?.getRepository(item.serverType) ?: return null
        return repo.buildDeepLinkUrl(item) to repo.buildWebUrl(item)
    }

    fun refresh() {
        if (_isRefreshing.value) return

        viewModelScope.launch {
            _isRefreshing.value = true
            try {
                val visible = cards.value.toSet()
                coroutineScope {
                    launch { refreshArrData(visible) }
                    launch { refreshRecentlyAddedData(visible) }
                    launch { refreshActivityQueueData(visible) }
                    launch { refreshCalendarData(visible) }
                    launch { refreshSeerrData(visible) }
                    launch { refreshDiscoverData(visible) }
                    launch { refreshProwlarrData(visible) }
                    launch { refreshBazarrData(visible) }
                    launch { refreshPlaybackData(visible) }
                    launch { refreshDownloadClientsData(visible) }
                    launch { refreshContinueWatchingData(visible) }
                }
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    private suspend fun checkDownloadClientStatuses() {
        val apis = downloadClientManager.downloadClientApis.value
        if (apis.isEmpty()) {
            _downloadClientStatuses.value = emptyMap()
            return
        }
        val statuses =
            coroutineScope {
                apis.map { (id, api) ->
                    async {
                        val result =
                            try {
                                api.testConnection()
                            } catch (e: Exception) {
                                logger.error(e) { "Error testing connection for download client $id" }
                                NetworkResult.Error(message = e.message ?: "Connection error")
                            }
                        id to (result is NetworkResult.Success)
                    }
                }.awaitAll().toMap()
            }
        _downloadClientStatuses.value = statuses
    }

    fun toggleEditing() {
        _isEditing.update { !it }
    }

    fun resetCardsOrder() {
        dashboardManager.reset()
    }

    fun saveCardOrder(cards: List<DashboardCards>) {
        dashboardManager.saveCardOrder(cards)
    }

    fun removeCard(card: DashboardCards) {
        dashboardManager.removeCard(card)
    }

    fun addCard(card: DashboardCards) {
        dashboardManager.addCard(card)
    }

    fun sendWol(device: WolDevice) {
        viewModelScope.launch {
            sendWolPacket(device.macAddress, device.ipAddress, device.port)
        }
    }

    fun approveRequest(
        requestId: Long,
        profileId: Long? = null,
        rootFolder: String? = null,
        languageProfileId: Long? = null,
        seasons: List<Int>? = null,
    ) {
        viewModelScope.launch {
            val seerrRepos = instanceManager.getAllSeerrRepositories()
            seerrRepos.forEach { repo ->
                repo.setRequestStatus(
                    requestId = requestId,
                    status = ApprovalStatus.Approve,
                    profileId = profileId,
                    rootFolder = rootFolder,
                    languageProfileId = languageProfileId,
                    seasons = seasons,
                )
            }
            refresh()
        }
    }

    fun declineRequest(requestId: Long) {
        viewModelScope.launch {
            val seerrRepos = instanceManager.getAllSeerrRepositories()
            seerrRepos.forEach { repo ->
                repo.setRequestStatus(
                    requestId = requestId,
                    status = ApprovalStatus.Decline,
                )
            }
            refresh()
        }
    }

    fun removeQueueItem(
        item: QueueItem,
        removeFromClient: Boolean,
        addToBlocklist: Boolean,
        skipRedownload: Boolean,
    ) {
        viewModelScope.launch {
            deleteQueueItemUseCase(item, removeFromClient, addToBlocklist, skipRedownload)
                .collect { status ->
                    _removeItemState.value = status
                    if (status is OperationStatus.Success) {
                        item.instanceId?.let { instanceId ->
                            this@launch.launch {
                                instanceManager.getArrRepository(instanceId)?.refreshActivityTasks()
                            }
                        }
                    }
                }
        }
    }

    fun resetRemoveItemState() {
        _removeItemState.value = OperationStatus.Idle
    }

    fun setFirstLaunchComplete() {
        preferencesStore.markDashboardAsSeen()
    }

    fun terminatePlaybackStream(session: PlaybackStreamSession, message: String? = null) {
        viewModelScope.launch {
            val repo = instanceManager.getAllPlaybackMonitoringRepositories().find { it.instance.id == session.instanceId }
            repo?.terminatePlaybackStream(sessionId = session.sessionId, message = message)
            refresh()
        }
    }
}
