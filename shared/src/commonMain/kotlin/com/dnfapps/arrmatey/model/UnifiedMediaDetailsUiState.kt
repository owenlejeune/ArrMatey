package com.dnfapps.arrmatey.model

import com.dnfapps.arrmatey.arr.api.model.ArrAlbum
import com.dnfapps.arrmatey.arr.api.model.ArrMedia
import com.dnfapps.arrmatey.arr.api.model.ArrMovie
import com.dnfapps.arrmatey.arr.api.model.ArrSeries
import com.dnfapps.arrmatey.arr.api.model.Audiobook
import com.dnfapps.arrmatey.arr.api.model.Book
import com.dnfapps.arrmatey.arr.api.model.BookFile
import com.dnfapps.arrmatey.arr.api.model.BookSeries
import com.dnfapps.arrmatey.arr.api.model.ComicVolume
import com.dnfapps.arrmatey.arr.api.model.Episode
import com.dnfapps.arrmatey.arr.api.model.ExtraFile
import com.dnfapps.arrmatey.arr.api.model.HistoryItem
import com.dnfapps.arrmatey.arr.api.model.LidarrTrack
import com.dnfapps.arrmatey.arr.api.model.LidarrTrackFile
import com.dnfapps.arrmatey.arr.api.model.QueueItem
import com.dnfapps.arrmatey.arr.api.model.RadarrCredit
import com.dnfapps.arrmatey.arr.api.model.RatingItem
import com.dnfapps.arrmatey.arr.api.model.toCredits
import com.dnfapps.arrmatey.arr.api.model.toRatingItems
import com.dnfapps.arrmatey.bazarr.state.BazarrDetails
import com.dnfapps.arrmatey.extensions.formatMinutesAsRuntime
import com.dnfapps.arrmatey.extensions.getUpcomingDateString
import com.dnfapps.arrmatey.instances.model.Instance
import com.dnfapps.arrmatey.instances.model.InstanceType
import com.dnfapps.arrmatey.mediaserver.model.MediaType
import com.dnfapps.arrmatey.mediaserver.model.UnifiedMediaItem
import com.dnfapps.arrmatey.seerr.api.model.Credits
import com.dnfapps.arrmatey.seerr.api.model.ExternalIds
import com.dnfapps.arrmatey.seerr.api.model.ImdbRating
import com.dnfapps.arrmatey.seerr.api.model.Keyword
import com.dnfapps.arrmatey.seerr.api.model.MovieDetails
import com.dnfapps.arrmatey.seerr.api.model.RequestMediaDetails
import com.dnfapps.arrmatey.seerr.api.model.RottenTomatoesRating
import com.dnfapps.arrmatey.seerr.api.model.TvDetails
import com.dnfapps.arrmatey.seerr.api.model.Video
import com.dnfapps.arrmatey.shared.*
import com.dnfapps.arrmatey.shared.MR
import com.dnfapps.arrmatey.tmdb.api.model.TmdbCollection
import com.dnfapps.arrmatey.tmdb.api.model.TmdbImages
import com.dnfapps.arrmatey.tmdb.api.model.TmdbReview
import com.dnfapps.arrmatey.tmdb.api.model.TmdbWatchProvidersResponse
import com.dnfapps.arrmatey.utils.format
import com.dnfapps.arrmatey.utils.getSystemRegionCode
import kotlin.math.roundToInt

sealed interface UnifiedMediaDetailsUiState {
    object Initial : UnifiedMediaDetailsUiState

    object Loading : UnifiedMediaDetailsUiState

    data class Error(
        val message: String?,
    ) : UnifiedMediaDetailsUiState

    data class Success(
        val arrMedia: ArrMedia? = null,
        val seerrMedia: RequestMediaDetails? = null,
        val mediaServerItem: UnifiedMediaItem? = null,
        val bazarrMedia: BazarrDetails? = null,
        val rtRatings: RottenTomatoesRating? = null,
        val imdbRatings: ImdbRating? = null,
        val seasons: List<SeasonWrapper> = emptyList(),
        val episodes: List<EpisodeWrapper> = emptyList(),
        // Arr-specific additions (Seasons, Albums, etc.)
        val albums: List<ArrAlbum> = emptyList(),
        val tracks: Map<Long, List<LidarrTrack>> = emptyMap(),
        val trackFiles: Map<Long, List<LidarrTrackFile>> = emptyMap(),
        val bookSeries: List<BookSeries> = emptyList(),
        val bookFiles: List<BookFile> = emptyList(),
        val books: List<Book> = emptyList(),
        val extraFiles: List<ExtraFile> = emptyList(),
        val keywords: List<Keyword> = emptyList(),
        val isMonitored: Boolean = false,
        val availableInstances: List<Instance> = emptyList(),
        val selectedInstanceId: Long? = null,
        val instancePresences: List<InstanceMediaPresence> = emptyList(),
        val queueItems: List<QueueItem> = emptyList(),
        val combineSeerrArrMedia: Boolean = true,
        val bazarrDetailsIntegration: Boolean = true,
        val history: List<HistoryItem> = emptyList(),
        val tmdbRegion: String = getSystemRegionCode(),
        val tmdbReviews: List<TmdbReview> = emptyList(),
        val tmdbImages: TmdbImages? = null,
        val tmdbVideos: List<Video> = emptyList(),
        val tmdbCredits: Credits? = null,
        val tmdbWatchProviders: TmdbWatchProvidersResponse? = null,
        val tmdbCollection: TmdbCollection? = null,
        val tmdbExternalIds: ExternalIds? = null,
        val tmdbMediaDetails: RequestMediaDetails? = null,
        val tmdbVoteAverage: Double? = null,
        val tmdbVoteCount: Int? = null,
        val tmdbOverviewFallback: String? = null,
        val tmdbTaglineFallback: String? = null,
        val tmdbPosterPathFallback: String? = null,
        val tmdbBackdropPathFallback: String? = null,
        val radarrCredits: List<RadarrCredit> = emptyList(),
        val isPersonDetailsAvailable: Boolean = true,
    ) : UnifiedMediaDetailsUiState {
        val credits: Credits?
            get() = if (radarrCredits.isNotEmpty()) {
                radarrCredits.toCredits()
            } else {
                seerrMedia?.credits ?: tmdbCredits
            }

        val missingInstances: List<Instance>
            get() = instancePresences.filter { !it.isPresent }.map { it.instance }

        val presentInstances: List<Instance>
            get() = instancePresences.filter { it.isPresent }.map { it.instance }

        val hasArrId: Boolean
            get() = arrMedia?.let { it.id != null && it.id != 0L } ?: false

        val hasSeasonsOrFiles: Boolean
            get() = seasons.isNotEmpty() || (hasArrId && arrMedia !is ArrSeries) || queueItems.isNotEmpty()

        val isMovieOrTv: Boolean
            get() =
                arrMedia is ArrMovie ||
                    arrMedia is ArrSeries ||
                    seerrMedia is MovieDetails ||
                    seerrMedia is TvDetails ||
                    mediaServerItem?.type == MediaType.MOVIE ||
                    mediaServerItem?.type == MediaType.SHOW

        val canDeleteFile: Boolean
            get() = canDeleteFile()

        fun canDeleteFile(instanceType: InstanceType? = null): Boolean {
            val type =
                instanceType ?: when (arrMedia) {
                    is ArrMovie -> InstanceType.Radarr
                    is Audiobook -> InstanceType.Listenarr
                    else -> null
                }
            return when (type) {
                InstanceType.Radarr ->
                    (arrMedia as? ArrMovie)?.let { it.movieFile != null || it.movieFileId != null } == true
                InstanceType.Listenarr ->
                    (arrMedia as? Audiobook)?.let {
                        it.files.isNotEmpty() ||
                            it.fileCount > 0 ||
                            !it.filePath.isNullOrBlank()
                    } == true
                else -> false
            }
        }

        fun hasTracearr(isTracearrConfigured: Boolean): Boolean = isTracearrConfigured && isMovieOrTv

        fun getAvailableTabs(isTracearrConfigured: Boolean): List<UnifiedMediaDetailsTab> = buildList {
            if (hasSeasonsOrFiles) add(UnifiedMediaDetailsTab.SeasonsFiles)
            add(UnifiedMediaDetailsTab.Overview)
            if (hasArrId) add(UnifiedMediaDetailsTab.Activity)
            if (hasTracearr(isTracearrConfigured) && (arrMedia?.id ?: 0) > 0) {
                add(UnifiedMediaDetailsTab.Analytics)
                add(UnifiedMediaDetailsTab.Steams)
            }
            if (tmdbReviews.isNotEmpty()) add(UnifiedMediaDetailsTab.Reviews)
            if (tmdbImages?.backdrops?.isNotEmpty() == true || tmdbImages?.posters?.isNotEmpty() == true || tmdbImages?.logos?.isNotEmpty() == true || tmdbVideos.isNotEmpty()) {
                add(UnifiedMediaDetailsTab.Photos)
            }
        }

        val defaultTab: UnifiedMediaDetailsTab
            get() = if (hasSeasonsOrFiles) UnifiedMediaDetailsTab.SeasonsFiles else UnifiedMediaDetailsTab.Overview

        fun findSeriesAndEpisode(initialEpisodeId: Long): Pair<ArrSeries, Episode>? {
            val series = (arrMedia as? ArrSeries) ?: episodes.firstNotNullOfOrNull { it.arrEpisode?.series }
            val episode = episodes.mapNotNull { it.arrEpisode }.find { it.id == initialEpisodeId }
            return if (series != null && episode != null) series to episode else null
        }

        val displayTitle: String?
            get() = seerrMedia?.displayTitle ?: arrMedia?.title ?: mediaServerItem?.title

        val tagline: String?
            get() = seerrMedia?.tagline ?: tmdbTaglineFallback

        val overview: String?
            get() = seerrMedia?.overview ?: arrMedia?.overview ?: mediaServerItem?.summary ?: tmdbOverviewFallback

        val bannerUrl: String?
            get() = seerrMedia?.fullBackdropPath ?: arrMedia?.getBanner()?.remoteUrl ?: mediaServerItem?.backdropUrl ?: tmdbBackdropPathFallback?.let { "https://image.tmdb.org/t/p/original$it" }

        val posterUrl: String?
            get() = seerrMedia?.fullPosterPath ?: arrMedia?.getPoster()?.remoteUrl ?: mediaServerItem?.posterUrl

        val clearLogo: String?
            get() = arrMedia?.getClearLogo()?.remoteUrl

        val ratings: List<RatingItem>
            get() {
                val seerrRatings =
                    if (seerrMedia != null) {
                        buildList {
                            rtRatings?.let { rt ->
                                val rtUrl = rt.url.takeIf { it.startsWith("http") }
                                if (rt.criticsScore != null && rt.criticsRating != null) {
                                    add(RatingItem("${rt.criticsScore}%", rt.criticsRating.icon, rtUrl))
                                }
                                if (rt.audienceRating != null && rt.audienceScore != null) {
                                    add(RatingItem("${rt.audienceScore}%", rt.audienceRating.icon, rtUrl))
                                }
                            }
                            imdbRatings?.let { imdb ->
                                val imdbUrl = imdb.url.takeIf { it.startsWith("http") }
                                add(RatingItem("${(imdb.criticsScore * 10).roundToInt()}%", MR.images.imdb, imdbUrl))
                            }
                            val tmdbPath = if (seerrMedia is TvDetails) "tv" else "movie"
                            val tmdbUrl = "https://www.themoviedb.org/$tmdbPath/${seerrMedia.id}"
                            add(RatingItem("${(seerrMedia.voteAverage * 10).roundToInt()}%", MR.images.tmdb_primary_short, tmdbUrl))
                        }
                    } else if (tmdbVoteAverage != null && tmdbVoteAverage > 0.0) {
                        val tmdbId = seerrMedia?.id ?: tmdbMediaDetails?.id ?: arrMedia?.let { (it as? ArrMovie)?.tmdbId ?: (it as? ArrSeries)?.tmdbId }
                        val tmdbPath = if (arrMedia is ArrSeries || tmdbMediaDetails is TvDetails) "tv" else "movie"
                        val tmdbUrl = tmdbId?.let { "https://www.themoviedb.org/$tmdbPath/$it" }
                        listOf(RatingItem("${(tmdbVoteAverage * 10).roundToInt()}%", MR.images.tmdb_primary_short, tmdbUrl))
                    } else {
                        emptyList()
                    }

                val arrRatings = arrMedia?.toRatingItems() ?: emptyList()

                val combined = ArrayList(seerrRatings)
                val addedProviders = combined.mapNotNull { it.provider }.toMutableSet()

                for (item in arrRatings) {
                    val prov = item.provider
                    if (prov == null || !addedProviders.contains(prov)) {
                        combined.add(item)
                        if (prov != null) {
                            addedProviders.add(prov)
                        }
                    }
                }
                return combined
            }

        val year: String?
            get() = seerrMedia?.displayDate?.format("yyyy") ?: arrMedia?.year?.toString() ?: mediaServerItem?.year?.toString()

        val runtimeString: String?
            get() = (seerrMedia as? MovieDetails)?.runtime?.formatMinutesAsRuntime()
                ?: arrMedia?.runtimeString
                ?: mediaServerItem?.durationTicks?.let { (it / 600_000_000L).toInt().formatMinutesAsRuntime() }

        val releasedBy: String?
            get() = arrMedia?.releasedBy

        val volumeString: String?
            get() = (arrMedia as? ComicVolume)?.let { vol ->
                vol.specialVersion?.takeIf { it.isNotBlank() }
                    ?: vol.volumeNumber?.let { "Volume $it" }
            }

        val issueCountString: String?
            get() = (arrMedia as? ComicVolume)?.let { vol ->
                if (vol.issueCount > 0) "${vol.issuesDownloaded}/${vol.issueCount} issues" else null
            }

        val upcomingDateString: String?
            get() {
                val media = arrMedia ?: return null
                val seerrNextAirDate = (seerrMedia as? TvDetails)?.nextEpisodeToAir?.airDate
                return media.getUpcomingDateString(seerrNextAirDate)
            }

        val seasonCount: Int?
            get() =
                if (seasons.isNotEmpty()) {
                    seasons.count { it.seasonNumber != 0 }.takeIf { it > 0 } ?: seasons.size
                } else {
                    (seerrMedia as? TvDetails)?.numberOfSeasons
                        ?: (arrMedia as? ArrSeries)?.statistics?.seasonCount
                        ?: (seerrMedia as? TvDetails)?.seasons?.count { it.seasonNumber != 0 }
                        ?: (arrMedia as? ArrSeries)?.seasons?.count { it.seasonNumber != 0 }
                }

        val genres: List<String>
            get() = seerrMedia?.genres?.map { it.name } ?: arrMedia?.genres ?: emptyList()

        fun getCertification(countryCode: String): String? = seerrMedia?.getCertification(countryCode) ?: arrMedia?.certification
    }
}

private val RatingItem.provider: String?
    get() =
        when (icon) {
            MR.images.imdb -> "imdb"
            MR.images.tmdb_primary_short -> "tmdb"
            MR.images.rt_fresh, MR.images.rt_rotten -> "rt_critics"
            MR.images.rt_aud_fresh, MR.images.rt_aud_rotten -> "rt_audience"
            MR.images.trakt -> "trakt"
            else -> null
        }
