package com.dnfapps.arrmatey.arr.api.client

import com.dnfapps.arrmatey.instances.model.TlsTrustMode
import io.ktor.client.engine.HttpClientEngineConfig
import io.ktor.client.engine.darwin.DarwinClientEngineConfig
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.usePinned
import platform.CoreFoundation.CFArrayAppendValue
import platform.CoreFoundation.CFArrayCreateMutable
import platform.CoreFoundation.CFDataCreate
import platform.CoreFoundation.CFErrorRefVar
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.kCFTypeArrayCallBacks
import platform.Foundation.NSData
import platform.Foundation.NSURLAuthenticationMethodServerTrust
import platform.Foundation.NSURLCredential
import platform.Foundation.NSURLSessionAuthChallengeCancelAuthenticationChallenge
import platform.Foundation.NSURLSessionAuthChallengePerformDefaultHandling
import platform.Foundation.NSURLSessionAuthChallengeUseCredential
import platform.Foundation.create
import platform.Foundation.credentialForTrust
import platform.Foundation.serverTrust
import platform.Security.SecCertificateCreateWithData
import platform.Security.SecTrustEvaluateWithError
import platform.Security.SecTrustRef
import platform.Security.SecTrustSetAnchorCertificates
import platform.Security.SecTrustSetAnchorCertificatesOnly
import platform.posix.memcpy

private val PEM_CERT_REGEX = Regex(
    "-----BEGIN CERTIFICATE-----([\\s\\S]*?)-----END CERTIFICATE-----",
)

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
internal fun extractPemCertificateDerBytes(pemCert: String): List<ByteArray> {
    val matches = PEM_CERT_REGEX.findAll(pemCert).map { it.groupValues[1] }.toList()
    val rawBlocks = matches.ifEmpty { listOf(pemCert) }
    return rawBlocks.mapNotNull { block ->
        val cleanBase64 = block
            .replace("\r", "")
            .replace("\n", "")
            .replace(" ", "")
            .replace("\t", "")
            .trim()
        if (cleanBase64.isEmpty()) return@mapNotNull null
        val nsData = NSData.create(base64Encoding = cleanBase64) ?: return@mapNotNull null
        val len = nsData.length.toInt()
        if (len == 0) return@mapNotNull null
        ByteArray(len).apply {
            usePinned { pinned ->
                memcpy(pinned.addressOf(0), nsData.bytes, nsData.length)
            }
        }
    }
}

@OptIn(ExperimentalForeignApi::class)
actual fun HttpClientEngineConfig.configureTlsMode(
    tlsTrustMode: TlsTrustMode,
    customCaCertificate: String?,
    trustUserCertificates: Boolean,
) {
    if (this !is DarwinClientEngineConfig) return

    val shouldTrustUserCerts = trustUserCertificates || tlsTrustMode == TlsTrustMode.TrustUserCerts

    when {
        tlsTrustMode == TlsTrustMode.CustomCaCertificate && !customCaCertificate.isNullOrBlank() -> {
            handleChallenge { _, _, challenge, completionHandler ->
                if (challenge.protectionSpace.authenticationMethod == NSURLAuthenticationMethodServerTrust) {
                    val serverTrust: SecTrustRef? = challenge.protectionSpace.serverTrust
                    if (serverTrust != null && evaluateCustomCaTrust(serverTrust, customCaCertificate)) {
                        completionHandler(
                            NSURLSessionAuthChallengeUseCredential,
                            NSURLCredential.credentialForTrust(serverTrust),
                        )
                    } else {
                        completionHandler(NSURLSessionAuthChallengeCancelAuthenticationChallenge, null)
                    }
                } else {
                    completionHandler(NSURLSessionAuthChallengePerformDefaultHandling, null)
                }
            }
        }
        shouldTrustUserCerts -> {
            handleChallenge { _, _, challenge, completionHandler ->
                if (challenge.protectionSpace.authenticationMethod == NSURLAuthenticationMethodServerTrust) {
                    val serverTrust: SecTrustRef? = challenge.protectionSpace.serverTrust
                    if (serverTrust != null) {
                        completionHandler(
                            NSURLSessionAuthChallengeUseCredential,
                            NSURLCredential.credentialForTrust(serverTrust),
                        )
                    } else {
                        completionHandler(NSURLSessionAuthChallengePerformDefaultHandling, null)
                    }
                } else {
                    completionHandler(NSURLSessionAuthChallengePerformDefaultHandling, null)
                }
            }
        }
        else -> {
            // Default handling
        }
    }
}

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
private fun evaluateCustomCaTrust(serverTrust: SecTrustRef, pemCert: String): Boolean {
    val derCerts = extractPemCertificateDerBytes(pemCert)
    if (derCerts.isEmpty()) return false

    val anchors = CFArrayCreateMutable(null, derCerts.size.toLong(), kCFTypeArrayCallBacks.ptr) ?: return false
    try {
        var addedCount = 0
        for (der in derCerts) {
            val cfData = der.usePinned { pinned ->
                CFDataCreate(null, pinned.addressOf(0).reinterpret(), der.size.toLong())
            } ?: continue
            try {
                val cert = SecCertificateCreateWithData(null, cfData)
                if (cert != null) {
                    CFArrayAppendValue(anchors, cert)
                    CFRelease(cert)
                    addedCount++
                }
            } finally {
                CFRelease(cfData)
            }
        }
        if (addedCount == 0) return false

        SecTrustSetAnchorCertificates(serverTrust, anchors)
        SecTrustSetAnchorCertificatesOnly(serverTrust, false)

        return memScoped {
            val errorPtr = alloc<CFErrorRefVar>()
            SecTrustEvaluateWithError(serverTrust, errorPtr.ptr)
        }
    } finally {
        CFRelease(anchors)
    }
}
