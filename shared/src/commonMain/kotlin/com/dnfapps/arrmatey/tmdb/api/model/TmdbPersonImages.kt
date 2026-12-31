package com.dnfapps.arrmatey.tmdb.api.model

import kotlinx.serialization.Serializable

@Serializable
data class TmdbPersonImages(
    val id: Long = 0L,
    val profiles: List<TmdbImageItem> = emptyList(),
)
