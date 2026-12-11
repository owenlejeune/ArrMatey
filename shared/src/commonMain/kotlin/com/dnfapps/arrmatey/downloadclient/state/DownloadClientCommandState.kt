package com.dnfapps.arrmatey.downloadclient.state

import dev.icerock.moko.resources.StringResource

sealed interface DownloadClientCommandState {
    object Initial : DownloadClientCommandState

    object Loading : DownloadClientCommandState

    object Success : DownloadClientCommandState

    data class Error(
        val code: Int? = null,
        val message: String? = null,
        val messageResource: StringResource? = null,
        val cause: Throwable? = null,
    ) : DownloadClientCommandState
}
