package com.dnfapps.arrmatey.downloadclient.api

import com.dnfapps.arrmatey.arr.api.model.ArrDiskSpace
import com.dnfapps.arrmatey.downloadclient.api.model.DelugeJsonRpcRequest
import com.dnfapps.arrmatey.downloadclient.api.model.DelugeJsonRpcResponse
import com.dnfapps.arrmatey.downloadclient.api.model.DelugeSessionStatus
import com.dnfapps.arrmatey.downloadclient.api.model.DelugeTorrentData
import com.dnfapps.arrmatey.downloadclient.model.DownloadClient
import com.dnfapps.arrmatey.downloadclient.model.DownloadClientSystemOverview
import com.dnfapps.arrmatey.downloadclient.model.DownloadItem
import com.dnfapps.arrmatey.downloadclient.model.DownloadItemStatus
import com.dnfapps.arrmatey.downloadclient.model.DownloadQueueAction
import com.dnfapps.arrmatey.downloadclient.model.DownloadTransferInfo
import com.dnfapps.networking.NetworkResult
import com.dnfapps.networking.safePost
import io.ktor.client.HttpClient
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlin.io.encoding.Base64

class DelugeClient(
    private val downloadClient: DownloadClient,
    private val httpClient: HttpClient,
) : DownloadClientApi {
    private var authenticated: Boolean = false
    private var requestId: Int = 0

    override suspend fun testConnection(): NetworkResult<Unit> {
        // Reset authentication state for test
        authenticated = false
        return ensureAuthenticated()
    }

    override suspend fun getDownloads(): NetworkResult<List<DownloadItem>> = when (val authResult = ensureAuthenticated()) {
        is NetworkResult.Success -> {
            when (
                val torrentsResult =
                    callDeluge<Map<String, DelugeTorrentData>>(
                        method = "core.get_torrents_status",
                        params =
                        listOf(
                            buildJsonObject {},
                            buildJsonArray {
                                add(JsonPrimitive("name"))
                                add(JsonPrimitive("total_size"))
                                add(JsonPrimitive("progress"))
                                add(JsonPrimitive("download_payload_rate"))
                                add(JsonPrimitive("upload_payload_rate"))
                                add(JsonPrimitive("eta"))
                                add(JsonPrimitive("state"))
                                add(JsonPrimitive("label"))
                                add(JsonPrimitive("time_added"))
                                add(JsonPrimitive("hash"))
                            },
                        ),
                    )
            ) {
                is NetworkResult.Success -> {
                    when (val rpcResult = torrentsResult.data.resultOrError()) {
                        is NetworkResult.Success -> {
                            NetworkResult.Success(rpcResult.data.values.map { it.toDownloadItem() })
                        }
                        is NetworkResult.Error -> rpcResult
                        is NetworkResult.Loading -> rpcResult
                    }
                }
                is NetworkResult.Error -> torrentsResult
                is NetworkResult.Loading -> torrentsResult
            }
        }
        is NetworkResult.Error -> authResult
        is NetworkResult.Loading -> NetworkResult.Loading
    }

    override suspend fun pauseDownload(ids: List<String>): NetworkResult<Unit> = when (val authResult = ensureAuthenticated()) {
        is NetworkResult.Success -> {
            executeTorrentAction(
                method = "core.pause_torrent",
                ids = ids,
            )
        }
        is NetworkResult.Error -> authResult
        is NetworkResult.Loading -> NetworkResult.Loading
    }

    override suspend fun resumeDownload(ids: List<String>): NetworkResult<Unit> = when (val authResult = ensureAuthenticated()) {
        is NetworkResult.Success -> {
            executeTorrentAction(
                method = "core.resume_torrent",
                ids = ids,
            )
        }
        is NetworkResult.Error -> authResult
        is NetworkResult.Loading -> NetworkResult.Loading
    }

    override suspend fun recheckDownload(ids: List<String>): NetworkResult<Unit> = when (val authResult = ensureAuthenticated()) {
        is NetworkResult.Success -> executeTorrentAction(method = "core.force_recheck", ids = ids)
        is NetworkResult.Error -> authResult
        is NetworkResult.Loading -> NetworkResult.Loading
    }

    override suspend fun reannounceDownload(ids: List<String>): NetworkResult<Unit> = when (val authResult = ensureAuthenticated()) {
        is NetworkResult.Success -> executeTorrentAction(method = "core.force_reannounce", ids = ids)
        is NetworkResult.Error -> authResult
        is NetworkResult.Loading -> NetworkResult.Loading
    }

    override suspend fun setQueuePriority(
        ids: List<String>,
        action: DownloadQueueAction,
    ): NetworkResult<Unit> = when (val authResult = ensureAuthenticated()) {
        is NetworkResult.Success -> {
            val method = when (action) {
                DownloadQueueAction.TOP -> "core.queue_top"
                DownloadQueueAction.UP -> "core.queue_up"
                DownloadQueueAction.DOWN -> "core.queue_down"
                DownloadQueueAction.BOTTOM -> "core.queue_bottom"
            }
            executeTorrentAction(method = method, ids = ids)
        }
        is NetworkResult.Error -> authResult
        is NetworkResult.Loading -> NetworkResult.Loading
    }

    override suspend fun addDownload(
        urlOrMagnet: String?,
        fileBytes: ByteArray?,
        fileName: String?,
        category: String?,
        savePath: String?,
        paused: Boolean,
    ): NetworkResult<Unit> = when (val authResult = ensureAuthenticated()) {
        is NetworkResult.Success -> {
            val options = buildJsonObject {
                put("add_paused", paused)
                savePath?.takeIf { it.isNotBlank() }?.let { put("download_location", it) }
            }
            when {
                fileBytes != null -> {
                    val name = fileName?.takeIf { it.isNotBlank() } ?: "download.torrent"
                    when (
                        val result = callDeluge<JsonElement>(
                            method = "core.add_torrent_file",
                            params = listOf(JsonPrimitive(name), JsonPrimitive(Base64.encode(fileBytes)), options),
                        )
                    ) {
                        is NetworkResult.Success -> NetworkResult.Success(Unit)
                        is NetworkResult.Error -> result
                        is NetworkResult.Loading -> result
                    }
                }
                !urlOrMagnet.isNullOrBlank() -> {
                    val method = if (urlOrMagnet.startsWith("magnet:", ignoreCase = true)) {
                        "core.add_torrent_magnet"
                    } else {
                        "core.add_torrent_url"
                    }
                    when (
                        val result = callDeluge<JsonElement>(
                            method = method,
                            params = listOf(JsonPrimitive(urlOrMagnet), options),
                        )
                    ) {
                        is NetworkResult.Success -> NetworkResult.Success(Unit)
                        is NetworkResult.Error -> result
                        is NetworkResult.Loading -> result
                    }
                }
                else -> NetworkResult.Error(message = "No URL, magnet, or file provided")
            }
        }
        is NetworkResult.Error -> authResult
        is NetworkResult.Loading -> NetworkResult.Loading
    }

    override suspend fun deleteDownload(
        ids: List<String>,
        deleteFiles: Boolean,
    ): NetworkResult<Unit> = when (val authResult = ensureAuthenticated()) {
        is NetworkResult.Success -> {
            var lastError: NetworkResult.Error? = null
            for (id in ids) {
                val result =
                    callDeluge<JsonElement>(
                        method = "core.remove_torrent",
                        params = listOf(JsonPrimitive(id), JsonPrimitive(deleteFiles)),
                    )
                if (result is NetworkResult.Error) {
                    lastError = result
                }
            }
            lastError ?: NetworkResult.Success(Unit)
        }
        is NetworkResult.Error -> authResult
        is NetworkResult.Loading -> NetworkResult.Loading
    }

    suspend fun getExternalIp(): NetworkResult<String> = when (val authResult = ensureAuthenticated()) {
        is NetworkResult.Success -> {
            when (val result = callDeluge<String>(method = "core.get_external_ip", params = emptyList())) {
                is NetworkResult.Success -> result.data.resultOrError()
                is NetworkResult.Error -> result
                is NetworkResult.Loading -> result
            }
        }
        is NetworkResult.Error -> authResult
        is NetworkResult.Loading -> NetworkResult.Loading
    }

    override suspend fun getTransferInfo(): NetworkResult<DownloadTransferInfo> = when (val authResult = ensureAuthenticated()) {
        is NetworkResult.Success -> {
            when (
                val result =
                    callDeluge<DelugeSessionStatus>(
                        method = "core.get_session_status",
                        params =
                        listOf(
                            buildJsonArray {
                                add(JsonPrimitive("download_rate"))
                                add(JsonPrimitive("upload_rate"))
                            },
                        ),
                    )
            ) {
                is NetworkResult.Success -> {
                    when (val rpcResult = result.data.resultOrError()) {
                        is NetworkResult.Success -> {
                            val externalIp =
                                if (downloadClient.showExternalIpAddress) {
                                    when (val ipResult = getExternalIp()) {
                                        is NetworkResult.Success -> ipResult.data.takeIf { it.isNotBlank() }
                                        else -> null
                                    }
                                } else {
                                    null
                                }
                            NetworkResult.Success(
                                DownloadTransferInfo(
                                    client = downloadClient,
                                    downloadSpeed = rpcResult.data.downloadRate.toLong(),
                                    uploadSpeed = rpcResult.data.uploadRate.toLong(),
                                    externalIp = externalIp,
                                ),
                            )
                        }
                        is NetworkResult.Error -> rpcResult
                        is NetworkResult.Loading -> rpcResult
                    }
                }
                is NetworkResult.Error -> result
                is NetworkResult.Loading -> result
            }
        }
        is NetworkResult.Error -> authResult
        is NetworkResult.Loading -> NetworkResult.Loading
    }

    override suspend fun getSystemOverview(): NetworkResult<DownloadClientSystemOverview> = when (val authResult = ensureAuthenticated()) {
        is NetworkResult.Success -> {
            val versionResult = callDeluge<String>("daemon.get_version", emptyList())
            val version = (versionResult as? NetworkResult.Success)?.data?.resultOrError()?.let { (it as? NetworkResult.Success)?.data }

            val configResult = callDeluge<Map<String, JsonElement>>(
                method = "core.get_config",
                params = listOf(buildJsonArray { add(JsonPrimitive("download_location")) }),
            )
            val downloadLocation = (configResult as? NetworkResult.Success)?.data?.resultOrError()?.let {
                (it as? NetworkResult.Success)?.data?.get("download_location")?.jsonPrimitive?.contentOrNull
            }

            val diskSpaces = buildList {
                if (downloadLocation != null) {
                    val spaceResult = callDeluge<Long>(
                        method = "core.get_free_space",
                        params = listOf(JsonPrimitive(downloadLocation)),
                    )
                    val freeBytes = (spaceResult as? NetworkResult.Success)?.data?.resultOrError()?.let {
                        (it as? NetworkResult.Success)?.data
                    }
                    if (freeBytes != null && freeBytes > 0L) {
                        add(ArrDiskSpace(path = downloadLocation, label = "Download Folder", freeSpace = freeBytes, totalSpace = 0L))
                    }
                }
            }

            val transferResult = getTransferInfo()
            val transferInfo = (transferResult as? NetworkResult.Success)?.data

            val downloadsResult = getDownloads()
            val downloads = (downloadsResult as? NetworkResult.Success)?.data.orEmpty()
            val activeCount = downloads.count { it.status == DownloadItemStatus.Downloading }

            NetworkResult.Success(
                DownloadClientSystemOverview(
                    version = version,
                    downloadDir = downloadLocation,
                    diskSpaces = diskSpaces,
                    transferInfo = transferInfo,
                    activeDownloadsCount = activeCount,
                ),
            )
        }
        is NetworkResult.Error -> authResult
        is NetworkResult.Loading -> NetworkResult.Loading
    }

    private suspend fun ensureAuthenticated(): NetworkResult<Unit> {
        if (authenticated) return NetworkResult.Success(Unit)

        // Deluge requires an empty password string if no password is set
        val password = downloadClient.password.value.ifBlank { "" }

        val loginResult =
            callDeluge<Boolean>(
                method = "auth.login",
                params = listOf(JsonPrimitive(password)),
            )

        return when (loginResult) {
            is NetworkResult.Success -> {
                when (val rpcResult = loginResult.data.resultOrError()) {
                    is NetworkResult.Success -> {
                        if (rpcResult.data) {
                            authenticated = true
                            NetworkResult.Success(Unit)
                        } else {
                            authenticated = false
                            NetworkResult.Error(
                                message = "Deluge authentication failed. Please check your password.",
                                code = 401,
                            )
                        }
                    }
                    is NetworkResult.Error -> {
                        authenticated = false
                        NetworkResult.Error(
                            message = "Deluge authentication error: ${rpcResult.message}",
                            code = rpcResult.code,
                        )
                    }
                    is NetworkResult.Loading -> rpcResult
                }
            }
            is NetworkResult.Error -> {
                authenticated = false
                NetworkResult.Error(
                    message = "Failed to connect to Deluge: ${loginResult.message}",
                    code = loginResult.code,
                )
            }
            is NetworkResult.Loading -> loginResult
        }
    }

    private suspend fun executeTorrentAction(
        method: String,
        ids: List<String>,
    ): NetworkResult<Unit> = when (
        val result =
            callDeluge<JsonElement>(
                method = method,
                params =
                listOf(
                    buildJsonArray {
                        ids.forEach { id ->
                            add(JsonPrimitive(id))
                        }
                    },
                ),
            )
    ) {
        is NetworkResult.Success -> result.data.toUnitResult()
        is NetworkResult.Error -> result
        is NetworkResult.Loading -> result
    }

    private suspend inline fun <reified T> callDeluge(
        method: String,
        params: List<JsonElement> = emptyList(),
    ): NetworkResult<DelugeJsonRpcResponse<T>> {
        // Try multiple possible endpoints
        val endpoints = listOf("json", "api/json", "/json")

        var lastError: NetworkResult.Error? = null

        for (endpoint in endpoints) {
            val result =
                httpClient.safePost<DelugeJsonRpcResponse<T>>(endpoint) {
                    contentType(ContentType.Application.Json)
                    setBody(
                        DelugeJsonRpcRequest(
                            method = method,
                            params = params,
                            id = nextRequestId(),
                        ),
                    )
                }

            when (result) {
                is NetworkResult.Success -> return result
                is NetworkResult.Error -> {
                    // If we get a 404, try the next endpoint
                    if (result.code == 404) {
                        lastError = result
                        continue
                    }
                    // For other errors, return immediately
                    return result
                }
                else -> return result
            }
        }

        // If all endpoints failed with 404, return the last error
        return lastError ?: NetworkResult.Error(
            message = "Could not find Deluge JSON-RPC endpoint",
        )
    }

    private fun <T> DelugeJsonRpcResponse<T>.resultOrError(): NetworkResult<T> {
        // Check for RPC error
        if (error != null && error != JsonNull) {
            val errorMessage =
                try {
                    when {
                        error is JsonPrimitive && error.isString ->
                            error.jsonPrimitive.content
                        error is JsonPrimitive ->
                            error.toString()
                        error.jsonObject.containsKey("message") ->
                            error.jsonObject["message"]?.jsonPrimitive?.content ?: "Unknown error"
                        else ->
                            error.toString()
                    }
                } catch (e: Exception) {
                    error.toString()
                }

            return NetworkResult.Error(
                message = "Deluge RPC error: $errorMessage",
            )
        }

        val rpcResult =
            result
                ?: return NetworkResult.Error(message = "Missing Deluge RPC result")

        return NetworkResult.Success(rpcResult)
    }

    private fun DelugeJsonRpcResponse<JsonElement>.toUnitResult(): NetworkResult<Unit> = if (error != null && error != JsonNull) {
        val errorMessage =
            try {
                when {
                    error is JsonPrimitive && error.isString ->
                        error.jsonPrimitive.content
                    else ->
                        error.toString()
                }
            } catch (e: Exception) {
                error.toString()
            }

        NetworkResult.Error(message = "Deluge RPC error: $errorMessage")
    } else {
        NetworkResult.Success(Unit)
    }

    private fun DelugeTorrentData.toDownloadItem(): DownloadItem {
        val coercedProgress = (progress / 100.0).coerceIn(0.0, 1.0)
        return DownloadItem(
            client = downloadClient,
            id = hash,
            name = name,
            size = totalSize,
            downloaded = (totalSize.toDouble() * coercedProgress).toLong(),
            progress = coercedProgress,
            downloadSpeed = downloadPayloadRate.toLong(),
            uploadSpeed = uploadPayloadRate.toLong(),
            eta = eta,
            status = DownloadItemStatus.from(state),
            category = label,
            addedOn = timeAdded,
            uploadedTotal = totalUploaded,
            uploadedSession = totalUploaded,
            ratio = ratio,
        )
    }

    private fun nextRequestId(): Int {
        requestId += 1
        return requestId
    }
}
