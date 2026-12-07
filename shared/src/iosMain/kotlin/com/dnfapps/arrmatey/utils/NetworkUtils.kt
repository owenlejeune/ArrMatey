package com.dnfapps.arrmatey.utils

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import platform.Foundation.NSNotificationCenter
import platform.Network.nw_interface_type_wifi
import platform.Network.nw_path_get_status
import platform.Network.nw_path_monitor_cancel
import platform.Network.nw_path_monitor_create
import platform.Network.nw_path_monitor_set_queue
import platform.Network.nw_path_monitor_set_update_handler
import platform.Network.nw_path_monitor_start
import platform.Network.nw_path_status_satisfied
import platform.Network.nw_path_uses_interface_type
import platform.NetworkExtension.NEHotspotNetwork
import platform.UIKit.UIApplicationDidBecomeActiveNotification
import platform.darwin.NSObject
import platform.darwin.dispatch_get_global_queue
import kotlin.concurrent.Volatile
import kotlin.coroutines.resume

@OptIn(ExperimentalForeignApi::class)
class IOSNetworkUtils(
    startMonitoring: Boolean = true,
    private val ssidFetcher: ((String?) -> Unit) -> Unit = ::fetchHotspotSsid,
) : NetworkUtils {
    @Volatile
    private var cachedSsid: String? = null

    @Volatile
    private var isOnWifi: Boolean = false

    @Volatile
    private var hasPathUpdate: Boolean = false

    @Volatile
    private var hasFetchedSsid: Boolean = false

    private var monitor: NSObject? = null
    private var activeObserver: Any? = null

    init {
        if (startMonitoring) {
            startPathMonitor()
            observeAppDidBecomeActive()
            refreshWifiSsid()
        }
    }

    override fun getCurrentWifiSsid(): String? {
        if (hasPathUpdate && !isOnWifi) {
            cachedSsid = null
            return null
        }
        if (!hasFetchedSsid) {
            refreshWifiSsid()
        }
        return cachedSsid
    }

    override suspend fun fetchCurrentWifiSsid(): String? = withTimeoutOrNull(SSID_FETCH_TIMEOUT_MS) {
        suspendCancellableCoroutine { continuation ->
            ssidFetcher { ssid ->
                val normalized = ssid?.takeIf { it.isNotBlank() }
                cachedSsid = normalized
                hasFetchedSsid = true
                if (continuation.isActive) {
                    continuation.resume(normalized)
                }
            }
        }
    }

    override fun isConnectedToWifi(): Boolean = if (hasPathUpdate) {
        isOnWifi
    } else {
        getCurrentWifiSsid() != null
    }

    fun refreshWifiSsid() {
        ssidFetcher { ssid ->
            val normalized = ssid?.takeIf { it.isNotBlank() }
            if (!hasPathUpdate || isOnWifi) {
                cachedSsid = normalized
            } else {
                cachedSsid = null
            }
            hasFetchedSsid = true
        }
    }

    fun stopMonitoring() {
        monitor?.let { nw_path_monitor_cancel(it) }
        monitor = null
        activeObserver?.let { NSNotificationCenter.defaultCenter.removeObserver(it) }
        activeObserver = null
    }

    private fun startPathMonitor() {
        val pathMonitor = nw_path_monitor_create() ?: return
        monitor = pathMonitor
        nw_path_monitor_set_update_handler(pathMonitor) { pathObj ->
            val path = pathObj ?: return@nw_path_monitor_set_update_handler
            val satisfied = nw_path_get_status(path) == nw_path_status_satisfied
            val wifi = satisfied && nw_path_uses_interface_type(path, nw_interface_type_wifi)
            hasPathUpdate = true
            isOnWifi = wifi
            if (wifi) {
                hasFetchedSsid = false
                refreshWifiSsid()
            } else {
                cachedSsid = null
                hasFetchedSsid = true
            }
        }
        nw_path_monitor_set_queue(
            pathMonitor,
            dispatch_get_global_queue(0, 0.toULong()),
        )
        nw_path_monitor_start(pathMonitor)
    }

    private fun observeAppDidBecomeActive() {
        activeObserver =
            NSNotificationCenter.defaultCenter.addObserverForName(
                name = UIApplicationDidBecomeActiveNotification,
                `object` = null,
                queue = null,
            ) { _ ->
                hasFetchedSsid = false
                refreshWifiSsid()
            }
    }

    companion object {
        private const val SSID_FETCH_TIMEOUT_MS = 3_000L

        private fun fetchHotspotSsid(onResult: (String?) -> Unit) {
            try {
                NEHotspotNetwork.fetchCurrentWithCompletionHandler { network ->
                    onResult(network?.SSID?.takeIf { it.isNotBlank() })
                }
            } catch (_: Throwable) {
                onResult(null)
            }
        }
    }
}

private var networkUtilsInstance: NetworkUtils? = null

fun initializeNetworkUtils() {
    (networkUtilsInstance as? IOSNetworkUtils)?.stopMonitoring()
    networkUtilsInstance = IOSNetworkUtils()
}

fun refreshWifiSsid() {
    (getNetworkUtils() as? IOSNetworkUtils)?.refreshWifiSsid()
}

actual fun getNetworkUtils(): NetworkUtils = networkUtilsInstance ?: IOSNetworkUtils().also { networkUtilsInstance = it }
