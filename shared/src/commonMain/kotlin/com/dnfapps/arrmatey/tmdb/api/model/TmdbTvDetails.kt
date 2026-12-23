package com.dnfapps.arrmatey.tmdb.api.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class TmdbTvDetails(
    val id: Long = 0L,
    val name: String = "",
    @SerialName("original_name") val originalName: String = "",
    val overview: String? = null,
    val tagline: String? = null,
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null,
    @SerialName("first_air_date") val firstAirDate: String? = null,
    @SerialName("last_air_date") val lastAirDate: String? = null,
    @SerialName("episode_run_time") val episodeRunTime: List<Int> = emptyList(),
    @SerialName("number_of_episodes") val numberOfEpisodes: Int = 0,
    @SerialName("number_of_seasons") val numberOfSeasons: Int = 0,
    @SerialName("vote_average") val voteAverage: Double = 0.0,
    @SerialName("vote_count") val voteCount: Int = 0,
    val genres: List<TmdbGenre> = emptyList(),
    val networks: List<TmdbNetwork> = emptyList(),
    @SerialName("production_companies") val productionCompanies: List<TmdbProductionCompany> = emptyList(),
    val status: String = "",
    val credits: TmdbCredits? = null,
    val images: TmdbImages? = null,
    val videos: TmdbVideosResponse? = null,
    val reviews: TmdbReviewsResponse? = null,
    @SerialName("watch/providers") val watchProviders: TmdbWatchProvidersResponse? = null,
    @SerialName("external_ids") val externalIds: TmdbExternalIds? = null,
) {
    val fullPosterPath: String?
        get() = posterPath?.let { "https://image.tmdb.org/t/p/w500$it" }

    val fullBackdropPath: String?
        get() = backdropPath?.let { "https://image.tmdb.org/t/p/original$it" }
}
