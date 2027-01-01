package com.dnfapps.arrmatey.instances.repository

import com.dnfapps.arrmatey.arr.api.client.ListenarrInstantSerializer
import com.dnfapps.arrmatey.arr.api.client.SonarrApiVersion
import com.dnfapps.arrmatey.arr.api.client.SonarrClient
import com.dnfapps.arrmatey.arr.api.model.CoverType
import com.dnfapps.arrmatey.arr.api.model.DownloadReleasePayload
import com.dnfapps.arrmatey.arr.api.model.Language
import com.dnfapps.arrmatey.arr.api.model.ReleaseParams
import com.dnfapps.arrmatey.arr.api.model.ReleaseProtocol
import com.dnfapps.arrmatey.arr.api.model.SeriesMonitorType
import com.dnfapps.arrmatey.arr.api.model.SeriesRelease
import com.dnfapps.arrmatey.arr.api.model.SeriesType
import com.dnfapps.arrmatey.arr.api.model.SonarrQueueItem
import com.dnfapps.arrmatey.database.EncryptedString
import com.dnfapps.arrmatey.instances.model.Instance
import com.dnfapps.arrmatey.instances.model.InstanceType
import com.dnfapps.networking.NetworkResult
import dev.shivathapaa.logger.api.LoggerFactory
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpStatusCode
import io.ktor.http.Url
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.modules.SerializersModule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class SonarrRepositoryTest {
    private val fakeInstance =
        Instance(
            id = 1,
            label = "Test Sonarr",
            url = "http://localhost:8989",
            apiKey = EncryptedString("test-api-key"),
            type = InstanceType.Sonarr,
            enabled = true,
        )

    private val fakeV5Instance =
        Instance(
            id = 2,
            label = "Test Sonarr V5",
            url = "http://localhost:8989",
            apiKey = EncryptedString("test-api-key"),
            type = InstanceType.Sonarr,
            enabled = true,
        )

    private val fakeLogger = LoggerFactory.get("test")

    private val testJson = Json {
        isLenient = true
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
        coerceInputValues = true
        serializersModule = SerializersModule {
            contextual(Instant::class, ListenarrInstantSerializer)
        }
    }

    @Test
    fun testGetEpisodes() = runTest {
        val mockEngine =
            MockEngine { _ ->
                respond(
                    content =
                    """
                            [{
                                "id": 10,
                                "seriesId": 1,
                                "episodeNumber": 1,
                                "seasonNumber": 1,
                                 "title": "Pilot",
                                 "hasFile": false,
                                 "monitored": true,
                                 "unverifiedSceneNumbering": false
                             }]
                    """.trimIndent(),
                    status = HttpStatusCode.OK,
                    headers = headersOf("Content-Type", "application/json"),
                )
            }
        val httpClient =
            HttpClient(mockEngine) {
                install(ContentNegotiation) {
                    json(testJson)
                }
            }
        val repository = SonarrRepository(fakeInstance, httpClient, fakeLogger, com.dnfapps.arrmatey.utils.fakeMokoStrings)

        repository.getEpisodes(seriesId = 1)

        assertNotNull(repository.episodes.value[1])
        assertEquals(1, repository.episodes.value[1]?.size)
        assertEquals(
            "Pilot",
            repository.episodes.value[1]
                ?.first()
                ?.title,
        )
    }

    private val historyItemJson =
        """
        {
            "id": 1,
            "eventType": "grabbed",
            "date": "2026-01-01T00:00:00Z",
            "quality": {"quality": {"id": 1, "name": "HDTV-720p"}, "revision": {"version": 1, "real": 0, "isRepack": false}},
            "seriesId": 7,
            "episodeId": 70
        }
        """.trimIndent()

    private fun historyHttpClient(requests: MutableList<Url>): HttpClient = HttpClient(
        MockEngine { request ->
            requests += request.url
            val body =
                if (request.url.encodedPath.endsWith("/history/series")) {
                    "[$historyItemJson]"
                } else {
                    """{"page": 1, "pageSize": 100, "totalRecords": 0, "records": []}"""
                }
            respond(body, HttpStatusCode.OK, headersOf("Content-Type", "application/json"))
        },
    ) {
        install(ContentNegotiation) {
            json(testJson)
        }
    }

    @Test
    fun testGetSeriesHistoryIsScopedToSeries() = runTest {
        val requests = mutableListOf<Url>()
        val repository = SonarrRepository(fakeInstance, historyHttpClient(requests), fakeLogger, com.dnfapps.arrmatey.utils.fakeMokoStrings)
        repository.sonarrClient.apiVersion = SonarrApiVersion.V3

        repository.getSeriesHistory(seriesId = 7)

        val url = requests.single()
        assertEquals("/api/v3/history/series", url.encodedPath)
        assertEquals("7", url.parameters["seriesId"])
        assertEquals(1, repository.observeItemHistory(7).first().size)
    }

    @Test
    fun testEpisodeHistoryDoesNotOverwriteSeriesHistory() = runTest {
        val requests = mutableListOf<Url>()
        val repository = SonarrRepository(fakeInstance, historyHttpClient(requests), fakeLogger, com.dnfapps.arrmatey.utils.fakeMokoStrings)
        repository.sonarrClient.apiVersion = SonarrApiVersion.V3

        repository.getSeriesHistory(seriesId = 7)
        repository.getItemHistory(itemId = 7)

        assertEquals("7", requests.last().parameters["episodeId"])
        assertEquals(1, repository.observeItemHistory(7).first().size)
    }

    @Test
    fun testV5SubresourceQueryParamsAndApiPath() = runTest {
        val requests = mutableListOf<Url>()
        val httpClient = HttpClient(
            MockEngine { request ->
                requests += request.url
                respond("""{"page": 1, "pageSize": 100, "totalRecords": 0, "records": []}""", HttpStatusCode.OK, headersOf("Content-Type", "application/json"))
            },
        ) {
            install(ContentNegotiation) {
                json(testJson)
            }
        }

        val client = SonarrClient(fakeV5Instance, httpClient, initialApiVersion = SonarrApiVersion.V5)
        client.getItemHistory(id = 42, page = 1, pageSize = 10)

        val url = requests.single()
        assertEquals("/api/v5/history", url.encodedPath)
        assertEquals(listOf("Series", "Episode"), url.parameters.getAll("includeSubresources"))
    }

    @Test
    fun testV5SonarrQueueItemDeserialization() {
        val v5QueueJson = """
        {
            "id": 100,
            "title": "Series.S01.1080p.WEB-DL",
            "size": 5000000000,
            "sizeLeft": 2500000000,
            "timeLeft": "00:15:00",
            "protocol": "torrent",
            "quality": {"quality": {"id": 1, "name": "WEB-DL-1080p"}, "revision": {"version": 1, "real": 0, "isRepack": false}},
            "trackedDownloadStatus": "ok",
            "trackedDownloadState": "downloading",
            "seriesId": 12,
            "episodeIds": [101, 102, 103],
            "seasons": [{"seasonNumber": 1, "monitored": true}],
            "episodesWithFilesCount": 0,
            "isFullSeason": true
        }
        """.trimIndent()

        val item = testJson.decodeFromString<SonarrQueueItem>(v5QueueJson)
        assertEquals(100, item.id)
        assertEquals(2500000000f, item.sizeleft)
        assertEquals("00:15:00", item.timeleft)
        assertEquals(listOf(101L, 102L, 103L), item.effectiveEpisodeIds)
        assertEquals(1, item.primarySeasonNumber)
        assertTrue(item.isFullSeason)
    }

    @Test
    fun testV5BulkQueueDeletion() = runTest {
        var requestedPath = ""
        val httpClient = HttpClient(
            MockEngine { request ->
                requestedPath = request.url.encodedPath
                respond("""{}""", HttpStatusCode.OK, headersOf("Content-Type", "application/json"))
            },
        ) {
            install(ContentNegotiation) {
                json(testJson)
            }
        }

        val client = SonarrClient(fakeV5Instance, httpClient, initialApiVersion = SonarrApiVersion.V5)
        client.deleteActivityTask(id = 99, removeFromClient = true, blocklist = false, skipRedownload = false)

        assertEquals("/api/v5/queue/bulk", requestedPath)
    }

    @Test
    fun testSeriesReleaseDeserializationWithDateOnly() {
        val releaseJson = """
        {
            "guid": "test-guid-123",
            "title": "Series.Title.S01E01.1080p.WEB-DL",
            "indexerId": 1,
            "protocol": "torrent",
            "seasonNumber": 1,
            "airDate": "2026-11-15",
            "publishDate": "2026-11-15"
        }
        """.trimIndent()

        val release = testJson.decodeFromString<SeriesRelease>(releaseJson)
        assertEquals("test-guid-123", release.guid)
        assertEquals(Instant.parse("2026-11-15T00:00:00Z"), release.airDate)
        assertEquals(Instant.parse("2026-11-15T00:00:00Z"), release.publishDate)
    }

    @Test
    fun testInstantSerializerWithVariousFormats() {
        val jsonWithFormats = """
        [
            {"guid": "g1", "title": "T1", "indexerId": 1, "protocol": "torrent", "seasonNumber": 1, "airDate": "2026-11-15"},
            {"guid": "g2", "title": "T2", "indexerId": 1, "protocol": "torrent", "seasonNumber": 1, "airDate": "2026-11-15T12:00:00"},
            {"guid": "g3", "title": "T3", "indexerId": 1, "protocol": "torrent", "seasonNumber": 1, "airDate": "2026-11-15T12:00:00Z"},
            {"guid": "g4", "title": "T4", "indexerId": 1, "protocol": "torrent", "seasonNumber": 1, "airDate": "2026-11-15T12:00:00+02:00"},
            {"guid": "g5", "title": "T5", "indexerId": 1, "protocol": "torrent", "seasonNumber": 1, "airDate": "2026-11-15T12:00:00-05:00"}
        ]
        """.trimIndent()

        val releases = testJson.decodeFromString<List<SeriesRelease>>(jsonWithFormats)
        assertEquals(5, releases.size)
        assertEquals(Instant.parse("2026-11-15T00:00:00Z"), releases[0].airDate)
        assertEquals(Instant.parse("2026-11-15T12:00:00Z"), releases[1].airDate)
        assertEquals(Instant.parse("2026-11-15T12:00:00Z"), releases[2].airDate)
        assertEquals(Instant.parse("2026-11-15T10:00:00Z"), releases[3].airDate)
        assertEquals(Instant.parse("2026-11-15T17:00:00Z"), releases[4].airDate)
    }

    @Test
    fun testConcurrentVersionDeterminationOnV3Server() = runTest {
        val requests = mutableListOf<Url>()
        val httpClient = HttpClient(
            MockEngine { request ->
                requests += request.url
                when {
                    request.url.encodedPath.endsWith("/api/v5/system/status") -> {
                        respond("Not Found", HttpStatusCode.NotFound)
                    }
                    request.url.encodedPath.endsWith("/api/v3/system/status") -> {
                        respond("""{"version": "3.0.10.1567"}""", HttpStatusCode.OK, headersOf("Content-Type", "application/json"))
                    }
                    request.url.encodedPath.endsWith("/api/v3/series") -> {
                        respond("[]", HttpStatusCode.OK, headersOf("Content-Type", "application/json"))
                    }
                    request.url.encodedPath.endsWith("/api/v3/qualityprofile") -> {
                        respond("[]", HttpStatusCode.OK, headersOf("Content-Type", "application/json"))
                    }
                    else -> respond("Error", HttpStatusCode.NotFound)
                }
            },
        ) {
            install(ContentNegotiation) {
                json(testJson)
            }
        }

        val client = SonarrClient(fakeInstance, httpClient, initialApiVersion = null)

        val deferredLibrary = async { client.getLibrary() }
        val deferredProfiles = async { client.getQualityProfiles() }

        val libraryResult = deferredLibrary.await()
        val profilesResult = deferredProfiles.await()

        assertTrue(libraryResult is NetworkResult.Success, "Library result should be Success on V3 server")
        assertTrue(profilesResult is NetworkResult.Success, "Quality profiles result should be Success on V3 server")
        assertEquals(SonarrApiVersion.V3, client.apiVersion)
    }

    @Test
    fun testV5CalendarQueryParamsAndResponseDeserialization() = runTest {
        val requests = mutableListOf<Url>()
        val v5CalendarJson = """
        [
            {
                "id": 501,
                "seriesId": 42,
                "tvdbId": 99999,
                "episodeFileId": 77,
                "seasonNumber": 2,
                "episodeNumber": 3,
                "title": "The V5 Episode",
                "airDate": "2026-12-18",
                "airDateUtc": "2026-12-18T02:00:00Z",
                "lastSearchTime": null,
                "runtime": 48,
                "finaleType": "season",
                "overview": "Episode overview",
                "hasFile": true,
                "monitored": true,
                "unverifiedSceneNumbering": false,
                "endTime": "2026-12-18T02:48:00Z",
                "grabDate": null,
                "episodeFile": {
                    "id": 77,
                    "seriesId": 42,
                    "seasonNumber": 2,
                    "relativePath": null,
                    "path": "/tv/Show/Season 2/Show.S02E03.mkv",
                    "size": 3200000000,
                    "dateAdded": "2026-12-18T03:00:00Z",
                    "sceneName": "Show.S02E03.1080p.WEB-DL",
                    "releaseGroup": "NTb",
                    "languages": [{"id": 1, "name": "English"}],
                    "quality": {
                        "quality": {"id": 3, "name": "WEBDL-1080p", "source": "web", "resolution": 1080},
                        "revision": {"version": 1, "real": 0, "isRepack": false}
                    },
                    "customFormats": [
                        {
                            "id": 1,
                            "name": "WEB Tier 01",
                            "includeCustomFormatWhenRenaming": null,
                            "specifications": [
                                {
                                    "id": 10,
                                    "name": "Release Group",
                                    "implementation": "ReleaseGroupSpecification",
                                    "implementationName": "Release Group",
                                    "infoLink": "https://wiki.servarr.com",
                                    "negate": false,
                                    "required": true,
                                    "fields": [
                                        {
                                            "order": 0,
                                            "name": "value",
                                            "label": "Release Group",
                                            "unit": null,
                                            "helpText": null,
                                            "helpTextWarning": null,
                                            "helpLink": null,
                                            "value": ["NTb", "FLUX"],
                                            "type": "textbox",
                                            "advanced": false,
                                            "selectOptions": [
                                                {"value": 1, "name": "Web", "order": 0, "hint": null}
                                            ],
                                            "selectOptionsProviderAction": null,
                                            "section": null,
                                            "hidden": null,
                                            "privacy": "normal",
                                            "placeholder": null,
                                            "isFloat": false
                                        }
                                    ],
                                    "presets": []
                                }
                            ]
                        }
                    ],
                    "customFormatScore": 1700,
                    "indexerFlags": null,
                    "releaseType": "singleEpisode",
                    "mediaInfo": {
                        "id": 77,
                        "videoBitDepth": 10,
                        "videoBitrate": 8589934592,
                        "videoCodec": "HEVC",
                        "videoFps": 23.976,
                        "videoDynamicRange": "HDR",
                        "videoDynamicRangeType": "DV",
                        "resolution": "1920x1080",
                        "runTime": "48:00",
                        "scanType": "Progressive",
                        "audioStreams": [{"language": "eng", "codec": "EAC3", "bitrate": 640000, "channels": 5.1}],
                        "subtitleStreams": [{"language": "eng", "format": "SRT", "forced": false, "hearingImpaired": true}]
                    },
                    "qualityCutoffNotMet": false
                },
                "series": {
                    "id": 42,
                    "title": "Test V5 Show",
                    "status": "continuing",
                    "ended": false,
                    "year": 2025,
                    "qualityProfileId": 1,
                    "seasonFolder": true,
                    "monitored": true,
                    "monitorNewItems": "all",
                    "useSceneNumbering": false,
                    "runtime": 48,
                    "tvdbId": 12345,
                    "seriesType": "standard",
                    "originalLanguage": {"id": 1, "name": "English"},
                    "episodesChanged": false,
                    "images": [
                        {"coverType": "poster", "url": "/MediaCover/42/poster.jpg", "remoteUrl": "https://artworks.thetvdb.com/poster.jpg"},
                        {"coverType": "headshot", "url": "/MediaCover/42/headshot.jpg", "remoteUrl": null},
                        {"coverType": "unknown", "url": null, "remoteUrl": null}
                    ],
                    "seasons": [
                        {
                            "seasonNumber": 2,
                            "monitored": true,
                            "title": "Season 2",
                            "statistics": {
                                "episodeFileCount": 3,
                                "episodeCount": 8,
                                "totalEpisodeCount": 8,
                                "monitoredEpisodeCount": 8,
                                "sizeOnDisk": 9600000000,
                                "percentOfEpisodes": 37.5
                            },
                            "images": []
                        }
                    ],
                    "statistics": {
                        "seasonCount": 2,
                        "episodeFileCount": 11,
                        "episodeCount": 16,
                        "totalEpisodeCount": 16,
                        "monitoredEpisodeCount": 16,
                        "sizeOnDisk": 32000000000,
                        "percentOfEpisodes": 68.75
                    }
                },
                "images": [
                    {"coverType": "screenshot", "url": "/MediaCover/42/screenshot.jpg", "remoteUrl": "https://artworks.thetvdb.com/ep.jpg"}
                ]
            }
        ]
        """.trimIndent()

        val httpClient = HttpClient(
            MockEngine { request ->
                requests += request.url
                respond(v5CalendarJson, HttpStatusCode.OK, headersOf("Content-Type", "application/json"))
            },
        ) {
            install(ContentNegotiation) {
                json(testJson)
            }
        }

        val client = SonarrClient(fakeV5Instance, httpClient, initialApiVersion = SonarrApiVersion.V5)
        val result = client.getCalendar(LocalDate.parse("2026-12-01"), LocalDate.parse("2026-12-31"))

        val url = requests.single()
        assertEquals("/api/v5/calendar", url.encodedPath)
        assertEquals(listOf("series", "episodeFile", "images"), url.parameters.getAll("includeSubresources"))
        assertEquals("true", url.parameters["includeUnmonitored"])
        assertEquals("true", url.parameters["includeSpecials"])
        assertEquals("2026-12-01T00:00:00Z", url.parameters["start"])
        assertEquals("2026-12-31T23:59:59Z", url.parameters["end"])
        assertEquals(null, url.parameters["unmonitored"])
        assertEquals(null, url.parameters["includeEpisodeImages"])

        assertTrue(result is NetworkResult.Success, "Expected Success but got $result")
        val episode = result.data.single()
        assertEquals(501L, episode.id)
        assertEquals(fakeV5Instance.id, episode.instanceId)
        assertEquals("Test V5 Show", episode.series?.title)
        assertEquals(false, episode.series?.episodesChanged)
        assertEquals(CoverType.Headshot, episode.series?.images?.get(1)?.coverType)
        assertEquals(CoverType.Undefined, episode.series?.images?.get(2)?.coverType)
        assertEquals("http://localhost:8989/api/v5/mediacover/42/poster.jpg", episode.series?.getPoster()?.remoteUrl)
        assertEquals("http://localhost:8989/api/v5/mediacover/42/screenshot.jpg", episode.getPoster()?.remoteUrl)
        assertEquals(8589934592L, episode.episodeFile?.mediaInfo?.videoBitrate)
        assertEquals("WEB Tier 01", episode.episodeFile?.customFormats?.single()?.name)
    }

    @Test
    fun testV3CalendarQueryParams() = runTest {
        val requests = mutableListOf<Url>()
        val httpClient = HttpClient(
            MockEngine { request ->
                requests += request.url
                respond("[]", HttpStatusCode.OK, headersOf("Content-Type", "application/json"))
            },
        ) {
            install(ContentNegotiation) {
                json(testJson)
            }
        }

        val client = SonarrClient(fakeInstance, httpClient, initialApiVersion = SonarrApiVersion.V3)
        val result = client.getCalendar(LocalDate.parse("2026-12-01"), LocalDate.parse("2026-12-31"))

        assertTrue(result is NetworkResult.Success)
        val url = requests.single()
        assertEquals("/api/v3/calendar", url.encodedPath)
        assertEquals("2026-12-01", url.parameters["start"])
        assertEquals("2026-12-31", url.parameters["end"])
        assertEquals("true", url.parameters["unmonitored"])
        assertEquals("true", url.parameters["includeSeries"])
        assertEquals("true", url.parameters["includeEpisodeFile"])
        assertEquals("true", url.parameters["includeEpisodeImages"])
        assertEquals(null, url.parameters.getAll("includeSubresources"))
    }

    @Test
    fun testV5GetEpisodesQueryParams() = runTest {
        val requests = mutableListOf<Url>()
        val httpClient = HttpClient(
            MockEngine { request ->
                requests += request.url
                respond("[]", HttpStatusCode.OK, headersOf("Content-Type", "application/json"))
            },
        ) {
            install(ContentNegotiation) {
                json(testJson)
            }
        }

        val client = SonarrClient(fakeV5Instance, httpClient, initialApiVersion = SonarrApiVersion.V5)
        val result = client.getEpisodes(seriesId = 42, seasonNumber = 2)

        assertTrue(result is NetworkResult.Success)
        val url = requests.single()
        assertEquals("/api/v5/episode", url.encodedPath)
        assertEquals("42", url.parameters["seriesId"])
        assertEquals("2", url.parameters["seasonNumber"])
        assertEquals(listOf("episodeFile", "images"), url.parameters.getAll("includeSubresources"))
        assertEquals(null, url.parameters["includeEpisodeFile"])
        assertEquals(null, url.parameters["includeImages"])
    }

    @Test
    fun testV5AddSeriesPreservesLanguageAndSeasonTypeAndStripsPolymorphicAndClientFields() = runTest {
        val lookupJson = """
        [
            {
                "title": "Yellowjackets",
                "sortTitle": "yellowjackets",
                "status": "continuing",
                "ended": false,
                "overview": "Survival drama",
                "language": {"id": 1, "name": "English"},
                "originalLanguage": {"id": 1, "name": "English"},
                "seasonType": "official",
                "seasonTypes": [
                    {"name": "Aired Order", "type": "official", "seasonNumbers": [0, 1, 2, 3], "episodeCount": 29}
                ],
                "seasons": [
                    {"seasonNumber": 1, "monitored": true},
                    {"seasonNumber": 2, "monitored": true}
                ],
                "year": 2021,
                "qualityProfileId": 0,
                "seasonFolder": true,
                "monitored": true,
                "monitorNewItems": "all",
                "useSceneNumbering": false,
                "runtime": 58,
                "tvdbId": 399733,
                "tmdbId": 117488,
                "seriesType": "standard",
                "cleanTitle": "yellowjackets",
                "titleSlug": "yellowjackets",
                "added": "0001-01-01T00:00:00Z"
            }
        ]
        """.trimIndent()

        val requests = mutableListOf<Url>()
        var postedBodyText: String? = null
        val httpClient = HttpClient(
            MockEngine { request ->
                requests += request.url
                when {
                    request.url.encodedPath.endsWith("/api/v5/series/lookup") -> {
                        respond(lookupJson, HttpStatusCode.OK, headersOf("Content-Type", "application/json"))
                    }
                    request.url.encodedPath.endsWith("/api/v5/series") -> {
                        val bodyText = request.body.toByteArray().decodeToString()
                        postedBodyText = bodyText
                        respond(
                            bodyText.replace("\"id\":0", "\"id\":99"),
                            HttpStatusCode.Created,
                            headersOf("Content-Type", "application/json"),
                        )
                    }
                    else -> respond("Not Found", HttpStatusCode.NotFound)
                }
            },
        ) {
            install(ContentNegotiation) {
                json(testJson)
            }
        }

        val client = SonarrClient(fakeV5Instance, httpClient, initialApiVersion = SonarrApiVersion.V5)
        val lookupResult = client.lookup(com.dnfapps.arrmatey.arr.api.client.LookupParams("tvdb:399733"))
        assertTrue(lookupResult is NetworkResult.Success)
        val lookedUpSeries = lookupResult.data.single().copy(instanceId = 999L)

        val toCreate = lookedUpSeries.copyForCreation(
            monitor = SeriesMonitorType.All,
            qualityProfileId = 4,
            seriesType = SeriesType.Standard,
            seasonFolder = true,
            rootFolderPath = "/tv",
            tags = listOf(2, 5, 2),
        )

        val addResult = client.addItemToLibrary(toCreate)
        assertTrue(addResult is NetworkResult.Success, "Expected Success but got $addResult")
        // Should not re-run lookup since v5 lookup already provided language and seasonType
        assertEquals(2, requests.size)

        val postedJson = testJson.parseToJsonElement(postedBodyText!!) as JsonObject
        assertEquals(null, postedJson["type"], "Polymorphic 'type' discriminator must not be sent to Sonarr")
        assertEquals(null, postedJson["instanceId"], "Client-only 'instanceId' must not be sent to Sonarr")
        assertEquals(null, postedJson["instanceIds"], "Client-only 'instanceIds' must not be sent to Sonarr")
        assertEquals(null, postedJson["path"], "'path' must be omitted when adding via rootFolderPath")
        assertEquals("official", postedJson["seasonType"]?.jsonPrimitive?.content)
        assertEquals(1, postedJson["language"]?.jsonObject?.get("id")?.jsonPrimitive?.int)
        assertEquals("/tv", postedJson["rootFolderPath"]?.jsonPrimitive?.content)
        assertEquals(4, postedJson["qualityProfileId"]?.jsonPrimitive?.int)
        assertEquals(listOf(2, 5), postedJson["tags"]?.jsonArray?.map { it.jsonPrimitive.int })
    }

    @Test
    fun testV5AddSeriesFromV3CrossInstanceEnrichesViaV5LookupAndClearsStalePath() = runTest {
        val v5LookupJson = """
        [
            {
                "title": "Yellowjackets",
                "status": "continuing",
                "ended": false,
                "language": {"id": 2, "name": "French"},
                "originalLanguage": {"id": 1, "name": "English"},
                "seasonType": "official",
                "year": 2021,
                "qualityProfileId": 0,
                "seasonFolder": true,
                "monitored": true,
                "monitorNewItems": "all",
                "useSceneNumbering": false,
                "runtime": 58,
                "tvdbId": 399733,
                "seriesType": "standard",
                "added": "0001-01-01T00:00:00Z"
            }
        ]
        """.trimIndent()

        var postedBodyText: String? = null
        val requests = mutableListOf<Url>()
        val httpClient = HttpClient(
            MockEngine { request ->
                requests += request.url
                when {
                    request.url.encodedPath.endsWith("/api/v5/series/lookup") -> {
                        respond(v5LookupJson, HttpStatusCode.OK, headersOf("Content-Type", "application/json"))
                    }
                    request.url.encodedPath.endsWith("/api/v5/series") -> {
                        val bodyText = request.body.toByteArray().decodeToString()
                        postedBodyText = bodyText
                        respond(bodyText, HttpStatusCode.Created, headersOf("Content-Type", "application/json"))
                    }
                    else -> respond("Not Found", HttpStatusCode.NotFound)
                }
            },
        ) {
            install(ContentNegotiation) {
                json(testJson)
            }
        }

        // Simulate a series loaded from a V3/V4 instance (no language, no seasonType, has existing path on V3 server)
        val v3ExistingSeries = com.dnfapps.arrmatey.arr.api.model.ArrSeries(
            id = 55,
            title = "Yellowjackets",
            tvdbId = 399733,
            year = 2021,
            originalLanguage = Language(1, "English"),
            path = "/mnt/v3-server/tv/Yellowjackets",
            folder = "Yellowjackets",
            instanceId = 1L,
        ).copyForCreation(
            monitor = SeriesMonitorType.Future,
            qualityProfileId = 7,
            seriesType = SeriesType.Standard,
            seasonFolder = true,
            rootFolderPath = "/data/v5-tv",
            tags = listOf(9),
        )

        val client = SonarrClient(fakeV5Instance, httpClient, initialApiVersion = SonarrApiVersion.V5)
        val result = client.addItemToLibrary(v3ExistingSeries)

        assertTrue(result is NetworkResult.Success, "Expected Success but got $result")
        assertEquals(2, requests.size)
        assertEquals("/api/v5/series/lookup", requests[0].encodedPath)
        assertEquals("tvdb:399733", requests[0].parameters["term"])
        assertEquals("/api/v5/series", requests[1].encodedPath)

        val postedJson = testJson.parseToJsonElement(postedBodyText!!) as JsonObject
        assertEquals(null, postedJson["type"])
        assertEquals(null, postedJson["instanceId"])
        assertEquals(null, postedJson["instanceIds"])
        assertEquals(null, postedJson["path"])
        assertEquals(null, postedJson["folder"])
        assertEquals(2, postedJson["language"]?.jsonObject?.get("id")?.jsonPrimitive?.int)
        assertEquals("official", postedJson["seasonType"]?.jsonPrimitive?.content)
        assertEquals("/data/v5-tv", postedJson["rootFolderPath"]?.jsonPrimitive?.content)
        assertEquals(7, postedJson["qualityProfileId"]?.jsonPrimitive?.int)
        assertEquals("future", postedJson["addOptions"]?.jsonObject?.get("monitor")?.jsonPrimitive?.content)
        assertEquals(listOf(9), postedJson["tags"]?.jsonArray?.map { it.jsonPrimitive.int })
    }

    @Test
    fun testV5CalendarSeriesWithoutImagesFallsBackToV5MediaCoverPoster() = runTest {
        val calendarJsonWithoutSeriesImages = """
        [
            {
                "id": 600,
                "seriesId": 42,
                "seasonNumber": 1,
                "episodeNumber": 2,
                "title": "Episode 2",
                "airDateUtc": "2026-12-20T01:00:00Z",
                "hasFile": false,
                "monitored": true,
                "unverifiedSceneNumbering": false,
                "series": {
                    "id": 42,
                    "title": "Show With Omitted Images",
                    "images": []
                },
                "images": []
            }
        ]
        """.trimIndent()

        val httpClient = HttpClient(
            MockEngine { _ ->
                respond(calendarJsonWithoutSeriesImages, HttpStatusCode.OK, headersOf("Content-Type", "application/json"))
            },
        ) {
            install(ContentNegotiation) {
                json(testJson)
            }
        }

        val client = SonarrClient(fakeV5Instance, httpClient, initialApiVersion = SonarrApiVersion.V5)
        val result = client.getCalendar(LocalDate.parse("2026-12-01"), LocalDate.parse("2026-12-31"))

        assertTrue(result is NetworkResult.Success)
        val episode = result.data.single()
        assertEquals(
            "http://localhost:8989/api/v5/mediacover/42/poster.jpg",
            episode.series?.getPoster()?.remoteUrl,
        )
    }

    @Test
    fun testV5CalendarSeriesImagesWithNullUrlPreferLocalMediaCover() = runTest {
        val json = """
        [
            {
                "id": 3125,
                "seriesId": 14,
                "seasonNumber": 1,
                "episodeNumber": 1,
                "hasFile": false,
                "monitored": true,
                "unverifiedSceneNumbering": false,
                "series": {
                    "id": 14,
                    "title": "Show",
                    "images": [
                        {"coverType": "banner", "url": null, "remoteUrl": "https://artworks.thetvdb.com/banners/b.jpg"},
                        {"coverType": "poster", "url": null, "remoteUrl": "https://artworks.thetvdb.com/banners/p.jpg"},
                        {"coverType": "fanart", "url": null, "remoteUrl": "https://artworks.thetvdb.com/banners/f.jpg"},
                        {"coverType": "clearlogo", "url": null, "remoteUrl": "https://artworks.thetvdb.com/banners/c.png"}
                    ]
                },
                "images": [
                    {"coverType": "screenshot", "url": null, "remoteUrl": "https://artworks.thetvdb.com/banners/s.jpg"}
                ]
            }
        ]
        """.trimIndent()
        val httpClient = HttpClient(
            MockEngine { respond(json, HttpStatusCode.OK, headersOf("Content-Type", "application/json")) },
        ) {
            install(ContentNegotiation) { json(testJson) }
        }

        val client = SonarrClient(fakeV5Instance, httpClient, initialApiVersion = SonarrApiVersion.V5)
        val result = client.getCalendar(LocalDate.parse("2026-12-01"), LocalDate.parse("2026-12-31"))

        assertTrue(result is NetworkResult.Success)
        val episode = result.data.single()
        assertEquals("http://localhost:8989/api/v5/mediacover/14/poster.jpg", episode.series?.getPoster()?.remoteUrl)
        assertEquals("http://localhost:8989/api/v5/mediacover/14/fanart.jpg", episode.series?.getBanner()?.remoteUrl)
        // Episode screenshots and clear logos stay on their remote URLs
        assertEquals("https://artworks.thetvdb.com/banners/s.jpg", episode.getPoster()?.remoteUrl)
        assertEquals("https://artworks.thetvdb.com/banners/c.png", episode.series?.getClearLogo()?.remoteUrl)
    }

    @Test
    fun testV5WantedMissingAndCutoffUseValidSubresourcesAndV5MediaCover() = runTest {
        val requests = mutableListOf<Url>()
        val wantedJson = """
        {
            "page": 1,
            "pageSize": 100,
            "totalRecords": 1,
            "records": [
                {
                    "id": 700,
                    "seriesId": 42,
                    "seasonNumber": 1,
                    "episodeNumber": 5,
                    "title": "Missing Ep",
                    "hasFile": false,
                    "monitored": true,
                    "unverifiedSceneNumbering": false,
                    "series": {
                        "id": 42,
                        "title": "Yellowjackets",
                        "images": [
                            {"coverType": "poster", "url": "/MediaCover/42/poster.jpg?lastWrite=9", "remoteUrl": "https://artworks.thetvdb.com/poster.jpg"}
                        ]
                    },
                    "images": []
                }
            ]
        }
        """.trimIndent()

        val httpClient = HttpClient(
            MockEngine { request ->
                requests += request.url
                respond(wantedJson, HttpStatusCode.OK, headersOf("Content-Type", "application/json"))
            },
        ) {
            install(ContentNegotiation) {
                json(testJson)
            }
        }

        val client = SonarrClient(fakeV5Instance, httpClient, initialApiVersion = SonarrApiVersion.V5)
        val missingRes = client.getWantedMissing(page = 1, pageSize = 100)
        val cutoffRes = client.getWantedCutoff(page = 1, pageSize = 100)

        assertTrue(missingRes is NetworkResult.Success)
        assertTrue(cutoffRes is NetworkResult.Success)

        assertEquals("/api/v5/wanted/missing", requests[0].encodedPath)
        assertEquals(listOf("series", "images"), requests[0].parameters.getAll("includeSubresources"))
        assertEquals("/api/v5/wanted/cutoff", requests[1].encodedPath)
        assertEquals(listOf("series", "images"), requests[1].parameters.getAll("includeSubresources"))

        val record = missingRes.data.records.single()
        assertEquals(
            "http://localhost:8989/api/v5/mediacover/42/poster.jpg?lastWrite=9",
            record.getPoster()?.remoteUrl,
        )
    }

    @Test
    fun testV5GetReleasesDeserializesNestedSchemaAndEnrichesSearchContext() = runTest {
        val requests = mutableListOf<Url>()
        val v5ReleasesJson = """
        [
            {
                "id": 0,
                "parsedInfo": {
                    "quality": {
                        "quality": {"id": 3, "name": "WEBDL-1080p", "source": "web", "resolution": 1080},
                        "revision": {"version": 1, "real": 0, "isRepack": false}
                    },
                    "releaseGroup": "NTb",
                    "releaseHash": "abc123hash",
                    "fullSeason": false,
                    "seasonNumbers": [2],
                    "airDate": null,
                    "seriesTitle": "Severance",
                    "episodeNumbers": [4],
                    "absoluteEpisodeNumbers": [],
                    "isDaily": false,
                    "isAbsoluteNumbering": false,
                    "isPossibleSpecialEpisode": false,
                    "special": false
                },
                "release": {
                    "guid": "https://indexer.example/download/111",
                    "age": 3,
                    "ageHours": 72.5,
                    "ageMinutes": 4350.0,
                    "size": 3221225472,
                    "indexerId": 7,
                    "indexer": "Nebulance",
                    "title": "Severance.S02E04.1080p.ATVP.WEB-DL.DDP5.1.Atmos.H.264-NTb",
                    "tvdbId": 371980,
                    "tvRageId": 0,
                    "imdbId": "tt11280740",
                    "tmdbId": 95396,
                    "publishDate": "2026-12-28T08:00:00Z",
                    "commentUrl": "https://indexer.example/details/111#comments",
                    "downloadUrl": "https://indexer.example/download/111",
                    "infoUrl": "https://indexer.example/details/111",
                    "magnetUrl": null,
                    "infoHash": "deadbeef111",
                    "seeders": 84,
                    "leechers": 5,
                    "protocol": "torrent",
                    "indexerFlags": 1
                },
                "decision": {
                    "approved": true,
                    "temporarilyRejected": false,
                    "rejected": false,
                    "rejections": []
                },
                "history": {
                    "grabbed": null,
                    "failed": null
                },
                "qualityWeight": 801,
                "languages": [{"id": 1, "name": "English"}],
                "mappedSeasonNumber": 2,
                "mappedEpisodeNumbers": [4],
                "mappedAbsoluteEpisodeNumbers": [],
                "mappedSeriesId": 42,
                "mappedEpisodeInfo": [
                    {
                        "id": 704,
                        "seasonNumber": 2,
                        "episodeNumber": 4,
                        "absoluteEpisodeNumber": null,
                        "title": "Woe's Hollow"
                    }
                ],
                "episodeRequested": true,
                "downloadAllowed": true,
                "releaseWeight": 0,
                "customFormats": [
                    {"id": 10, "name": "ATVP", "includeCustomFormatWhenRenaming": false, "specifications": []}
                ],
                "customFormatScore": 75,
                "sceneMapping": null
            },
            {
                "id": 1,
                "parsedInfo": {
                    "quality": {
                        "quality": {"id": 4, "name": "HDTV-720p", "source": "television", "resolution": 720},
                        "revision": {"version": 1, "real": 0, "isRepack": false}
                    },
                    "releaseGroup": "LOL",
                    "releaseHash": "",
                    "fullSeason": true,
                    "seasonNumbers": [2],
                    "airDate": "",
                    "seriesTitle": "Severance",
                    "episodeNumbers": [],
                    "absoluteEpisodeNumbers": [],
                    "isDaily": false,
                    "isAbsoluteNumbering": false,
                    "isPossibleSpecialEpisode": false,
                    "special": false
                },
                "release": {
                    "guid": "https://usenet.example/nzb/222",
                    "age": 10,
                    "ageHours": 240.0,
                    "ageMinutes": 14400.0,
                    "size": 10737418240,
                    "indexerId": 3,
                    "indexer": "NZBGeek",
                    "title": "Severance.S02.720p.HDTV.x264-LOL",
                    "tvdbId": 0,
                    "tvRageId": 0,
                    "imdbId": null,
                    "tmdbId": 0,
                    "publishDate": "2026-12-21T00:00:00Z",
                    "commentUrl": null,
                    "downloadUrl": "https://usenet.example/nzb/222",
                    "infoUrl": "https://usenet.example/details/222",
                    "magnetUrl": null,
                    "infoHash": null,
                    "seeders": null,
                    "leechers": null,
                    "protocol": "usenet",
                    "indexerFlags": 0
                },
                "decision": {
                    "approved": false,
                    "temporarilyRejected": false,
                    "rejected": true,
                    "rejections": [
                        {
                            "message": "HDTV-720p is not wanted in profile",
                            "reason": "qualityNotWanted",
                            "type": "permanent"
                        },
                        {
                            "message": null,
                            "reason": "fullSeason",
                            "type": "permanent"
                        }
                    ]
                },
                "history": null,
                "qualityWeight": 201,
                "languages": [{"id": 1, "name": "English"}],
                "mappedSeasonNumber": null,
                "mappedEpisodeNumbers": null,
                "mappedAbsoluteEpisodeNumbers": null,
                "mappedSeriesId": null,
                "mappedEpisodeInfo": null,
                "episodeRequested": false,
                "downloadAllowed": false,
                "releaseWeight": 1,
                "customFormats": null,
                "customFormatScore": -100,
                "sceneMapping": null
            }
        ]
        """.trimIndent()

        val httpClient = HttpClient(
            MockEngine { request ->
                requests += request.url
                respond(v5ReleasesJson, HttpStatusCode.OK, headersOf("Content-Type", "application/json"))
            },
        ) {
            install(ContentNegotiation) {
                json(testJson)
            }
        }

        val client = SonarrClient(fakeV5Instance, httpClient, initialApiVersion = SonarrApiVersion.V5)
        val result = client.getReleases(ReleaseParams.Series(seriesId = 42L, seasonNumber = 2, episodeId = 704L))

        assertTrue(result is NetworkResult.Success)
        assertEquals("/api/v5/release", requests.single().encodedPath)
        assertEquals("704", requests.single().parameters["episodeId"])

        val releases = result.data
        assertEquals(2, releases.size)

        val first = releases[0]
        assertEquals("https://indexer.example/download/111", first.guid)
        assertEquals(7, first.indexerId)
        assertEquals("Nebulance", first.indexer)
        assertEquals("Severance.S02E04.1080p.ATVP.WEB-DL.DDP5.1.Atmos.H.264-NTb", first.title)
        assertEquals(ReleaseProtocol.Torrent, first.protocol)
        assertEquals(84, first.seeders)
        assertEquals(5, first.leechers)
        assertEquals(3221225472L, first.size)
        assertEquals("NTb", first.releaseGroup)
        assertEquals("WEBDL-1080p", first.quality?.quality?.name)
        assertEquals(75f, first.customFormatScore)
        assertEquals(1, first.customFormats.size)
        assertEquals(false, first.fullSeason)
        assertEquals(2, first.seasonNumber)
        assertEquals(listOf(4L), first.episodeNumbers)
        assertEquals(42, first.seriesId)
        assertEquals(704L, first.episodeId)
        assertEquals(listOf(704L), first.episodeIds)
        assertTrue(first.approved)
        assertTrue(first.downloadAllowed)
        assertTrue(first.rejections.isEmpty())

        val second = releases[1]
        assertEquals("https://usenet.example/nzb/222", second.guid)
        assertEquals(3, second.indexerId)
        assertEquals(ReleaseProtocol.Usenet, second.protocol)
        assertEquals(0, second.seeders)
        assertEquals(0, second.leechers)
        assertTrue(second.fullSeason)
        assertEquals(false, second.approved)
        assertTrue(second.rejected)
        assertEquals(false, second.downloadAllowed)
        assertEquals(listOf("HDTV-720p is not wanted in profile", "fullSeason"), second.rejections)
        // Unmatched release inherits search context from ReleaseParams.Series for force-grab support
        assertEquals(42, second.seriesId)
        assertEquals(2, second.seasonNumber)
        assertEquals(704L, second.episodeId)
        assertEquals(listOf(704L), second.episodeIds)
    }

    @Test
    fun testV5DownloadReleaseSendsReleaseGrabResourceWithSearchInfo() = runTest {
        var requestedPath = ""
        var postedBody = ""
        val httpClient = HttpClient(
            MockEngine { request ->
                requestedPath = request.url.encodedPath
                postedBody = request.body.toByteArray().decodeToString()
                respond(
                    """{"guid":"https://indexer.example/download/111","indexerId":7}""",
                    HttpStatusCode.OK,
                    headersOf("Content-Type", "application/json"),
                )
            },
        ) {
            install(ContentNegotiation) {
                json(testJson)
            }
        }

        val client = SonarrClient(fakeV5Instance, httpClient, initialApiVersion = SonarrApiVersion.V5)
        val result = client.downloadRelease(
            DownloadReleasePayload.Series(
                guid = "https://indexer.example/download/111",
                indexerId = 7,
                seriesId = 42,
                seasonNumber = 2,
                episodeId = 704L,
            ),
        )

        assertTrue(result is NetworkResult.Success)
        assertEquals("/api/v5/release", requestedPath)
        val parsed = testJson.parseToJsonElement(postedBody).jsonObject
        assertEquals("https://indexer.example/download/111", parsed["guid"]?.jsonPrimitive?.content)
        assertEquals(7, parsed["indexerId"]?.jsonPrimitive?.int)
        assertEquals(setOf("guid", "indexerId", "searchInfo"), parsed.keys)
        val searchInfo = parsed["searchInfo"]?.jsonObject
        assertNotNull(searchInfo)
        assertEquals(42, searchInfo["seriesId"]?.jsonPrimitive?.int)
        assertEquals(2, searchInfo["seasonNumber"]?.jsonPrimitive?.int)
        assertEquals(704, searchInfo["episodeId"]?.jsonPrimitive?.int)
    }
}
