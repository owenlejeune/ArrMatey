package com.dnfapps.arrmatey.tmdb.api.model

import kotlinx.serialization.Serializable

@Serializable
data class TmdbImages(
    val id: Long = 0L,
    val backdrops: List<TmdbImageItem> = emptyList(),
    val posters: List<TmdbImageItem> = emptyList(),
    val logos: List<TmdbImageItem> = emptyList(),
)
