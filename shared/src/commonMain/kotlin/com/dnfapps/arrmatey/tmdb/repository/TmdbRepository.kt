package com.dnfapps.arrmatey.tmdb.repository

import com.dnfapps.arrmatey.model.OperationStatus
import com.dnfapps.arrmatey.tmdb.api.client.TmdbClient
import com.dnfapps.arrmatey.tmdb.api.model.TmdbCollection
import com.dnfapps.arrmatey.tmdb.api.model.TmdbCredits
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
}

class TmdbRepositoryImpl(
    private val client: TmdbClient,
) : TmdbRepository {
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
}
