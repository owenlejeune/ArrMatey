package com.dnfapps.arrmatey.arr.api.client

import com.dnfapps.arrmatey.downloadclient.model.DownloadClient
import com.dnfapps.arrmatey.instances.model.Instance
import com.dnfapps.arrmatey.instances.model.TlsTrustMode
import com.dnfapps.arrmatey.mediaserver.model.MediaServerIntegration
import io.ktor.client.engine.HttpClientEngineConfig

expect fun HttpClientEngineConfig.configureTlsMode(
    tlsTrustMode: TlsTrustMode,
    customCaCertificate: String?,
)

fun HttpClientEngineConfig.configureTls(instance: Instance?) {
    if (instance != null) {
        configureTlsMode(instance.tlsTrustMode, instance.customCaCertificate)
    }
}

fun HttpClientEngineConfig.configureTls(downloadClient: DownloadClient?) {
    if (downloadClient != null) {
        configureTlsMode(downloadClient.tlsTrustMode, downloadClient.customCaCertificate)
    }
}

fun HttpClientEngineConfig.configureTls(integration: MediaServerIntegration?) {
    if (integration != null) {
        configureTlsMode(integration.tlsTrustMode, integration.customCaCertificate)
    }
}
