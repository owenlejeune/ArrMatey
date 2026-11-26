package com.dnfapps.arrmatey.arr.api.client

import com.dnfapps.arrmatey.instances.model.TlsTrustMode
import io.ktor.client.engine.HttpClientEngineConfig
import io.ktor.client.engine.okhttp.OkHttpConfig
import java.io.ByteArrayInputStream
import java.security.KeyStore
import java.security.SecureRandom
import java.security.cert.CertificateException
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocketFactory
import javax.net.ssl.TrustManager
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509TrustManager

actual fun HttpClientEngineConfig.configureTlsMode(
    tlsTrustMode: TlsTrustMode,
    customCaCertificate: String?,
    trustUserCertificates: Boolean,
) {
    if (this !is OkHttpConfig) return

    val shouldTrustUserCerts = trustUserCertificates || tlsTrustMode == TlsTrustMode.TrustUserCerts

    when {
        tlsTrustMode == TlsTrustMode.CustomCaCertificate && !customCaCertificate.isNullOrBlank() -> {
            val pair = createCustomCaTrustManager(customCaCertificate)
            if (pair != null) {
                config {
                    sslSocketFactory(pair.first, pair.second)
                }
            }
        }
        shouldTrustUserCerts -> {
            val pair = createUserCaTrustManager()
            if (pair != null) {
                config {
                    sslSocketFactory(pair.first, pair.second)
                }
            }
        }
        else -> {
            // Default system trust
        }
    }
}

private fun createUserCaTrustManager(): Pair<SSLSocketFactory, X509TrustManager>? {
    return try {
        val userKeyStore = KeyStore.getInstance("AndroidCAStore").apply {
            load(null, null)
        }
        val tmfAlgorithm = TrustManagerFactory.getDefaultAlgorithm()
        val tmf = TrustManagerFactory.getInstance(tmfAlgorithm).apply {
            init(userKeyStore)
        }
        val trustManager = tmf.trustManagers.filterIsInstance<X509TrustManager>().firstOrNull() ?: return null
        val sslContext = SSLContext.getInstance("TLS").apply {
            init(null, arrayOf<TrustManager>(trustManager), SecureRandom())
        }
        Pair(sslContext.socketFactory, trustManager)
    } catch (e: Exception) {
        null
    }
}

private fun createCustomCaTrustManager(pemCert: String): Pair<SSLSocketFactory, X509TrustManager>? {
    return try {
        val cf = CertificateFactory.getInstance("X.509")
        val certStream = ByteArrayInputStream(pemCert.toByteArray(Charsets.UTF_8))
        val ca = cf.generateCertificate(certStream)

        val keyStoreType = KeyStore.getDefaultType()
        val keyStore = KeyStore.getInstance(keyStoreType).apply {
            load(null, null)
            setCertificateEntry("custom_ca", ca)
        }

        val tmfAlgorithm = TrustManagerFactory.getDefaultAlgorithm()
        val defaultTmf = TrustManagerFactory.getInstance(tmfAlgorithm).apply {
            init(null as KeyStore?)
        }
        val customTmf = TrustManagerFactory.getInstance(tmfAlgorithm).apply {
            init(keyStore)
        }

        val defaultTrustManager = defaultTmf.trustManagers.filterIsInstance<X509TrustManager>().firstOrNull()
        val customTrustManager = customTmf.trustManagers.filterIsInstance<X509TrustManager>().firstOrNull()

        val combinedTrustManager = object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {
                defaultTrustManager?.checkClientTrusted(chain, authType)
            }

            override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {
                try {
                    defaultTrustManager?.checkServerTrusted(chain, authType)
                } catch (e: CertificateException) {
                    customTrustManager?.checkServerTrusted(chain, authType)
                }
            }

            override fun getAcceptedIssuers(): Array<X509Certificate> {
                val defaultIssuers = defaultTrustManager?.acceptedIssuers ?: emptyArray()
                val customIssuers = customTrustManager?.acceptedIssuers ?: emptyArray()
                return defaultIssuers + customIssuers
            }
        }

        val sslContext = SSLContext.getInstance("TLS").apply {
            init(null, arrayOf<TrustManager>(combinedTrustManager), SecureRandom())
        }
        Pair(sslContext.socketFactory, combinedTrustManager)
    } catch (e: Exception) {
        null
    }
}
