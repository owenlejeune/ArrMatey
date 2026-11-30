package com.dnfapps.arrmatey.downloadclient.model

import kotlinx.serialization.Serializable

@Serializable
data class DownloadItemDetails(
    val id: String,
    val hashV1: String? = null,
    val hashV2: String? = null,
    val isPrivate: Boolean? = null,
    val savePath: String? = null,
    val comment: String? = null,
    val pieces: String? = null,
    val completedOn: Long? = null,
    val createdBy: String? = null,
    val createdOn: Long? = null,
    val timeActive: Long? = null,
    val seedingTime: Long? = null,
    val downloadedSession: Long? = null,
    val uploadedSession: Long? = null,
    val reannounceIn: Long? = null,
    val lastActivity: Long? = null,
    val lastSeenComplete: Long? = null,
    val connections: Int? = null,
    val maxConnections: Int? = null,
    val seedsConnected: Int? = null,
    val seedsTotal: Int? = null,
    val peersConnected: Int? = null,
    val peersTotal: Int? = null,
    val wastedBytes: Long? = null,
    val availability: Double? = null,
    val popularity: Double? = null,
    val httpSources: List<String> = emptyList(),
)
