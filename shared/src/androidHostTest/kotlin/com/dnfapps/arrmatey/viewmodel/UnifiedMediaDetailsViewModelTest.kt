package com.dnfapps.arrmatey.viewmodel

import androidx.lifecycle.viewModelScope
import com.dnfapps.arrmatey.arr.service.ActivityQueueService
import com.dnfapps.arrmatey.datastore.InstancePreferences
import com.dnfapps.arrmatey.instances.model.InstanceType
import com.dnfapps.arrmatey.instances.usecase.ObserveInstancePreferencesUseCase
import com.dnfapps.arrmatey.instances.usecase.ObserveScopedReposByTypeUseCase
import com.dnfapps.arrmatey.seerr.api.model.RequestType
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class UnifiedMediaDetailsViewModelTest {
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        // Keep Dispatchers.Main set so background continuations don't fail when resetting
    }

    @Test
    fun testResolvedTypes() {
        val observeInstancePreferencesUseCase = mockk<ObserveInstancePreferencesUseCase>()
        every { observeInstancePreferencesUseCase(any<Long>()) } returns flowOf(InstancePreferences())

        val observeScopedReposByTypeUseCase = mockk<ObserveScopedReposByTypeUseCase>()
        every { observeScopedReposByTypeUseCase(any()) } returns flowOf(emptyList())

        val activityQueueService = mockk<ActivityQueueService>(relaxed = true)

        val viewModel =
            UnifiedMediaDetailsViewModel(
                arrId = 1L,
                tmdbId = 1L,
                tvdbId = 1L,
                instanceType = null,
                requestType = RequestType.Movie,
                getUnifiedMediaDetailsUseCase = mockk(relaxed = true),
                smartAddMediaUseCase = mockk(),
                getArrInstanceRepositoryUseCase =
                mockk(relaxed = true) {
                    every { observeSelected(any<InstanceType>()) } returns flowOf(null)
                },
                getSeerrInstanceRepositoryUseCase =
                mockk(relaxed = true) {
                    every { observeSelected() } returns flowOf(null)
                },
                getBazarrInstanceRepositoryUseCase =
                mockk(relaxed = true) {
                    every { observeSelected() } returns flowOf(null)
                },
                getTracearrInstanceRepositoryUseCase =
                mockk(relaxed = true) {
                    every { observeSelected() } returns flowOf(null)
                },
                toggleMonitorUseCase = mockk(),
                updateMediaUseCase = mockk(),
                deleteMediaUseCase = mockk(),
                performRefreshUseCase = mockk(),
                performAutomaticSearchUseCase = mockk(),
                submitRequestUseCase = mockk(),
                cancelRequestUseCase = mockk(),
                setRequestApprovalStatusUseCase = mockk(),
                deleteSeasonFilesUseCase = mockk(),
                deleteAlbumFilesUseCase = mockk(),
                deleteAlbumUseCase = mockk(),
                deleteMovieFileUseCase = mockk(),
                deleteAudiobookFileUseCase = mockk(),
                submitIssueUseCase = mockk(),
                observeInstancePreferencesUseCase = observeInstancePreferencesUseCase,
                updateInstancePreferencesUseCase = mockk(),
                observeScopedReposByTypeUseCase = observeScopedReposByTypeUseCase,
                getInstancePresencesUseCase = mockk(),
                deleteQueueItemUseCase = mockk(),
                activityQueueService = activityQueueService,
                removeSeerrMediaFileUseCase = mockk(),
                clearSeerrMediaDataUseCase = mockk(),
                markSeerrMediaAsAvailableUseCase = mockk(),
                deleteEpisodeFileUseCase = mockk(),
                getRecommendationsUseCase = mockk(relaxed = true),
                getSimilarUseCase = mockk(relaxed = true),
                logger = mockk(relaxed = true),
                tmdbRepository = mockk(relaxed = true),
                preferencesStore =
                mockk {
                    every { combineSeerrArrMedia } returns flowOf(true)
                    every { bazarrDetailsIntegration } returns flowOf(true)
                    every { tracearrDetailsIntegration } returns flowOf(true)
                },
            )

        assertEquals(InstanceType.Radarr, viewModel.resolvedInstanceType)
        assertEquals(RequestType.Movie, viewModel.resolvedRequestType)
        assertEquals(false, viewModel.isAddOrRequestInProgress.value)
        verify { activityQueueService.startPolling() }

        viewModel.viewModelScope.cancel()
    }

    @Test
    fun testHasNavigatedToInitialEpisode() {
        val observeInstancePreferencesUseCase = mockk<ObserveInstancePreferencesUseCase>()
        every { observeInstancePreferencesUseCase(any<Long>()) } returns flowOf(InstancePreferences())

        val observeScopedReposByTypeUseCase = mockk<ObserveScopedReposByTypeUseCase>()
        every { observeScopedReposByTypeUseCase(any<InstanceType>()) } returns flowOf(emptyList())

        val viewModel =
            UnifiedMediaDetailsViewModel(
                arrId = 1L,
                tmdbId = 1L,
                tvdbId = 1L,
                instanceType = null,
                requestType = RequestType.Tv,
                getUnifiedMediaDetailsUseCase = mockk(relaxed = true),
                smartAddMediaUseCase = mockk(),
                getArrInstanceRepositoryUseCase = mockk(relaxed = true) { every { observeSelected(any<InstanceType>()) } returns flowOf(null) },
                getSeerrInstanceRepositoryUseCase = mockk(relaxed = true) { every { observeSelected() } returns flowOf(null) },
                getBazarrInstanceRepositoryUseCase = mockk(relaxed = true) { every { observeSelected() } returns flowOf(null) },
                getTracearrInstanceRepositoryUseCase = mockk(relaxed = true) { every { observeSelected() } returns flowOf(null) },
                toggleMonitorUseCase = mockk(),
                updateMediaUseCase = mockk(),
                deleteMediaUseCase = mockk(),
                performRefreshUseCase = mockk(),
                performAutomaticSearchUseCase = mockk(),
                submitRequestUseCase = mockk(),
                cancelRequestUseCase = mockk(),
                setRequestApprovalStatusUseCase = mockk(),
                deleteSeasonFilesUseCase = mockk(),
                deleteAlbumFilesUseCase = mockk(),
                deleteAlbumUseCase = mockk(),
                deleteMovieFileUseCase = mockk(),
                deleteAudiobookFileUseCase = mockk(),
                submitIssueUseCase = mockk(),
                observeInstancePreferencesUseCase = observeInstancePreferencesUseCase,
                updateInstancePreferencesUseCase = mockk(),
                observeScopedReposByTypeUseCase = observeScopedReposByTypeUseCase,
                getInstancePresencesUseCase = mockk(),
                deleteQueueItemUseCase = mockk(),
                activityQueueService = mockk(relaxed = true),
                removeSeerrMediaFileUseCase = mockk(),
                clearSeerrMediaDataUseCase = mockk(),
                markSeerrMediaAsAvailableUseCase = mockk(),
                deleteEpisodeFileUseCase = mockk(),
                getRecommendationsUseCase = mockk(relaxed = true),
                getSimilarUseCase = mockk(relaxed = true),
                logger = mockk(relaxed = true),
                tmdbRepository = mockk(relaxed = true),
                preferencesStore = mockk {
                    every { combineSeerrArrMedia } returns flowOf(true)
                    every { bazarrDetailsIntegration } returns flowOf(true)
                    every { tracearrDetailsIntegration } returns flowOf(true)
                },
            )

        assertEquals(false, viewModel.hasNavigatedToInitialEpisode(100L))
        viewModel.markInitialEpisodeNavigated(100L)
        assertEquals(true, viewModel.hasNavigatedToInitialEpisode(100L))
        assertEquals(false, viewModel.hasNavigatedToInitialEpisode(101L))

        viewModel.viewModelScope.cancel()
    }
}
