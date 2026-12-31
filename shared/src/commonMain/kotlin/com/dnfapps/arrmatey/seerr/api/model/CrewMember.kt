package com.dnfapps.arrmatey.seerr.api.model

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class CrewMember(
    val id: Long = 0L,
    @JsonNames("credit_id") val creditId: String = "",
    val gender: Int = 0,
    val name: String = "",
    @JsonNames("original_name") val originalName: String = "",
    val job: String = "",
    val department: String = "",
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
