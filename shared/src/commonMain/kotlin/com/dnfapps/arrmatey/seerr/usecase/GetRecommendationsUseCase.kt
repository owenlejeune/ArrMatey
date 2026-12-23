package com.dnfapps.arrmatey.seerr.usecase

import com.dnfapps.arrmatey.client.paging.BasePagingSource
import com.dnfapps.arrmatey.client.paging.PageResult
import com.dnfapps.arrmatey.client.paging.PagingController
import com.dnfapps.arrmatey.client.paging.PagingSource
import com.dnfapps.arrmatey.discover.mapper.tmdbPagingSource
import com.dnfapps.arrmatey.instances.repository.SeerrInstanceRepository
import com.dnfapps.arrmatey.seerr.api.model.DiscoverResponse
import com.dnfapps.arrmatey.seerr.api.model.DiscoverResult
import com.dnfapps.arrmatey.seerr.api.model.RequestType
import com.dnfapps.arrmatey.tmdb.repository.TmdbRepository
import com.dnfapps.networking.NetworkResult
import kotlinx.coroutines.CoroutineScope

class GetRecommendationsUseCase {
    fun createPagingController(
        repository: SeerrInstanceRepository?,
        tmdbRepository: TmdbRepository,
        mediaType: RequestType,
        mediaId: Long,
        scope: CoroutineScope,
    ): PagingController<DiscoverResult> = PagingController(
        scope = scope,
        keySelector = { "${it.mediaType.name}_${it.id}" },
    ) {
        if (mediaType == RequestType.Movie || mediaType == RequestType.Tv) {
            if (repository != null) {
                when (mediaType) {
                    RequestType.Movie -> repository.getMovieRecommendationsPaging(mediaId)
                    RequestType.Tv -> repository.getTvRecommendationsPaging(mediaId)
                    else -> emptyPagingSource()
                }
            } else {
                tmdbPagingSource(mediaType) { page ->
                    tmdbRepository.getRecommendations(mediaId, mediaType == RequestType.Movie, page)
                }
            }
        } else {
            emptyPagingSource()
        }
    }

    private fun emptyPagingSource(): PagingSource<DiscoverResult> = BasePagingSource(
        fetcher = { NetworkResult.Success(DiscoverResponse(1, 1, 0, emptyList())) },
        processor = { PageResult(emptyList(), 0, false) },
    )
}
