package com.dnfapps.arrmatey.arr.api.model

import kotlinx.serialization.Serializable

@Serializable
data class SelectOption(
    val value: Int = 0,
    val name: String = "",
    val order: Int = 0,
    val hint: String? = null,
    val dividerAfter: Boolean = false,
)
