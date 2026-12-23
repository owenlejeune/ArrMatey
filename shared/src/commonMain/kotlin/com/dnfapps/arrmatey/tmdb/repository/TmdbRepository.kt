package com.dnfapps.arrmatey.tmdb.repository

import com.dnfapps.arrmatey.client.paging.BasePagingSource
import com.dnfapps.arrmatey.client.paging.PageResult
import com.dnfapps.arrmatey.client.paging.PagingSource
import com.dnfapps.arrmatey.model.OperationStatus
import com.dnfapps.arrmatey.seerr.api.model.DiscoverResponse
import com.dnfapps.arrmatey.seerr.api.model.DiscoverResult
import com.dnfapps.arrmatey.seerr.api.model.Genre
import com.dnfapps.arrmatey.seerr.api.model.RequestType
import com.dnfapps.arrmatey.tmdb.api.client.TmdbClient
import com.dnfapps.arrmatey.tmdb.api.model.TmdbCollection
import com.dnfapps.arrmatey.tmdb.api.model.TmdbCredits
import com.dnfapps.arrmatey.tmdb.api.model.TmdbDiscoverResponse
import com.dnfapps.arrmatey.tmdb.api.model.TmdbExternalIds
import com.dnfapps.arrmatey.tmdb.api.model.TmdbImages
import com.dnfapps.arrmatey.tmdb.api.model.TmdbMovieDetails
import com.dnfapps.arrmatey.tmdb.api.model.TmdbReview
import com.dnfapps.arrmatey.tmdb.api.model.TmdbTvDetails
import com.dnfapps.arrmatey.tmdb.api.model.TmdbVideo
import com.dnfapps.arrmatey.tmdb.api.model.TmdbWatchProvidersResponse
import com.dnfapps.networking.NetworkResult
import com.dnfapps.networking.onError
import com.dnfapps.networking.onSuccess
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

interface TmdbRepository {
    fun testConnection(apiKey: String? = null): Flow<OperationStatus>

    suspend fun getMovieDetails(movieId: Long): NetworkResult<TmdbMovieDetails>

    suspend fun getTvDetails(tvId: Long): NetworkResult<TmdbTvDetails>

    suspend fun getCredits(tmdbId: Long, isMovie: Boolean): NetworkResult<TmdbCredits>

    suspend fun getReviews(tmdbId: Long, isMovie: Boolean): NetworkResult<List<TmdbReview>>

    suspend fun getImages(tmdbId: Long, isMovie: Boolean): NetworkResult<TmdbImages>

    suspend fun getVideos(tmdbId: Long, isMovie: Boolean): NetworkResult<List<TmdbVideo>>

    suspend fun getWatchProviders(tmdbId: Long, isMovie: Boolean): NetworkResult<TmdbWatchProvidersResponse>

    suspend fun getCollection(collectionId: Long): NetworkResult<TmdbCollection>

    suspend fun getExternalIds(tmdbId: Long, isMovie: Boolean): NetworkResult<TmdbExternalIds>

    suspend fun getTrending(page: Int = 1): NetworkResult<DiscoverResponse>

    suspend fun getDiscoverMovies(page: Int = 1): NetworkResult<DiscoverResponse>

    suspend fun getDiscoverTv(page: Int = 1): NetworkResult<DiscoverResponse>

    suspend fun getUpcomingMovies(page: Int = 1): NetworkResult<DiscoverResponse>

    suspend fun getUpcomingTv(page: Int = 1): NetworkResult<DiscoverResponse>

    suspend fun searchMulti(query: String, page: Int = 1): NetworkResult<DiscoverResponse>

    suspend fun getMovieGenres(): NetworkResult<List<Genre>>

    suspend fun getTvGenres(): NetworkResult<List<Genre>>

    suspend fun getRecommendations(tmdbId: Long, requestType: RequestType, page: Int = 1): NetworkResult<DiscoverResponse>

    suspend fun getSimilar(tmdbId: Long, requestType: RequestType, page: Int = 1): NetworkResult<DiscoverResponse>

    fun getTrendingPaging(): PagingSource<DiscoverResult>

    fun getDiscoverMoviesPaging(): PagingSource<DiscoverResult>

    fun getDiscoverTvPaging(): PagingSource<DiscoverResult>

    fun getUpcomingMoviesPaging(): PagingSource<DiscoverResult>

    fun getUpcomingTvPaging(): PagingSource<DiscoverResult>

    fun searchPaging(query: String): PagingSource<DiscoverResult>

    fun getRecommendationsPaging(tmdbId: Long, requestType: RequestType): PagingSource<DiscoverResult>

    fun getSimilarPaging(tmdbId: Long, requestType: RequestType): PagingSource<DiscoverResult>
}

class TmdbRepositoryImpl(
    private val client: TmdbClient,
) : TmdbRepository {
    private fun mapDiscoverResponse(result: NetworkResult<TmdbDiscoverResponse>, fallbackType: RequestType = RequestType.Movie): NetworkResult<DiscoverResponse> {
        return when (result) {
            is NetworkResult.Success -> NetworkResult.Success(
                DiscoverResponse(
                    page = result.data.page,
                    totalPages = result.data.totalPages,
                    totalResults = result.data.totalResults,
                    results = result.data.results.map { it.toDiscoverResult(fallbackType) },
                )
            )
            is NetworkResult.Error -> result
            is NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    override fun testConnection(apiKey: String?): Flow<OperationStatus> = flow {
        emit(OperationStatus.InProgress)
        client.testConnection(apiKey)
            .onSuccess { emit(OperationStatus.Success()) }
            .onError { _, message, _ -> emit(OperationStatus.Error(message = message ?: "Connection failed")) }
    }

    override suspend fun getMovieDetails(movieId: Long): NetworkResult<TmdbMovieDetails> {
        return client.getMovieDetails(movieId)
    }

    override suspend fun getTvDetails(tvId: Long): NetworkResult<TmdbTvDetails> {
        return client.getTvDetails(tvId)
    }

    override suspend fun getCredits(tmdbId: Long, isMovie: Boolean): NetworkResult<TmdbCredits> {
        return if (isMovie) client.getMovieCredits(tmdbId) else client.getTvCredits(tmdbId)
    }

    override suspend fun getReviews(tmdbId: Long, isMovie: Boolean): NetworkResult<List<TmdbReview>> {
        val result = if (isMovie) {
            client.getMovieReviews(tmdbId)
        } else {
            client.getTvReviews(tmdbId)
        }
        return when (result) {
            is NetworkResult.Success -> NetworkResult.Success(result.data.results)
            is NetworkResult.Error -> result
            is NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    override suspend fun getImages(tmdbId: Long, isMovie: Boolean): NetworkResult<TmdbImages> {
        return if (isMovie) client.getMovieImages(tmdbId) else client.getTvImages(tmdbId)
    }

    override suspend fun getVideos(tmdbId: Long, isMovie: Boolean): NetworkResult<List<TmdbVideo>> {
        val result = if (isMovie) {
            client.getMovieVideos(tmdbId)
        } else {
            client.getTvVideos(tmdbId)
        }
        return when (result) {
            is NetworkResult.Success -> NetworkResult.Success(result.data.results)
            is NetworkResult.Error -> result
            is NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    override suspend fun getWatchProviders(tmdbId: Long, isMovie: Boolean): NetworkResult<TmdbWatchProvidersResponse> {
        return if (isMovie) client.getMovieWatchProviders(tmdbId) else client.getTvWatchProviders(tmdbId)
    }

    override suspend fun getCollection(collectionId: Long): NetworkResult<TmdbCollection> {
        return client.getCollection(collectionId)
    }

    override suspend fun getExternalIds(tmdbId: Long, isMovie: Boolean): NetworkResult<TmdbExternalIds> {
        return if (isMovie) client.getMovieExternalIds(tmdbId) else client.getTvExternalIds(tmdbId)
    }

    override suspend fun getTrending(page: Int): NetworkResult<DiscoverResponse> {
        return mapDiscoverResponse(client.getTrending(page))
    }

    override suspend fun getDiscoverMovies(page: Int): NetworkResult<DiscoverResponse> {
        return mapDiscoverResponse(client.getPopularMovies(page), RequestType.Movie)
    }

    override suspend fun getDiscoverTv(page: Int): NetworkResult<DiscoverResponse> {
        return mapDiscoverResponse(client.getPopularTv(page), RequestType.Tv)
    }

    override suspend fun getUpcomingMovies(page: Int): NetworkResult<DiscoverResponse> {
        return mapDiscoverResponse(client.getUpcomingMovies(page), RequestType.Movie)
    }

    override suspend fun getUpcomingTv(page: Int): NetworkResult<DiscoverResponse> {
        return mapDiscoverResponse(client.getUpcomingTv(page), RequestType.Tv)
    }

    override suspend fun searchMulti(query: String, page: Int): NetworkResult<DiscoverResponse> {
        return mapDiscoverResponse(client.searchMulti(query, page))
    }

    override suspend fun getMovieGenres(): NetworkResult<List<Genre>> {
        val result = client.getMovieGenres()
        return when (result) {
            is NetworkResult.Success -> NetworkResult.Success(result.data.map { Genre(it.id, it.name) })
            is NetworkResult.Error -> result
            is NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    override suspend fun getTvGenres(): NetworkResult<List<Genre>> {
        val result = client.getTvGenres()
        return when (result) {
            is NetworkResult.Success -> NetworkResult.Success(result.data.map { Genre(it.id, it.name) })
            is NetworkResult.Error -> result
            is NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    override suspend fun getRecommendations(tmdbId: Long, requestType: RequestType, page: Int): NetworkResult<DiscoverResponse> {
        val res = if (requestType == RequestType.Movie) {
            client.getMovieRecommendations(tmdbId, page)
        } else {
            client.getTvRecommendations(tmdbId, page)
        }
        return mapDiscoverResponse(res, requestType)
    }

    override suspend fun getSimilar(tmdbId: Long, requestType: RequestType, page: Int): NetworkResult<DiscoverResponse> {
        val res = if (requestType == RequestType.Movie) {
            client.getMovieSimilar(tmdbId, page)
        } else {
            client.getTvSimilar(tmdbId, page)
        }
        return mapDiscoverResponse(res, requestType)
    }

    override fun getTrendingPaging(): PagingSource<DiscoverResult> = BasePagingSource(
        fetcher = { page -> getTrending(page) },
        processor = { response ->
            PageResult(
                items = response.results,
                totalItemCount = response.totalResults,
                hasNextPage = response.page < response.totalPages,
            )
        },
    )

    override fun getDiscoverMoviesPaging(): PagingSource<DiscoverResult> = BasePagingSource(
        fetcher = { page -> getDiscoverMovies(page) },
        processor = { response ->
            PageResult(
                items = response.results,
                totalItemCount = response.totalResults,
                hasNextPage = response.page < response.totalPages,
            )
        },
    )

    override fun getDiscoverTvPaging(): PagingSource<DiscoverResult> = BasePagingSource(
        fetcher = { page -> getDiscoverTv(page) },
        processor = { response ->
            PageResult(
                items = response.results,
                totalItemCount = response.totalResults,
                hasNextPage = response.page < response.totalPages,
            )
        },
    )

    override fun getUpcomingMoviesPaging(): PagingSource<DiscoverResult> = BasePagingSource(
        fetcher = { page -> getUpcomingMovies(page) },
        processor = { response ->
            PageResult(
                items = response.results,
                totalItemCount = response.totalResults,
                hasNextPage = response.page < response.totalPages,
            )
        },
    )

    override fun getUpcomingTvPaging(): PagingSource<DiscoverResult> = BasePagingSource(
        fetcher = { page -> getUpcomingTv(page) },
        processor = { response ->
            PageResult(
                items = response.results,
                totalItemCount = response.totalResults,
                hasNextPage = response.page < response.totalPages,
            )
        },
    )

    override fun searchPaging(query: String): PagingSource<DiscoverResult> = BasePagingSource(
        fetcher = { page -> searchMulti(query, page) },
        processor = { response ->
            PageResult(
                items = response.results,
                totalItemCount = response.totalResults,
                hasNextPage = response.page < response.totalPages,
            )
        },
    )

    override fun getRecommendationsPaging(tmdbId: Long, requestType: RequestType): PagingSource<DiscoverResult> = BasePagingSource(
        fetcher = { page -> getRecommendations(tmdbId, requestType, page) },
        processor = { response ->
            PageResult(
                items = response.results,
                totalItemCount = response.totalResults,
                hasNextPage = response.page < response.totalPages,
            )
        },
    )

    override fun getSimilarPaging(tmdbId: Long, requestType: RequestType): PagingSource<DiscoverResult> = BasePagingSource(
        fetcher = { page -> getSimilar(tmdbId, requestType, page) },
        processor = { response ->
            PageResult(
                items = response.results,
                totalItemCount = response.totalResults,
                hasNextPage = response.page < response.totalPages,
            )
        },
    )
}
