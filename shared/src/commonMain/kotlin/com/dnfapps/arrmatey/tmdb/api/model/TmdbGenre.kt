package com.dnfapps.arrmatey.tmdb.api.model

import kotlinx.serialization.Serializable

@Serializable
data class TmdbGenre(
    val id: Long = 0L,
    val name: String = "",
)
