package com.dnfapps.arrmatey.tmdb.api.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class TmdbMovieDetails(
    val id: Long = 0L,
    val title: String = "",
    @SerialName("original_title") val originalTitle: String = "",
    val overview: String? = null,
    val tagline: String? = null,
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null,
    @SerialName("release_date") val releaseDate: String? = null,
    val runtime: Int? = null,
    @SerialName("vote_average") val voteAverage: Double = 0.0,
    @SerialName("vote_count") val voteCount: Int = 0,
    val genres: List<TmdbGenre> = emptyList(),
    @SerialName("production_companies") val productionCompanies: List<TmdbProductionCompany> = emptyList(),
    @SerialName("belongs_to_collection") val belongsToCollection: TmdbCollectionSummary? = null,
    @SerialName("imdb_id") val imdbId: String? = null,
    val budget: Long = 0L,
    val revenue: Long = 0L,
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
