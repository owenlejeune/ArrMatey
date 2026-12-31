package com.dnfapps.arrmatey.tmdb.api.model

import kotlinx.serialization.Serializable

@Serializable
data class TmdbReleaseDatesResponse(
    val id: Long = 0L,
    val results: List<TmdbReleaseDatesResult> = emptyList(),
)
