package com.dnfapps.arrmatey.arr.api.model

import kotlinx.serialization.Serializable

@Serializable
data class SeriesRatings(
    val votes: Int = 0,
    val value: Double = 0.0,
) : ArrRatings
