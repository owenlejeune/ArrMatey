package com.dnfapps.arrmatey.tmdb.api.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class TmdbReview(
    val id: String = "",
    val author: String = "",
    @SerialName("author_details") val authorDetails: TmdbAuthorDetails? = null,
    val content: String = "",
    @SerialName("created_at") val createdAt: String = "",
    val url: String? = null,
)
