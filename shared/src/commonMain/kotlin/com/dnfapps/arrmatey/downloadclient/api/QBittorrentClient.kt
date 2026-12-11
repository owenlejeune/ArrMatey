package com.dnfapps.arrmatey.downloadclient.api

import com.dnfapps.arrmatey.arr.api.model.ArrDiskSpace
import com.dnfapps.arrmatey.compose.utils.bytesAsFileSizeString
import com.dnfapps.arrmatey.downloadclient.api.model.QBittorrentFile
import com.dnfapps.arrmatey.downloadclient.api.model.QBittorrentPeersResponse
import com.dnfapps.arrmatey.downloadclient.api.model.QBittorrentProperties
import com.dnfapps.arrmatey.downloadclient.api.model.QBittorrentSyncMetadataResponse
import com.dnfapps.arrmatey.downloadclient.api.model.QBittorrentTorrent
import com.dnfapps.arrmatey.downloadclient.api.model.QBittorrentTracker
import com.dnfapps.arrmatey.downloadclient.api.model.QBittorrentTransferInfoResponse
import com.dnfapps.arrmatey.downloadclient.model.DownloadClient
import com.dnfapps.arrmatey.downloadclient.model.DownloadClientSystemOverview
import com.dnfapps.arrmatey.downloadclient.model.DownloadFile
import com.dnfapps.arrmatey.downloadclient.model.DownloadFilePriority
import com.dnfapps.arrmatey.downloadclient.model.DownloadItem
import com.dnfapps.arrmatey.downloadclient.model.DownloadItemDetails
import com.dnfapps.arrmatey.downloadclient.model.DownloadItemStatus
import com.dnfapps.arrmatey.downloadclient.model.DownloadPeer
import com.dnfapps.arrmatey.downloadclient.model.DownloadQueueAction
import com.dnfapps.arrmatey.downloadclient.model.DownloadTracker
import com.dnfapps.arrmatey.downloadclient.model.DownloadTransferInfo
import com.dnfapps.networking.NetworkResult
import com.dnfapps.networking.safeCall
import com.dnfapps.networking.safeGet
import io.ktor.client.HttpClient
import io.ktor.client.request.forms.FormDataContent
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.Parameters

class QBittorrentClient(
    private val downloadClient: DownloadClient,
    private val httpClient: HttpClient,
) : DownloadClientApi {
    private var authenticated: Boolean = false

    override suspend fun testConnection(): NetworkResult<Unit> {
        // Probe a real endpoint: /auth/login is unused with API keys and can pass even when data calls are rejected.
        return when (val authResult = ensureAuthenticated()) {
            is NetworkResult.Success -> {
                httpClient.safeCall<Unit> {
                    get("api/v2/app/version")
                }
            }
            is NetworkResult.Error -> authResult
            is NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    override suspend fun getDownloads(): NetworkResult<List<DownloadItem>> = authenticatedCall {
        httpClient
            .safeGet<List<QBittorrentTorrent>>("api/v2/torrents/info")
            .map { torrents -> torrents.map { it.toDownloadItem() } }
    }

    override suspend fun pauseDownload(ids: List<String>): NetworkResult<Unit> = authenticatedCall { postTorrentAction("api/v2/torrents/stop", ids) }

    override suspend fun resumeDownload(ids: List<String>): NetworkResult<Unit> = authenticatedCall { postTorrentAction("api/v2/torrents/start", ids) }

    override suspend fun forceStartDownload(ids: List<String>): NetworkResult<Unit> = authenticatedCall {
        httpClient.safeCall {
            post("api/v2/torrents/setForceStart") {
                setBody(
                    FormDataContent(
                        Parameters.build {
                            append("hashes", ids.joinToString("|"))
                            append("value", "true")
                        },
                    ),
                )
            }
            Unit
        }
    }

    override suspend fun recheckDownload(ids: List<String>): NetworkResult<Unit> =
        authenticatedCall { postTorrentAction("api/v2/torrents/recheck", ids) }

    override suspend fun reannounceDownload(ids: List<String>): NetworkResult<Unit> =
        authenticatedCall { postTorrentAction("api/v2/torrents/reannounce", ids) }

    override suspend fun setQueuePriority(
        ids: List<String>,
        action: DownloadQueueAction,
    ): NetworkResult<Unit> {
        val endpoint = when (action) {
            DownloadQueueAction.TOP -> "api/v2/torrents/topPrio"
            DownloadQueueAction.UP -> "api/v2/torrents/increasePrio"
            DownloadQueueAction.DOWN -> "api/v2/torrents/decreasePrio"
            DownloadQueueAction.BOTTOM -> "api/v2/torrents/bottomPrio"
        }
        return authenticatedCall { postTorrentAction(endpoint, ids) }
    }

    override suspend fun addDownload(
        urlOrMagnet: String?,
        fileBytes: ByteArray?,
        fileName: String?,
        category: String?,
        savePath: String?,
        paused: Boolean,
    ): NetworkResult<Unit> = authenticatedCall {
        httpClient.safeCall {
            post("api/v2/torrents/add") {
                setBody(
                    MultiPartFormDataContent(
                        formData {
                            urlOrMagnet?.takeIf { it.isNotBlank() }?.let { append("urls", it) }
                            fileBytes?.let { bytes ->
                                append(
                                    key = "torrents",
                                    value = bytes,
                                    headers = Headers.build {
                                        append(HttpHeaders.ContentType, "application/x-bittorrent")
                                        append(
                                            HttpHeaders.ContentDisposition,
                                            "filename=\"${fileName?.takeIf { it.isNotBlank() } ?: "download.torrent"}\"",
                                        )
                                    },
                                )
                            }
                            category?.takeIf { it.isNotBlank() }?.let { append("category", it) }
                            savePath?.takeIf { it.isNotBlank() }?.let { append("savepath", it) }
                            if (paused) {
                                append("paused", "true")
                                append("stopped", "true")
                            }
                        },
                    ),
                )
            }
            Unit
        }
    }

    override suspend fun deleteDownload(
        ids: List<String>,
        deleteFiles: Boolean,
    ): NetworkResult<Unit> = authenticatedCall {
        httpClient.safeCall {
            post("api/v2/torrents/delete") {
                setBody(
                    FormDataContent(
                        Parameters.build {
                            append("hashes", ids.joinToString("|"))
                            append("deleteFiles", deleteFiles.toString())
                        },
                    ),
                )
            }
            Unit
        }
    }

    suspend fun getSyncMetadata(): NetworkResult<QBittorrentSyncMetadataResponse> = authenticatedCall {
        val result = httpClient.safeGet<QBittorrentSyncMetadataResponse>("api/v2/sync/metadata")
        if (result is NetworkResult.Error && result.code == 404) {
            val maindata = httpClient.safeGet<QBittorrentSyncMetadataResponse>("api/v2/sync/maindata")
            if (maindata is NetworkResult.Error && maindata.code == 404) {
                httpClient.safeGet<QBittorrentSyncMetadataResponse>("sync/metadata")
            } else {
                maindata
            }
        } else {
            result
        }
    }

    override suspend fun getTransferInfo(): NetworkResult<DownloadTransferInfo> = authenticatedCall {
        if (downloadClient.showExternalIpAddress) {
            when (val syncResult = getSyncMetadata()) {
                is NetworkResult.Success -> {
                    val serverState = syncResult.data.serverState
                    NetworkResult.Success(
                        DownloadTransferInfo(
                            client = downloadClient,
                            downloadSpeed = serverState?.downloadSpeed ?: 0L,
                            uploadSpeed = serverState?.uploadSpeed ?: 0L,
                            externalIp = serverState?.lastExternalAddressV4?.takeIf { it.isNotBlank() },
                        ),
                    )
                }
                is NetworkResult.Error -> {
                    httpClient
                        .safeGet<QBittorrentTransferInfoResponse>("api/v2/transfer/info")
                        .map { info ->
                            DownloadTransferInfo(
                                client = downloadClient,
                                downloadSpeed = info.downloadSpeed,
                                uploadSpeed = info.uploadSpeed,
                            )
                        }
                }
                is NetworkResult.Loading -> NetworkResult.Loading
            }
        } else {
            httpClient
                .safeGet<QBittorrentTransferInfoResponse>("api/v2/transfer/info")
                .map { info ->
                    DownloadTransferInfo(
                        client = downloadClient,
                        downloadSpeed = info.downloadSpeed,
                        uploadSpeed = info.uploadSpeed,
                    )
                }
        }
    }

    override suspend fun getSystemOverview(): NetworkResult<DownloadClientSystemOverview> = authenticatedCall {
        val version = (httpClient.safeGet<String>("api/v2/app/version") as? NetworkResult.Success)?.data?.trim()
        val webApiVersion = (httpClient.safeGet<String>("api/v2/app/webapiVersion") as? NetworkResult.Success)?.data?.trim()
        val defaultSavePath = (httpClient.safeGet<String>("api/v2/app/defaultSavePath") as? NetworkResult.Success)?.data?.trim()
        val syncResult = getSyncMetadata()
        val serverState = (syncResult as? NetworkResult.Success)?.data?.serverState

        val downloadsResult = getDownloads()
        val downloads = (downloadsResult as? NetworkResult.Success)?.data.orEmpty()
        val activeCount = downloads.count { it.status == DownloadItemStatus.Downloading }

        val freeSpace = serverState?.freeSpaceOnDisk ?: 0L
        val diskPath = defaultSavePath?.takeIf { it.isNotBlank() }
        val diskSpaces = if (freeSpace > 0L) {
            listOf(
                ArrDiskSpace(
                    path = diskPath,
                    label = diskPath ?: "Free Disk Space",
                    freeSpace = freeSpace,
                    totalSpace = 0L,
                ),
            )
        } else {
            emptyList()
        }

        val transferInfo = DownloadTransferInfo(
            client = downloadClient,
            downloadSpeed = serverState?.downloadSpeed ?: 0L,
            uploadSpeed = serverState?.uploadSpeed ?: 0L,
            externalIp = serverState?.lastExternalAddressV4?.takeIf { it.isNotBlank() },
        )

        NetworkResult.Success(
            DownloadClientSystemOverview(
                version = version,
                webApiVersion = webApiVersion,
                downloadDir = diskPath,
                diskSpaces = diskSpaces,
                connectionStatus = serverState?.connectionStatus?.takeIf { it.isNotBlank() },
                dhtNodes = serverState?.dhtNodes,
                totalPeers = serverState?.totalPeerConnections,
                transferInfo = transferInfo,
                activeDownloadsCount = activeCount,
                alltimeDownloaded = serverState?.alltimeDl,
                alltimeUploaded = serverState?.alltimeUl,
            ),
        )
    }

    override suspend fun getDownloadDetails(id: String): NetworkResult<DownloadItemDetails> = authenticatedCall {
        httpClient.safeGet<QBittorrentProperties>("api/v2/torrents/properties?hash=$id").map { props ->
            DownloadItemDetails(
                id = id,
                hashV1 = id,
                savePath = props.savePath.takeIf { it.isNotBlank() },
                comment = props.comment.takeIf { it.isNotBlank() },
                pieces = if (props.piecesNum > 0) "${props.piecesHave} / ${props.piecesNum} (${props.pieceSize.bytesAsFileSizeString()})" else null,
                completedOn = props.completionDate.takeIf { it > 0 },
                createdBy = props.createdBy.takeIf { it.isNotBlank() },
                createdOn = props.creationDate.takeIf { it > 0 },
                timeActive = props.timeElapsed.takeIf { it > 0 },
                seedingTime = props.seedingTime.takeIf { it > 0 },
                downloadedSession = props.totalDownloadedSession.takeIf { it > 0 },
                uploadedSession = props.totalUploadedSession.takeIf { it > 0 },
                reannounceIn = props.reannounce.takeIf { it > 0 },
                connections = props.nbConnections,
                maxConnections = props.nbConnectionsLimit,
                seedsConnected = props.seeds,
                seedsTotal = props.seedsTotal,
                peersConnected = props.peers,
                peersTotal = props.peersTotal,
                wastedBytes = props.totalWasted.takeIf { it > 0 },
                availability = props.shareRatio,
            )
        }
    }

    override suspend fun getDownloadFiles(id: String): NetworkResult<List<DownloadFile>> = authenticatedCall {
        httpClient.safeGet<List<QBittorrentFile>>("api/v2/torrents/files?hash=$id").map { files ->
            files.map { file ->
                DownloadFile(
                    id = file.index.toString(),
                    name = file.name.substringAfterLast('/'),
                    path = file.name,
                    size = file.size,
                    downloaded = (file.size.toDouble() * file.progress).toLong(),
                    progress = file.progress,
                    priority = when (file.priority) {
                        0 -> DownloadFilePriority.DONT_DOWNLOAD
                        6, 7 -> DownloadFilePriority.HIGH
                        else -> DownloadFilePriority.NORMAL
                    },
                )
            }
        }
    }

    override suspend fun getDownloadTrackers(id: String): NetworkResult<List<DownloadTracker>> = authenticatedCall {
        httpClient.safeGet<List<QBittorrentTracker>>("api/v2/torrents/trackers?hash=$id").map { trackers ->
            trackers
                .filter { it.url.startsWith("http") || it.url.startsWith("udp") }
                .map { tracker ->
                    DownloadTracker(
                        url = tracker.url,
                        status = when (tracker.status) {
                            0 -> "Disabled"
                            1 -> "Not contacted"
                            2 -> "Working"
                            3 -> "Updating"
                            else -> tracker.msg.ifBlank { "Unknown" }
                        },
                        message = tracker.msg,
                        peers = tracker.numPeers,
                        seeds = tracker.numSeeds,
                        leeches = tracker.numLeeches,
                        downloaded = tracker.numDownloaded,
                    )
                }
        }
    }

    override suspend fun getDownloadPeers(id: String): NetworkResult<List<DownloadPeer>> = authenticatedCall {
        val result = httpClient.safeGet<QBittorrentPeersResponse>("api/v2/sync/torrentPeers?rid=0&hash=$id")
        when (result) {
            is NetworkResult.Success -> {
                val peers = result.data.peers.values.map { peer ->
                    DownloadPeer(
                        ip = peer.ip,
                        port = peer.port,
                        client = peer.client,
                        country = peer.country,
                        downloadSpeed = peer.downSpeed,
                        uploadSpeed = peer.upSpeed,
                        progress = peer.progress,
                        flags = peer.flags,
                    )
                }
                NetworkResult.Success(peers)
            }
            is NetworkResult.Error -> result
            is NetworkResult.Loading -> result
        }
    }

    // Re-login and retry once on 401/403 so an expired session cookie recovers automatically.
    private suspend fun <T> authenticatedCall(block: suspend () -> NetworkResult<T>): NetworkResult<T> {
        when (val auth = ensureAuthenticated()) {
            is NetworkResult.Error -> return auth
            is NetworkResult.Loading -> return NetworkResult.Loading
            is NetworkResult.Success -> Unit
        }
        val first = block()
        if (first is NetworkResult.Error && (first.code == 401 || first.code == 403)) {
            authenticated = false
            when (val reAuth = ensureAuthenticated()) {
                is NetworkResult.Error -> return reAuth
                is NetworkResult.Loading -> return NetworkResult.Loading
                is NetworkResult.Success -> return block()
            }
        }
        return first
    }

    private suspend fun ensureAuthenticated(): NetworkResult<Unit> {
        if (authenticated) return NetworkResult.Success(Unit)

        // API-key auth is stateless via Authorization: Bearer; /auth/login rejects keys and repeated failures IP-ban.
        if (downloadClient.apiKey.value.isNotEmpty()) {
            authenticated = true
            return NetworkResult.Success(Unit)
        }

        // Nothing to log in with; rely on WebUI subnet whitelist / disabled auth.
        if (downloadClient.username.value.isEmpty() && downloadClient.password.value.isEmpty()) {
            authenticated = true
            return NetworkResult.Success(Unit)
        }

        val loginResult =
            httpClient.safeCall {
                post("api/v2/auth/login") {
                    setBody(
                        FormDataContent(
                            Parameters.build {
                                append("username", downloadClient.username.value)
                                append("password", downloadClient.password.value)
                            },
                        ),
                    )
                }
                Unit
            }

        return when (loginResult) {
            is NetworkResult.Success -> {
                authenticated = true
                NetworkResult.Success(Unit)
            }
            is NetworkResult.Error -> {
                authenticated = false
                loginResult
            }
            is NetworkResult.Loading -> loginResult
        }
    }

    private suspend fun postTorrentAction(
        endpoint: String,
        hashes: List<String>,
    ): NetworkResult<Unit> = httpClient.safeCall {
        post(endpoint) {
            setBody(
                FormDataContent(
                    Parameters.build {
                        append("hashes", hashes.joinToString("|"))
                    },
                ),
            )
        }
    }

    private fun QBittorrentTorrent.toDownloadItem(): DownloadItem = DownloadItem(
        client = downloadClient,
        id = hash,
        name = name,
        size = size,
        downloaded = downloaded,
        progress = progress,
        downloadSpeed = downloadSpeed,
        uploadSpeed = uploadSpeed,
        eta = eta,
        status = DownloadItemStatus.from(state),
        category = category,
        addedOn = addedOn,
        tags = tags.split(",").map { it.trim() }.filter { it.isNotBlank() },
        uploadedSession = uploadedSession,
        downloadedSession = downloadedSession,
        uploadedTotal = uploadedTotal,
        ratio = ratio,
    )
}
