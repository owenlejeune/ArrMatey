package com.dnfapps.arrmatey.downloadclient.model

import kotlinx.serialization.Serializable

@Serializable
enum class DownloadGroupByMode(val isTorrentOnly: Boolean = false) {
    NONE,
    CATEGORY,
    STATUS,
    TRACKER(isTorrentOnly = true),
    SESSION_ACTIVITY,
}
