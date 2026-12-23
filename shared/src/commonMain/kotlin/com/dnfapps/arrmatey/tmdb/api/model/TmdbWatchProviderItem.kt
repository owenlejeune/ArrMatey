package com.dnfapps.arrmatey.tmdb.api.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class TmdbWatchProviderItem(
    @SerialName("provider_id") val providerId: Long = 0L,
    @SerialName("provider_name") val providerName: String = "",
    @SerialName("logo_path") val logoPath: String = "",
    @SerialName("display_priority") val displayPriority: Int = 0,
) {
    val fullLogoPath: String
        get() = "https://image.tmdb.org/t/p/w185$logoPath"
}
