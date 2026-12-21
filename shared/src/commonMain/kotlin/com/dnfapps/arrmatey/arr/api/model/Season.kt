package com.dnfapps.arrmatey.arr.api.model

import kotlinx.serialization.Serializable

@Serializable
data class Season(
    val seasonNumber: Int = 0,
    val monitored: Boolean = false,
    val title: String? = null,
    val statistics: SeasonStatistics? = null,
    val images: List<ArrImage> = emptyList(),
)
