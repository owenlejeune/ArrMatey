package com.dnfapps.arrmatey.ui.components.navigation

import androidx.compose.runtime.rememberCoroutineScope
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.dnfapps.arrmatey.arr.api.model.ArrMedia
import com.dnfapps.arrmatey.arr.api.model.ReleaseParams
import com.dnfapps.arrmatey.compose.utils.ReleaseFilterBy
import com.dnfapps.arrmatey.discover.model.SearchResult
import com.dnfapps.arrmatey.instances.model.InstanceType
import com.dnfapps.arrmatey.mediaserver.usecase.ResolveSonarrEpisodeUseCase
import com.dnfapps.arrmatey.navigation.MediaScreen
import com.dnfapps.arrmatey.navigation.Navigator
import com.dnfapps.arrmatey.navigation.navigateToMediaServerItem
import com.dnfapps.arrmatey.navigation.navigationManager
import com.dnfapps.arrmatey.navigation.replaceDetails
import com.dnfapps.arrmatey.navigation.toAlbumRelease
import com.dnfapps.arrmatey.navigation.toArrDetailsOrPreview
import com.dnfapps.arrmatey.navigation.toAudiobookRelease
import com.dnfapps.arrmatey.navigation.toBookDetails
import com.dnfapps.arrmatey.navigation.toBookRelease
import com.dnfapps.arrmatey.navigation.toComicReleases
import com.dnfapps.arrmatey.navigation.toDetails
import com.dnfapps.arrmatey.navigation.toEpisodeDetails
import com.dnfapps.arrmatey.navigation.toMovieReleases
import com.dnfapps.arrmatey.navigation.toPersonDetails
import com.dnfapps.arrmatey.navigation.toSeriesRelease
import com.dnfapps.arrmatey.navigation.toTracearrUser
import com.dnfapps.arrmatey.shared.*
import com.dnfapps.arrmatey.ui.screens.ArrSearchScreen
import com.dnfapps.arrmatey.ui.screens.BookDetailsScreen
import com.dnfapps.arrmatey.ui.screens.EpisodeDetailsScreen
import com.dnfapps.arrmatey.ui.screens.InteractiveSearchScreen
import com.dnfapps.arrmatey.ui.screens.MediaPreviewScreen
import com.dnfapps.arrmatey.ui.screens.SeerrPersonDetailsScreen
import com.dnfapps.arrmatey.ui.screens.TracearrUserScreen
import com.dnfapps.arrmatey.ui.screens.UnifiedMediaDetailsScreen
import com.dnfapps.arrmatey.ui.screens.UnifiedSearchScreen
import com.dnfapps.arrmatey.ui.screens.WebViewScreen
import com.dnfapps.arrmatey.ui.sheets.ManualImportScreen
import com.dnfapps.arrmatey.utils.mokoString
import org.koin.compose.koinInject

fun EntryProviderScope<NavKey>.mediaNavEntries(
    navigation: Navigator<*>,
    isExpanded: Boolean,
    wideRailIsVisible: Boolean = false,
    defaultInstanceType: InstanceType? = null,
) {
    entry<MediaScreen.Details> { details ->
        val resolvedInstanceType = details.type ?: details.requestType?.associatedInstanceType ?: defaultInstanceType

        UnifiedMediaDetailsScreen(
            arrId = details.id,
            tmdbId = details.tmdbId,
            tvdbId = details.tvdbId,
            requestType = details.requestType,
            instanceType = resolvedInstanceType,
            instanceId = details.instanceId,
            initialEpisodeId = details.episodeId,
            mediaServerItemId = details.mediaServerItemId,
            mediaServerType = details.mediaServerType,
            initialTitle = details.initialTitle,
            initialYear = details.initialYear,
            isExpanded = isExpanded,
            wideRailIsVisible = wideRailIsVisible,
            onBack = { navigation.popBackStack() },
            onNavigateToEpisodeDetails = { series, episode, instId -> navigation.toEpisodeDetails(series, episode, instId) },
            onNavigateToSeriesRelease = { seriesId, seasonNumber, episodeId, instId ->
                navigation.toSeriesRelease(
                    seriesId,
                    seasonNumber,
                    episodeId,
                    instId,
                )
            },
            onNavigateToMovieReleases = { movieId, instId -> navigation.toMovieReleases(movieId, instId) },
            onNavigateToBookDetails = { author, book, instId -> navigation.toBookDetails(author, book, instId) },
            onNavigateToBookRelease = { bookId, instId -> navigation.toBookRelease(bookId, instId) },
            onNavigateToAudiobookRelease = { id, query, instId -> navigation.toAudiobookRelease(id, query ?: "", instId) },
            onNavigateToAlbumRelease = { artistId, albumId, instId -> navigation.toAlbumRelease(albumId, artistId, instId) },
            onNavigateToComicReleases = { mediaId, isVolume, instId -> navigation.toComicReleases(mediaId, isVolume, instId) },
            onPersonClick = { navigation.toPersonDetails(it) },
            onMediaClick = { tmdbId, type -> navigation.toDetails(tmdbId = tmdbId, requestType = type) },
            onNavigateToUser = { userRef -> navigation.toTracearrUser(userRef) },
        )
    }
    entry<MediaScreen.TracearrUser> { user ->
        TracearrUserScreen(
            userRef = user.userRef,
            onNavigateBack = { navigation.popBackStack() },
            onNavigateToDetails = { requestType, tmdbId ->
                navigation.toDetails(tmdbId = tmdbId, requestType = requestType)
            },
        )
    }
    entry<MediaScreen.PersonDetails> { details ->
        SeerrPersonDetailsScreen(
            personId = details.personId,
            isExpanded = isExpanded,
            wideRailIsVisible = wideRailIsVisible,
            onBack = { navigation.popBackStack() },
            onMediaClick = { tmdbId, type ->
                navigation.toDetails(tmdbId = tmdbId, requestType = type)
            },
        )
    }
    entry<MediaScreen.PersonWebView> { details ->
        val navManager = navigationManager
        WebViewScreen(
            url = details.url,
            bannerMessage = mokoString(MR.strings.setup_seerr_for_in_app_details),
            onBannerClick = { navManager.openNewInstanceScreen(InstanceType.Seerr) },
            wideRailIsVisible = wideRailIsVisible,
            onBack = { navigation.popBackStack() },
        )
    }
    entry<MediaScreen.MovieReleases> { params ->
        val releaseParams = ReleaseParams.Movie(params.movieId)
        InteractiveSearchScreen(
            instanceType = InstanceType.Radarr,
            releaseParams = releaseParams,
            instanceId = params.instanceId,
            onBack = { navigation.popBackStack() },
        )
    }
    entry<MediaScreen.SeriesRelease> { params ->
        val releaseParams =
            ReleaseParams.Series(
                params.seriesId,
                params.seasonNumber,
                params.episodeId,
            )
        InteractiveSearchScreen(
            instanceType = InstanceType.Sonarr,
            releaseParams = releaseParams,
            instanceId = params.instanceId,
            defaultFilter =
            if (params.episodeId != null) {
                ReleaseFilterBy.SingleEpisode
            } else {
                ReleaseFilterBy.SeasonPack
            },
            onBack = { navigation.popBackStack() },
        )
    }
    entry<MediaScreen.AlbumRelease> { params ->
        val releaseParams =
            ReleaseParams.Album(
                artistId = params.artistId,
                mediaId = params.albumId,
            )
        InteractiveSearchScreen(
            instanceType = InstanceType.Lidarr,
            releaseParams = releaseParams,
            instanceId = params.instanceId,
            onBack = { navigation.popBackStack() },
        )
    }
    entry<MediaScreen.BookRelease> { params ->
        val releaseParams =
            ReleaseParams.Book(
                mediaId = params.bookId,
            )
        InteractiveSearchScreen(
            instanceType = InstanceType.Bookshelf,
            releaseParams = releaseParams,
            instanceId = params.instanceId,
            onBack = { navigation.popBackStack() },
        )
    }
    entry<MediaScreen.ComicReleases> { params ->
        val releaseParams =
            if (params.isVolume) {
                ReleaseParams.ComicVolume(params.mediaId)
            } else {
                ReleaseParams.ComicIssue(params.mediaId)
            }
        InteractiveSearchScreen(
            instanceType = InstanceType.Kapowarr,
            releaseParams = releaseParams,
            instanceId = params.instanceId,
            onBack = { navigation.popBackStack() },
        )
    }
    entry<MediaScreen.EpisodeDetails> { params ->
        val effectiveInstanceId = params.instanceId
        EpisodeDetailsScreen(
            series = params.series,
            episode = params.episode,
            isExpanded = isExpanded,
            wideRailIsVisible = wideRailIsVisible,
            onBack = { navigation.popBackStack() },
            onNavigateToSeriesRelease = { episodeId ->
                navigation.toSeriesRelease(
                    seriesId = params.series.id,
                    episodeId = episodeId,
                    instanceId = effectiveInstanceId,
                )
            },
        )
    }
    entry<MediaScreen.BookDetails> { params ->
        val effectiveInstanceId = params.instanceId
        BookDetailsScreen(
            book = params.book,
            author = params.author,
            instanceId = effectiveInstanceId,
            isExpanded = isExpanded,
            wideRailIsVisible = wideRailIsVisible,
            onBack = { navigation.popBackStack() },
            onNavigateToBookRelease = { bookId ->
                navigation.toBookRelease(bookId = bookId, instanceId = effectiveInstanceId)
            },
        )
    }
    entry<MediaScreen.AudiobookRelease> { params ->
        val releaseParams =
            ReleaseParams.Audiobook(
                mediaId = params.audiobookId,
                query = params.query,
            )
        InteractiveSearchScreen(
            instanceType = InstanceType.Listenarr,
            releaseParams = releaseParams,
            instanceId = params.instanceId,
            onBack = { navigation.popBackStack() },
        )
    }
    entry<MediaScreen.Search> { search ->
        val type = search.type ?: defaultInstanceType
        if (type != null) {
            ArrSearchScreen(
                initialQuery = search.query,
                type = type,
                instanceId = search.instanceId,
                onBack = { navigation.popBackStack() },
                onItemClick = {
                    navigation.toArrDetailsOrPreview(it, type)
                },
            )
        }
    }
    entry<MediaScreen.GlobalSearch> { search ->
        val coroutineScope = rememberCoroutineScope()
        val resolveEpisodeUseCase: ResolveSonarrEpisodeUseCase = koinInject()
        UnifiedSearchScreen(
            initialQuery = search.query,
            onBack = { navigation.popBackStack() },
            onItemClick = { result ->
                when (result) {
                    is SearchResult.ArrMediaResult -> {
                        navigation.toArrDetailsOrPreview(result.media, result.instanceType, result.instanceId)
                    }
                    is SearchResult.MediaServerResult -> {
                        navigation.navigateToMediaServerItem(result.item, coroutineScope, resolveEpisodeUseCase)
                    }
                    is SearchResult.SeerrMediaResult -> {
                        navigation.toDetails(tmdbId = result.result.id, requestType = result.result.mediaType)
                    }
                    is SearchResult.SeerrPersonResult -> {
                        navigation.toPersonDetails(result.result.id)
                    }
                }
            },
        )
    }
    entry<MediaScreen.ManualImport> { params ->
        ManualImportScreen(
            initialInstanceId = params.initialInstanceId,
            onBack = { navigation.popBackStack() },
        )
    }
    entry<MediaScreen.Preview<ArrMedia>> { preview ->
        val type = preview.type ?: defaultInstanceType
        if (type != null) {
            MediaPreviewScreen(
                item = preview.item,
                type = type,
                isExpanded = isExpanded,
                wideRailIsVisible = wideRailIsVisible,
                onBack = { navigation.popBackStack() },
                onItemAdded = { id, instType, instId ->
                    navigation.replaceDetails(id = id, type = instType, instanceId = instId)
                },
            )
        }
    }
}
