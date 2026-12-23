package com.dnfapps.arrmatey.tmdb.repository

import com.dnfapps.arrmatey.model.OperationStatus
import com.dnfapps.arrmatey.seerr.api.model.Credits
import com.dnfapps.arrmatey.seerr.api.model.ExternalIds
import com.dnfapps.arrmatey.seerr.api.model.Genre
import com.dnfapps.arrmatey.seerr.api.model.Video
import com.dnfapps.arrmatey.tmdb.api.client.TmdbClient
import com.dnfapps.arrmatey.tmdb.api.model.TmdbCollection
import com.dnfapps.arrmatey.tmdb.api.model.TmdbDiscoverResponse
import com.dnfapps.arrmatey.tmdb.api.model.TmdbImages
import com.dnfapps.arrmatey.tmdb.api.model.TmdbMovieDetails
import com.dnfapps.arrmatey.tmdb.api.model.TmdbPersonCredits
import com.dnfapps.arrmatey.tmdb.api.model.TmdbPersonDetails
import com.dnfapps.arrmatey.tmdb.api.model.TmdbReview
import com.dnfapps.arrmatey.tmdb.api.model.TmdbSeasonDetails
import com.dnfapps.arrmatey.tmdb.api.model.TmdbTvDetails
import com.dnfapps.arrmatey.tmdb.api.model.TmdbWatchProvidersResponse
import com.dnfapps.networking.NetworkResult
import com.dnfapps.networking.onError
import com.dnfapps.networking.onSuccess
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

interface TmdbRepository {
    fun testConnection(apiKey: String? = null): Flow<OperationStatus>

    suspend fun getMovieDetails(movieId: Long, appendToResponse: String? = null): NetworkResult<TmdbMovieDetails>

    suspend fun getTvDetails(tvId: Long, appendToResponse: String? = null): NetworkResult<TmdbTvDetails>

    suspend fun getCredits(tmdbId: Long, isMovie: Boolean): NetworkResult<Credits>

    suspend fun getReviews(tmdbId: Long, isMovie: Boolean): NetworkResult<List<TmdbReview>>

    suspend fun getImages(tmdbId: Long, isMovie: Boolean): NetworkResult<TmdbImages>

    suspend fun getVideos(tmdbId: Long, isMovie: Boolean): NetworkResult<List<Video>>

    suspend fun getWatchProviders(tmdbId: Long, isMovie: Boolean): NetworkResult<TmdbWatchProvidersResponse>

    suspend fun getCollection(collectionId: Long): NetworkResult<TmdbCollection>

    suspend fun getExternalIds(tmdbId: Long, isMovie: Boolean): NetworkResult<ExternalIds>

    suspend fun getTrending(page: Int = 1): NetworkResult<TmdbDiscoverResponse>

    suspend fun getDiscoverMovies(page: Int = 1): NetworkResult<TmdbDiscoverResponse>

    suspend fun getDiscoverTv(page: Int = 1): NetworkResult<TmdbDiscoverResponse>

    suspend fun getUpcomingMovies(page: Int = 1): NetworkResult<TmdbDiscoverResponse>

    suspend fun getUpcomingTv(page: Int = 1): NetworkResult<TmdbDiscoverResponse>

    suspend fun searchMulti(query: String, page: Int = 1): NetworkResult<TmdbDiscoverResponse>

    suspend fun getMovieGenres(): NetworkResult<List<Genre>>

    suspend fun getTvGenres(): NetworkResult<List<Genre>>

    suspend fun getRecommendations(tmdbId: Long, isMovie: Boolean, page: Int = 1): NetworkResult<TmdbDiscoverResponse>

    suspend fun getSimilar(tmdbId: Long, isMovie: Boolean, page: Int = 1): NetworkResult<TmdbDiscoverResponse>

    suspend fun getPersonDetails(personId: Long): NetworkResult<TmdbPersonDetails>

    suspend fun getPersonCredits(personId: Long): NetworkResult<TmdbPersonCredits>

    suspend fun getTvSeasonDetails(tvId: Long, seasonNumber: Int): NetworkResult<TmdbSeasonDetails>
}

class TmdbRepositoryImpl(
    private val client: TmdbClient,
) : TmdbRepository {
    private val cacheMutex = Mutex()
    private var cachedMovieGenres: List<Genre>? = null
    private var cachedTvGenres: List<Genre>? = null
    private val cachedCollections = mutableMapOf<Long, TmdbCollection>()

    override fun testConnection(apiKey: String?): Flow<OperationStatus> = flow {
        emit(OperationStatus.InProgress)
        client.testConnection(apiKey)
            .onSuccess { emit(OperationStatus.Success()) }
            .onError { _, message, _ -> emit(OperationStatus.Error(message = message ?: "Connection failed")) }
    }

    override suspend fun getMovieDetails(movieId: Long, appendToResponse: String?): NetworkResult<TmdbMovieDetails> {
        return client.getMovieDetails(movieId, appendToResponse)
    }

    override suspend fun getTvDetails(tvId: Long, appendToResponse: String?): NetworkResult<TmdbTvDetails> {
        return client.getTvDetails(tvId, appendToResponse)
    }

    override suspend fun getCredits(tmdbId: Long, isMovie: Boolean): NetworkResult<Credits> {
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

    override suspend fun getVideos(tmdbId: Long, isMovie: Boolean): NetworkResult<List<Video>> {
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
        cacheMutex.withLock { cachedCollections[collectionId] }?.let {
            return NetworkResult.Success(it)
        }
        val result = client.getCollection(collectionId)
        if (result is NetworkResult.Success) {
            cacheMutex.withLock {
                if (cachedCollections.size >= 50) {
                    cachedCollections.keys.firstOrNull()?.let { cachedCollections.remove(it) }
                }
                cachedCollections[collectionId] = result.data
            }
        }
        return result
    }

    override suspend fun getExternalIds(tmdbId: Long, isMovie: Boolean): NetworkResult<ExternalIds> {
        return if (isMovie) client.getMovieExternalIds(tmdbId) else client.getTvExternalIds(tmdbId)
    }

    override suspend fun getTrending(page: Int): NetworkResult<TmdbDiscoverResponse> {
        return client.getTrending(page)
    }

    override suspend fun getDiscoverMovies(page: Int): NetworkResult<TmdbDiscoverResponse> {
        return client.getPopularMovies(page)
    }

    override suspend fun getDiscoverTv(page: Int): NetworkResult<TmdbDiscoverResponse> {
        return client.getPopularTv(page)
    }

    override suspend fun getUpcomingMovies(page: Int): NetworkResult<TmdbDiscoverResponse> {
        return client.getUpcomingMovies(page)
    }

    override suspend fun getUpcomingTv(page: Int): NetworkResult<TmdbDiscoverResponse> {
        return client.getUpcomingTv(page)
    }

    override suspend fun searchMulti(query: String, page: Int): NetworkResult<TmdbDiscoverResponse> {
        return client.searchMulti(query, page)
    }

    override suspend fun getMovieGenres(): NetworkResult<List<Genre>> {
        cacheMutex.withLock { cachedMovieGenres }?.let {
            return NetworkResult.Success(it)
        }
        val result = client.getMovieGenres()
        if (result is NetworkResult.Success && result.data.isNotEmpty()) {
            cacheMutex.withLock { cachedMovieGenres = result.data }
        }
        return result
    }

    override suspend fun getTvGenres(): NetworkResult<List<Genre>> {
        cacheMutex.withLock { cachedTvGenres }?.let {
            return NetworkResult.Success(it)
        }
        val result = client.getTvGenres()
        if (result is NetworkResult.Success && result.data.isNotEmpty()) {
            cacheMutex.withLock { cachedTvGenres = result.data }
        }
        return result
    }

    override suspend fun getRecommendations(tmdbId: Long, isMovie: Boolean, page: Int): NetworkResult<TmdbDiscoverResponse> {
        return if (isMovie) {
            client.getMovieRecommendations(tmdbId, page)
        } else {
            client.getTvRecommendations(tmdbId, page)
        }
    }

    override suspend fun getSimilar(tmdbId: Long, isMovie: Boolean, page: Int): NetworkResult<TmdbDiscoverResponse> {
        return if (isMovie) {
            client.getMovieSimilar(tmdbId, page)
        } else {
            client.getTvSimilar(tmdbId, page)
        }
    }

    override suspend fun getPersonDetails(personId: Long): NetworkResult<TmdbPersonDetails> {
        return client.getPersonDetails(personId)
    }

    override suspend fun getPersonCredits(personId: Long): NetworkResult<TmdbPersonCredits> {
        return client.getPersonCredits(personId)
    }

    override suspend fun getTvSeasonDetails(tvId: Long, seasonNumber: Int): NetworkResult<TmdbSeasonDetails> {
        return client.getTvSeasonDetails(tvId, seasonNumber)
    }
}
