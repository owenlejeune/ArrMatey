package com.dnfapps.arrmatey.mediaserver.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.dnfapps.arrmatey.database.EncryptedString
import com.dnfapps.arrmatey.instances.model.InstanceHeader
import com.dnfapps.arrmatey.instances.model.TlsTrustMode
import com.dnfapps.arrmatey.utils.getNetworkUtils

@Entity(
    tableName = "media_server_integrations",
    indices = [
        Index(value = ["serverType"], unique = true),
    ],
)
data class MediaServerIntegration(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val serverType: MediaServerType,
    val label: String,
    val url: String,
    val token: EncryptedString,
    val userId: String? = null,
    val username: String? = null,
    val clientIdentifier: String,
    val serverId: String? = null,
    val enabled: Boolean = true,
    val localNetworkEnabled: Boolean = false,
    val localNetworkSsids: List<String> = emptyList(),
    val localNetworkEndpoint: String? = null,
    val headers: List<InstanceHeader> = emptyList(),
    val tlsTrustMode: TlsTrustMode = TlsTrustMode.SystemDefault,
    val customCaCertificate: String? = null,
) {
    fun getEffectiveBaseUrl(): String = getEffectiveBaseUrlForNetwork(isUsingLocalNetwork())

    fun getEffectiveBaseUrlForNetwork(isLocalNetwork: Boolean): String = if (isLocalNetwork && !localNetworkEndpoint.isNullOrBlank()) {
        localNetworkEndpoint
    } else {
        url
    }

    fun isUsingLocalNetwork(): Boolean = isUsingLocalNetworkForSsid(safeCurrentWifiSsid())

    fun isUsingLocalNetworkForSsid(currentSsid: String?): Boolean = localNetworkEnabled &&
        !localNetworkEndpoint.isNullOrBlank() &&
        currentSsid != null &&
        localNetworkSsids.any { it.equals(currentSsid, ignoreCase = true) }

    fun getActiveHeaders(): List<InstanceHeader> {
        val currentSsid = safeCurrentWifiSsid()
        return getActiveHeadersForNetwork(isUsingLocalNetworkForSsid(currentSsid), currentSsid)
    }

    fun getActiveHeadersForNetwork(
        isLocalNetwork: Boolean,
        currentSsid: String?,
    ): List<InstanceHeader> = headers.filter { it.shouldSend(isLocalNetwork, currentSsid) }

    private fun safeCurrentWifiSsid(): String? = try {
        getNetworkUtils().getCurrentWifiSsid()
    } catch (e: Exception) {
        null
    }
}
