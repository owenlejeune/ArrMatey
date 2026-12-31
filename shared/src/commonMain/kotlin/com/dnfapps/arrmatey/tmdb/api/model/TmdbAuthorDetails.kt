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
