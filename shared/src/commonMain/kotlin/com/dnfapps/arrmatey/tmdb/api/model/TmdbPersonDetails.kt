package com.dnfapps.arrmatey.tmdb.api.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class TmdbPersonDetails(
    val id: Long = 0L,
    val name: String = "",
    val birthday: String? = null,
    val deathday: String? = null,
    @SerialName("known_for_department") val knownForDepartment: String? = null,
    @SerialName("also_known_as") val alsoKnownAs: List<String> = emptyList(),
    val gender: Int = 0,
    val biography: String? = null,
    val popularity: Double = 0.0,
    @SerialName("place_of_birth") val placeOfBirth: String? = null,
    @SerialName("profile_path") val profilePath: String? = null,
    val adult: Boolean = false,
    @SerialName("imdb_id") val imdbId: String? = null,
    val homepage: String? = null,
)
