package com.dnfapps.arrmatey.tmdb.api.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class TmdbCollectionPart(
    val id: Long = 0L,
    val title: String = "",
    val overview: String? = null,
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null,
    @SerialName("release_date") val releaseDate: String? = null,
    @SerialName("vote_average") val voteAverage: Double = 0.0,
    @SerialName("vote_count") val voteCount: Int = 0,
) {
    val fullPosterPath: String?
        get() = tmdbImageUrl(posterPath, "w500")

    val fullBackdropPath: String?
        get() = tmdbImageUrl(backdropPath, "original")
}
