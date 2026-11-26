package com.dnfapps.arrmatey.arr.api.client

import com.dnfapps.arrmatey.instances.model.TlsTrustMode
import io.ktor.client.engine.HttpClientEngineConfig
import io.ktor.client.engine.darwin.DarwinClientEngineConfig
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.reinterpret
import platform.CoreFoundation.CFArrayRef
import platform.CoreFoundation.CFDataCreate
import platform.CoreFoundation.CFErrorRefVar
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
    val cleanPem = pemCert
        .replace("-----BEGIN CERTIFICATE-----", "")
        .replace("-----END CERTIFICATE-----", "")
        .replace("\r", "")
        .replace("\n", "")
        .trim()
    val nsData = NSData.create(base64Encoding = cleanPem) ?: return false
    val bytesPtr = nsData.bytes ?: return false
    val length = nsData.length.toLong()
    val cfData = CFDataCreate(null, bytesPtr.reinterpret(), length) ?: return false
    val cert = SecCertificateCreateWithData(null, cfData) ?: return false

    val anchors = (listOf(cert) as Any) as CFArrayRef
    SecTrustSetAnchorCertificates(serverTrust, anchors)
    SecTrustSetAnchorCertificatesOnly(serverTrust, false)

    return memScoped {
        val errorPtr = alloc<CFErrorRefVar>()
        SecTrustEvaluateWithError(serverTrust, errorPtr.ptr)
    }
}
