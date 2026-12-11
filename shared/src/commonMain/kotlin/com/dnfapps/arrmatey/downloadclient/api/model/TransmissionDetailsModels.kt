package com.dnfapps.arrmatey.downloadclient.api.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class TransmissionFile(
    @SerialName("bytesCompleted") val bytesCompleted: Long = 0,
    @SerialName("length") val length: Long = 0,
    @SerialName("name") val name: String = "",
)

@Serializable
data class TransmissionFileStat(
    @SerialName("bytesCompleted") val bytesCompleted: Long = 0,
    @SerialName("wanted") val wanted: Boolean = true,
    @SerialName("priority") val priority: Int = 0,
)

@Serializable
data class TransmissionTracker(
    @SerialName("id") val id: Int = 0,
    @SerialName("announce") val announce: String = "",
    @SerialName("tier") val tier: Int = 0,
)

@Serializable
data class TransmissionTrackerStat(
    @SerialName("id") val id: Int = 0,
    @SerialName("announce") val announce: String = "",
    @SerialName("seederCount") val seederCount: Int = 0,
    @SerialName("leecherCount") val leecherCount: Int = 0,
    @SerialName("downloadCount") val downloadCount: Long = 0,
    @SerialName("lastAnnounceResult") val lastAnnounceResult: String = "",
)

@Serializable
data class TransmissionPeer(
    @SerialName("address") val address: String = "",
    @SerialName("port") val port: Int = 0,
    @SerialName("clientName") val clientName: String = "",
    @SerialName("progress") val progress: Double = 0.0,
    @SerialName("rateToClient") val rateToClient: Long = 0,
    @SerialName("rateToPeer") val rateToPeer: Long = 0,
    @SerialName("flagStr") val flagStr: String = "",
)

@Serializable
data class TransmissionDetailsTorrent(
    @SerialName("id") val id: Int = 0,
    @SerialName("hashString") val hashString: String = "",
    @SerialName("comment") val comment: String = "",
    @SerialName("creator") val creator: String = "",
    @SerialName("dateCreated") val dateCreated: Long = 0,
    @SerialName("downloadDir") val downloadDir: String = "",
    @SerialName("isPrivate") val isPrivate: Boolean = false,
    @SerialName("pieceCount") val pieceCount: Int = 0,
    @SerialName("pieceSize") val pieceSize: Long = 0,
    @SerialName("secondsDownloading") val secondsDownloading: Long = 0,
    @SerialName("secondsSeeding") val secondsSeeding: Long = 0,
    @SerialName("peersConnected") val peersConnected: Int = 0,
    @SerialName("uploadedEver") val uploadedEver: Long = 0,
    @SerialName("downloadedEver") val downloadedEver: Long = 0,
    @SerialName("files") val files: List<TransmissionFile> = emptyList(),
    @SerialName("fileStats") val fileStats: List<TransmissionFileStat> = emptyList(),
    @SerialName("trackers") val trackers: List<TransmissionTracker> = emptyList(),
    @SerialName("trackerStats") val trackerStats: List<TransmissionTrackerStat> = emptyList(),
    @SerialName("peers") val peers: List<TransmissionPeer> = emptyList(),
)
