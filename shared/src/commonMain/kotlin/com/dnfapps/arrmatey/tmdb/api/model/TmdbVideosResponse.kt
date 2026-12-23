package com.dnfapps.arrmatey.tmdb.api.model

import com.dnfapps.arrmatey.seerr.api.model.Video
import kotlinx.serialization.Serializable

@Serializable
data class TmdbVideosResponse(
    val id: Long = 0L,
    val results: List<Video> = emptyList(),
)
