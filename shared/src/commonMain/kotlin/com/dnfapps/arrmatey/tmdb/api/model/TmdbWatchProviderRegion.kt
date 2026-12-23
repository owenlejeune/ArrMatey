package com.dnfapps.arrmatey.tmdb.api.model

import kotlinx.serialization.Serializable

@Serializable
data class TmdbWatchProviderRegion(
    val link: String? = null,
    val flatrate: List<TmdbWatchProviderItem> = emptyList(),
    val rent: List<TmdbWatchProviderItem> = emptyList(),
    val buy: List<TmdbWatchProviderItem> = emptyList(),
)
