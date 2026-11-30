package com.dnfapps.arrmatey.downloadclient.model

import kotlinx.serialization.Serializable

@Serializable
data class DownloadPeer(
    val ip: String,
    val port: Int = 0,
    val client: String = "",
    val country: String = "",
    val downloadSpeed: Long = 0,
    val uploadSpeed: Long = 0,
    val progress: Double = 0.0,
    val flags: String = "",
)
