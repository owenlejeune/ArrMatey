package com.dnfapps.arrmatey.seerr.api.model

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class ProductionCompany(
    val id: Long = 0L,
    @JsonNames("logo_path") val logoPath: String? = null,
    @JsonNames("origin_country") val originCountry: String? = null,
    val name: String = "",
) {
    val fullLogoPath: String?
        get() = logoPath?.let { "https://image.tmdb.org/t/p/w185$it" }
}
