package com.dnfapps.arrmatey.seerr.usecase

import com.dnfapps.arrmatey.client.paging.PagingController
import com.dnfapps.arrmatey.instances.repository.SeerrInstanceRepository
import com.dnfapps.arrmatey.seerr.api.model.DiscoverResult
import com.dnfapps.arrmatey.seerr.api.model.RequestType
import com.dnfapps.arrmatey.tmdb.repository.TmdbRepository
import kotlinx.coroutines.CoroutineScope

class GetDiscoverMoviesUseCase {
    fun createPagingController(
        repository: SeerrInstanceRepository?,
        tmdbRepository: TmdbRepository,
        scope: CoroutineScope,
    ): PagingController<DiscoverResult> = discoverPagingController(
        scope = scope,
        seerrSource = repository?.getDiscoverMoviesPaging(),
        fallbackMediaType = RequestType.Movie,
        tmdbFetcher = { page -> tmdbRepository.getDiscoverMovies(page) },
    )
}
