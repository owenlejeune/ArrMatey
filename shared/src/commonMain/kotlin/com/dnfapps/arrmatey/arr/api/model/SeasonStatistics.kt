package com.dnfapps.arrmatey.arr.api.model

import kotlinx.serialization.Serializable

@Serializable
data class SeasonStatistics(
    val episodeFileCount: Int = 0,
    val episodeCount: Int = 0,
    val totalEpisodeCount: Int = 0,
    val monitoredEpisodeCount: Int = 0,
    val sizeOnDisk: Long = 0L,
    val percentOfEpisodes: Double = 0.0,
    val nextAiring: String? = null,
    val previousAiring: String? = null,
    val releaseGroups: List<String> = emptyList(),
)
