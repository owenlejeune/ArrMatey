package com.dnfapps.arrmatey.tmdb.api.model

import kotlinx.serialization.Serializable

@Serializable
data class TmdbPersonCredits(
    val id: Long = 0L,
    val cast: List<TmdbDiscoverItem> = emptyList(),
    val crew: List<TmdbDiscoverItem> = emptyList(),
)
