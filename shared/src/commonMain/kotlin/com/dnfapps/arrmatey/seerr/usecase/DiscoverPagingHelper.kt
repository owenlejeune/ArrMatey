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
import com.dnfapps.arrmatey.tmdb.api.model.TmdbDiscoverResponse
import com.dnfapps.networking.NetworkResult
import kotlinx.coroutines.CoroutineScope

internal fun discoverPagingController(
    scope: CoroutineScope,
    seerrSource: PagingSource<DiscoverResult>?,
    fallbackMediaType: RequestType = RequestType.Movie,
    tmdbFetcher: suspend (page: Int) -> NetworkResult<TmdbDiscoverResponse>,
): PagingController<DiscoverResult> = PagingController(
    scope = scope,
    keySelector = { "${it.mediaType.name}_${it.id}" },
) {
    seerrSource ?: tmdbPagingSource(fallbackMediaType, tmdbFetcher)
}

internal fun relatedMediaPagingController(
    scope: CoroutineScope,
    repository: SeerrInstanceRepository?,
    mediaType: RequestType,
    seerrMoviePaging: (SeerrInstanceRepository) -> PagingSource<DiscoverResult>,
    seerrTvPaging: (SeerrInstanceRepository) -> PagingSource<DiscoverResult>,
    tmdbFetcher: suspend (page: Int, isMovie: Boolean) -> NetworkResult<TmdbDiscoverResponse>,
): PagingController<DiscoverResult> = PagingController(
    scope = scope,
    keySelector = { "${it.mediaType.name}_${it.id}" },
) {
    when (mediaType) {
        RequestType.Movie, RequestType.Tv -> {
            val isMovie = mediaType == RequestType.Movie
            if (repository != null) {
                if (isMovie) seerrMoviePaging(repository) else seerrTvPaging(repository)
            } else {
                tmdbPagingSource(mediaType) { page -> tmdbFetcher(page, isMovie) }
            }
        }
        RequestType.Person -> BasePagingSource(
            fetcher = { NetworkResult.Success(DiscoverResponse(1, 1, 0, emptyList())) },
            processor = { PageResult(emptyList(), 0, false) },
        )
    }
}
