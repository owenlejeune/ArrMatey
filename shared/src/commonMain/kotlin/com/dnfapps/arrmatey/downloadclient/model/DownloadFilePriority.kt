package com.dnfapps.arrmatey.downloadclient.model

import kotlinx.serialization.Serializable

@Serializable
enum class DownloadFilePriority {
    DONT_DOWNLOAD,
    NORMAL,
    HIGH,
    MAXIMAL,
}
