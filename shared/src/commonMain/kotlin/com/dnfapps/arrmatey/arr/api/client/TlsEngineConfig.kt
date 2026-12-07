package com.dnfapps.arrmatey.arr.api.client

import com.dnfapps.arrmatey.downloadclient.model.DownloadClient
import com.dnfapps.arrmatey.instances.model.Instance
import com.dnfapps.arrmatey.instances.model.TlsTrustMode
import com.dnfapps.arrmatey.mediaserver.model.MediaServerIntegration
import io.ktor.client.engine.HttpClientEngineConfig

expect fun HttpClientEngineConfig.configureTlsMode(
    tlsTrustMode: TlsTrustMode,
    customCaCertificate: String?,
    trustUserCertificates: Boolean = false,
)

fun HttpClientEngineConfig.configureTls(instance: Instance?, trustUserCertificates: Boolean = false) {
    if (instance != null) {
        configureTlsMode(instance.tlsTrustMode, instance.customCaCertificate, trustUserCertificates)
    } else if (trustUserCertificates) {
        configureTlsMode(TlsTrustMode.SystemDefault, null, trustUserCertificates)
    }
}

fun HttpClientEngineConfig.configureTls(downloadClient: DownloadClient?, trustUserCertificates: Boolean = false) {
    if (downloadClient != null) {
        configureTlsMode(downloadClient.tlsTrustMode, downloadClient.customCaCertificate, trustUserCertificates)
    } else if (trustUserCertificates) {
        configureTlsMode(TlsTrustMode.SystemDefault, null, trustUserCertificates)
    }
}

fun HttpClientEngineConfig.configureTls(integration: MediaServerIntegration?, trustUserCertificates: Boolean = false) {
    if (integration != null) {
        configureTlsMode(integration.tlsTrustMode, integration.customCaCertificate, trustUserCertificates)
    } else if (trustUserCertificates) {
        configureTlsMode(TlsTrustMode.SystemDefault, null, trustUserCertificates)
    }
}
