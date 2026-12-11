package com.dnfapps.arrmatey.downloadclient.model

import com.dnfapps.arrmatey.shared.MR
import com.dnfapps.arrmatey.shared.download_card_compact
import com.dnfapps.arrmatey.shared.download_card_detailed_grid
import com.dnfapps.arrmatey.shared.download_card_standard
import com.dnfapps.arrmatey.shared.download_card_table
import dev.icerock.moko.resources.StringResource
import kotlinx.serialization.Serializable

@Serializable
enum class DownloadLayoutMode(
    val resource: StringResource,
    val isLargeScreenOnly: Boolean = false,
) {
    COMPACT(MR.strings.download_card_compact),
    STANDARD(MR.strings.download_card_standard),
    DETAILED_GRID(MR.strings.download_card_detailed_grid),
    TABLE(MR.strings.download_card_table, isLargeScreenOnly = true),
}
