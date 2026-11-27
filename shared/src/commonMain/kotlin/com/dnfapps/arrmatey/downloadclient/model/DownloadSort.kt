package com.dnfapps.arrmatey.downloadclient.model

import kotlinx.serialization.Serializable

@Serializable
enum class DownloadSort(val isTorrentOnly: Boolean = false) {
    NAME,
    STATUS,
    PROGRESS,
    DOWNLOAD_SPEED,
    UPLOAD_SPEED(isTorrentOnly = true),
    SIZE,
    ETA,
    ADDED_DATE,
    RATIO(isTorrentOnly = true),
    SESSION_UPLOADED(isTorrentOnly = true),
    SESSION_DOWNLOADED,
}
