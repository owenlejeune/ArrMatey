package com.dnfapps.arrmatey.downloadclient.model

import com.dnfapps.arrmatey.shared.MR
import com.dnfapps.arrmatey.shared.priority_dont_download
import com.dnfapps.arrmatey.shared.priority_high
import com.dnfapps.arrmatey.shared.priority_low
import com.dnfapps.arrmatey.shared.priority_maximal
import com.dnfapps.arrmatey.shared.priority_normal
import dev.icerock.moko.resources.StringResource
import kotlinx.serialization.Serializable

@Serializable
enum class DownloadFilePriority(val resource: StringResource) {
    DONT_DOWNLOAD(MR.strings.priority_dont_download),
    LOW(MR.strings.priority_low),
    NORMAL(MR.strings.priority_normal),
    HIGH(MR.strings.priority_high),
    MAXIMAL(MR.strings.priority_maximal),
}
