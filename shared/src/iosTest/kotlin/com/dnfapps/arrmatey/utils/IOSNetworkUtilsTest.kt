package com.dnfapps.arrmatey.utils

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class IOSNetworkUtilsTest {
    @Test
    fun fetchCurrentWifiSsidReturnsAndCachesSsid() = runTest {
        val utils =
            IOSNetworkUtils(
                startMonitoring = false,
                ssidFetcher = { callback -> callback("HomeWiFi") },
            )

        val ssid = utils.fetchCurrentWifiSsid()

        assertEquals("HomeWiFi", ssid)
        assertEquals("HomeWiFi", utils.getCurrentWifiSsid())
        assertTrue(utils.isConnectedToWifi())
        assertTrue(utils.isConnectedToSsid("homewifi"))
    }

    @Test
    fun fetchCurrentWifiSsidNormalizesBlankToNull() = runTest {
        val utils =
            IOSNetworkUtils(
                startMonitoring = false,
                ssidFetcher = { callback -> callback("   ") },
            )

        assertNull(utils.fetchCurrentWifiSsid())
        assertNull(utils.getCurrentWifiSsid())
        assertFalse(utils.isConnectedToWifi())
    }

    @Test
    fun fetchCurrentWifiSsidUpdatesCacheWhenDisconnected() = runTest {
        var currentSsid: String? = "OfficeWiFi"
        val utils =
            IOSNetworkUtils(
                startMonitoring = false,
                ssidFetcher = { callback -> callback(currentSsid) },
            )

        assertEquals("OfficeWiFi", utils.fetchCurrentWifiSsid())
        assertEquals("OfficeWiFi", utils.getCurrentWifiSsid())

        currentSsid = null
        assertNull(utils.fetchCurrentWifiSsid())
        assertNull(utils.getCurrentWifiSsid())
    }

    @Test
    fun getCurrentWifiSsidTriggersInitialRefreshWithoutCrashing() {
        var fetchCount = 0
        val utils =
            IOSNetworkUtils(
                startMonitoring = false,
                ssidFetcher = { callback ->
                    fetchCount++
                    callback("LabWiFi")
                },
            )

        assertEquals("LabWiFi", utils.getCurrentWifiSsid())
        assertEquals("LabWiFi", utils.getCurrentWifiSsid())
        assertEquals(1, fetchCount)
    }

    @Test
    fun defaultHotspotFetcherDoesNotCrash() = runTest {
        val utils = IOSNetworkUtils(startMonitoring = false)
        // On iOS Simulator NEHotspotNetwork returns null; verify no exception is thrown.
        utils.getCurrentWifiSsid()
        utils.stopMonitoring()
    }
}
