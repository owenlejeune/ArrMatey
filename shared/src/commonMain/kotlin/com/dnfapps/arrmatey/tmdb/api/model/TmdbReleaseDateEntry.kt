package com.dnfapps.arrmatey.tmdb.api.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class TmdbReleaseDateEntry(
    val certification: String = "",
    @SerialName("iso_639_1") val iso6391: String? = null,
    val note: String? = null,
    @SerialName("release_date") val releaseDate: String? = null,
    val type: Int = 0,
)
