package com.dnfapps.arrmatey.ui.helpers

import android.content.Context
import coil3.EventListener
import coil3.ImageLoader
import coil3.annotation.ExperimentalCoilApi
import coil3.disk.DiskCache
import coil3.disk.directory
import coil3.intercept.Interceptor
import coil3.memory.MemoryCache
import coil3.network.CacheStrategy
import coil3.network.HttpException
import coil3.network.NetworkHeaders
import coil3.network.NetworkRequest
import coil3.network.NetworkResponse
import coil3.network.httpHeaders
import coil3.network.ktor3.KtorNetworkFetcherFactory
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import coil3.request.Options
import coil3.request.crossfade
import coil3.request.transformations
import com.dnfapps.arrmatey.arr.api.client.HttpClientFactory
import com.dnfapps.arrmatey.arr.api.client.logging.sanitizeLogMessage
import com.dnfapps.arrmatey.instances.model.InstanceHeader
import com.dnfapps.arrmatey.instances.model.InstanceType
import com.dnfapps.arrmatey.instances.model.SeerrAuthType
import com.dnfapps.arrmatey.instances.repository.InstanceManager
import com.dnfapps.arrmatey.mediaserver.model.MediaServerType
import com.dnfapps.arrmatey.mediaserver.repository.MediaServerManager
import com.dnfapps.arrmatey.utils.getNetworkUtils
import dev.shivathapaa.logger.api.Logger
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

@OptIn(ExperimentalCoilApi::class)
class ArrImageLoader(
    private val context: Context,
    private val instanceManager: InstanceManager,
    private val mediaServerManager: MediaServerManager,
    private val httpClientFactory: HttpClientFactory,
    private val logger: Logger? = null,
    private val currentSsidProvider: () -> String? = {
        try {
            getNetworkUtils().getCurrentWifiSsid()
        } catch (_: Exception) {
            null
        }
    },
) {
    private val apiKeyInterceptor = Interceptor { chain ->
        val request = chain.request
        val originalUrl = request.data.toString()

        val resolved = resolveImageRequest(originalUrl)
        if (resolved != null) {
            val builder = request.newBuilder()
                .data(resolved.url)
                .httpHeaders(resolved.headers)

            if (request.diskCacheKey == null || request.diskCacheKey == originalUrl) {
                builder.diskCacheKey(resolved.cacheKey)
            }
            if (request.memoryCacheKey == null) {
                val memoryKey = if (request.transformations.isEmpty()) {
                    resolved.cacheKey
                } else {
                    "${resolved.cacheKey}|${request.transformations.joinToString(",") { it.cacheKey }}|${chain.size}"
                }
                builder.memoryCacheKey(memoryKey)
            }

            return@Interceptor chain.withRequest(builder.build()).proceed()
        }

        chain.proceed()
    }

    private val errorLoggingEventListener = object : EventListener() {
        override fun onError(
            request: ImageRequest,
            result: ErrorResult,
        ) {
            val log = logger ?: return
            val sanitizedUrl = sanitizeLogMessage(request.data.toString())
            val throwable = result.throwable
            val details = when (throwable) {
                is HttpException -> {
                    val contentType = throwable.response.headers["content-type"]
                    "HTTP ${throwable.response.code} (content-type=$contentType)"
                }
                else -> "${throwable::class.simpleName}: ${throwable.message}"
            }
            log.warn { "Image load failed [$sanitizedUrl]: $details" }
        }
    }

    internal data class ResolvedImageData(
        val url: String,
        val headers: NetworkHeaders,
        val cacheKey: String,
    )

    internal fun resolveImageRequest(originalUrl: String): ResolvedImageData? {
        val currentSsid = currentSsidProvider()
        return resolveInstanceRequest(originalUrl, currentSsid)
            ?: resolveMediaServerRequest(originalUrl, currentSsid)
    }

    private fun resolveInstanceRequest(
        originalUrl: String,
        currentSsid: String?,
    ): ResolvedImageData? {
        val (instance, matchedPrefix) = findMatch(
            url = originalUrl,
            items = instanceManager.getAllRepositories().map { it.instance },
            getUrl = { it.url },
            getEffectiveUrl = { it.getEffectiveBaseUrlForNetwork(it.isUsingLocalNetworkForSsid(currentSsid)) },
            getLocalEndpoint = { it.localNetworkEndpoint },
        ) ?: return null

        val isLocal = instance.isUsingLocalNetworkForSsid(currentSsid)
        val effectiveBase = instance.getEffectiveBaseUrlForNetwork(isLocal).trim().trimEnd('/')
        val rewrittenUrl = rewriteUrl(originalUrl, matchedPrefix, effectiveBase)
        val headersBuilder = createHeadersBuilder(instance.getActiveHeadersForNetwork(isLocal, currentSsid))
        val cleanUrl = extractBasicAuth(rewrittenUrl, headersBuilder)
        val apiKey = instance.apiKey.value

        val authenticatedUrl = when {
            instance.type == InstanceType.Seerr && instance.seerrAuthType != SeerrAuthType.ApiKey -> {
                val sessionToken = instance.sessionToken.value
                if (sessionToken.isNotBlank()) {
                    appendCookie(headersBuilder, "connect.sid=$sessionToken")
                }
                cleanUrl
            }
            instance.noApiKeyRequired || apiKey.isBlank() -> cleanUrl
            instance.type == InstanceType.Tracearr -> {
                headersBuilder["Authorization"] = "Bearer $apiKey"
                cleanUrl
            }
            instance.type == InstanceType.Kapowarr ->
                appendQueryParamIfMissing(cleanUrl, "api_key", apiKey, "apikey")
            instance.type == InstanceType.Tautulli ->
                appendQueryParamIfMissing(cleanUrl, "apikey", apiKey, "api_key")
            else -> {
                headersBuilder["X-Api-Key"] = apiKey
                appendQueryParamIfMissing(cleanUrl, "apikey", apiKey)
            }
        }

        val suffix = stripAuthQueryParams(originalUrl.substring(matchedPrefix.length))
        val cacheKey = "arr_instance_${instance.id}$suffix"

        return ResolvedImageData(authenticatedUrl, headersBuilder.build(), cacheKey)
    }

    private fun resolveMediaServerRequest(
        originalUrl: String,
        currentSsid: String?,
    ): ResolvedImageData? {
        val (integration, matchedPrefix) = findMatch(
            url = originalUrl,
            items = mediaServerManager.getAllIntegrations(),
            getUrl = { it.url },
            getEffectiveUrl = { it.getEffectiveBaseUrlForNetwork(it.isUsingLocalNetworkForSsid(currentSsid)) },
            getLocalEndpoint = { it.localNetworkEndpoint },
        ) ?: return null

        val isLocal = integration.isUsingLocalNetworkForSsid(currentSsid)
        val effectiveBase = integration.getEffectiveBaseUrlForNetwork(isLocal).trim().trimEnd('/')
        val rewrittenUrl = rewriteUrl(originalUrl, matchedPrefix, effectiveBase)
        val headersBuilder = createHeadersBuilder(integration.getActiveHeadersForNetwork(isLocal, currentSsid))
        val cleanUrl = extractBasicAuth(rewrittenUrl, headersBuilder)
        val token = integration.token.value

        val authenticatedUrl = when (integration.serverType) {
            MediaServerType.Jellyfin, MediaServerType.Emby -> {
                if (token.isNotBlank()) {
                    headersBuilder["X-Emby-Token"] = token
                    headersBuilder["X-MediaBrowser-Token"] = token
                    appendQueryParamIfMissing(cleanUrl, "api_key", token, "apikey")
                } else {
                    cleanUrl
                }
            }
            MediaServerType.Plex -> {
                if (token.isNotBlank()) {
                    headersBuilder["X-Plex-Token"] = token
                    appendQueryParamIfMissing(cleanUrl, "X-Plex-Token", token)
                } else {
                    cleanUrl
                }
            }
        }

        val suffix = stripAuthQueryParams(originalUrl.substring(matchedPrefix.length))
        val cacheKey = "media_server_${integration.id}$suffix"

        return ResolvedImageData(authenticatedUrl, headersBuilder.build(), cacheKey)
    }

    private fun <T> findMatch(
        url: String,
        items: List<T>,
        getUrl: (T) -> String,
        getEffectiveUrl: (T) -> String,
        getLocalEndpoint: (T) -> String?,
    ): Pair<T, String>? {
        var bestMatch: Pair<T, String>? = null
        for (item in items) {
            val candidateBases = listOfNotNull(
                getEffectiveUrl(item).trim().trimEnd('/'),
                getUrl(item).trim().trimEnd('/'),
                getLocalEndpoint(item)?.trim()?.takeIf { it.isNotBlank() }?.trimEnd('/'),
            ).distinct()

            for (base in candidateBases) {
                if (matchesBaseUrl(url, base) && (bestMatch == null || base.length > bestMatch.second.length)) {
                    bestMatch = item to base
                }
            }
        }
        return bestMatch
    }

    private fun matchesBaseUrl(url: String, base: String): Boolean {
        if (base.isEmpty() || !url.startsWith(base, ignoreCase = true)) return false
        val remainingIndex = base.length
        return remainingIndex == url.length || url[remainingIndex] == '/' || url[remainingIndex] == '?'
    }

    private fun rewriteUrl(url: String, matchedPrefix: String, effectiveBase: String): String = if (!matchedPrefix.equals(effectiveBase, ignoreCase = true)) {
        effectiveBase + url.substring(matchedPrefix.length)
    } else {
        url
    }

    private fun createHeadersBuilder(headers: List<InstanceHeader>): NetworkHeaders.Builder {
        val builder = NetworkHeaders.Builder().set("Accept", "image/*")
        headers.forEach { header ->
            val key = header.key.trim()
            val value = header.value.trim()
            if (key.isNotEmpty() && value.isNotEmpty()) {
                builder[key] = value
            }
        }
        return builder
    }

    @OptIn(ExperimentalEncodingApi::class)
    private fun extractBasicAuth(url: String, headersBuilder: NetworkHeaders.Builder): String {
        val schemeIndex = url.indexOf("://")
        if (schemeIndex < 0) return url
        val authorityStart = schemeIndex + 3
        val pathStart = url.indexOfAny(charArrayOf('/', '?', '#'), authorityStart).let { if (it < 0) url.length else it }
        val authority = url.substring(authorityStart, pathStart)
        val atIndex = authority.lastIndexOf('@')
        if (atIndex <= 0) return url

        val userInfo = authority.substring(0, atIndex)
        val colonIndex = userInfo.indexOf(':')
        if (colonIndex > 0 && colonIndex < userInfo.length - 1) {
            val encoded = Base64.encode(userInfo.encodeToByteArray())
            headersBuilder["Authorization"] = "Basic $encoded"
            return url.substring(0, authorityStart) + authority.substring(atIndex + 1) + url.substring(pathStart)
        }
        return url
    }

    private fun appendCookie(headersBuilder: NetworkHeaders.Builder, cookie: String) {
        val existing = headersBuilder.build()["Cookie"]
        headersBuilder["Cookie"] = if (existing.isNullOrBlank()) cookie else "$existing; $cookie"
    }

    private fun appendQueryParamIfMissing(
        url: String,
        paramName: String,
        paramValue: String,
        alternativeParamName: String? = null,
    ): String {
        val hasParam = url.contains("$paramName=", ignoreCase = true) ||
            (alternativeParamName != null && url.contains("$alternativeParamName=", ignoreCase = true))
        if (hasParam) return url
        val separator = if (url.contains("?")) "&" else "?"
        return "$url$separator$paramName=$paramValue"
    }

    private fun stripAuthQueryParams(suffix: String): String {
        val queryIndex = suffix.indexOf('?')
        if (queryIndex < 0) return suffix
        val path = suffix.substring(0, queryIndex)
        val filtered = suffix.substring(queryIndex + 1)
            .split('&')
            .filter { param ->
                val name = param.substringBefore('=')
                !name.equals("apikey", ignoreCase = true) &&
                    !name.equals("api_key", ignoreCase = true) &&
                    !name.equals("X-Plex-Token", ignoreCase = true)
            }
        return if (filtered.isEmpty()) path else "$path?${filtered.joinToString("&")}"
    }

    val imageLoader: ImageLoader by lazy {
        ImageLoader
            .Builder(context)
            .components {
                add(apiKeyInterceptor)
                add(
                    KtorNetworkFetcherFactory(
                        httpClient = { httpClientFactory.createImageClient() },
                        cacheStrategy = { ImageOnlyCacheStrategy() },
                    ),
                )
            }
            .eventListener(errorLoggingEventListener)
            .memoryCache {
                MemoryCache.Builder()
                    .maxSizePercent(context, 0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(context.cacheDir.resolve("image_cache"))
                    .maxSizeBytes(150L * 1024 * 1024)
                    .build()
            }
            .crossfade(true)
            .build()
    }
}

/**
 * Only caches 2xx responses with an image or binary content type.
 * Rejects non-image responses (e.g. Cloudflare Access 200 text/html login pages or 404s)
 * on both write AND read so any previously poisoned cache entries self-heal automatically.
 */
@OptIn(ExperimentalCoilApi::class)
internal class ImageOnlyCacheStrategy : CacheStrategy {
    override suspend fun read(
        cacheResponse: NetworkResponse,
        networkRequest: NetworkRequest,
        options: Options,
    ): CacheStrategy.ReadResult {
        if (!isCacheableResponse(cacheResponse)) {
            return CacheStrategy.ReadResult(networkRequest)
        }
        return CacheStrategy.ReadResult(cacheResponse)
    }

    override suspend fun write(
        cacheResponse: NetworkResponse?,
        networkRequest: NetworkRequest,
        networkResponse: NetworkResponse,
        options: Options,
    ): CacheStrategy.WriteResult {
        if (networkResponse.code == HTTP_NOT_MODIFIED && cacheResponse != null && isCacheableResponse(cacheResponse)) {
            val combinedHeaders = cacheResponse.headers.newBuilder().apply {
                for ((key, values) in networkResponse.headers.asMap()) {
                    this[key] = values
                }
            }.build()
            return CacheStrategy.WriteResult(networkResponse.copy(headers = combinedHeaders, body = null))
        }

        if (isCacheableResponse(networkResponse)) {
            return CacheStrategy.WriteResult(networkResponse)
        }

        return CacheStrategy.WriteResult.DISABLED
    }

    internal fun isCacheableResponse(response: NetworkResponse): Boolean {
        if (response.code !in 200 until 300) return false
        val contentType = response.headers["content-type"]
            ?.substringBefore(';')
            ?.trim()
            ?.lowercase()
        if (contentType.isNullOrEmpty()) return true
        return contentType.startsWith("image/") ||
            contentType == "application/octet-stream" ||
            contentType == "binary/octet-stream"
    }

    private companion object {
        const val HTTP_NOT_MODIFIED = 304
    }
}
