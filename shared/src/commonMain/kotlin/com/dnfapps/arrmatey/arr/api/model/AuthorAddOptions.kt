package com.dnfapps.arrmatey.arr.api.model

import kotlinx.serialization.Serializable

@Serializable
data class AuthorAddOptions(
    val monitor: AuthorMonitorType? = AuthorMonitorType.Unknown,
    val searchForMissingBooks: Boolean = false,
)
