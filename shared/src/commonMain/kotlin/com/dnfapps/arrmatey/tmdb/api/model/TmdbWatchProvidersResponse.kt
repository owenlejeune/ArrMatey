package com.dnfapps.arrmatey.tmdb.api.model

import kotlinx.serialization.Serializable

@Serializable
data class TmdbWatchProvidersResponse(
    val id: Long = 0L,
    val results: Map<String, TmdbWatchProviderRegion> = emptyMap(),
)
