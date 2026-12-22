package com.dnfapps.arrmatey.tmdb.api.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class TmdbProductionCompany(
    val id: Long = 0L,
    @SerialName("logo_path") val logoPath: String? = null,
    val name: String = "",
    @SerialName("origin_country") val originCountry: String = "",
) {
    val fullLogoPath: String?
        get() = logoPath?.let { "https://image.tmdb.org/t/p/w185$it" }
}
