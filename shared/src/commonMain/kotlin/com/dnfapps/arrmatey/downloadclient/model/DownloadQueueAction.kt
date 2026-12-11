package com.dnfapps.arrmatey.downloadclient.model

import com.dnfapps.arrmatey.shared.MR
import com.dnfapps.arrmatey.shared.queue_move_bottom
import com.dnfapps.arrmatey.shared.queue_move_down
import com.dnfapps.arrmatey.shared.queue_move_top
import com.dnfapps.arrmatey.shared.queue_move_up
import dev.icerock.moko.resources.StringResource

enum class DownloadQueueAction(val resource: StringResource) {
    TOP(MR.strings.queue_move_top),
    UP(MR.strings.queue_move_up),
    DOWN(MR.strings.queue_move_down),
    BOTTOM(MR.strings.queue_move_bottom),
}
