package com.dnfapps.arrmatey.arr.api.model

import kotlinx.serialization.Serializable

@Serializable
data class Specification(
    val id: Int = 0,
    val name: String = "",
    val implementation: String = "",
    val implementationName: String = "",
    val infoLink: String = "",
    val negate: Boolean = false,
    val required: Boolean = false,
    val fields: List<Field> = emptyList(),
    val presets: List<Specification> = emptyList(),
)
