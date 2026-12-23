package com.dnfapps.arrmatey.discover

import com.dnfapps.arrmatey.arr.api.client.HttpClientFactory
import com.dnfapps.arrmatey.arr.api.model.ArrMovie
import com.dnfapps.arrmatey.arr.api.model.ArrSeries
import com.dnfapps.arrmatey.arr.api.model.Language
import com.dnfapps.arrmatey.arr.api.model.MediaStatus
import com.dnfapps.arrmatey.arr.api.model.MonitorNewItems
import com.dnfapps.arrmatey.arr.api.model.SeriesType
import com.dnfapps.arrmatey.database.CredentialMigrationUseCase
import com.dnfapps.arrmatey.database.EncryptedString
import com.dnfapps.arrmatey.database.InstanceRepository
import com.dnfapps.arrmatey.database.dao.InstanceDao
import com.dnfapps.arrmatey.datastore.DataStoreFactory
import com.dnfapps.arrmatey.datastore.PreferencesStore
import com.dnfapps.arrmatey.discover.model.SearchFilter
import com.dnfapps.arrmatey.discover.model.SearchResult
import com.dnfapps.arrmatey.discover.usecase.GlobalSearchUseCase
import com.dnfapps.arrmatey.downloadclient.database.DownloadClientDao
import com.dnfapps.arrmatey.downloadclient.model.DownloadClient
import com.dnfapps.arrmatey.instances.model.Instance
import com.dnfapps.arrmatey.instances.model.InstanceType
import com.dnfapps.arrmatey.instances.repository.InstanceManager
import com.dnfapps.arrmatey.tmdb.api.client.TmdbClientImpl
import com.dnfapps.arrmatey.tmdb.repository.TmdbRepositoryImpl
import com.dnfapps.arrmatey.utils.fakeMokoStrings
import com.dnfapps.arrmatey.utils.testLogger
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.Logger
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class GlobalSearchUseCaseTest {
    private val json = Json { ignoreUnknownKeys = true }
    private val logger = testLogger()
    private val managers = mutableListOf<InstanceManager>()

    @AfterTest
    fun cleanupManagers() {
        managers.forEach { it.cleanup() }
        managers.clear()
    }

    private class FakeInstanceDao(
        initialInstances: List<Instance> = emptyList(),
    ) : InstanceDao {
        val instances = MutableStateFlow(initialInstances)

        override suspend fun insert(instance: Instance): Long = 0L

        override suspend fun delete(instance: Instance) {}

        override suspend fun update(instance: Instance): Int = 0

        override suspend fun updateAll(instances: List<Instance>) {}

        override fun observeAllInstances(): Flow<List<Instance>> = instances

        override fun observeInstancesByType(type: InstanceType): Flow<List<Instance>> = MutableStateFlow(instances.value.filter { it.type == type })

        override fun observeInstancesByTypes(types: List<InstanceType>): Flow<List<Instance>> = MutableStateFlow(instances.value.filter { it.type in types })

        override suspend fun getAllInstances(): List<Instance> = instances.value

        override suspend fun getInstanceById(id: Long): Instance? = instances.value.find { it.id == id }

        override fun observeSelectedInstance(type: InstanceType): Flow<Instance?> = MutableStateFlow(instances.value.find { it.type == type && it.selected })

        override fun observeSelectedInstanceByTypes(types: List<InstanceType>): Flow<Instance?> = MutableStateFlow(instances.value.find { it.type in types && it.selected })

        override suspend fun getInstancesOfType(type: InstanceType): List<Instance> = instances.value.filter { it.type == type }

        override suspend fun getInstancesOfTypes(types: List<InstanceType>): List<Instance> = instances.value.filter { it.type in types }

        override suspend fun unselectAllOf(type: InstanceType) {}

        override suspend fun unselectAllOfTypes(types: List<InstanceType>) {}

        override suspend fun selectInstance(id: Long) {}

        override suspend fun findByUrl(url: String): Long? = null

        override suspend fun findByLabel(label: String): Long? = null

        override suspend fun findOtherByUrl(
            url: String,
            currentId: Long,
        ): Long? = null

        override suspend fun findOtherByLabel(
            label: String,
            currentId: Long,
        ): Long? = null

        override suspend fun ensureFirstSelectedIfNone(type: InstanceType) {}

        override suspend fun ensureFirstSelectedIfNone(types: List<InstanceType>) {}
    }

    private class FakeDownloadClientDao : DownloadClientDao {
        private val clients = MutableStateFlow<List<DownloadClient>>(emptyList())

        override fun observeAllDownloadClients(): Flow<List<DownloadClient>> = clients

        override fun observeSelectedDownloadClient(): Flow<DownloadClient?> = MutableStateFlow(clients.value.firstOrNull { it.selected })

        override suspend fun getDownloadClientById(id: Long): DownloadClient? = clients.value.firstOrNull { it.id == id }

        override suspend fun getAllDownloadClients(): List<DownloadClient> = clients.value

        override suspend fun insert(downloadClient: DownloadClient): Long = 0L

        override suspend fun delete(downloadClient: DownloadClient) {}

        override suspend fun update(downloadClient: DownloadClient): Int = 0

        override suspend fun updateAll(downloadClients: List<DownloadClient>) {}

        override suspend fun findByUrl(url: String): Long? = null

        override suspend fun findByLabel(label: String): Long? = null

        override suspend fun findOtherByUrl(
            url: String,
            currentId: Long,
        ): Long? = null

        override suspend fun findOtherByLabel(
            label: String,
            currentId: Long,
        ): Long? = null

        override suspend fun unselectAll() = Unit

        override suspend fun selectDownloadClient(id: Long) = Unit

        override suspend fun ensureFirstSelectedIfNone() = Unit
    }

    private val silentLogger =
        object : Logger {
            override fun log(message: String) = Unit
        }

    private inner class MockHttpClientFactory(
        private val json: Json,
        private val handler: (Instance) -> MockEngine,
    ) : HttpClientFactory(json, silentLogger) {
        override fun create(instance: Instance): HttpClient {
            val engine = handler(instance)
            return HttpClient(engine) {
                install(ContentNegotiation) {
                    json(json)
                }
            }
        }

        override fun createTmdbClient(): HttpClient {
            val engine = handler(seerrInstance(0))
            return HttpClient(engine) {
                install(ContentNegotiation) {
                    json(json)
                }
            }
        }
    }

    private val fakeMigrationUseCase =
        object : CredentialMigrationUseCase(
            FakeInstanceDao(),
            FakeDownloadClientDao(),
            PreferencesStore(DataStoreFactory()),
        ) {
            override suspend fun invoke() {}
        }

    private fun sonarrInstance(id: Long) = Instance(
        id = id,
        label = "Sonarr $id",
        url = "http://localhost:8989",
        apiKey = EncryptedString("key"),
        type = InstanceType.Sonarr,
        enabled = true,
    )

    private fun radarrInstance(id: Long) = Instance(
        id = id,
        label = "Radarr $id",
        url = "http://localhost:7878",
        apiKey = EncryptedString("key"),
        type = InstanceType.Radarr,
        enabled = true,
    )

    private fun seerrInstance(id: Long) = Instance(
        id = id,
        label = "Seerr $id",
        url = "http://localhost:5055",
        apiKey = EncryptedString("key"),
        type = InstanceType.Seerr,
        enabled = true,
    )

    private fun chaptarrInstance(id: Long) = Instance(
        id = id,
        label = "Chaptarr $id",
        url = "http://localhost:8787",
        apiKey = EncryptedString("key"),
        type = InstanceType.Chaptarr,
        enabled = true,
    )

    private suspend fun InstanceManager.awaitRepos(count: Int) {
        withTimeout(5000.milliseconds) {
            instanceRepositories.first { it.size == count }
        }
    }

    @Test
    fun testBlankQueryEmitsEmptyList() = runBlocking {
        val fakeDao = FakeInstanceDao()
        val instanceRepo = InstanceRepository(fakeDao)
        val mockFactory = MockHttpClientFactory(json) { MockEngine { respond("[]", HttpStatusCode.OK) } }
        val manager = InstanceManager(instanceRepo, mockFactory, fakeMigrationUseCase, logger, fakeMokoStrings).also(managers::add)

        val useCase = GlobalSearchUseCase(manager)
        val results = useCase("").toList()
        assertEquals(listOf(emptyList<SearchResult>()), results)
    }

    @Test
    fun testBothSonarrAndRadarrConfiguredExcludesSeerrMediaResults() = runBlocking {
        val fakeDao = FakeInstanceDao(listOf(sonarrInstance(1), radarrInstance(2), seerrInstance(3)))
        val instanceRepo = InstanceRepository(fakeDao)

        val sonarrLookupJson =
            json.encodeToString(
                listOf(
                    ArrSeries(
                        title = "Breaking Bad",
                        cleanTitle = "breakingbad",
                        originalLanguage = Language(1, "English"),
                        year = 2008,
                        qualityProfileId = 1,
                        monitored = true,
                        runtime = 45,
                        status = MediaStatus.Ended,
                        seriesType = SeriesType.Standard,
                        ended = true,
                        seasonFolder = true,
                        monitorNewItems = MonitorNewItems.None,
                        useSceneNumbering = false,
                        tvdbId = 81189,
                    ),
                ),
            )

        val radarrLookupJson =
            json.encodeToString(
                listOf(
                    ArrMovie(
                        title = "Inception",
                        cleanTitle = "inception",
                        originalLanguage = Language(1, "English"),
                        year = 2010,
                        qualityProfileId = 1,
                        monitored = true,
                        runtime = 148,
                        status = MediaStatus.Released,
                        minimumAvailability = MediaStatus.Released,
                        tmdbId = 27205,
                        secondaryYearSourceId = 0,
                    ),
                ),
            )

        val seerrSearchJson =
            """
                {
                  "page": 1,
                  "totalPages": 1,
                  "totalResults": 3,
                  "results": [
                    {
                      "id": 27205,
                      "mediaType": "movie",
                      "title": "Inception (Seerr)",
                      "voteCount": 100,
                      "voteAverage": 8.5
                    },
                    {
                      "id": 81189,
                      "mediaType": "tv",
                      "name": "Breaking Bad (Seerr)",
                      "voteCount": 200,
                      "voteAverage": 9.0
                    },
                    {
                      "id": 12345,
                      "mediaType": "person",
                      "name": "Christopher Nolan",
                      "popularity": 50.0
                    }
                  ]
                }
            """.trimIndent()

        val mockFactory =
            MockHttpClientFactory(json) { instance ->
                MockEngine { request ->
                    val path = request.url.encodedPath
                    val content =
                        when {
                            instance.type == InstanceType.Sonarr && path.contains("series/lookup") -> sonarrLookupJson
                            instance.type == InstanceType.Radarr && path.contains("movie/lookup") -> radarrLookupJson
                            instance.type == InstanceType.Seerr && path.contains("search") -> seerrSearchJson
                            else -> "[]"
                        }
                    respond(content, HttpStatusCode.OK, headersOf("Content-Type", "application/json"))
                }
            }

        val manager = InstanceManager(instanceRepo, mockFactory, fakeMigrationUseCase, logger, fakeMokoStrings).also(managers::add)
        manager.awaitRepos(3)

        val useCase = GlobalSearchUseCase(manager)
        val emissions = useCase("test").toList()

        assertTrue(emissions.isNotEmpty())
        val finalResult = emissions.last()

        // Sonarr and Radarr results should be present
        assertTrue(finalResult.any { it is SearchResult.ArrMediaResult && it.title == "Breaking Bad" })
        assertTrue(finalResult.any { it is SearchResult.ArrMediaResult && it.title == "Inception" })

        // Seerr Person should be present
        assertTrue(finalResult.any { it is SearchResult.SeerrPersonResult && it.title == "Christopher Nolan" })

        // Seerr Media results should NOT be present (since both Sonarr and Radarr are configured)
        assertTrue(finalResult.none { it is SearchResult.SeerrMediaResult })
    }

    @Test
    fun testOnlySonarrConfiguredIncludesSeerrMediaResults() = runBlocking {
        val fakeDao = FakeInstanceDao(listOf(sonarrInstance(1), seerrInstance(2)))
        val instanceRepo = InstanceRepository(fakeDao)

        val sonarrLookupJson =
            json.encodeToString(
                listOf(
                    ArrSeries(
                        title = "Breaking Bad",
                        cleanTitle = "breakingbad",
                        originalLanguage = Language(1, "English"),
                        year = 2008,
                        qualityProfileId = 1,
                        monitored = true,
                        runtime = 45,
                        status = MediaStatus.Ended,
                        seriesType = SeriesType.Standard,
                        ended = true,
                        seasonFolder = true,
                        monitorNewItems = MonitorNewItems.None,
                        useSceneNumbering = false,
                        tvdbId = 81189,
                    ),
                ),
            )

        val seerrSearchJson =
            """
                {
                  "page": 1,
                  "totalPages": 1,
                  "totalResults": 2,
                  "results": [
                    {
                      "id": 27205,
                      "mediaType": "movie",
                      "title": "Inception",
                      "voteCount": 100,
                      "voteAverage": 8.5
                    },
                    {
                      "id": 12345,
                      "mediaType": "person",
                      "name": "Christopher Nolan",
                      "popularity": 50.0
                    }
                  ]
                }
            """.trimIndent()

        val mockFactory =
            MockHttpClientFactory(json) { instance ->
                MockEngine { request ->
                    val path = request.url.encodedPath
                    val content =
                        when {
                            instance.type == InstanceType.Sonarr && path.contains("series/lookup") -> sonarrLookupJson
                            instance.type == InstanceType.Seerr && path.contains("search") -> seerrSearchJson
                            else -> "[]"
                        }
                    respond(content, HttpStatusCode.OK, headersOf("Content-Type", "application/json"))
                }
            }

        val manager = InstanceManager(instanceRepo, mockFactory, fakeMigrationUseCase, logger, fakeMokoStrings).also(managers::add)
        manager.awaitRepos(2)

        val useCase = GlobalSearchUseCase(manager)
        val emissions = useCase("test").toList()

        assertTrue(emissions.isNotEmpty())
        val finalResult = emissions.last()

        // Sonarr result present
        assertTrue(finalResult.any { it is SearchResult.ArrMediaResult && it.title == "Breaking Bad" })

        // Seerr Person present
        assertTrue(finalResult.any { it is SearchResult.SeerrPersonResult && it.title == "Christopher Nolan" })

        // Seerr Media result present because Radarr is not configured
        assertTrue(finalResult.any { it is SearchResult.SeerrMediaResult && it.title == "Inception" })
    }

    @Test
    fun testSearchCancellationAbortsPendingRequests() = runBlocking {
        val fakeDao = FakeInstanceDao(listOf(sonarrInstance(1)))
        val instanceRepo = InstanceRepository(fakeDao)

        val requestStarted = CompletableDeferred<Unit>()
        val requestCancelled = CompletableDeferred<Unit>()
        val mockFactory =
            MockHttpClientFactory(json) { _ ->
                MockEngine { request ->
                    val path = request.url.encodedPath
                    if (path.contains("series/lookup") || path.contains("lookup")) {
                        try {
                            requestStarted.complete(Unit)
                            delay(10.seconds)
                            respond("[]", HttpStatusCode.OK)
                        } catch (e: CancellationException) {
                            requestCancelled.complete(Unit)
                            throw e
                        }
                    } else if (path.contains("system/status")) {
                        respond("{}", HttpStatusCode.OK)
                    } else {
                        respond("[]", HttpStatusCode.OK)
                    }
                }
            }

        val manager = InstanceManager(instanceRepo, mockFactory, fakeMigrationUseCase, logger, fakeMokoStrings).also(managers::add)
        manager.awaitRepos(1)

        val useCase = GlobalSearchUseCase(manager)
        val job =
            launch {
                useCase("test").collect {}
            }
        requestStarted.await()
        job.cancel()
        job.join()

        // Ktor cancels the engine call asynchronously, so join() can return before the engine sees it.
        withTimeout(5.seconds) { requestCancelled.await() }
    }

    @Test
    fun testChaptarrSearchResultsIncludedInUniversalSearch() = runBlocking {
        val fakeDao = FakeInstanceDao(listOf(chaptarrInstance(10)))
        val instanceRepo = InstanceRepository(fakeDao)

        val chaptarrLookupJson =
            """
                [
                    {
                        "authorName": "Brandon Sanderson",
                        "foreignAuthorId": "38550",
                        "monitored": true,
                        "ratings": {
                            "votes": 500,
                            "value": 4.8
                        }
                    }
                ]
            """.trimIndent()

        val mockFactory =
            MockHttpClientFactory(json) { instance ->
                MockEngine { request ->
                    val path = request.url.encodedPath
                    val content =
                        when {
                            instance.type == InstanceType.Chaptarr && path.contains("author/lookup") -> chaptarrLookupJson
                            else -> "[]"
                        }
                    respond(content, HttpStatusCode.OK, headersOf("Content-Type", "application/json"))
                }
            }

        val manager = InstanceManager(instanceRepo, mockFactory, fakeMigrationUseCase, logger, fakeMokoStrings).also(managers::add)
        manager.awaitRepos(1)

        val useCase = GlobalSearchUseCase(manager)
        val emissions = useCase("Sanderson").toList()

        assertTrue(emissions.isNotEmpty())
        val finalResult = emissions.last()

        val chaptarrResult = finalResult.firstOrNull { it.title == "Brandon Sanderson" }
        assertTrue(chaptarrResult != null, "Brandon Sanderson result should be present")
        assertEquals(InstanceType.Chaptarr, chaptarrResult.instanceType)
        assertTrue(chaptarrResult is SearchResult.ArrMediaResult)
        assertEquals(10L, chaptarrResult.instanceId)
    }

    @Test
    fun testTmdbFallbackUsedInUniversalSearchWhenSeerrNotConfigured() = runBlocking {
        val fakeDao = FakeInstanceDao()
        val instanceRepo = InstanceRepository(fakeDao)

        val tmdbMultiJson =
            """
                {
                  "page": 1,
                  "total_pages": 1,
                  "total_results": 2,
                  "results": [
                    {
                      "id": 550,
                      "media_type": "movie",
                      "title": "Fight Club",
                      "release_date": "1999-10-15",
                      "vote_count": 28000,
                      "vote_average": 8.4,
                      "popularity": 80.0
                    },
                    {
                      "id": 287,
                      "media_type": "person",
                      "name": "Brad Pitt",
                      "popularity": 50.0
                    }
                  ]
                }
            """.trimIndent()

        val mockFactory =
            MockHttpClientFactory(json) { _ ->
                MockEngine { request ->
                    val path = request.url.encodedPath
                    val content =
                        when {
                            path.contains("search/multi") -> tmdbMultiJson
                            else -> "{}"
                        }
                    respond(content, HttpStatusCode.OK, headersOf("Content-Type", "application/json"))
                }
            }

        val manager = InstanceManager(instanceRepo, mockFactory, fakeMigrationUseCase, logger, fakeMokoStrings).also(managers::add)
        val tmdbClient = TmdbClientImpl(
            httpClientFactory = mockFactory,
            apiKeyFlow = MutableStateFlow<String?>("tmdb_test_key"),
            languageFlow = MutableStateFlow("en-US"),
            regionFlow = MutableStateFlow("US"),
        )
        val tmdbRepo = TmdbRepositoryImpl(tmdbClient)

        val useCase = GlobalSearchUseCase(manager, tmdbRepository = tmdbRepo)
        val emissions = useCase("Fight").toList()

        assertTrue(emissions.isNotEmpty())
        val finalResult = emissions.last()

        val movieResult = finalResult.filterIsInstance<SearchResult.SeerrMediaResult>().firstOrNull { it.title == "Fight Club" }
        assertTrue(movieResult != null, "TMDB movie result should be present")
        assertTrue(movieResult.isTmdb, "Result should be marked as TMDB")
        assertTrue(movieResult.id.startsWith("tmdb_media_"))
        assertEquals(SearchFilter.Tmdb, movieResult.searchFilter)
        assertTrue(SearchFilter.Tmdb.matches(movieResult))
        assertFalse(SearchFilter.Instance(InstanceType.Seerr).matches(movieResult))

        val personResult = finalResult.filterIsInstance<SearchResult.SeerrPersonResult>().firstOrNull { it.title == "Brad Pitt" }
        assertTrue(personResult != null, "TMDB person result should be present")
        assertTrue(personResult.isTmdb, "Person result should be marked as TMDB")
        assertTrue(personResult.id.startsWith("tmdb_person_"))
        assertEquals(SearchFilter.Tmdb, personResult.searchFilter)
        assertTrue(SearchFilter.Tmdb.matches(personResult))
        assertFalse(SearchFilter.Instance(InstanceType.Seerr).matches(personResult))
    }

    @Test
    fun testTmdbNotUsedInUniversalSearchWhenSeerrIsConfigured() = runBlocking {
        val fakeDao = FakeInstanceDao(listOf<Instance>(seerrInstance(3)))
        val instanceRepo = InstanceRepository(fakeDao)

        val seerrSearchJson =
            """
                {
                  "page": 1,
                  "totalPages": 1,
                  "totalResults": 1,
                  "results": [
                    {
                      "id": 550,
                      "mediaType": "movie",
                      "title": "Fight Club",
                      "voteCount": 28000,
                      "voteAverage": 8.4
                    }
                  ]
                }
            """.trimIndent()

        var tmdbCalled = false
        val mockFactory =
            MockHttpClientFactory(json) { instance ->
                MockEngine { request ->
                    val path = request.url.encodedPath
                    if (request.url.host.contains("themoviedb.org")) {
                        tmdbCalled = true
                    }
                    val content =
                        when {
                            instance.type == InstanceType.Seerr && path.contains("search") -> seerrSearchJson
                            else -> "{}"
                        }
                    respond(content, HttpStatusCode.OK, headersOf("Content-Type", "application/json"))
                }
            }

        val manager = InstanceManager(instanceRepo, mockFactory, fakeMigrationUseCase, logger, fakeMokoStrings).also(managers::add)
        manager.awaitRepos(1)

        val tmdbClient = TmdbClientImpl(
            httpClientFactory = mockFactory,
            apiKeyFlow = MutableStateFlow<String?>("tmdb_test_key"),
            languageFlow = MutableStateFlow("en-US"),
            regionFlow = MutableStateFlow("US"),
        )
        val tmdbRepo = TmdbRepositoryImpl(tmdbClient)

        val useCase = GlobalSearchUseCase(manager, tmdbRepository = tmdbRepo)
        val emissions = useCase("Fight").toList()

        assertFalse(tmdbCalled, "TMDB should not be called when Seerr is configured")
        val finalResult = emissions.last()
        val movieResult = finalResult.filterIsInstance<SearchResult.SeerrMediaResult>().firstOrNull { it.title == "Fight Club" }
        assertTrue(movieResult != null)
        assertFalse(movieResult.isTmdb)
        assertTrue(movieResult.id.startsWith("seerr_media_"))
        assertEquals(SearchFilter.Instance(InstanceType.Seerr), movieResult.searchFilter)
        assertTrue(SearchFilter.Instance(InstanceType.Seerr).matches(movieResult))
        assertFalse(SearchFilter.Tmdb.matches(movieResult))
    }
}
