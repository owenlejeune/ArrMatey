package com.dnfapps.arrmatey.seerr.usecase

import com.dnfapps.arrmatey.client.paging.PagingController
import com.dnfapps.arrmatey.instances.repository.SeerrInstanceRepository
import com.dnfapps.arrmatey.seerr.api.model.DiscoverResult
import com.dnfapps.arrmatey.seerr.api.model.RequestType
import com.dnfapps.arrmatey.tmdb.repository.TmdbRepository
import kotlinx.coroutines.CoroutineScope

class GetRecommendationsUseCase {
    fun createPagingController(
        repository: SeerrInstanceRepository?,
        tmdbRepository: TmdbRepository,
        mediaType: RequestType,
        mediaId: Long,
        scope: CoroutineScope,
    ): PagingController<DiscoverResult> = relatedMediaPagingController(
        scope = scope,
        repository = repository,
        mediaType = mediaType,
        seerrMoviePaging = { it.getMovieRecommendationsPaging(mediaId) },
        seerrTvPaging = { it.getTvRecommendationsPaging(mediaId) },
        tmdbFetcher = { page, isMovie -> tmdbRepository.getRecommendations(mediaId, isMovie, page) },
    )
}
