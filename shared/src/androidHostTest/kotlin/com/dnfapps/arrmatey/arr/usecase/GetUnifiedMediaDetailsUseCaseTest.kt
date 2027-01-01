package com.dnfapps.arrmatey.arr.usecase

import com.dnfapps.arrmatey.arr.api.model.ArrMovie
import com.dnfapps.arrmatey.arr.api.model.ArrSeries
import com.dnfapps.arrmatey.arr.api.model.Episode
import com.dnfapps.arrmatey.arr.api.model.Language
import com.dnfapps.arrmatey.arr.api.model.MediaStatus
import com.dnfapps.arrmatey.arr.api.model.MonitorNewItems
import com.dnfapps.arrmatey.arr.api.model.Quality
import com.dnfapps.arrmatey.arr.api.model.QualityInfo
import com.dnfapps.arrmatey.arr.api.model.QueueSeasonResource
import com.dnfapps.arrmatey.arr.api.model.ReleaseProtocol
import com.dnfapps.arrmatey.arr.api.model.Revision
import com.dnfapps.arrmatey.arr.api.model.Season
import com.dnfapps.arrmatey.arr.api.model.SeriesType
import com.dnfapps.arrmatey.arr.api.model.SonarrQueueItem
import com.dnfapps.arrmatey.arr.state.MediaDetailsUiState
import com.dnfapps.arrmatey.database.EncryptedString
import com.dnfapps.arrmatey.instances.model.Instance
import com.dnfapps.arrmatey.instances.model.InstanceType
import com.dnfapps.arrmatey.instances.repository.ArrInstanceRepository
import com.dnfapps.arrmatey.model.UnifiedMediaDetailsUiState
import com.dnfapps.arrmatey.seerr.api.model.CastMember
import com.dnfapps.arrmatey.seerr.api.model.Credits
import com.dnfapps.arrmatey.tmdb.api.model.TmdbMovieDetails
import com.dnfapps.arrmatey.tmdb.repository.TmdbRepository
import com.dnfapps.networking.NetworkResult
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GetUnifiedMediaDetailsUseCaseTest {
    private val instance =
        Instance(
            id = 1L,
            label = "Sonarr",
            url = "http://localhost:8989",
            apiKey = EncryptedString("key"),
            type = InstanceType.Sonarr,
            enabled = true,
        )

    private val series =
        ArrSeries(
            id = 10L,
            title = "Test Show",
            originalLanguage = Language(id = 1, name = "English"),
            year = 2024,
            qualityProfileId = 1,
            monitored = true,
            runtime = 45,
            status = MediaStatus.Continuing,
            ended = false,
            seasonFolder = true,
            monitorNewItems = MonitorNewItems.All,
            useSceneNumbering = false,
            seriesType = SeriesType.Standard,
            seasons =
            listOf(
                Season(seasonNumber = 1, monitored = true),
                Season(seasonNumber = 2, monitored = true),
            ),
        )

    private val episodes =
        listOf(
            episode(id = 101L, seasonNumber = 1, episodeNumber = 1),
            episode(id = 102L, seasonNumber = 1, episodeNumber = 2),
            episode(id = 103L, seasonNumber = 1, episodeNumber = 3),
            episode(id = 201L, seasonNumber = 2, episodeNumber = 1),
        )

    private fun episode(
        id: Long,
        seasonNumber: Int,
        episodeNumber: Int,
    ) = Episode(
        id = id,
        seriesId = 10L,
        tvdbId = null,
        episodeFileId = null,
        seasonNumber = seasonNumber,
        episodeNumber = episodeNumber,
        runtime = 45,
        hasFile = false,
        monitored = true,
        unverifiedSceneNumbering = false,
    )

    private fun queueItem(
        episodeId: Long? = null,
        episodeIds: List<Long> = emptyList(),
        episodes: List<Episode> = emptyList(),
        seasonNumber: Int? = null,
        seasons: List<QueueSeasonResource> = emptyList(),
        isFullSeason: Boolean = false,
    ) = SonarrQueueItem(
        id = 1,
        instanceId = 1L,
        title = "Test.Show.Download",
        protocol = ReleaseProtocol.Torrent,
        size = 1000f,
        sizeleft = 500f,
        quality = QualityInfo(Quality(1, "WEBDL-1080p"), Revision(1, 0, false)),
        seriesId = 10L,
        episodeId = episodeId,
        episodeIds = episodeIds,
        episodes = episodes,
        seasonNumber = seasonNumber,
        seasons = seasons,
        isFullSeason = isFullSeason,
    )

    private suspend fun invokeWithTasks(tasks: List<SonarrQueueItem>): UnifiedMediaDetailsUiState.Success {
        val getMediaDetailsUseCase = mockk<GetMediaDetailsUseCase>()
        val getActivityTasksUseCase = mockk<GetActivityTasksUseCase>()
        val arrRepository =
            mockk<ArrInstanceRepository> {
                every { instance } returns this@GetUnifiedMediaDetailsUseCaseTest.instance
            }

        every { getMediaDetailsUseCase(10L, 1L) } returns
            flowOf(MediaDetailsUiState.Success(item = series, episodes = episodes))
        every { getActivityTasksUseCase() } returns flowOf(tasks)

        val useCase =
            GetUnifiedMediaDetailsUseCase(
                getMediaDetailsUseCase = getMediaDetailsUseCase,
                getSeerrMediaDetailsUseCase = mockk(),
                getBazarrMediaDetailsUseCase = mockk(),
                getBazarrEpisodesUseCase = mockk(),
                getSeerrMovieRatingsUseCase = mockk(),
                getSeerrTvRatingsUseCase = mockk(),
                getActivityTasksUseCase = getActivityTasksUseCase,
                tmdbRepository = mockk(relaxed = true),
            )

        val state = useCase(arrId = 10L, arrRepository = arrRepository).first()
        return assertIs<UnifiedMediaDetailsUiState.Success>(state)
    }

    @Test
    fun singleEpisodeV3DownloadOnlyMarksMatchingEpisodeActive() = runTest {
        val state =
            invokeWithTasks(
                listOf(queueItem(episodeId = 102L, seasonNumber = 1)),
            )

        val season1 = state.seasons.first { it.seasonNumber == 1 }
        assertEquals(1, season1.activeEpisodeCount)

        val ep1 = season1.episodes.first { it.episodeNumber == 1 }
        val ep2 = season1.episodes.first { it.episodeNumber == 2 }
        val ep3 = season1.episodes.first { it.episodeNumber == 3 }

        assertFalse(ep1.isActive)
        assertNull(ep1.activityProgress)

        assertTrue(ep2.isActive)
        assertEquals("50.0%", ep2.activityProgress)

        assertFalse(ep3.isActive)
        assertNull(ep3.activityProgress)
    }

    @Test
    fun singleEpisodeV5DownloadWithSeasonInfoOnlyMarksMatchingEpisodeActive() = runTest {
        val state =
            invokeWithTasks(
                listOf(
                    queueItem(
                        episodeIds = listOf(101L),
                        seasons = listOf(QueueSeasonResource(seasonNumber = 1)),
                        isFullSeason = false,
                    ),
                ),
            )

        val season1 = state.seasons.first { it.seasonNumber == 1 }
        assertEquals(1, season1.activeEpisodeCount)

        val ep1 = season1.episodes.first { it.episodeNumber == 1 }
        val ep2 = season1.episodes.first { it.episodeNumber == 2 }
        val ep3 = season1.episodes.first { it.episodeNumber == 3 }

        assertTrue(ep1.isActive)
        assertEquals("50.0%", ep1.activityProgress)
        assertFalse(ep2.isActive)
        assertNull(ep2.activityProgress)
        assertFalse(ep3.isActive)
        assertNull(ep3.activityProgress)
    }

    @Test
    fun multiEpisodeV5DownloadOnlyMarksIncludedEpisodesActive() = runTest {
        val state =
            invokeWithTasks(
                listOf(
                    queueItem(
                        episodeIds = listOf(101L, 102L),
                        seasons = listOf(QueueSeasonResource(seasonNumber = 1)),
                        isFullSeason = false,
                    ),
                ),
            )

        val season1 = state.seasons.first { it.seasonNumber == 1 }
        assertEquals(2, season1.activeEpisodeCount)

        assertTrue(season1.episodes.first { it.episodeNumber == 1 }.isActive)
        assertTrue(season1.episodes.first { it.episodeNumber == 2 }.isActive)
        assertFalse(season1.episodes.first { it.episodeNumber == 3 }.isActive)
    }

    @Test
    fun v5DownloadWithEpisodesListOnlyMarksMatchingEpisodeActive() = runTest {
        val state =
            invokeWithTasks(
                listOf(
                    queueItem(
                        episodes = listOf(episode(id = 103L, seasonNumber = 1, episodeNumber = 3)),
                        seasons = listOf(QueueSeasonResource(seasonNumber = 1)),
                    ),
                ),
            )

        val season1 = state.seasons.first { it.seasonNumber == 1 }
        assertEquals(1, season1.activeEpisodeCount)

        assertFalse(season1.episodes.first { it.episodeNumber == 1 }.isActive)
        assertFalse(season1.episodes.first { it.episodeNumber == 2 }.isActive)
        assertTrue(season1.episodes.first { it.episodeNumber == 3 }.isActive)
    }

    @Test
    fun seasonLevelDownloadWithoutEpisodeIdsMarksOnlyTargetSeasonEpisodesActive() = runTest {
        val state =
            invokeWithTasks(
                listOf(
                    queueItem(
                        seasons = listOf(QueueSeasonResource(seasonNumber = 1)),
                        isFullSeason = true,
                    ),
                ),
            )

        val season1 = state.seasons.first { it.seasonNumber == 1 }
        val season2 = state.seasons.first { it.seasonNumber == 2 }

        assertEquals(3, season1.activeEpisodeCount)
        assertTrue(season1.episodes.all { it.isActive && it.activityProgress == "50.0%" })

        assertEquals(0, season2.activeEpisodeCount)
        assertTrue(season2.episodes.all { !it.isActive && it.activityProgress == null })
    }

    @Test
    fun progressiveArrUpdatesDoNotRefetchTmdbDetails() = runTest {
        val radarrInstance = Instance(
            id = 2L,
            label = "Radarr",
            url = "http://localhost:7878",
            apiKey = EncryptedString("key"),
            type = InstanceType.Radarr,
            enabled = true,
        )
        val movie = ArrMovie(
            id = 42L,
            tmdbId = 999L,
            title = "Test Movie",
            originalLanguage = Language(id = 1, name = "English"),
            year = 2024,
            qualityProfileId = 1,
            monitored = true,
            runtime = 120,
            status = MediaStatus.Released,
            minimumAvailability = MediaStatus.Released,
        )
        val arrFlow = MutableStateFlow<MediaDetailsUiState>(MediaDetailsUiState.Success(item = movie))
        val getMediaDetailsUseCase = mockk<GetMediaDetailsUseCase> {
            every { this@mockk.invoke(42L, 2L) } returns arrFlow
        }
        val tmdbRepository = mockk<TmdbRepository>(relaxed = true) {
            coEvery { getMovieDetails(999L, any()) } returns NetworkResult.Success(
                TmdbMovieDetails(id = 999L, title = "Test Movie"),
            )
        }
        val arrRepository = mockk<ArrInstanceRepository> {
            every { instance } returns radarrInstance
        }
        val useCase = GetUnifiedMediaDetailsUseCase(
            getMediaDetailsUseCase = getMediaDetailsUseCase,
            getSeerrMediaDetailsUseCase = mockk(),
            getBazarrMediaDetailsUseCase = mockk(),
            getBazarrEpisodesUseCase = mockk(),
            getSeerrMovieRatingsUseCase = mockk(),
            getSeerrTvRatingsUseCase = mockk(),
            getActivityTasksUseCase = mockk { every { this@mockk.invoke() } returns flowOf(emptyList()) },
            tmdbRepository = tmdbRepository,
        )

        val states = mutableListOf<UnifiedMediaDetailsUiState>()
        val firstState = useCase(arrId = 42L, arrRepository = arrRepository).first()
        states.add(firstState)

        arrFlow.value = MediaDetailsUiState.Success(
            item = movie,
            credits = Credits(cast = listOf(CastMember(id = 77L, name = "Lead Actor"))),
        )
        val updatedStates = useCase(arrId = 42L, arrRepository = arrRepository).take(1).toList()
        val updatedSuccess = assertIs<UnifiedMediaDetailsUiState.Success>(updatedStates.single())
        assertEquals("Lead Actor", updatedSuccess.credits?.cast?.single()?.name)

        // Verify a single subscription emitting two progressive Arr states only calls TMDB once
        val progressiveFlow = flowOf(
            MediaDetailsUiState.Success(item = movie),
            MediaDetailsUiState.Success(
                item = movie,
                credits = Credits(cast = listOf(CastMember(id = 88L, name = "Progressive Actor"))),
            ),
        )
        val singleSubTmdb = mockk<TmdbRepository>(relaxed = true) {
            coEvery { getMovieDetails(999L, any()) } returns NetworkResult.Success(
                TmdbMovieDetails(id = 999L, title = "Test Movie"),
            )
        }
        val progressiveUseCase = GetUnifiedMediaDetailsUseCase(
            getMediaDetailsUseCase = mockk { every { this@mockk.invoke(42L, 2L) } returns progressiveFlow },
            getSeerrMediaDetailsUseCase = mockk(),
            getBazarrMediaDetailsUseCase = mockk(),
            getBazarrEpisodesUseCase = mockk(),
            getSeerrMovieRatingsUseCase = mockk(),
            getSeerrTvRatingsUseCase = mockk(),
            getActivityTasksUseCase = mockk { every { this@mockk.invoke() } returns flowOf(emptyList()) },
            tmdbRepository = singleSubTmdb,
        )
        val finalState = assertIs<UnifiedMediaDetailsUiState.Success>(
            progressiveUseCase(arrId = 42L, arrRepository = arrRepository)
                .first { (it as? UnifiedMediaDetailsUiState.Success)?.credits != null },
        )
        assertEquals("Progressive Actor", finalState.credits?.cast?.single()?.name)
        coVerify(exactly = 1) { singleSubTmdb.getMovieDetails(999L, any()) }
    }
}
