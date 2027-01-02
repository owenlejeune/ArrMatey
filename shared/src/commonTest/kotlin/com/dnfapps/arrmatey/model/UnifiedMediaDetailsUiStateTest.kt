package com.dnfapps.arrmatey.model

import com.dnfapps.arrmatey.arr.api.model.Audiobook
import com.dnfapps.arrmatey.arr.api.model.MockMedia
import com.dnfapps.arrmatey.instances.model.InstanceType
import com.dnfapps.arrmatey.seerr.api.model.CastMember
import com.dnfapps.arrmatey.seerr.api.model.Credits
import com.dnfapps.arrmatey.seerr.api.model.Season
import com.dnfapps.arrmatey.seerr.api.model.Video
import com.dnfapps.arrmatey.shared.MR
import com.dnfapps.arrmatey.shared.tmdb_primary_short
import com.dnfapps.arrmatey.tmdb.api.model.TmdbImageItem
import com.dnfapps.arrmatey.tmdb.api.model.TmdbImages
import com.dnfapps.arrmatey.tmdb.api.model.TmdbReview
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class UnifiedMediaDetailsUiStateTest {
    @Test
    fun testHasArrId() {
        val successState =
            UnifiedMediaDetailsUiState.Success(
                arrMedia = MockMedia.Default,
            )
        assertTrue(successState.hasArrId)

        val noMediaState =
            UnifiedMediaDetailsUiState.Success(
                arrMedia = null,
            )
        assertFalse(noMediaState.hasArrId)
    }

    @Test
    fun testDisplayTitle() {
        val state =
            UnifiedMediaDetailsUiState.Success(
                arrMedia = MockMedia.Sonarr,
            )
        assertEquals("A Totally Awesome Series", state.displayTitle)
    }

    @Test
    fun testSeasonCountExcludesSpecials() {
        val seasons =
            listOf(
                SeasonWrapper(seasonNumber = 0),
                SeasonWrapper(seasonNumber = 1),
                SeasonWrapper(seasonNumber = 2),
                SeasonWrapper(seasonNumber = 3),
            )
        val state =
            UnifiedMediaDetailsUiState.Success(
                seasons = seasons,
            )
        assertEquals(3, state.seasonCount)
    }

    @Test
    fun testSeasonWrapperCustomTitleAndYear() {
        val seerrSeason =
            Season(
                id = 123,
                seasonNumber = 1,
                name = "Indigo League",
                airDate = LocalDate(1997, 4, 1),
                episodeCount = 82,
            )
        val seasonWrapper =
            SeasonWrapper(
                seasonNumber = 1,
                seerrSeason = seerrSeason,
                episodes = emptyList(),
            )

        assertEquals("Indigo League", seasonWrapper.customTitle)
        assertEquals("1997", seasonWrapper.year)
        assertEquals("Indigo League • 1997", seasonWrapper.infoString)
    }

    @Test
    fun testCanDeleteFileForAudiobook() {
        val audiobookWithFile = Audiobook(fileCount = 1)
        val stateWithFile = UnifiedMediaDetailsUiState.Success(arrMedia = audiobookWithFile)
        assertTrue(stateWithFile.canDeleteFile(InstanceType.Listenarr))

        val audiobookWithoutFile = Audiobook(fileCount = 0, filePath = null)
        val stateWithoutFile = UnifiedMediaDetailsUiState.Success(arrMedia = audiobookWithoutFile)
        assertFalse(stateWithoutFile.canDeleteFile(InstanceType.Listenarr))
    }

    @Test
    fun testGetAvailableTabsAndDefaultTab() {
        val stateWithSeasons =
            UnifiedMediaDetailsUiState.Success(
                seasons = listOf(SeasonWrapper(seasonNumber = 1)),
            )
        assertEquals(UnifiedMediaDetailsTab.SeasonsFiles, stateWithSeasons.defaultTab)
        assertEquals(
            listOf(UnifiedMediaDetailsTab.SeasonsFiles, UnifiedMediaDetailsTab.Overview),
            stateWithSeasons.getAvailableTabs(isTracearrConfigured = false),
        )

        val stateEmpty = UnifiedMediaDetailsUiState.Success()
        assertEquals(UnifiedMediaDetailsTab.Overview, stateEmpty.defaultTab)
        assertEquals(
            listOf(UnifiedMediaDetailsTab.Overview),
            stateEmpty.getAvailableTabs(isTracearrConfigured = false),
        )

        val stateWithArrId =
            UnifiedMediaDetailsUiState.Success(
                arrMedia = MockMedia.Default,
                seasons = listOf(SeasonWrapper(seasonNumber = 1)),
            )
        assertEquals(
            listOf(UnifiedMediaDetailsTab.SeasonsFiles, UnifiedMediaDetailsTab.Overview, UnifiedMediaDetailsTab.Activity),
            stateWithArrId.getAvailableTabs(isTracearrConfigured = false),
        )
    }

    @Test
    fun testTmdbTabsAndFallbacks() {
        val stateWithTmdb =
            UnifiedMediaDetailsUiState.Success(
                tmdbReviews = listOf(TmdbReview(id = "r1", author = "Alice", content = "Great!")),
                tmdbImages = TmdbImages(backdrops = listOf(TmdbImageItem(filePath = "/bg.jpg"))),
                tmdbVideos = listOf(Video(id = "v1", key = "abc", site = "YouTube")),
                tmdbVoteAverage = 8.4,
                tmdbOverviewFallback = "TMDB overview",
                tmdbTaglineFallback = "TMDB tagline",
                tmdbBackdropPathFallback = "/backdrop.jpg",
            )
        assertEquals(
            listOf(
                UnifiedMediaDetailsTab.Overview,
                UnifiedMediaDetailsTab.Reviews,
                UnifiedMediaDetailsTab.Photos,
            ),
            stateWithTmdb.getAvailableTabs(isTracearrConfigured = false),
        )
        assertEquals("TMDB overview", stateWithTmdb.overview)
        assertEquals("TMDB tagline", stateWithTmdb.tagline)
        assertEquals("https://image.tmdb.org/t/p/original/backdrop.jpg", stateWithTmdb.bannerUrl)
        assertEquals(1, stateWithTmdb.ratings.size)
        assertEquals(MR.images.tmdb_primary_short, stateWithTmdb.ratings.first().icon)
        assertEquals("84%", stateWithTmdb.ratings.first().score)
    }

    @Test
    fun testCreditsPrecedenceAndEmptyFallback() {
        val arrCredits = Credits(cast = listOf(CastMember(id = 1, name = "Radarr Cast")))
        val tmdbCredits = Credits(cast = listOf(CastMember(id = 2, name = "TMDB Cast")))

        val withArr = UnifiedMediaDetailsUiState.Success(
            arrCredits = arrCredits,
            tmdbCredits = tmdbCredits,
        )
        assertEquals("Radarr Cast", withArr.credits?.cast?.first()?.name)

        val withEmptyArr = UnifiedMediaDetailsUiState.Success(
            arrCredits = Credits(),
            tmdbCredits = tmdbCredits,
        )
        assertEquals("TMDB Cast", withEmptyArr.credits?.cast?.first()?.name)
    }
}
