package com.dnfapps.arrmatey.downloadclient.api

import com.dnfapps.arrmatey.downloadclient.model.DownloadClientSystemOverview
import com.dnfapps.arrmatey.downloadclient.model.DownloadFile
import com.dnfapps.arrmatey.downloadclient.model.DownloadItem
import com.dnfapps.arrmatey.downloadclient.model.DownloadItemDetails
import com.dnfapps.arrmatey.downloadclient.model.DownloadPeer
import com.dnfapps.arrmatey.downloadclient.model.DownloadQueueAction
import com.dnfapps.arrmatey.downloadclient.model.DownloadTracker
import com.dnfapps.arrmatey.downloadclient.model.DownloadTransferInfo
import com.dnfapps.networking.NetworkResult

interface DownloadClientApi {
    suspend fun testConnection(): NetworkResult<Unit>

    suspend fun getDownloads(): NetworkResult<List<DownloadItem>>

    suspend fun pauseDownload(ids: List<String>): NetworkResult<Unit>

    suspend fun resumeDownload(ids: List<String>): NetworkResult<Unit>

    suspend fun forceStartDownload(ids: List<String>): NetworkResult<Unit> =
        NetworkResult.Error(message = "Force start is not supported for this client")

    suspend fun recheckDownload(ids: List<String>): NetworkResult<Unit> =
        NetworkResult.Error(message = "Recheck is not supported for this client")

    suspend fun reannounceDownload(ids: List<String>): NetworkResult<Unit> =
        NetworkResult.Error(message = "Re-announce is not supported for this client")

    suspend fun setQueuePriority(
        ids: List<String>,
        action: DownloadQueueAction,
    ): NetworkResult<Unit> =
        NetworkResult.Error(message = "Queue priority is not supported for this client")

    suspend fun addDownload(
        urlOrMagnet: String? = null,
        fileBytes: ByteArray? = null,
        fileName: String? = null,
        category: String? = null,
        savePath: String? = null,
        paused: Boolean = false,
    ): NetworkResult<Unit> =
        NetworkResult.Error(message = "Adding downloads is not supported for this client")

    suspend fun deleteDownload(
        ids: List<String>,
        deleteFiles: Boolean,
    ): NetworkResult<Unit>

    suspend fun getTransferInfo(): NetworkResult<DownloadTransferInfo>

    suspend fun getSystemOverview(): NetworkResult<DownloadClientSystemOverview>

    suspend fun getDownloadDetails(id: String): NetworkResult<DownloadItemDetails> =
        NetworkResult.Error(message = "Not implemented")

    suspend fun getDownloadFiles(id: String): NetworkResult<List<DownloadFile>> =
        NetworkResult.Error(message = "Not implemented")

    suspend fun getDownloadTrackers(id: String): NetworkResult<List<DownloadTracker>> =
        NetworkResult.Error(message = "Not implemented")

    suspend fun getDownloadPeers(id: String): NetworkResult<List<DownloadPeer>> =
        NetworkResult.Error(message = "Not implemented")
}
