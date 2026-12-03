package com.dnfapps.arrmatey.downloadclient.api.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class QBittorrentProperties(
    @SerialName("save_path") val savePath: String = "",
    @SerialName("creation_date") val creationDate: Long = 0,
    @SerialName("piece_size") val pieceSize: Long = 0,
    @SerialName("pieces_num") val piecesNum: Long = 0,
    @SerialName("pieces_have") val piecesHave: Long = 0,
    @SerialName("comment") val comment: String = "",
    @SerialName("total_wasted") val totalWasted: Long = 0,
    @SerialName("total_uploaded") val totalUploaded: Long = 0,
    @SerialName("total_uploaded_session") val totalUploadedSession: Long = 0,
    @SerialName("total_downloaded") val totalDownloaded: Long = 0,
    @SerialName("total_downloaded_session") val totalDownloadedSession: Long = 0,
    @SerialName("up_limit") val upLimit: Long = 0,
    @SerialName("dl_limit") val dlLimit: Long = 0,
    @SerialName("time_elapsed") val timeElapsed: Long = 0,
    @SerialName("seeding_time") val seedingTime: Long = 0,
    @SerialName("nb_connections") val nbConnections: Int = 0,
    @SerialName("nb_connections_limit") val nbConnectionsLimit: Int = 0,
    @SerialName("share_ratio") val shareRatio: Double = 0.0,
    @SerialName("addition_date") val additionDate: Long = 0,
    @SerialName("completion_date") val completionDate: Long = 0,
    @SerialName("created_by") val createdBy: String = "",
    @SerialName("seeds") val seeds: Int = 0,
    @SerialName("seeds_total") val seedsTotal: Int = 0,
    @SerialName("peers") val peers: Int = 0,
    @SerialName("peers_total") val peersTotal: Int = 0,
    @SerialName("reannounce") val reannounce: Long = 0,
)

@Serializable
data class QBittorrentFile(
    @SerialName("index") val index: Int = 0,
    @SerialName("name") val name: String = "",
    @SerialName("size") val size: Long = 0,
    @SerialName("progress") val progress: Double = 0.0,
    @SerialName("priority") val priority: Int = 1,
    @SerialName("is_seed") val isSeed: Boolean? = null,
)

@Serializable
data class QBittorrentTracker(
    @SerialName("url") val url: String = "",
    @SerialName("status") val status: Int = 0,
    @SerialName("tier") val tier: String? = null,
    @SerialName("num_peers") val numPeers: Int = 0,
    @SerialName("num_seeds") val numSeeds: Int = 0,
    @SerialName("num_leeches") val numLeeches: Int = 0,
    @SerialName("num_downloaded") val numDownloaded: Long = 0,
    @SerialName("msg") val msg: String = "",
)

@Serializable
data class QBittorrentPeer(
    @SerialName("client") val client: String = "",
    @SerialName("country") val country: String = "",
    @SerialName("ip") val ip: String = "",
    @SerialName("port") val port: Int = 0,
    @SerialName("flags") val flags: String = "",
    @SerialName("progress") val progress: Double = 0.0,
    @SerialName("down_speed") val downSpeed: Long = 0,
    @SerialName("up_speed") val upSpeed: Long = 0,
)

@Serializable
data class QBittorrentPeersResponse(
    @SerialName("peers") val peers: Map<String, QBittorrentPeer> = emptyMap(),
)
