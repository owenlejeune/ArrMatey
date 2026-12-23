package com.dnfapps.arrmatey.arr.api.client

import com.dnfapps.arrmatey.instances.model.TlsTrustMode
import io.ktor.client.engine.HttpClientEngineConfig
import io.ktor.client.engine.okhttp.OkHttpConfig
import okhttp3.Dns
import java.io.ByteArrayInputStream
import java.net.Inet4Address
import java.net.InetAddress
import java.lang.reflect.InvocationTargetException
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

private val PEM_CERT_REGEX = Regex(
    "-----BEGIN CERTIFICATE-----[\\s\\S]*?-----END CERTIFICATE-----",
)

internal fun parseX509Certificates(pemCert: String): List<X509Certificate> {
    val cf = CertificateFactory.getInstance("X.509")
    val matches = PEM_CERT_REGEX.findAll(pemCert).map { it.value }.toList()
    if (matches.isNotEmpty()) {
        return matches.mapNotNull { block ->
            runCatching {
                val normalized = block.replace("\r\n", "\n").replace("\r", "\n") + "\n"
                cf.generateCertificate(ByteArrayInputStream(normalized.toByteArray(Charsets.UTF_8))) as? X509Certificate
            }.getOrNull()
        }
    }
    return runCatching {
        cf.generateCertificates(ByteArrayInputStream(pemCert.trim().toByteArray(Charsets.UTF_8)))
            .filterIsInstance<X509Certificate>()
    }.getOrDefault(emptyList())
}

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

internal fun createUserCaTrustManager(): Pair<SSLSocketFactory, X509TrustManager>? {
    return try {
        val tmfAlgorithm = TrustManagerFactory.getDefaultAlgorithm()
        val defaultTrustManager = TrustManagerFactory.getInstance(tmfAlgorithm).apply {
            init(null as KeyStore?)
        }.trustManagers.filterIsInstance<X509TrustManager>().firstOrNull()

        val keyStore = KeyStore.getInstance(KeyStore.getDefaultType()).apply {
            load(null, null)
            defaultTrustManager?.acceptedIssuers?.forEachIndexed { index, cert ->
                setCertificateEntry("system_ca_$index", cert)
            }
            try {
                val androidCaStore = KeyStore.getInstance("AndroidCAStore").apply {
                    load(null, null)
                }
                val aliases = androidCaStore.aliases()
                var userIndex = 0
                while (aliases.hasMoreElements()) {
                    val alias = aliases.nextElement()
                    if (!alias.startsWith("system:")) {
                        val cert = androidCaStore.getCertificate(alias)
                        if (cert != null) {
                            setCertificateEntry("user_ca_${userIndex++}", cert)
                        }
                    }
                }
            } catch (_: Exception) {
                // AndroidCAStore unavailable (e.g. JVM host tests)
            }
        }

        val tmf = TrustManagerFactory.getInstance(tmfAlgorithm).apply {
            init(keyStore)
        }
        val trustManager = tmf.trustManagers.filterIsInstance<X509TrustManager>().firstOrNull() ?: return null
        val sslContext = SSLContext.getInstance("TLS").apply {
            init(null, arrayOf<TrustManager>(trustManager), SecureRandom())
        }
        Pair(sslContext.socketFactory, trustManager)
    } catch (_: Exception) {
        null
    }
}

internal fun createCustomCaTrustManager(pemCert: String): Pair<SSLSocketFactory, X509TrustManager>? {
    return try {
        val customCerts = parseX509Certificates(pemCert)
        if (customCerts.isEmpty()) return null

        val tmfAlgorithm = TrustManagerFactory.getDefaultAlgorithm()
        val defaultTrustManager = TrustManagerFactory.getInstance(tmfAlgorithm).apply {
            init(null as KeyStore?)
        }.trustManagers.filterIsInstance<X509TrustManager>().firstOrNull()

        val keyStore = KeyStore.getInstance(KeyStore.getDefaultType()).apply {
            load(null, null)
            defaultTrustManager?.acceptedIssuers?.forEachIndexed { index, cert ->
                setCertificateEntry("system_ca_$index", cert)
            }
            customCerts.forEachIndexed { index, cert ->
                setCertificateEntry("custom_ca_$index", cert)
            }
        }

        val combinedTmf = TrustManagerFactory.getInstance(tmfAlgorithm).apply {
            init(keyStore)
        }
        val baseTrustManager = combinedTmf.trustManagers.filterIsInstance<X509TrustManager>().firstOrNull()
            ?: return null

        val pinnedEncodedCerts = customCerts.map { it.encoded }
        val trustManager = CustomCaTrustManager(baseTrustManager, pinnedEncodedCerts)

        val sslContext = SSLContext.getInstance("TLS").apply {
            init(null, arrayOf<TrustManager>(trustManager), SecureRandom())
        }
        Pair(sslContext.socketFactory, trustManager)
    } catch (_: Exception) {
        null
    }
}

private class CustomCaTrustManager(
    private val delegate: X509TrustManager,
    private val pinnedEncodedCerts: List<ByteArray>,
) : X509TrustManager {
    override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {
        delegate.checkClientTrusted(chain, authType)
    }

    override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {
        try {
            delegate.checkServerTrusted(chain, authType)
        } catch (e: CertificateException) {
            if (!isDirectlyPinnedLeaf(chain)) {
                throw e
            }
        }
    }

    // Invoked reflectively by Android's X509TrustManagerExtensions (used by OkHttp)
    @Suppress("unused")
    fun checkServerTrusted(
        chain: Array<out X509Certificate>?,
        authType: String?,
        host: String?,
    ): List<X509Certificate> = try {
        val method = delegate.javaClass.getMethod(
            "checkServerTrusted",
            Array<X509Certificate>::class.java,
            String::class.java,
            String::class.java,
        )
        @Suppress("UNCHECKED_CAST")
        method.invoke(delegate, chain, authType, host) as List<X509Certificate>
    } catch (e: InvocationTargetException) {
        val target = e.targetException
        if (target is CertificateException && isDirectlyPinnedLeaf(chain)) {
            chain?.toList() ?: emptyList()
        } else {
            throw (target as? CertificateException ?: CertificateException(target))
        }
    } catch (_: NoSuchMethodException) {
        checkServerTrusted(chain, authType)
        chain?.toList() ?: emptyList()
    }

    private fun isDirectlyPinnedLeaf(chain: Array<out X509Certificate>?): Boolean {
        val leaf = chain?.firstOrNull() ?: return false
        val leafEncoded = leaf.encoded
        if (pinnedEncodedCerts.none { it.contentEquals(leafEncoded) }) return false
        return try {
            leaf.checkValidity()
            true
        } catch (_: CertificateException) {
            false
        }
    }

    override fun getAcceptedIssuers(): Array<X509Certificate> = delegate.acceptedIssuers
}
