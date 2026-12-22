package com.dnfapps.arrmatey.tmdb.api.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class TmdbImageItem(
    @SerialName("file_path") val filePath: String = "",
    val height: Int = 0,
    val width: Int = 0,
    @SerialName("iso_639_1") val iso6391: String? = null,
    @SerialName("vote_average") val voteAverage: Double = 0.0,
    @SerialName("vote_count") val voteCount: Int = 0,
) {
    val fullUrl: String
        get() = "https://image.tmdb.org/t/p/original$filePath"

    val previewUrl: String
        get() = "https://image.tmdb.org/t/p/w500$filePath"
}

@Serializable
data class TmdbImages(
    val id: Long = 0L,
    val backdrops: List<TmdbImageItem> = emptyList(),
    val posters: List<TmdbImageItem> = emptyList(),
    val logos: List<TmdbImageItem> = emptyList(),
)
