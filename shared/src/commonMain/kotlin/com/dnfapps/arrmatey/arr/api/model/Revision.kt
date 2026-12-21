package com.dnfapps.arrmatey.arr.api.model

import kotlinx.serialization.Serializable

@Serializable
data class Revision(
    val version: Int = 1,
    val real: Int = 0,
    val isRepack: Boolean = false,
)
