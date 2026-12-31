package com.dnfapps.arrmatey.seerr.api.model

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class CastMember(
    val id: Long = 0L,
    @JsonNames("cast_id") val castId: Long? = null,
    val character: String = "",
    @JsonNames("credit_id") val creditId: String = "",
    val gender: Int = 0,
    val name: String = "",
    @JsonNames("original_name") val originalName: String = "",
    val order: Int = 0,
    @JsonNames("profile_path") val profilePath: String? = null,
) {
    val fullProfilePath: String?
        get() =
            profilePath?.let {
                if (it.startsWith("http://") || it.startsWith("https://") || it.startsWith("/")) {
                    it
                } else {
                    "https://image.tmdb.org/t/p/w600_and_h900_bestv2/$it"
                }
            }
}
