package com.dnfapps.arrmatey.tmdb.api.client

import com.dnfapps.arrmatey.arr.api.client.HttpClientFactory
import com.dnfapps.arrmatey.seerr.api.model.ContentRatings
import com.dnfapps.arrmatey.seerr.api.model.Credits
import com.dnfapps.arrmatey.seerr.api.model.ExternalIds
import com.dnfapps.arrmatey.seerr.api.model.Genre
import com.dnfapps.arrmatey.tmdb.api.model.TmdbCollection
import com.dnfapps.arrmatey.tmdb.api.model.TmdbDiscoverResponse
import com.dnfapps.arrmatey.tmdb.api.model.TmdbEpisode
import com.dnfapps.arrmatey.tmdb.api.model.TmdbGenresResponse
import com.dnfapps.arrmatey.tmdb.api.model.TmdbImages
import com.dnfapps.arrmatey.tmdb.api.model.TmdbKeywordsResponse
import com.dnfapps.arrmatey.tmdb.api.model.TmdbMovieDetails
import com.dnfapps.arrmatey.tmdb.api.model.TmdbPersonCredits
import com.dnfapps.arrmatey.tmdb.api.model.TmdbPersonDetails
import com.dnfapps.arrmatey.tmdb.api.model.TmdbPersonImages
import com.dnfapps.arrmatey.tmdb.api.model.TmdbReleaseDatesResponse
import com.dnfapps.arrmatey.tmdb.api.model.TmdbReviewsResponse
import com.dnfapps.arrmatey.tmdb.api.model.TmdbSeasonDetails
import com.dnfapps.arrmatey.tmdb.api.model.TmdbTvDetails
import com.dnfapps.arrmatey.tmdb.api.model.TmdbVideosResponse
import com.dnfapps.arrmatey.tmdb.api.model.TmdbWatchProvidersResponse
import com.dnfapps.arrmatey.utils.getSystemLanguageTag
import com.dnfapps.arrmatey.utils.getSystemRegionCode
import com.dnfapps.networking.NetworkResult
import com.dnfapps.networking.safeGet
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.http.HttpHeaders
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlin.concurrent.Volatile

interface TmdbClient {
    suspend fun testConnection(apiKey: String? = null): NetworkResult<Unit>

    suspend fun getMovieDetails(movieId: Long, appendToResponse: String? = null): NetworkResult<TmdbMovieDetails>

    suspend fun getTvDetails(tvId: Long, appendToResponse: String? = null): NetworkResult<TmdbTvDetails>

    suspend fun getMovieCredits(movieId: Long): NetworkResult<Credits>

    suspend fun getTvCredits(tvId: Long): NetworkResult<Credits>

    suspend fun getMovieReviews(movieId: Long, page: Int = 1): NetworkResult<TmdbReviewsResponse>

    suspend fun getTvReviews(tvId: Long, page: Int = 1): NetworkResult<TmdbReviewsResponse>

    suspend fun getMovieImages(movieId: Long): NetworkResult<TmdbImages>

    suspend fun getTvImages(tvId: Long): NetworkResult<TmdbImages>

    suspend fun getMovieVideos(movieId: Long): NetworkResult<TmdbVideosResponse>

    suspend fun getTvVideos(tvId: Long): NetworkResult<TmdbVideosResponse>

    suspend fun getMovieWatchProviders(movieId: Long): NetworkResult<TmdbWatchProvidersResponse>

    suspend fun getTvWatchProviders(tvId: Long): NetworkResult<TmdbWatchProvidersResponse>

    suspend fun getCollection(collectionId: Long): NetworkResult<TmdbCollection>

    suspend fun getMovieExternalIds(movieId: Long): NetworkResult<ExternalIds>

    suspend fun getTvExternalIds(tvId: Long): NetworkResult<ExternalIds>

    suspend fun getTrending(page: Int = 1): NetworkResult<TmdbDiscoverResponse>

    suspend fun getPopularMovies(page: Int = 1): NetworkResult<TmdbDiscoverResponse>

    suspend fun getPopularTv(page: Int = 1): NetworkResult<TmdbDiscoverResponse>

    suspend fun getUpcomingMovies(page: Int = 1): NetworkResult<TmdbDiscoverResponse>

    suspend fun getUpcomingTv(page: Int = 1): NetworkResult<TmdbDiscoverResponse>

    suspend fun searchMulti(query: String, page: Int = 1): NetworkResult<TmdbDiscoverResponse>

    suspend fun getMovieGenres(): NetworkResult<List<Genre>>

    suspend fun getTvGenres(): NetworkResult<List<Genre>>

    suspend fun getMovieRecommendations(movieId: Long, page: Int = 1): NetworkResult<TmdbDiscoverResponse>

    suspend fun getTvRecommendations(tvId: Long, page: Int = 1): NetworkResult<TmdbDiscoverResponse>

    suspend fun getMovieSimilar(movieId: Long, page: Int = 1): NetworkResult<TmdbDiscoverResponse>

    suspend fun getTvSimilar(tvId: Long, page: Int = 1): NetworkResult<TmdbDiscoverResponse>

    suspend fun getPersonDetails(personId: Long): NetworkResult<TmdbPersonDetails>

    suspend fun getPersonCredits(personId: Long): NetworkResult<TmdbPersonCredits>

    suspend fun getPersonImages(personId: Long): NetworkResult<TmdbPersonImages>

    suspend fun getTvSeasonDetails(tvId: Long, seasonNumber: Int): NetworkResult<TmdbSeasonDetails>

    suspend fun getTvEpisodeDetails(tvId: Long, seasonNumber: Int, episodeNumber: Int): NetworkResult<TmdbEpisode>

    suspend fun discoverMovies(
        page: Int = 1,
        sortBy: String? = null,
        withGenres: String? = null,
        year: Int? = null,
        voteAverageGte: Double? = null,
        watchRegion: String? = null,
        withWatchProviders: String? = null,
    ): NetworkResult<TmdbDiscoverResponse>

    suspend fun discoverTv(
        page: Int = 1,
        sortBy: String? = null,
        withGenres: String? = null,
        firstAirDateYear: Int? = null,
        voteAverageGte: Double? = null,
        watchRegion: String? = null,
        withWatchProviders: String? = null,
    ): NetworkResult<TmdbDiscoverResponse>

    suspend fun searchMovies(query: String, page: Int = 1): NetworkResult<TmdbDiscoverResponse>

    suspend fun searchTv(query: String, page: Int = 1): NetworkResult<TmdbDiscoverResponse>

    suspend fun searchPerson(query: String, page: Int = 1): NetworkResult<TmdbDiscoverResponse>

    suspend fun getMovieReleaseDates(movieId: Long): NetworkResult<TmdbReleaseDatesResponse>

    suspend fun getTvContentRatings(tvId: Long): NetworkResult<ContentRatings>

    suspend fun getMovieKeywords(movieId: Long): NetworkResult<TmdbKeywordsResponse>

    suspend fun getTvKeywords(tvId: Long): NetworkResult<TmdbKeywordsResponse>
}

class TmdbClientImpl(
    private val httpClientFactory: HttpClientFactory,
    private val apiKeyFlow: Flow<String?>,
    private val languageFlow: Flow<String> = emptyFlow(),
    private val regionFlow: Flow<String> = emptyFlow(),
) : TmdbClient {
    private val baseUrl = "https://api.themoviedb.org/3"

    private val httpClient = httpClientFactory.createTmdbClient()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile
    private var cachedApiKey: String? = null

    @Volatile
    private var hasCollectedApiKey: Boolean = false

    @Volatile
    private var cachedLanguage: String = getSystemLanguageTag()

    @Volatile
    private var cachedRegion: String = getSystemRegionCode()

    init {
        scope.launch {
            apiKeyFlow.collect { key ->
                cachedApiKey = key?.trim()?.takeIf { it.isNotBlank() }
                hasCollectedApiKey = true
            }
        }
        scope.launch {
            languageFlow.collect { lang ->
                lang.trim().takeIf { it.isNotBlank() }?.let { cachedLanguage = it }
            }
        }
        scope.launch {
            regionFlow.collect { reg ->
                reg.trim().takeIf { it.isNotBlank() }?.let { cachedRegion = it.uppercase() }
            }
        }
    }

    private suspend fun resolveApiKey(overrideKey: String? = null): String? {
        if (overrideKey != null) {
            return overrideKey.trim().takeIf { it.isNotBlank() }
        }
        if (hasCollectedApiKey) {
            return cachedApiKey
        }
        val key = apiKeyFlow.firstOrNull()?.trim()?.takeIf { it.isNotBlank() }
        cachedApiKey = key
        hasCollectedApiKey = true
        return key
    }

    private fun HttpRequestBuilder.applyTmdbAuth(
        apiKey: String,
        includeLanguage: Boolean = true,
        includeRegion: Boolean = false,
    ) {
        if (apiKey.startsWith("eyJ") && apiKey.contains('.')) {
            header(HttpHeaders.Authorization, "Bearer $apiKey")
        } else {
            parameter("api_key", apiKey)
        }
        if (includeLanguage) {
            parameter("language", cachedLanguage)
        }
        if (includeRegion) {
            parameter("region", cachedRegion)
        }
    }

    private suspend inline fun <reified T> executeRequest(
        overrideKey: String? = null,
        block: (apiKey: String) -> NetworkResult<T>,
    ): NetworkResult<T> {
        val apiKey = resolveApiKey(overrideKey)
        if (apiKey.isNullOrBlank()) {
            return NetworkResult.Error(message = "TMDb API key is not configured")
        }
        return block(apiKey)
    }

    override suspend fun testConnection(apiKey: String?): NetworkResult<Unit> = executeRequest(overrideKey = apiKey) { resolvedKey ->
        httpClient.safeGet("$baseUrl/authentication") {
            applyTmdbAuth(resolvedKey)
        }
    }

    override suspend fun getMovieDetails(movieId: Long, appendToResponse: String?): NetworkResult<TmdbMovieDetails> = executeRequest { apiKey ->
        httpClient.safeGet("$baseUrl/movie/$movieId") {
            applyTmdbAuth(apiKey)
            appendToResponse?.takeIf { it.isNotBlank() }?.let {
                parameter("append_to_response", it)
            }
        }
    }

    override suspend fun getTvDetails(tvId: Long, appendToResponse: String?): NetworkResult<TmdbTvDetails> = executeRequest { apiKey ->
        httpClient.safeGet("$baseUrl/tv/$tvId") {
            applyTmdbAuth(apiKey)
            appendToResponse?.takeIf { it.isNotBlank() }?.let {
                parameter("append_to_response", it)
            }
        }
    }

    override suspend fun getMovieCredits(movieId: Long): NetworkResult<Credits> = executeRequest { apiKey ->
        httpClient.safeGet("$baseUrl/movie/$movieId/credits") {
            applyTmdbAuth(apiKey)
        }
    }

    override suspend fun getTvCredits(tvId: Long): NetworkResult<Credits> = executeRequest { apiKey ->
        httpClient.safeGet("$baseUrl/tv/$tvId/credits") {
            applyTmdbAuth(apiKey)
        }
    }

    override suspend fun getMovieReviews(movieId: Long, page: Int): NetworkResult<TmdbReviewsResponse> = executeRequest { apiKey ->
        httpClient.safeGet("$baseUrl/movie/$movieId/reviews") {
            applyTmdbAuth(apiKey)
            parameter("page", page)
        }
    }

    override suspend fun getTvReviews(tvId: Long, page: Int): NetworkResult<TmdbReviewsResponse> = executeRequest { apiKey ->
        httpClient.safeGet("$baseUrl/tv/$tvId/reviews") {
            applyTmdbAuth(apiKey)
            parameter("page", page)
        }
    }

    override suspend fun getMovieImages(movieId: Long): NetworkResult<TmdbImages> = executeRequest { apiKey ->
        httpClient.safeGet("$baseUrl/movie/$movieId/images") {
            applyTmdbAuth(apiKey, includeLanguage = false)
        }
    }

    override suspend fun getTvImages(tvId: Long): NetworkResult<TmdbImages> = executeRequest { apiKey ->
        httpClient.safeGet("$baseUrl/tv/$tvId/images") {
            applyTmdbAuth(apiKey, includeLanguage = false)
        }
    }

    override suspend fun getMovieVideos(movieId: Long): NetworkResult<TmdbVideosResponse> = executeRequest { apiKey ->
        httpClient.safeGet("$baseUrl/movie/$movieId/videos") {
            applyTmdbAuth(apiKey)
        }
    }

    override suspend fun getTvVideos(tvId: Long): NetworkResult<TmdbVideosResponse> = executeRequest { apiKey ->
        httpClient.safeGet("$baseUrl/tv/$tvId/videos") {
            applyTmdbAuth(apiKey)
        }
    }

    override suspend fun getMovieWatchProviders(movieId: Long): NetworkResult<TmdbWatchProvidersResponse> = executeRequest { apiKey ->
        httpClient.safeGet("$baseUrl/movie/$movieId/watch/providers") {
            applyTmdbAuth(apiKey)
        }
    }

    override suspend fun getTvWatchProviders(tvId: Long): NetworkResult<TmdbWatchProvidersResponse> = executeRequest { apiKey ->
        httpClient.safeGet("$baseUrl/tv/$tvId/watch/providers") {
            applyTmdbAuth(apiKey)
        }
    }

    override suspend fun getCollection(collectionId: Long): NetworkResult<TmdbCollection> = executeRequest { apiKey ->
        httpClient.safeGet("$baseUrl/collection/$collectionId") {
            applyTmdbAuth(apiKey)
        }
    }

    override suspend fun getMovieExternalIds(movieId: Long): NetworkResult<ExternalIds> = executeRequest { apiKey ->
        httpClient.safeGet("$baseUrl/movie/$movieId/external_ids") {
            applyTmdbAuth(apiKey)
        }
    }

    override suspend fun getTvExternalIds(tvId: Long): NetworkResult<ExternalIds> = executeRequest { apiKey ->
        httpClient.safeGet("$baseUrl/tv/$tvId/external_ids") {
            applyTmdbAuth(apiKey)
        }
    }

    override suspend fun getTrending(page: Int): NetworkResult<TmdbDiscoverResponse> = executeRequest { apiKey ->
        httpClient.safeGet("$baseUrl/trending/all/day") {
            applyTmdbAuth(apiKey)
            parameter("page", page)
        }
    }

    override suspend fun getPopularMovies(page: Int): NetworkResult<TmdbDiscoverResponse> = executeRequest { apiKey ->
        httpClient.safeGet("$baseUrl/movie/popular") {
            applyTmdbAuth(apiKey, includeRegion = true)
            parameter("page", page)
        }
    }

    override suspend fun getPopularTv(page: Int): NetworkResult<TmdbDiscoverResponse> = executeRequest { apiKey ->
        httpClient.safeGet("$baseUrl/tv/popular") {
            applyTmdbAuth(apiKey, includeRegion = true)
            parameter("page", page)
        }
    }

    override suspend fun getUpcomingMovies(page: Int): NetworkResult<TmdbDiscoverResponse> = executeRequest { apiKey ->
        httpClient.safeGet("$baseUrl/movie/upcoming") {
            applyTmdbAuth(apiKey, includeRegion = true)
            parameter("page", page)
        }
    }

    override suspend fun getUpcomingTv(page: Int): NetworkResult<TmdbDiscoverResponse> = executeRequest { apiKey ->
        httpClient.safeGet("$baseUrl/tv/on_the_air") {
            applyTmdbAuth(apiKey, includeRegion = true)
            parameter("page", page)
        }
    }

    override suspend fun searchMulti(query: String, page: Int): NetworkResult<TmdbDiscoverResponse> = executeRequest { apiKey ->
        httpClient.safeGet("$baseUrl/search/multi") {
            applyTmdbAuth(apiKey, includeRegion = true)
            parameter("query", query)
            parameter("page", page)
        }
    }

    override suspend fun getMovieGenres(): NetworkResult<List<Genre>> {
        val result = executeRequest<TmdbGenresResponse> { apiKey ->
            httpClient.safeGet("$baseUrl/genre/movie/list") {
                applyTmdbAuth(apiKey)
            }
        }
        return when (result) {
            is NetworkResult.Success -> NetworkResult.Success(result.data.genres)
            is NetworkResult.Error -> result
            is NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    override suspend fun getTvGenres(): NetworkResult<List<Genre>> {
        val result = executeRequest<TmdbGenresResponse> { apiKey ->
            httpClient.safeGet("$baseUrl/genre/tv/list") {
                applyTmdbAuth(apiKey)
            }
        }
        return when (result) {
            is NetworkResult.Success -> NetworkResult.Success(result.data.genres)
            is NetworkResult.Error -> result
            is NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    override suspend fun getMovieRecommendations(movieId: Long, page: Int): NetworkResult<TmdbDiscoverResponse> = executeRequest { apiKey ->
        httpClient.safeGet("$baseUrl/movie/$movieId/recommendations") {
            applyTmdbAuth(apiKey)
            parameter("page", page)
        }
    }

    override suspend fun getTvRecommendations(tvId: Long, page: Int): NetworkResult<TmdbDiscoverResponse> = executeRequest { apiKey ->
        httpClient.safeGet("$baseUrl/tv/$tvId/recommendations") {
            applyTmdbAuth(apiKey)
            parameter("page", page)
        }
    }

    override suspend fun getMovieSimilar(movieId: Long, page: Int): NetworkResult<TmdbDiscoverResponse> = executeRequest { apiKey ->
        httpClient.safeGet("$baseUrl/movie/$movieId/similar") {
            applyTmdbAuth(apiKey)
            parameter("page", page)
        }
    }

    override suspend fun getTvSimilar(tvId: Long, page: Int): NetworkResult<TmdbDiscoverResponse> = executeRequest { apiKey ->
        httpClient.safeGet("$baseUrl/tv/$tvId/similar") {
            applyTmdbAuth(apiKey)
            parameter("page", page)
        }
    }

    override suspend fun getPersonDetails(personId: Long): NetworkResult<TmdbPersonDetails> = executeRequest { apiKey ->
        httpClient.safeGet("$baseUrl/person/$personId") {
            applyTmdbAuth(apiKey)
        }
    }

    override suspend fun getPersonCredits(personId: Long): NetworkResult<TmdbPersonCredits> = executeRequest { apiKey ->
        httpClient.safeGet("$baseUrl/person/$personId/combined_credits") {
            applyTmdbAuth(apiKey)
        }
    }

    override suspend fun getPersonImages(personId: Long): NetworkResult<TmdbPersonImages> = executeRequest { apiKey ->
        httpClient.safeGet("$baseUrl/person/$personId/images") {
            applyTmdbAuth(apiKey, includeLanguage = false)
        }
    }

    override suspend fun getTvSeasonDetails(tvId: Long, seasonNumber: Int): NetworkResult<TmdbSeasonDetails> = executeRequest { apiKey ->
        httpClient.safeGet("$baseUrl/tv/$tvId/season/$seasonNumber") {
            applyTmdbAuth(apiKey)
        }
    }

    override suspend fun getTvEpisodeDetails(tvId: Long, seasonNumber: Int, episodeNumber: Int): NetworkResult<TmdbEpisode> = executeRequest { apiKey ->
        httpClient.safeGet("$baseUrl/tv/$tvId/season/$seasonNumber/episode/$episodeNumber") {
            applyTmdbAuth(apiKey)
        }
    }

    override suspend fun discoverMovies(
        page: Int,
        sortBy: String?,
        withGenres: String?,
        year: Int?,
        voteAverageGte: Double?,
        watchRegion: String?,
        withWatchProviders: String?,
    ): NetworkResult<TmdbDiscoverResponse> = executeRequest { apiKey ->
        httpClient.safeGet("$baseUrl/discover/movie") {
            applyTmdbAuth(apiKey, includeRegion = true)
            parameter("page", page)
            sortBy?.let { parameter("sort_by", it) }
            withGenres?.let { parameter("with_genres", it) }
            year?.let { parameter("primary_release_year", it) }
            voteAverageGte?.let { parameter("vote_average.gte", it) }
            watchRegion?.let { parameter("watch_region", it) }
            withWatchProviders?.let { parameter("with_watch_providers", it) }
        }
    }

    override suspend fun discoverTv(
        page: Int,
        sortBy: String?,
        withGenres: String?,
        firstAirDateYear: Int?,
        voteAverageGte: Double?,
        watchRegion: String?,
        withWatchProviders: String?,
    ): NetworkResult<TmdbDiscoverResponse> = executeRequest { apiKey ->
        httpClient.safeGet("$baseUrl/discover/tv") {
            applyTmdbAuth(apiKey, includeRegion = true)
            parameter("page", page)
            sortBy?.let { parameter("sort_by", it) }
            withGenres?.let { parameter("with_genres", it) }
            firstAirDateYear?.let { parameter("first_air_date_year", it) }
            voteAverageGte?.let { parameter("vote_average.gte", it) }
            watchRegion?.let { parameter("watch_region", it) }
            withWatchProviders?.let { parameter("with_watch_providers", it) }
        }
    }

    override suspend fun searchMovies(query: String, page: Int): NetworkResult<TmdbDiscoverResponse> = executeRequest { apiKey ->
        httpClient.safeGet("$baseUrl/search/movie") {
            applyTmdbAuth(apiKey, includeRegion = true)
            parameter("query", query)
            parameter("page", page)
        }
    }

    override suspend fun searchTv(query: String, page: Int): NetworkResult<TmdbDiscoverResponse> = executeRequest { apiKey ->
        httpClient.safeGet("$baseUrl/search/tv") {
            applyTmdbAuth(apiKey, includeRegion = true)
            parameter("query", query)
            parameter("page", page)
        }
    }

    override suspend fun searchPerson(query: String, page: Int): NetworkResult<TmdbDiscoverResponse> = executeRequest { apiKey ->
        httpClient.safeGet("$baseUrl/search/person") {
            applyTmdbAuth(apiKey, includeRegion = true)
            parameter("query", query)
            parameter("page", page)
        }
    }

    override suspend fun getMovieReleaseDates(movieId: Long): NetworkResult<TmdbReleaseDatesResponse> = executeRequest { apiKey ->
        httpClient.safeGet("$baseUrl/movie/$movieId/release_dates") {
            applyTmdbAuth(apiKey, includeLanguage = false)
        }
    }

    override suspend fun getTvContentRatings(tvId: Long): NetworkResult<ContentRatings> = executeRequest { apiKey ->
        httpClient.safeGet("$baseUrl/tv/$tvId/content_ratings") {
            applyTmdbAuth(apiKey, includeLanguage = false)
        }
    }

    override suspend fun getMovieKeywords(movieId: Long): NetworkResult<TmdbKeywordsResponse> = executeRequest { apiKey ->
        httpClient.safeGet("$baseUrl/movie/$movieId/keywords") {
            applyTmdbAuth(apiKey, includeLanguage = false)
        }
    }

    override suspend fun getTvKeywords(tvId: Long): NetworkResult<TmdbKeywordsResponse> = executeRequest { apiKey ->
        httpClient.safeGet("$baseUrl/tv/$tvId/keywords") {
            applyTmdbAuth(apiKey, includeLanguage = false)
        }
    }
}
