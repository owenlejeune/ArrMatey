package com.dnfapps.arrmatey.downloadclient.model

import kotlinx.serialization.Serializable

@Serializable
data class DownloadFile(
    val id: String,
    val name: String,
    val path: String,
    val size: Long,
    val downloaded: Long,
    val progress: Double,
    val priority: DownloadFilePriority = DownloadFilePriority.NORMAL,
)
