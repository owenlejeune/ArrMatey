package com.dnfapps.arrmatey.tmdb.api.client

import com.dnfapps.arrmatey.arr.api.client.HttpClientFactory
import com.dnfapps.arrmatey.datastore.PreferencesStore
import com.dnfapps.arrmatey.tmdb.api.model.TmdbCollection
import com.dnfapps.arrmatey.tmdb.api.model.TmdbCredits
import com.dnfapps.arrmatey.tmdb.api.model.TmdbExternalIds
import com.dnfapps.arrmatey.tmdb.api.model.TmdbImages
import com.dnfapps.arrmatey.tmdb.api.model.TmdbMovieDetails
import com.dnfapps.arrmatey.tmdb.api.model.TmdbReviewsResponse
import com.dnfapps.arrmatey.tmdb.api.model.TmdbTvDetails
import com.dnfapps.arrmatey.tmdb.api.model.TmdbVideosResponse
import com.dnfapps.arrmatey.tmdb.api.model.TmdbWatchProvidersResponse
import com.dnfapps.networking.NetworkResult
import com.dnfapps.networking.safeGet
import io.ktor.client.request.parameter
import kotlinx.coroutines.flow.firstOrNull

interface TmdbClient {
    suspend fun testConnection(apiKey: String? = null): NetworkResult<Unit>

    suspend fun getMovieDetails(movieId: Long): NetworkResult<TmdbMovieDetails>

    suspend fun getTvDetails(tvId: Long): NetworkResult<TmdbTvDetails>

    suspend fun getMovieCredits(movieId: Long): NetworkResult<TmdbCredits>

    suspend fun getTvCredits(tvId: Long): NetworkResult<TmdbCredits>

    suspend fun getMovieReviews(movieId: Long, page: Int = 1): NetworkResult<TmdbReviewsResponse>

    suspend fun getTvReviews(tvId: Long, page: Int = 1): NetworkResult<TmdbReviewsResponse>

    suspend fun getMovieImages(movieId: Long): NetworkResult<TmdbImages>

    suspend fun getTvImages(tvId: Long): NetworkResult<TmdbImages>

    suspend fun getMovieVideos(movieId: Long): NetworkResult<TmdbVideosResponse>

    suspend fun getTvVideos(tvId: Long): NetworkResult<TmdbVideosResponse>

    suspend fun getMovieWatchProviders(movieId: Long): NetworkResult<TmdbWatchProvidersResponse>

    suspend fun getTvWatchProviders(tvId: Long): NetworkResult<TmdbWatchProvidersResponse>

    suspend fun getCollection(collectionId: Long): NetworkResult<TmdbCollection>

    suspend fun getMovieExternalIds(movieId: Long): NetworkResult<TmdbExternalIds>

    suspend fun getTvExternalIds(tvId: Long): NetworkResult<TmdbExternalIds>
}

class TmdbClientImpl(
    private val httpClientFactory: HttpClientFactory,
    private val preferencesStore: PreferencesStore,
) : TmdbClient {
    private val baseUrl = "https://api.themoviedb.org/3"

    private val httpClient = httpClientFactory.createTmdbClient()

    private suspend fun resolveApiKey(overrideKey: String? = null): String? {
        val key = overrideKey ?: preferencesStore.tmdbApiKey.firstOrNull()
        return key?.trim()?.takeIf { it.isNotBlank() }
    }

    private suspend inline fun <reified T> executeRequest(
        overrideKey: String? = null,
        block: () -> NetworkResult<T>,
    ): NetworkResult<T> {
        val apiKey = resolveApiKey(overrideKey)
        if (apiKey.isNullOrBlank()) {
            return NetworkResult.Error(message = "TMDb API key is not configured")
        }
        return block()
    }

    override suspend fun testConnection(apiKey: String?): NetworkResult<Unit> {
        return executeRequest(overrideKey = apiKey) {
            httpClient.safeGet("$baseUrl/authentication") {
                if (!apiKey.isNullOrBlank()) {
                    parameter("api_key", apiKey)
                }
            }
        }
    }

    override suspend fun getMovieDetails(movieId: Long): NetworkResult<TmdbMovieDetails> {
        return executeRequest {
            httpClient.safeGet("$baseUrl/movie/$movieId")
        }
    }

    override suspend fun getTvDetails(tvId: Long): NetworkResult<TmdbTvDetails> {
        return executeRequest {
            httpClient.safeGet("$baseUrl/tv/$tvId")
        }
    }

    override suspend fun getMovieCredits(movieId: Long): NetworkResult<TmdbCredits> {
        return executeRequest {
            httpClient.safeGet("$baseUrl/movie/$movieId/credits")
        }
    }

    override suspend fun getTvCredits(tvId: Long): NetworkResult<TmdbCredits> {
        return executeRequest {
            httpClient.safeGet("$baseUrl/tv/$tvId/credits")
        }
    }

    override suspend fun getMovieReviews(movieId: Long, page: Int): NetworkResult<TmdbReviewsResponse> {
        return executeRequest {
            httpClient.safeGet("$baseUrl/movie/$movieId/reviews") {
                parameter("page", page)
            }
        }
    }

    override suspend fun getTvReviews(tvId: Long, page: Int): NetworkResult<TmdbReviewsResponse> {
        return executeRequest {
            httpClient.safeGet("$baseUrl/tv/$tvId/reviews") {
                parameter("page", page)
            }
        }
    }

    override suspend fun getMovieImages(movieId: Long): NetworkResult<TmdbImages> {
        return executeRequest {
            httpClient.safeGet("$baseUrl/movie/$movieId/images")
        }
    }

    override suspend fun getTvImages(tvId: Long): NetworkResult<TmdbImages> {
        return executeRequest {
            httpClient.safeGet("$baseUrl/tv/$tvId/images")
        }
    }

    override suspend fun getMovieVideos(movieId: Long): NetworkResult<TmdbVideosResponse> {
        return executeRequest {
            httpClient.safeGet("$baseUrl/movie/$movieId/videos")
        }
    }

    override suspend fun getTvVideos(tvId: Long): NetworkResult<TmdbVideosResponse> {
        return executeRequest {
            httpClient.safeGet("$baseUrl/tv/$tvId/videos")
        }
    }

    override suspend fun getMovieWatchProviders(movieId: Long): NetworkResult<TmdbWatchProvidersResponse> {
        return executeRequest {
            httpClient.safeGet("$baseUrl/movie/$movieId/watch/providers")
        }
    }

    override suspend fun getTvWatchProviders(tvId: Long): NetworkResult<TmdbWatchProvidersResponse> {
        return executeRequest {
            httpClient.safeGet("$baseUrl/tv/$tvId/watch/providers")
        }
    }

    override suspend fun getCollection(collectionId: Long): NetworkResult<TmdbCollection> {
        return executeRequest {
            httpClient.safeGet("$baseUrl/collection/$collectionId")
        }
    }

    override suspend fun getMovieExternalIds(movieId: Long): NetworkResult<TmdbExternalIds> {
        return executeRequest {
            httpClient.safeGet("$baseUrl/movie/$movieId/external_ids")
        }
    }

    override suspend fun getTvExternalIds(tvId: Long): NetworkResult<TmdbExternalIds> {
        return executeRequest {
            httpClient.safeGet("$baseUrl/tv/$tvId/external_ids")
        }
    }
}
