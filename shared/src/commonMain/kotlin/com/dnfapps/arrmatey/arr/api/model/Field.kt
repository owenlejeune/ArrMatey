package com.dnfapps.arrmatey.arr.api.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class Field(
    val order: Int = 0,
    val name: String? = null,
    val label: String? = null,
    val unit: String? = null,
    val helpText: String? = null,
    val helpTextWarning: String? = null,
    val helpLink: String? = null,
    val value: JsonElement? = null,
    val type: String? = null,
    val advanced: Boolean = false,
    val selectOptions: List<SelectOption> = emptyList(),
    val selectOptionsProviderAction: String? = null,
    val section: String? = null,
    val hidden: String? = null,
    val privacy: String = "normal",
    val placeholder: String? = null,
    val isFloat: Boolean = false,
)
