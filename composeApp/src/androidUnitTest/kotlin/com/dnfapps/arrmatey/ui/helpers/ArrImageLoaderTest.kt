package com.dnfapps.arrmatey.ui.helpers

import android.content.Context
import coil3.annotation.ExperimentalCoilApi
import coil3.network.CacheStrategy
import coil3.network.NetworkHeaders
import coil3.network.NetworkRequest
import coil3.network.NetworkResponse
import coil3.request.Options
import com.dnfapps.arrmatey.arr.api.client.HttpClientFactory
import com.dnfapps.arrmatey.database.EncryptedString
import com.dnfapps.arrmatey.instances.model.HeaderRestrictionType
import com.dnfapps.arrmatey.instances.model.Instance
import com.dnfapps.arrmatey.instances.model.InstanceHeader
import com.dnfapps.arrmatey.instances.model.InstanceType
import com.dnfapps.arrmatey.instances.repository.InstanceManager
import com.dnfapps.arrmatey.instances.repository.InstanceScopedRepository
import com.dnfapps.arrmatey.mediaserver.repository.MediaServerManager
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoilApi::class)
class ArrImageLoaderTest {
    private val context: Context = mockk(relaxed = true)
    private val mediaServerManager: MediaServerManager = mockk(relaxed = true) {
        every { getAllIntegrations() } returns emptyList()
    }
    private val httpClientFactory: HttpClientFactory = mockk(relaxed = true)

    private fun instanceManagerWith(vararg instances: Instance): InstanceManager {
        val repos = instances.map { inst ->
            mockk<InstanceScopedRepository>(relaxed = true) {
                every { instance } returns inst
            }
        }
        return mockk(relaxed = true) {
            every { getAllRepositories() } returns repos
        }
    }

    private fun sonarrInstance(
        id: Long = 1L,
        url: String = "https://sonarr.example.com",
        localEndpoint: String? = "http://192.168.1.20:8989",
        headers: List<InstanceHeader> = listOf(
            InstanceHeader("CF-Access-Client-Id", "client-id-123", HeaderRestrictionType.RemoteOnly),
            InstanceHeader("CF-Access-Client-Secret", "client-secret-456", HeaderRestrictionType.RemoteOnly),
            InstanceHeader("X-Always", "always-val", HeaderRestrictionType.Always),
            InstanceHeader("X-Home-Only", "home-val", HeaderRestrictionType.SpecificSsids, listOf("HomeWiFi")),
        ),
        noApiKeyRequired: Boolean = false,
    ) = Instance(
        id = id,
        type = InstanceType.Sonarr,
        label = "Sonarr",
        url = url,
        apiKey = EncryptedString("sonarr-key"),
        noApiKeyRequired = noApiKeyRequired,
        headers = headers,
        localNetworkEnabled = localEndpoint != null,
        localNetworkSsids = listOf("HomeWiFi"),
        localNetworkEndpoint = localEndpoint,
    )

    @Test
    fun mobileNetworkRewritesLocalUrlAndIncludesRemoteOnlyHeaders() {
        val sonarr = sonarrInstance()
        val loader = ArrImageLoader(
            context = context,
            instanceManager = instanceManagerWith(sonarr),
            mediaServerManager = mediaServerManager,
            httpClientFactory = httpClientFactory,
            currentSsidProvider = { null },
        )

        val resolved = loader.resolveImageRequest("http://192.168.1.20:8989/api/v3/mediacover/82/poster.jpg?lastWrite=123")
        assertNotNull(resolved)
        assertEquals(
            "https://sonarr.example.com/api/v3/mediacover/82/poster.jpg?lastWrite=123&apikey=sonarr-key",
            resolved.url,
        )
        assertEquals("client-id-123", resolved.headers["CF-Access-Client-Id"])
        assertEquals("client-secret-456", resolved.headers["CF-Access-Client-Secret"])
        assertEquals("always-val", resolved.headers["X-Always"])
        assertNull(resolved.headers["X-Home-Only"])
        assertEquals("sonarr-key", resolved.headers["X-Api-Key"])
        assertEquals("arr_instance_1/api/v3/mediacover/82/poster.jpg?lastWrite=123", resolved.cacheKey)
    }

    @Test
    fun localWifiOmitsRemoteOnlyHeadersAndIncludesMatchingSsidHeaders() {
        val sonarr = sonarrInstance()
        val loader = ArrImageLoader(
            context = context,
            instanceManager = instanceManagerWith(sonarr),
            mediaServerManager = mediaServerManager,
            httpClientFactory = httpClientFactory,
            currentSsidProvider = { "homewifi" },
        )

        val resolved = loader.resolveImageRequest("https://sonarr.example.com/api/v3/mediacover/82/poster.jpg?lastWrite=123")
        assertNotNull(resolved)
        assertEquals(
            "http://192.168.1.20:8989/api/v3/mediacover/82/poster.jpg?lastWrite=123&apikey=sonarr-key",
            resolved.url,
        )
        assertNull(resolved.headers["CF-Access-Client-Id"])
        assertNull(resolved.headers["CF-Access-Client-Secret"])
        assertEquals("always-val", resolved.headers["X-Always"])
        assertEquals("home-val", resolved.headers["X-Home-Only"])
        assertEquals("sonarr-key", resolved.headers["X-Api-Key"])
        assertEquals("arr_instance_1/api/v3/mediacover/82/poster.jpg?lastWrite=123", resolved.cacheKey)
    }

    @Test
    fun cacheKeyIsIdenticalAcrossLocalAndRemoteNetworks() {
        val sonarr = sonarrInstance()
        val wifiLoader = ArrImageLoader(
            context = context,
            instanceManager = instanceManagerWith(sonarr),
            mediaServerManager = mediaServerManager,
            httpClientFactory = httpClientFactory,
            currentSsidProvider = { "HomeWiFi" },
        )
        val mobileLoader = ArrImageLoader(
            context = context,
            instanceManager = instanceManagerWith(sonarr),
            mediaServerManager = mediaServerManager,
            httpClientFactory = httpClientFactory,
            currentSsidProvider = { null },
        )

        val wifiResolved = wifiLoader.resolveImageRequest("http://192.168.1.20:8989/api/v3/mediacover/82/poster.jpg?lastWrite=123")
        val mobileResolved = mobileLoader.resolveImageRequest("https://sonarr.example.com/api/v3/mediacover/82/poster.jpg?lastWrite=123")

        assertNotNull(wifiResolved)
        assertNotNull(mobileResolved)
        assertEquals(wifiResolved.cacheKey, mobileResolved.cacheKey)
    }

    @Test
    fun longestPrefixMatchesSpecificSubpathInstanceFirst() {
        val rootInstance = Instance(
            id = 1L,
            type = InstanceType.Seerr,
            label = "Root",
            url = "https://example.com",
            apiKey = EncryptedString("root-key"),
        )
        val sonarrSubpath = sonarrInstance(
            id = 2L,
            url = "https://example.com/sonarr",
            localEndpoint = null,
            headers = listOf(InstanceHeader("X-Sonarr-Header", "yes")),
        )
        val loader = ArrImageLoader(
            context = context,
            instanceManager = instanceManagerWith(rootInstance, sonarrSubpath),
            mediaServerManager = mediaServerManager,
            httpClientFactory = httpClientFactory,
            currentSsidProvider = { null },
        )

        val resolved = loader.resolveImageRequest("https://example.com/sonarr/api/v3/mediacover/5/poster.jpg")
        assertNotNull(resolved)
        assertEquals("sonarr-key", resolved.headers["X-Api-Key"])
        assertEquals("yes", resolved.headers["X-Sonarr-Header"])
        assertEquals("arr_instance_2/api/v3/mediacover/5/poster.jpg", resolved.cacheKey)
    }

    @Test
    fun extractsBasicAuthFromUrl() {
        val sonarr = sonarrInstance(
            url = "https://admin:secret@sonarr.example.com",
            localEndpoint = null,
            headers = emptyList(),
        )
        val loader = ArrImageLoader(
            context = context,
            instanceManager = instanceManagerWith(sonarr),
            mediaServerManager = mediaServerManager,
            httpClientFactory = httpClientFactory,
            currentSsidProvider = { null },
        )

        val resolved = loader.resolveImageRequest("https://admin:secret@sonarr.example.com/api/v3/mediacover/1/poster.jpg")
        assertNotNull(resolved)
        assertEquals("https://sonarr.example.com/api/v3/mediacover/1/poster.jpg?apikey=sonarr-key", resolved.url)
        assertTrue(resolved.headers["Authorization"]?.startsWith("Basic ") == true)
    }

    @Test
    fun respectsNoApiKeyRequired() {
        val sonarr = sonarrInstance(noApiKeyRequired = true, localEndpoint = null, headers = emptyList())
        val loader = ArrImageLoader(
            context = context,
            instanceManager = instanceManagerWith(sonarr),
            mediaServerManager = mediaServerManager,
            httpClientFactory = httpClientFactory,
            currentSsidProvider = { null },
        )

        val resolved = loader.resolveImageRequest("https://sonarr.example.com/api/v3/mediacover/1/poster.jpg")
        assertNotNull(resolved)
        assertEquals("https://sonarr.example.com/api/v3/mediacover/1/poster.jpg", resolved.url)
        assertNull(resolved.headers["X-Api-Key"])
    }

    @Test
    fun cacheStrategyRejectsHtmlAnd404OnWriteAndHealsOnRead() = runTest {
        val strategy = ImageOnlyCacheStrategy()
        val request = NetworkRequest("https://sonarr.example.com/api/v3/mediacover/1/poster.jpg")
        val options = mockk<Options>(relaxed = true)

        val htmlResponse = NetworkResponse(
            code = 200,
            headers = NetworkHeaders.Builder().set("Content-Type", "text/html; charset=utf-8").build(),
        )
        val notFoundResponse = NetworkResponse(
            code = 404,
            headers = NetworkHeaders.Builder().set("Content-Type", "application/json").build(),
        )
        val jpegResponse = NetworkResponse(
            code = 200,
            headers = NetworkHeaders.Builder().set("Content-Type", "image/jpeg").build(),
        )
        val octetStreamResponse = NetworkResponse(
            code = 200,
            headers = NetworkHeaders.Builder().set("Content-Type", "application/octet-stream").build(),
        )

        // Write checks: never cache HTML or 404, do cache images / octet-stream
        assertEquals(CacheStrategy.WriteResult.DISABLED, strategy.write(null, request, htmlResponse, options))
        assertEquals(CacheStrategy.WriteResult.DISABLED, strategy.write(null, request, notFoundResponse, options))
        assertEquals(jpegResponse, strategy.write(null, request, jpegResponse, options).response)
        assertEquals(octetStreamResponse, strategy.write(null, request, octetStreamResponse, options).response)

        // Read checks: poisoned HTML or 404 entries force fresh network request; valid JPEG serves from cache
        val readHtml = strategy.read(htmlResponse, request, options)
        assertEquals(request, readHtml.request)
        assertNull(readHtml.response)

        val read404 = strategy.read(notFoundResponse, request, options)
        assertEquals(request, read404.request)
        assertNull(read404.response)

        val readJpeg = strategy.read(jpegResponse, request, options)
        assertEquals(jpegResponse, readJpeg.response)
        assertNull(readJpeg.request)
    }
}
