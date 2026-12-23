package com.dnfapps.arrmatey.seerr.usecase

import com.dnfapps.arrmatey.client.paging.PagingController
import com.dnfapps.arrmatey.instances.repository.SeerrInstanceRepository
import com.dnfapps.arrmatey.seerr.api.model.DiscoverResult
import com.dnfapps.arrmatey.tmdb.repository.TmdbRepository
import kotlinx.coroutines.CoroutineScope

class GetTrendingUseCase {
    fun createPagingController(
        repository: SeerrInstanceRepository?,
        tmdbRepository: TmdbRepository,
        scope: CoroutineScope,
    ): PagingController<DiscoverResult> = discoverPagingController(
        scope = scope,
        seerrSource = repository?.getTrendingPaging(),
        tmdbFetcher = { page -> tmdbRepository.getTrending(page) },
    )
}
