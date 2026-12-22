package com.dnfapps.arrmatey.arr.api.client

import com.dnfapps.arrmatey.arr.api.client.logging.DynamicLogger
import com.dnfapps.arrmatey.datastore.PreferencesStore
import com.dnfapps.arrmatey.downloadclient.model.DownloadClient
import com.dnfapps.arrmatey.downloadclient.model.DownloadClientType
import com.dnfapps.arrmatey.instances.model.Instance
import com.dnfapps.arrmatey.instances.model.InstanceType
import com.dnfapps.arrmatey.instances.model.SeerrAuthType
import com.dnfapps.arrmatey.mediaserver.model.MediaServerIntegration
import io.ktor.client.HttpClient
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.HttpRequestRetry
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.cookies.AcceptAllCookiesStorage
import io.ktor.client.plugins.cookies.HttpCookies
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.request.basicAuth
import io.ktor.client.request.header
import io.ktor.http.HttpHeaders
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

private const val HEADER_X_API_KEY = "X-Api-Key"
const val DEFAULT_SLOW_TIMEOUT = 300

fun createInstanceClient(
    instance: Instance?,
    json: Json,
    customLogger: Logger,
    trustUserCertificates: Boolean = false,
) = HttpClient {
    expectSuccess = true
    engine {
        configureTls(instance, trustUserCertificates)
    }
    install(ContentNegotiation) {
        json(json)
    }

    install(HttpTimeout) {
        requestTimeoutMillis = 60_000
        connectTimeoutMillis = 60_000
        socketTimeoutMillis = 60_000

        if (instance?.slowInstance == true) {
            val timeoutMillis = (instance.customTimeout ?: DEFAULT_SLOW_TIMEOUT).toLong() * 1_000
            requestTimeoutMillis = timeoutMillis
            connectTimeoutMillis = timeoutMillis
            socketTimeoutMillis = timeoutMillis
        }
    }

    install(HttpRequestRetry) {
        retryOnExceptionOrServerErrors(maxRetries = 3)
        exponentialDelay()
    }

    install(Logging) {
        logger = customLogger
        level = (customLogger as? DynamicLogger)?.level ?: LogLevel.HEADERS
    }

    install(HttpCookies) {
        storage = AcceptAllCookiesStorage()
    }

    defaultRequest {
        if (!url.user.isNullOrBlank() && !url.password.isNullOrBlank()) {
            basicAuth(url.user!!, url.password!!)
            url.user = null
            url.password = null
        }

        instance?.let { instance ->
            if (instance.type == InstanceType.Seerr && instance.seerrAuthType != SeerrAuthType.ApiKey) {
                if (instance.sessionToken.value.isNotEmpty()) {
                    header(HttpHeaders.Cookie, "connect.sid=${instance.sessionToken.value}")
                }
            } else if (!instance.noApiKeyRequired && instance.apiKey.value.isNotEmpty()) {
                when (instance.type) {
                    InstanceType.Tracearr ->
                        header(HttpHeaders.Authorization, "Bearer ${instance.apiKey.value}")
                    else ->
                        header(HEADER_X_API_KEY, instance.apiKey.value)
                }
            }
            instance.getActiveHeaders().forEach { header ->
                header(header.key.trim(), header.value.trim())
            }
        }
    }
}

open class HttpClientFactory(
    private val json: Json,
    private val logger: Logger,
    preferencesStore: PreferencesStore? = null,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _trustUserCertificates = MutableStateFlow(false)
    val trustUserCertificates: StateFlow<Boolean> = _trustUserCertificates.asStateFlow()

    private val _tmdbApiKey = MutableStateFlow<String?>(null)
    val tmdbApiKey: StateFlow<String?> = _tmdbApiKey.asStateFlow()

    init {
        preferencesStore?.let { store ->
            scope.launch {
                store.trustUserCertificates.collect { enabled ->
                    _trustUserCertificates.value = enabled
                }
            }
            scope.launch {
                store.tmdbApiKey.collect { key ->
                    _tmdbApiKey.value = key?.trim()?.takeIf { it.isNotBlank() }
                }
            }
        }
    }

    open fun create(instance: Instance): HttpClient = createInstanceClient(instance, json, logger, _trustUserCertificates.value)

    fun createDownloadClient(downloadClient: DownloadClient): HttpClient = HttpClient {
        expectSuccess = true
        engine {
            configureTls(downloadClient, _trustUserCertificates.value)
        }
        install(ContentNegotiation) {
            json(json)
        }

        install(HttpTimeout) {
            requestTimeoutMillis = 30_000
            socketTimeoutMillis = 30_000
        }

        install(HttpRequestRetry) {
            // Never retry 4xx: repeated failed auth triggers qBittorrent's IP ban.
            retryOnServerErrors(maxRetries = 3)
            retryOnExceptionIf(maxRetries = 3) { _, cause ->
                cause !is ClientRequestException
            }
            exponentialDelay()
        }

        install(HttpCookies) {
            storage = AcceptAllCookiesStorage()
        }

        install(Logging) {
            this.logger = logger
            level = (logger as? DynamicLogger)?.level ?: LogLevel.HEADERS
        }

        defaultRequest {
            url(downloadClient.getEffectiveBaseUrl().trimEnd('/') + "/")
            if (!url.user.isNullOrBlank() && !url.password.isNullOrBlank()) {
                basicAuth(url.user!!, url.password!!)
                url.user = null
                url.password = null
            }
            if (!downloadClient.noApiKeyRequired && downloadClient.apiKey.value.isNotEmpty()) {
                when (downloadClient.type) {
                    // qBittorrent >= 5.2 only accepts API keys via Authorization: Bearer.
                    DownloadClientType.QBittorrent ->
                        header(HttpHeaders.Authorization, "Bearer ${downloadClient.apiKey.value}")
                    DownloadClientType.NZBGet,
                    DownloadClientType.RTorrent,
                    -> Unit
                    else ->
                        header(HEADER_X_API_KEY, downloadClient.apiKey.value)
                }
            }
            downloadClient.getActiveHeaders().forEach { header ->
                header(header.key.trim(), header.value.trim())
            }
        }
    }

    open fun createGeneric(): HttpClient = createInstanceClient(null, json, logger, _trustUserCertificates.value)

    open fun createMediaServerClient(integration: MediaServerIntegration): HttpClient = HttpClient {
        expectSuccess = true
        engine {
            configureTls(integration, _trustUserCertificates.value)
        }
        install(ContentNegotiation) {
            json(json)
        }
        install(HttpTimeout) {
            requestTimeoutMillis = 30_000
            socketTimeoutMillis = 30_000
        }
        install(Logging) {
            this.logger = this@HttpClientFactory.logger
            level = (this@HttpClientFactory.logger as? DynamicLogger)?.level ?: LogLevel.HEADERS
        }
        defaultRequest {
            integration.getActiveHeaders().forEach { header ->
                header(header.key.trim(), header.value.trim())
            }
        }
    }

    open fun createImageClient(): HttpClient = HttpClient {
        expectSuccess = false

        install(HttpTimeout) {
            requestTimeoutMillis = 30_000
            connectTimeoutMillis = 30_000
            socketTimeoutMillis = 30_000
        }

        install(HttpRequestRetry) {
            retryOnExceptionOrServerErrors(maxRetries = 2)
            retryIf(maxRetries = 2) { _, response ->
                response.status.value == 429 || response.status.value == 408
            }
            exponentialDelay(maxDelayMs = 5_000)
        }

        install(HttpCookies) {
            storage = AcceptAllCookiesStorage()
        }
    }

    open fun createTmdbClient(): HttpClient = HttpClient {
        expectSuccess = true

        install(ContentNegotiation) {
            json(json)
        }

        install(HttpTimeout) {
            requestTimeoutMillis = 30_000
            socketTimeoutMillis = 30_000
        }

        install(HttpRequestRetry) {
            retryOnExceptionOrServerErrors(maxRetries = 3)
            exponentialDelay()
        }

        install(Logging) {
            this.logger = this@HttpClientFactory.logger
            level = (this@HttpClientFactory.logger as? DynamicLogger)?.level ?: LogLevel.HEADERS
        }

        install(HttpCookies) {
            storage = AcceptAllCookiesStorage()
        }

        defaultRequest {
            if (!url.parameters.contains("api_key")) {
                _tmdbApiKey.value?.let { key ->
                    url.parameters.append("api_key", key)
                }
            }
        }
    }
}
