package com.dnfapps.arrmatey.downloadclient.model

import com.dnfapps.arrmatey.shared.MR
import com.dnfapps.arrmatey.shared.category
import com.dnfapps.arrmatey.shared.group_none
import com.dnfapps.arrmatey.shared.group_session_activity
import com.dnfapps.arrmatey.shared.status
import com.dnfapps.arrmatey.shared.trackers
import dev.icerock.moko.resources.StringResource
import kotlinx.serialization.Serializable

@Serializable
enum class DownloadGroupByMode(val resource: StringResource, val isTorrentOnly: Boolean = false) {
    NONE(MR.strings.group_none),
    CATEGORY(MR.strings.category),
    STATUS(MR.strings.status),
    TRACKER(MR.strings.trackers, isTorrentOnly = true),
    SESSION_ACTIVITY(MR.strings.group_session_activity),
}
