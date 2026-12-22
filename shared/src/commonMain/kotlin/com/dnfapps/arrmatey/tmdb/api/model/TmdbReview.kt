package com.dnfapps.arrmatey.tmdb.api.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class TmdbAuthorDetails(
    val name: String = "",
    val username: String = "",
    @SerialName("avatar_path") val avatarPath: String? = null,
    val rating: Double? = null,
) {
    val avatarUrl: String?
        get() = when {
            avatarPath == null -> null
            avatarPath.startsWith("/https://") || avatarPath.startsWith("/http://") -> avatarPath.removePrefix("/")
            avatarPath.startsWith("https://") || avatarPath.startsWith("http://") -> avatarPath
            else -> "https://image.tmdb.org/t/p/w185$avatarPath"
        }
}

@Serializable
data class TmdbReview(
    val id: String = "",
    val author: String = "",
    @SerialName("author_details") val authorDetails: TmdbAuthorDetails? = null,
    val content: String = "",
    @SerialName("created_at") val createdAt: String = "",
    val url: String? = null,
)

@Serializable
data class TmdbReviewsResponse(
    val id: Long = 0L,
    val page: Int = 1,
    val results: List<TmdbReview> = emptyList(),
    @SerialName("total_pages") val totalPages: Int = 0,
    @SerialName("total_results") val totalResults: Int = 0,
)
