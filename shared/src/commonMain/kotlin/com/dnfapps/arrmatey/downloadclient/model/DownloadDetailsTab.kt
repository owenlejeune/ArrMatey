package com.dnfapps.arrmatey.downloadclient.model

import com.dnfapps.arrmatey.shared.MR
import com.dnfapps.arrmatey.shared.files
import com.dnfapps.arrmatey.shared.http_sources
import com.dnfapps.arrmatey.shared.overview
import com.dnfapps.arrmatey.shared.peers
import com.dnfapps.arrmatey.shared.trackers
import dev.icerock.moko.resources.StringResource
import kotlinx.serialization.Serializable

@Serializable
enum class DownloadDetailsTab(val resource: StringResource) {
    OVERVIEW(MR.strings.overview),
    FILES(MR.strings.files),
    TRACKERS(MR.strings.trackers),
    PEERS(MR.strings.peers),
    HTTP_SOURCES(MR.strings.http_sources),
}
