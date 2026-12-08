package com.dnfapps.arrmatey.downloadclient.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.dnfapps.arrmatey.database.EncryptedString
import com.dnfapps.arrmatey.instances.model.InstanceHeader
import com.dnfapps.arrmatey.instances.model.TlsTrustMode
import com.dnfapps.arrmatey.utils.getNetworkUtils

@Entity(
    tableName = "download_clients",
    indices = [
        Index(value = ["url"], unique = true),
        Index(value = ["label"], unique = true),
    ],
)
data class DownloadClient(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: DownloadClientType,
    val label: String,
    val url: String,
    val username: EncryptedString = EncryptedString(""),
    val password: EncryptedString = EncryptedString(""),
    val apiKey: EncryptedString = EncryptedString(""),
    val noApiKeyRequired: Boolean = false,
    val selected: Boolean = false,
    val headers: List<InstanceHeader> = emptyList(),
    val localNetworkEnabled: Boolean = false,
    val localNetworkSsids: List<String> = emptyList(),
    val localNetworkEndpoint: String? = null,
    val showExternalIpAddress: Boolean = false,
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
