package com.dnfapps.arrmatey.tmdb.api.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class TmdbCast(
    val id: Long = 0L,
    val name: String = "",
    @SerialName("original_name") val originalName: String = "",
    val character: String = "",
    @SerialName("profile_path") val profilePath: String? = null,
    val order: Int = 0,
) {
    val fullProfilePath: String?
        get() = profilePath?.let { "https://image.tmdb.org/t/p/w185$it" }
}

@Serializable
data class TmdbCrew(
    val id: Long = 0L,
    val name: String = "",
    @SerialName("original_name") val originalName: String = "",
    val job: String = "",
    val department: String = "",
    @SerialName("profile_path") val profilePath: String? = null,
) {
    val fullProfilePath: String?
        get() = profilePath?.let { "https://image.tmdb.org/t/p/w185$it" }
}

@Serializable
data class TmdbCredits(
    val id: Long = 0L,
    val cast: List<TmdbCast> = emptyList(),
    val crew: List<TmdbCrew> = emptyList(),
)
