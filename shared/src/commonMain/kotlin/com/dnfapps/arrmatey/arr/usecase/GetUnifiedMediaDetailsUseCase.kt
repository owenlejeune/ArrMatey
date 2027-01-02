package com.dnfapps.arrmatey.arr.usecase

import com.dnfapps.arrmatey.arr.api.model.ArrMovie
import com.dnfapps.arrmatey.arr.api.model.ArrSeries
import com.dnfapps.arrmatey.arr.api.model.Arrtist
import com.dnfapps.arrmatey.arr.api.model.Audiobook
import com.dnfapps.arrmatey.arr.api.model.Author
import com.dnfapps.arrmatey.arr.api.model.LidarrQueueItem
import com.dnfapps.arrmatey.arr.api.model.ListenarrQueueItem
import com.dnfapps.arrmatey.arr.api.model.QueueItem
import com.dnfapps.arrmatey.arr.api.model.RadarrQueueItem
import com.dnfapps.arrmatey.arr.api.model.ReadarrQueueItem
import com.dnfapps.arrmatey.arr.api.model.SonarrQueueItem
import com.dnfapps.arrmatey.arr.api.model.groupByTask
import com.dnfapps.arrmatey.arr.state.MediaDetailsUiState
import com.dnfapps.arrmatey.bazarr.state.BazarrDetails
import com.dnfapps.arrmatey.bazarr.usecase.GetBazarrEpisodesUseCase
import com.dnfapps.arrmatey.bazarr.usecase.GetBazarrMediaDetailsUseCase
import com.dnfapps.arrmatey.discover.mapper.toSeason
import com.dnfapps.arrmatey.discover.mapper.toSeerrMovieDetails
import com.dnfapps.arrmatey.discover.mapper.toSeerrTvDetails
import com.dnfapps.arrmatey.instances.model.InstanceType
import com.dnfapps.arrmatey.instances.repository.ArrInstanceRepository
import com.dnfapps.arrmatey.instances.repository.BazarrInstanceRepository
import com.dnfapps.arrmatey.instances.repository.SeerrInstanceRepository
import com.dnfapps.arrmatey.model.EpisodeWrapper
import com.dnfapps.arrmatey.model.SeasonWrapper
import com.dnfapps.arrmatey.model.UnifiedMediaDetailsUiState
import com.dnfapps.arrmatey.seerr.api.model.CombinedRatings
import com.dnfapps.arrmatey.seerr.api.model.Credits
import com.dnfapps.arrmatey.seerr.api.model.ExternalIds
import com.dnfapps.arrmatey.seerr.api.model.Keyword
import com.dnfapps.arrmatey.seerr.api.model.RequestMediaDetails
import com.dnfapps.arrmatey.seerr.api.model.RequestType
import com.dnfapps.arrmatey.seerr.api.model.Season
import com.dnfapps.arrmatey.seerr.api.model.TvDetails
import com.dnfapps.arrmatey.seerr.api.model.Video
import com.dnfapps.arrmatey.seerr.state.SeerrDetailsState
import com.dnfapps.arrmatey.seerr.usecase.GetSeerrMediaDetailsUseCase
import com.dnfapps.arrmatey.seerr.usecase.GetSeerrMovieRatingsUseCase
import com.dnfapps.arrmatey.seerr.usecase.GetSeerrTvRatingsUseCase
import com.dnfapps.arrmatey.tmdb.api.model.TmdbCollection
import com.dnfapps.arrmatey.tmdb.api.model.TmdbImages
import com.dnfapps.arrmatey.tmdb.api.model.TmdbReview
import com.dnfapps.arrmatey.tmdb.api.model.TmdbWatchProvidersResponse
import com.dnfapps.arrmatey.tmdb.repository.TmdbRepository
import com.dnfapps.networking.NetworkResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch

data class TmdbDetailsData(
    val reviews: List<TmdbReview> = emptyList(),
    val images: TmdbImages? = null,
    val videos: List<Video> = emptyList(),
    val credits: Credits? = null,
    val watchProviders: TmdbWatchProvidersResponse? = null,
    val collection: TmdbCollection? = null,
    val externalIds: ExternalIds? = null,
    val voteAverage: Double? = null,
    val voteCount: Int? = null,
    val overviewFallback: String? = null,
    val taglineFallback: String? = null,
    val posterPathFallback: String? = null,
    val backdropPathFallback: String? = null,
    val keywords: List<Keyword> = emptyList(),
    val seasons: List<Season> = emptyList(),
    val mediaDetailsFallback: RequestMediaDetails? = null,
    val hasDetails: Boolean = false,
)

class GetUnifiedMediaDetailsUseCase(
    private val getMediaDetailsUseCase: GetMediaDetailsUseCase,
    private val getSeerrMediaDetailsUseCase: GetSeerrMediaDetailsUseCase,
    private val getBazarrMediaDetailsUseCase: GetBazarrMediaDetailsUseCase,
    private val getBazarrEpisodesUseCase: GetBazarrEpisodesUseCase,
    private val getSeerrMovieRatingsUseCase: GetSeerrMovieRatingsUseCase,
    private val getSeerrTvRatingsUseCase: GetSeerrTvRatingsUseCase,
    private val getActivityTasksUseCase: GetActivityTasksUseCase,
    private val tmdbRepository: TmdbRepository,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(
        arrId: Long? = null,
        tmdbId: Long? = null,
        tvdbId: Long? = null,
        instanceType: InstanceType? = null,
        requestType: RequestType? = null,
        arrRepository: ArrInstanceRepository? = null,
        seerrRepository: SeerrInstanceRepository? = null,
        bazarrRepository: BazarrInstanceRepository? = null,
    ): Flow<UnifiedMediaDetailsUiState> {
        val arrFlow: Flow<MediaDetailsUiState> =
            if (arrRepository != null) {
                if (arrId != null && arrId > 0) {
                    getMediaDetailsUseCase(arrId, arrRepository.instance.id)
                } else if (tmdbId != null || tvdbId != null) {
                    val query =
                        if (instanceType == InstanceType.Sonarr || requestType == RequestType.Tv) {
                            if (tvdbId != null && tvdbId > 0) {
                                "tvdb:$tvdbId"
                            } else if (tmdbId != null && tmdbId > 0) {
                                "tmdb:$tmdbId"
                            } else {
                                null
                            }
                        } else {
                            if (tmdbId != null && tmdbId > 0) {
                                "tmdb:$tmdbId"
                            } else if (tvdbId != null && tvdbId > 0) {
                                "tvdb:$tvdbId"
                            } else {
                                null
                            }
                        }
                    if (query != null) {
                        repositoryLookupFlow(arrRepository, query, tmdbId, tvdbId)
                    } else {
                        flowOf(MediaDetailsUiState.Initial)
                    }
                } else {
                    flowOf(MediaDetailsUiState.Initial)
                }
            } else {
                flowOf(MediaDetailsUiState.Initial)
            }

        return channelFlow {
            val arrStateFlow = MutableStateFlow<MediaDetailsUiState?>(null)
            launch {
                arrFlow.collect { arrStateFlow.value = it }
            }
            val activeArrFlow = arrStateFlow.filterNotNull()

            val externalMetadataFlow =
                activeArrFlow
                    .map { arrState ->
                        val targetItem = (arrState as? MediaDetailsUiState.Success)?.item
                        val resolvedTmdbId =
                            tmdbId ?: when (targetItem) {
                                is ArrMovie -> targetItem.tmdbId.takeIf { it > 0 }
                                is ArrSeries -> targetItem.tmdbId?.takeIf { it > 0 }
                                else -> null
                            }
                        val resolvedRequestType =
                            requestType ?: when (targetItem) {
                                is ArrMovie -> RequestType.Movie
                                is ArrSeries -> RequestType.Tv
                                else -> null
                            }
                        val seriesSearchQuery =
                            if (resolvedTmdbId == null && targetItem is ArrSeries) {
                                (targetItem.cleanTitle ?: targetItem.title).orEmpty()
                            } else {
                                null
                            }
                        ExternalMetadataLookupKey(
                            resolvedTmdbId = resolvedTmdbId,
                            resolvedRequestType = resolvedRequestType,
                            seriesSearchQuery = seriesSearchQuery,
                        )
                    }.distinctUntilChanged()
                    .flatMapLatest { key ->
                        val seerrAndRatingsFlow = buildSeerrAndRatingsFlow(key, tmdbId, requestType, seerrRepository)
                        val tmdbFlow = buildTmdbFlow(key, seerrRepository, arrRepository)
                        combine(seerrAndRatingsFlow, tmdbFlow) { seerrAndRatings, tmdbData ->
                            seerrAndRatings to tmdbData
                        }
                    }

            val bazarrFlow =
                activeArrFlow
                    .map { arrState ->
                        val targetItem = (arrState as? MediaDetailsUiState.Success)?.item
                        when {
                            bazarrRepository == null -> null
                            targetItem is ArrSeries && targetItem.id != null && targetItem.id > 0 ->
                                BazarrLookupKey(isSeries = true, mediaId = targetItem.id)
                            targetItem is ArrMovie && targetItem.id != null && targetItem.id > 0 ->
                                BazarrLookupKey(isSeries = false, mediaId = targetItem.id)
                            else -> null
                        }
                    }.distinctUntilChanged()
                    .flatMapLatest { key ->
                        buildBazarrFlow(key, bazarrRepository)
                    }

            val activityTasksFlow = getActivityTasksUseCase().catch { emit(emptyList()) }

            combine(
                activeArrFlow,
                externalMetadataFlow,
                activityTasksFlow,
                bazarrFlow,
            ) { arrState, (seerrAndRatings, tmdbData), activityTasks, bazarr ->
                val (seerrState, ratings) = seerrAndRatings
                buildUnifiedState(arrState, seerrState, ratings, activityTasks, bazarr, tmdbData, arrRepository)
            }.distinctUntilChanged()
                .collect { send(it) }
        }
    }

    private data class ExternalMetadataLookupKey(
        val resolvedTmdbId: Long?,
        val resolvedRequestType: RequestType?,
        val seriesSearchQuery: String?,
    )

    private data class BazarrLookupKey(
        val isSeries: Boolean,
        val mediaId: Long,
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun buildSeerrAndRatingsFlow(
        key: ExternalMetadataLookupKey,
        fallbackTmdbId: Long?,
        fallbackRequestType: RequestType?,
        seerrRepository: SeerrInstanceRepository?,
    ): Flow<Pair<SeerrDetailsState, CombinedRatings?>> = if (key.resolvedTmdbId != null && key.resolvedRequestType != null) {
        getSeerrAndRatingsFlow(key.resolvedTmdbId, key.resolvedRequestType, seerrRepository)
    } else if (seerrRepository != null && key.seriesSearchQuery != null) {
        flow {
            val searchResult = seerrRepository.client.search(key.seriesSearchQuery)
            val foundId =
                (searchResult as? NetworkResult.Success)
                    ?.data
                    ?.results
                    ?.firstOrNull {
                        it.mediaType == RequestType.Tv
                    }?.id
            emit(foundId)
        }.onStart {
            emit(null)
        }.flatMapLatest { searchedTmdbId ->
            if (searchedTmdbId != null) {
                getSeerrAndRatingsFlow(searchedTmdbId, RequestType.Tv, seerrRepository)
            } else {
                flowOf(SeerrDetailsState.Initial to null)
            }
        }
    } else if (fallbackTmdbId != null && fallbackRequestType != null) {
        getSeerrAndRatingsFlow(fallbackTmdbId, fallbackRequestType, seerrRepository)
    } else {
        flowOf(SeerrDetailsState.Initial to null)
    }.catch { emit(SeerrDetailsState.Initial to null) }

    private fun buildTmdbFlow(
        key: ExternalMetadataLookupKey,
        seerrRepository: SeerrInstanceRepository?,
        arrRepository: ArrInstanceRepository?,
    ): Flow<TmdbDetailsData> = if ((key.resolvedTmdbId != null && key.resolvedRequestType != null) || key.seriesSearchQuery != null) {
        flow {
            val effectiveRequestType = key.resolvedRequestType ?: RequestType.Tv
            val effectiveTmdbId = key.resolvedTmdbId ?: run {
                val query = key.seriesSearchQuery?.takeIf { it.isNotBlank() }
                if (query != null) {
                    val searchRes = tmdbRepository.searchMulti(query, page = 1)
                    (searchRes as? NetworkResult.Success)
                        ?.data
                        ?.results
                        ?.firstOrNull { it.mediaType == "tv" }
                        ?.id
                } else {
                    null
                }
            }
            if (effectiveTmdbId == null || effectiveTmdbId <= 0) {
                emit(TmdbDetailsData())
                return@flow
            }
            val isMovie = effectiveRequestType == RequestType.Movie
            val appendFields = if (seerrRepository != null) {
                "images,videos,reviews,watch/providers"
            } else if (isMovie) {
                "credits,images,videos,reviews,watch/providers,external_ids,keywords,release_dates"
            } else {
                "credits,images,videos,reviews,watch/providers,external_ids,keywords,content_ratings"
            }

            var reviews: List<TmdbReview> = emptyList()
            var images: TmdbImages? = null
            var videos: List<Video> = emptyList()
            var credits: Credits? = null
            var watchProviders: TmdbWatchProvidersResponse? = null
            var externalIds: ExternalIds? = null
            var overviewFallback: String? = null
            var taglineFallback: String? = null
            var posterPathFallback: String? = null
            var backdropPathFallback: String? = null
            var voteAverage: Double? = null
            var voteCount: Int? = null
            var collection: TmdbCollection? = null
            var tmdbKeywords: List<Keyword> = emptyList()
            var tmdbSeasons: List<Season> = emptyList()
            var mediaDetailsFallback: RequestMediaDetails? = null
            var hasDetails = false

            if (isMovie) {
                val detailsResult = tmdbRepository.getMovieDetails(effectiveTmdbId, appendFields)
                if (detailsResult is NetworkResult.Success) {
                    hasDetails = true
                    val m = detailsResult.data
                    reviews = m.reviews?.results ?: emptyList()
                    images = m.images
                    videos = m.videos?.results ?: emptyList()
                    credits = m.credits
                    watchProviders = m.watchProviders
                    externalIds = m.externalIds
                    tmdbKeywords = m.keywords?.allKeywords ?: emptyList()
                    overviewFallback = m.overview
                    taglineFallback = m.tagline
                    posterPathFallback = m.fullPosterPath
                    backdropPathFallback = m.fullBackdropPath
                    voteAverage = m.voteAverage
                    voteCount = m.voteCount
                    m.belongsToCollection?.id?.let { colId ->
                        collection = (tmdbRepository.getCollection(colId) as? NetworkResult.Success)?.data
                    }
                    mediaDetailsFallback = m.toSeerrMovieDetails()
                }
            } else {
                val detailsResult = tmdbRepository.getTvDetails(effectiveTmdbId, appendFields)
                if (detailsResult is NetworkResult.Success) {
                    hasDetails = true
                    val t = detailsResult.data
                    reviews = t.reviews?.results ?: emptyList()
                    images = t.images
                    videos = t.videos?.results ?: emptyList()
                    credits = t.credits
                    watchProviders = t.watchProviders
                    externalIds = t.externalIds
                    tmdbKeywords = t.keywords?.allKeywords ?: emptyList()
                    overviewFallback = t.overview
                    taglineFallback = t.tagline
                    posterPathFallback = t.fullPosterPath
                    backdropPathFallback = t.fullBackdropPath
                    voteAverage = t.voteAverage
                    voteCount = t.voteCount
                    if (seerrRepository == null && arrRepository == null && t.seasons.isNotEmpty()) {
                        tmdbSeasons = coroutineScope {
                            t.seasons.map { summary ->
                                async {
                                    if (summary.seasonNumber > 0) {
                                        val seasonRes = tmdbRepository.getTvSeasonDetails(effectiveTmdbId, summary.seasonNumber)
                                        (seasonRes as? NetworkResult.Success)?.data?.toSeason() ?: summary.toSeason()
                                    } else {
                                        summary.toSeason()
                                    }
                                }
                            }.awaitAll()
                        }
                    }
                    mediaDetailsFallback = t.toSeerrTvDetails(tmdbSeasons)
                }
            }

            emit(
                TmdbDetailsData(
                    reviews = reviews,
                    images = images,
                    videos = videos,
                    credits = credits,
                    watchProviders = watchProviders,
                    collection = collection,
                    externalIds = externalIds,
                    voteAverage = voteAverage,
                    voteCount = voteCount,
                    overviewFallback = overviewFallback,
                    taglineFallback = taglineFallback,
                    posterPathFallback = posterPathFallback,
                    backdropPathFallback = backdropPathFallback,
                    keywords = tmdbKeywords,
                    seasons = tmdbSeasons,
                    mediaDetailsFallback = mediaDetailsFallback,
                    hasDetails = hasDetails,
                ),
            )
        }.catch { emit(TmdbDetailsData()) }
    } else {
        flowOf(TmdbDetailsData())
    }

    private fun buildBazarrFlow(
        key: BazarrLookupKey?,
        bazarrRepository: BazarrInstanceRepository?,
    ): Flow<BazarrDetails> = if (bazarrRepository != null && key != null && key.isSeries) {
        flow {
            bazarrRepository.getEpisodes(key.mediaId)
            emitAll(
                bazarrRepository.episodes.map { epMap ->
                    val eps = epMap[key.mediaId] ?: emptyList()
                    BazarrDetails(episodes = eps)
                },
            )
        }.catch { emit(BazarrDetails()) }
    } else if (bazarrRepository != null && key != null) {
        bazarrRepository.movies
            .map { result ->
                val movies = (result as? NetworkResult.Success)?.data
                val details = movies?.find { it.serviceId == key.mediaId }
                BazarrDetails(details = details)
            }.catch { emit(BazarrDetails()) }
    } else {
        flowOf(BazarrDetails())
    }

    private fun buildUnifiedState(
        arrState: MediaDetailsUiState,
        seerrState: SeerrDetailsState,
        ratings: CombinedRatings?,
        activityTasks: List<QueueItem>,
        bazarr: BazarrDetails,
        tmdbData: TmdbDetailsData,
        arrRepository: ArrInstanceRepository? = null,
    ): UnifiedMediaDetailsUiState {
        if (arrState is MediaDetailsUiState.Loading) {
            return UnifiedMediaDetailsUiState.Loading
        }
        if (seerrState is SeerrDetailsState.Loading && arrState !is MediaDetailsUiState.Success) {
            return UnifiedMediaDetailsUiState.Loading
        }

        val isArrSuccess = arrState is MediaDetailsUiState.Success
        val isSeerrSuccess = seerrState is SeerrDetailsState.Success

        if (!isArrSuccess && !isSeerrSuccess && !tmdbData.hasDetails) {
            if (arrState is MediaDetailsUiState.Error && seerrState is SeerrDetailsState.Error) {
                return UnifiedMediaDetailsUiState.Error(arrState.message ?: seerrState.message)
            }
            if (arrState is MediaDetailsUiState.Error && seerrState !is SeerrDetailsState.Loading) {
                return UnifiedMediaDetailsUiState.Error(arrState.message)
            }
            if (seerrState is SeerrDetailsState.Error && arrState !is MediaDetailsUiState.Loading) {
                return UnifiedMediaDetailsUiState.Error(seerrState.message)
            }
            if (arrState is MediaDetailsUiState.Loading || seerrState is SeerrDetailsState.Loading) {
                return UnifiedMediaDetailsUiState.Loading
            }
            return UnifiedMediaDetailsUiState.Error("Media details not found")
        }

        val arrSuccess = arrState as? MediaDetailsUiState.Success
        val seerrSuccess = seerrState as? SeerrDetailsState.Success

        val arrSeries = arrSuccess?.item as? ArrSeries
        val arrSeasons = arrSeries?.seasons ?: emptyList()
        val arrEpisodes = arrSuccess?.episodes ?: emptyList()

        val seerrTv = seerrSuccess?.item as? TvDetails
        val seerrSeasons = (seerrTv?.seasons ?: emptyList()).ifEmpty { tmdbData.seasons }

        val allSeasonNumbers = buildSet {
            arrSeasons.forEach { add(it.seasonNumber) }
            seerrSeasons.forEach { add(it.seasonNumber) }
        }.sortedDescending()

        val arrSeasonMap = arrSeasons.associateBy { it.seasonNumber }
        val seerrSeasonMap = seerrSeasons.associateBy { it.seasonNumber }
        val arrEpMap = arrEpisodes.groupBy { it.seasonNumber }
        val seerrEpMap = seerrSeasons.associateBy({ it.seasonNumber }, { it.episodes })

        val targetInstanceId = arrRepository?.instance?.id
        val sonarrTasks =
            activityTasks.filterIsInstance<SonarrQueueItem>().filter { task ->
                targetInstanceId == null || task.instanceId == null || task.instanceId == targetInstanceId
            }

        val tasksByEpisodeId = HashMap<Long, SonarrQueueItem>()
        val tasksBySeriesSeason = HashMap<Pair<Long, Int>, SonarrQueueItem>()

        sonarrTasks.forEach { task ->
            val episodeIds = task.effectiveEpisodeIds.filter { it != 0L }
            episodeIds.forEach { epId ->
                tasksByEpisodeId[epId] = task
            }
            val seriesId = task.calcSeriesId
            if (seriesId != null && seriesId != 0L && episodeIds.isEmpty()) {
                task.seasons.forEach { seasonResource ->
                    tasksBySeriesSeason[seriesId to seasonResource.seasonNumber] = task
                }
                task.primarySeasonNumber?.let { seasonNum ->
                    tasksBySeriesSeason[seriesId to seasonNum] = task
                }
            }
        }

        val bazarrEpisodeMap = bazarr.episodes.associateBy { it.sonarrEpisodeId }
        val bazarrSeasonEpMap = bazarr.episodes.associateBy { it.season to it.episode }

        val combinedSeasons =
            allSeasonNumbers.mapNotNull { seasonNumber ->
                val arrSeason = arrSeasonMap[seasonNumber]
                val seerrSeason = seerrSeasonMap[seasonNumber]
                val seasonArrEps = arrEpMap[seasonNumber] ?: emptyList()
                val seasonSeerrEps = seerrEpMap[seasonNumber] ?: emptyList()

                val allEpNumbers = buildSet {
                    seasonArrEps.forEach { add(it.episodeNumber) }
                    seasonSeerrEps.forEach { add(it.episodeNumber) }
                }.sortedDescending()
                val seasonArrEpMap = seasonArrEps.associateBy { it.episodeNumber }
                val seasonSeerrEpMap = seasonSeerrEps.associateBy { it.episodeNumber }

                val seasonEpisodes =
                    allEpNumbers.map { epNum ->
                        val arrEp = seasonArrEpMap[epNum]
                        val seerrEp = seasonSeerrEpMap[epNum]
                        val bazarrEp = arrEp?.let { bazarrEpisodeMap[it.id] } ?: bazarrSeasonEpMap[seasonNumber to epNum]

                        val queueItem =
                            arrEp?.let { ep ->
                                tasksByEpisodeId[ep.id]
                                    ?: tasksBySeriesSeason[ep.seriesId to ep.seasonNumber]
                            }

                        EpisodeWrapper(
                            arrEpisode = arrEp,
                            seerrEpisode = seerrEp,
                            bazarrEpisode = bazarrEp,
                            isActive = queueItem != null,
                            activityProgress = queueItem?.progressLabel,
                        )
                    }

                if (arrSeason == null && seerrSeason == null && seasonEpisodes.isEmpty()) {
                    null
                } else {
                    SeasonWrapper(
                        seasonNumber = seasonNumber,
                        arrSeason = arrSeason,
                        seerrSeason = seerrSeason,
                        episodes = seasonEpisodes,
                    )
                }
            }

        val combinedEpisodes = combinedSeasons.flatMap { it.episodes }

        val targetItem = arrSuccess?.item
        val targetId = targetItem?.id
        val mediaQueueItems =
            if (targetId != null && targetId > 0) {
                val targetType =
                    arrRepository?.instance?.type
                        ?: (targetItem as? ArrMovie)?.let { InstanceType.Radarr }
                        ?: (targetItem as? ArrSeries)?.let { InstanceType.Sonarr }
                        ?: (targetItem as? Arrtist)?.let { InstanceType.Lidarr }
                        ?: (targetItem as? Author)?.let { InstanceType.Bookshelf }
                        ?: (targetItem as? Audiobook)?.let { InstanceType.Listenarr }
                activityTasks.filter { task ->
                    val isMatchingInstance = targetInstanceId == null || task.instanceId == null || task.instanceId == targetInstanceId
                    val isMatchingType = task.instanceType == null || task.instanceType == targetType
                    val isMatchingMedia = when (task) {
                        is RadarrQueueItem -> task.movieId == targetId
                        is SonarrQueueItem -> task.seriesId == targetId
                        is LidarrQueueItem -> task.artistId == targetId
                        is ReadarrQueueItem -> task.authorId == targetId
                        is ListenarrQueueItem -> task.audiobookId == targetId
                        else -> false
                    }
                    isMatchingInstance && isMatchingType && isMatchingMedia
                }.groupByTask()
            } else {
                emptyList()
            }

        return UnifiedMediaDetailsUiState.Success(
            arrMedia = arrSuccess?.item,
            seerrMedia = seerrSuccess?.item,
            bazarrMedia = bazarr,
            rtRatings = seerrSuccess?.rtRatings ?: ratings?.rt,
            imdbRatings = seerrSuccess?.imdbRatings ?: ratings?.imdb,
            seasons = combinedSeasons,
            episodes = combinedEpisodes,
            albums = arrSuccess?.albums ?: emptyList(),
            tracks = arrSuccess?.tracks ?: emptyMap(),
            trackFiles = arrSuccess?.trackFiles ?: emptyMap(),
            bookSeries = arrSuccess?.bookSeries ?: emptyList(),
            bookFiles = arrSuccess?.bookFiles ?: emptyList(),
            books = arrSuccess?.books ?: emptyList(),
            extraFiles = arrSuccess?.extraFiles ?: emptyList(),
            isMonitored = arrSuccess?.item?.monitored ?: false,
            queueItems = mediaQueueItems,
            keywords = (seerrSuccess?.item?.keywords ?: emptyList()).ifEmpty { tmdbData.keywords },
            tmdbReviews = tmdbData.reviews,
            tmdbImages = tmdbData.images,
            tmdbVideos = tmdbData.videos,
            tmdbCredits = tmdbData.credits,
            tmdbWatchProviders = tmdbData.watchProviders,
            tmdbCollection = tmdbData.collection,
            tmdbExternalIds = tmdbData.externalIds,
            tmdbMediaDetails = tmdbData.mediaDetailsFallback,
            tmdbVoteAverage = tmdbData.voteAverage,
            tmdbVoteCount = tmdbData.voteCount,
            tmdbOverviewFallback = tmdbData.overviewFallback,
            tmdbTaglineFallback = tmdbData.taglineFallback,
            tmdbPosterPathFallback = tmdbData.posterPathFallback,
            tmdbBackdropPathFallback = tmdbData.backdropPathFallback,
            arrCredits = arrSuccess?.credits,
            isPersonDetailsAvailable = isSeerrSuccess || (seerrState is SeerrDetailsState.Loading) || tmdbData.hasDetails || (tmdbData.credits != null),
        )
    }

    private fun getSeerrAndRatingsFlow(
        targetTmdbId: Long?,
        targetRequestType: RequestType?,
        seerrRepository: SeerrInstanceRepository?,
    ): Flow<Pair<SeerrDetailsState, CombinedRatings?>> {
        if (seerrRepository == null || targetTmdbId == null || targetRequestType == null) {
            return flowOf(SeerrDetailsState.Initial to null)
        }

        val seerrFlow = getSeerrMediaDetailsUseCase(targetTmdbId, targetRequestType, seerrRepository)

        val ratingsFlow: Flow<CombinedRatings?> =
            if (targetRequestType == RequestType.Movie) {
                getSeerrMovieRatingsUseCase(targetTmdbId)
            } else if (targetRequestType == RequestType.Tv) {
                getSeerrTvRatingsUseCase(targetTmdbId).map { rtRating ->
                    rtRating?.let { CombinedRatings(rt = it, imdb = null) }
                }
            } else {
                flowOf(null)
            }

        return combine(seerrFlow, ratingsFlow) { seerrState, ratings ->
            seerrState to ratings
        }
    }

    private fun repositoryLookupFlow(
        repository: ArrInstanceRepository,
        query: String,
        targetTmdbId: Long? = null,
        targetTvdbId: Long? = null,
    ): Flow<MediaDetailsUiState> = flow {
        emit(MediaDetailsUiState.Loading)
        when (val result = repository.directLookup(query)) {
            is NetworkResult.Success -> {
                val item =
                    result.data.firstOrNull { media ->
                        when (media) {
                            is ArrSeries -> {
                                (targetTvdbId != null && targetTvdbId > 0 && media.tvdbId == targetTvdbId) ||
                                    (targetTmdbId != null && targetTmdbId > 0 && media.tmdbId == targetTmdbId)
                            }
                            is ArrMovie -> {
                                targetTmdbId != null && targetTmdbId > 0 && media.tmdbId == targetTmdbId
                            }
                            else -> false
                        }
                    } ?: if (targetTmdbId == null && targetTvdbId == null) result.data.firstOrNull() else null

                if (item?.id != null && item.id != 0L) {
                    emitAll(getMediaDetailsUseCase(item.id!!, repository.instance.id))
                } else if (item != null) {
                    emit(MediaDetailsUiState.Success(item = item))
                } else {
                    emit(MediaDetailsUiState.Initial)
                }
            }
            is NetworkResult.Error -> emit(MediaDetailsUiState.Error(result.message))
            is NetworkResult.Loading -> emit(MediaDetailsUiState.Loading)
        }
    }
}
