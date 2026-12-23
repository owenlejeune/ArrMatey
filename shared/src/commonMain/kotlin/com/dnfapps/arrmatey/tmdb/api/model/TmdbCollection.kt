package com.dnfapps.arrmatey.tmdb.api.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class TmdbCollection(
    val id: Long = 0L,
    val name: String = "",
    val overview: String? = null,
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null,
    val parts: List<TmdbCollectionPart> = emptyList(),
) {
    val fullPosterPath: String?
        get() = tmdbImageUrl(posterPath, "w500")

    val fullBackdropPath: String?
        get() = tmdbImageUrl(backdropPath, "original")
}
