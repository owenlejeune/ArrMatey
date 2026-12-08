package com.dnfapps.arrmatey.instances.model

import com.dnfapps.arrmatey.database.EncryptedString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class InstanceHeaderTest {
    @Test
    fun alwaysHeaderSentOnLocalAndRemoteNetworks() {
        val header = InstanceHeader("X-Test", "value", HeaderRestrictionType.Always)
        assertTrue(header.shouldSend(isUsingLocalNetwork = true, currentSsid = "HomeWiFi"))
        assertTrue(header.shouldSend(isUsingLocalNetwork = false, currentSsid = null))
    }

    @Test
    fun remoteOnlyHeaderSentOnlyWhenNotUsingLocalNetwork() {
        val header = InstanceHeader("CF-Access-Client-Id", "id", HeaderRestrictionType.RemoteOnly)
        assertFalse(header.shouldSend(isUsingLocalNetwork = true, currentSsid = "HomeWiFi"))
        assertTrue(header.shouldSend(isUsingLocalNetwork = false, currentSsid = null))
        assertTrue(header.shouldSend(isUsingLocalNetwork = false, currentSsid = "CoffeeShopWiFi"))
    }

    @Test
    fun specificSsidHeaderMatchesCaseInsensitively() {
        val header = InstanceHeader("X-Office", "1", HeaderRestrictionType.SpecificSsids, listOf("OfficeWiFi"))
        assertTrue(header.shouldSend(isUsingLocalNetwork = false, currentSsid = "officewifi"))
        assertFalse(header.shouldSend(isUsingLocalNetwork = false, currentSsid = "HomeWiFi"))
        assertFalse(header.shouldSend(isUsingLocalNetwork = false, currentSsid = null))
    }

    @Test
    fun blankKeyOrValueHeaderNeverSent() {
        assertFalse(InstanceHeader("", "value").shouldSend(isUsingLocalNetwork = false, currentSsid = null))
        assertFalse(InstanceHeader("X-Key", "   ").shouldSend(isUsingLocalNetwork = false, currentSsid = null))
    }

    @Test
    fun instanceResolvesEffectiveUrlAndActiveHeadersConsistently() {
        val instance = Instance(
            type = InstanceType.Radarr,
            label = "Radarr",
            url = "https://radarr.example.com",
            apiKey = EncryptedString("key"),
            localNetworkEnabled = true,
            localNetworkSsids = listOf("HomeWiFi"),
            localNetworkEndpoint = "http://192.168.1.20:7878",
            headers = listOf(
                InstanceHeader("CF-Access-Client-Id", "id", HeaderRestrictionType.RemoteOnly),
                InstanceHeader("X-All", "all", HeaderRestrictionType.Always),
            ),
        )

        val localState = instance.isUsingLocalNetworkForSsid("homewifi")
        assertTrue(localState)
        assertEquals("http://192.168.1.20:7878", instance.getEffectiveBaseUrlForNetwork(localState))
        assertEquals(listOf("X-All"), instance.getActiveHeadersForNetwork(localState, "homewifi").map { it.key })

        val mobileState = instance.isUsingLocalNetworkForSsid(null)
        assertFalse(mobileState)
        assertEquals("https://radarr.example.com", instance.getEffectiveBaseUrlForNetwork(mobileState))
        assertEquals(
            listOf("CF-Access-Client-Id", "X-All"),
            instance.getActiveHeadersForNetwork(mobileState, null).map { it.key },
        )
    }
}
