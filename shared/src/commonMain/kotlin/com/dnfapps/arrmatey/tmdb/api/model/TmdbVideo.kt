package com.dnfapps.arrmatey.tmdb.api.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class TmdbVideo(
    val id: String = "",
    val key: String = "",
    val name: String = "",
    val site: String = "",
    val size: Int = 0,
    val type: String = "",
    val official: Boolean = false,
    @SerialName("published_at") val publishedAt: String? = null,
) {
    val youtubeUrl: String?
        get() = if (site.equals("YouTube", ignoreCase = true)) "https://www.youtube.com/watch?v=$key" else null

    val youtubeThumbnailUrl: String?
        get() = if (site.equals("YouTube", ignoreCase = true)) "https://img.youtube.com/vi/$key/hqdefault.jpg" else null
}

@Serializable
data class TmdbVideosResponse(
    val id: Long = 0L,
    val results: List<TmdbVideo> = emptyList(),
)
