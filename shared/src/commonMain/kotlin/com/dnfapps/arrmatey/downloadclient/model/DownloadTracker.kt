package com.dnfapps.arrmatey.downloadclient.model

import kotlinx.serialization.Serializable

@Serializable
data class DownloadTracker(
    val url: String,
    val status: String = "",
    val message: String = "",
    val peers: Int = 0,
    val seeds: Int = 0,
    val leeches: Int = 0,
    val downloaded: Long = 0,
)
