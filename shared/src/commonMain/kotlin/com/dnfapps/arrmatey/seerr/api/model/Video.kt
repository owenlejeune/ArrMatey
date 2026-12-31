package com.dnfapps.arrmatey.seerr.api.model

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class Video(
    val id: String = "",
    val url: String? = null,
    val key: String = "",
    val name: String = "",
    val size: Int = 0,
    val type: String = "",
    val site: String = "",
    val official: Boolean = false,
    @JsonNames("published_at") val publishedAt: String? = null,
) {
    val youtubeUrl: String?
        get() = if (site.equals("YouTube", ignoreCase = true)) "https://www.youtube.com/watch?v=$key" else null

    val youtubeThumbnailUrl: String?
        get() = if (site.equals("YouTube", ignoreCase = true)) "https://img.youtube.com/vi/$key/hqdefault.jpg" else null
}
