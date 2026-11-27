package com.dnfapps.arrmatey.downloadclient.model

import com.dnfapps.arrmatey.shared.MR
import com.dnfapps.arrmatey.shared.download_card_compact
import com.dnfapps.arrmatey.shared.download_card_detailed_grid
import com.dnfapps.arrmatey.shared.download_card_standard
import dev.icerock.moko.resources.StringResource
import kotlinx.serialization.Serializable

@Serializable
enum class DownloadLayoutMode(val resource: StringResource) {
    COMPACT(MR.strings.download_card_compact),
    STANDARD(MR.strings.download_card_standard),
    DETAILED_GRID(MR.strings.download_card_detailed_grid),
}
