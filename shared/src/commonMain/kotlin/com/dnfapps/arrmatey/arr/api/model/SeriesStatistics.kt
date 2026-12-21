package com.dnfapps.arrmatey.arr.api.model

import kotlinx.serialization.Serializable

@Serializable
data class SeriesStatistics(
    val seasonCount: Int = 0,
    val episodeFileCount: Int = 0,
    val episodeCount: Int = 0,
    val totalEpisodeCount: Int = 0,
    val monitoredEpisodeCount: Int = 0,
    val percentOfEpisodes: Double = 0.0,
    override val sizeOnDisk: Long = 0L,
    override val releaseGroups: List<String> = emptyList(),
) : ArrStatistics
