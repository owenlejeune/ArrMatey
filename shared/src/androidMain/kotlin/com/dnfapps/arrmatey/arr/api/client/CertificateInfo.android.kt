package com.dnfapps.arrmatey.arr.api.client

import java.security.cert.X509Certificate
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import javax.security.auth.x500.X500Principal

private const val SAN_DNS_NAME = 2
private const val SAN_IP_ADDRESS = 7

actual fun parsePemCertificates(pem: String): List<CertificateInfo> {
    if (pem.isBlank()) return emptyList()
    val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    return parseX509Certificates(pem).map { cert ->
        cert.toCertificateInfo(dateFormat)
    }
}

private fun X509Certificate.toCertificateInfo(dateFormat: SimpleDateFormat): CertificateInfo {
    val subjectDn = subjectX500Principal.getName(X500Principal.RFC2253)
    val issuerDn = issuerX500Principal.getName(X500Principal.RFC2253)

    val commonName = extractDnAttribute(subjectDn, "CN")
        ?: extractDnAttribute(subjectDn, "O")
    val issuer = extractDnAttribute(issuerDn, "CN")
        ?: extractDnAttribute(issuerDn, "O")

    val sans = runCatching {
        subjectAlternativeNames
            ?.mapNotNull { entry ->
                val type = entry.getOrNull(0) as? Int ?: return@mapNotNull null
                if (type == SAN_DNS_NAME || type == SAN_IP_ADDRESS) {
                    (entry.getOrNull(1) as? String)?.takeIf { it.isNotBlank() }
                } else {
                    null
                }
            }
            ?.distinct()
            .orEmpty()
    }.getOrDefault(emptyList())

    return CertificateInfo(
        commonName = commonName,
        issuer = issuer,
        subjectAlternativeNames = sans,
        notBefore = runCatching { dateFormat.format(notBefore) }.getOrNull(),
        notAfter = runCatching { dateFormat.format(notAfter) }.getOrNull(),
        isCa = basicConstraints >= 0,
    )
}

private fun extractDnAttribute(dn: String, attribute: String): String? {
    val parts = splitUnescaped(dn, ',')
    for (part in parts) {
        val trimmed = part.trim()
        val eqIdx = trimmed.indexOf('=')
        if (eqIdx > 0) {
            val key = trimmed.substring(0, eqIdx).trim()
            if (key.equals(attribute, ignoreCase = true)) {
                val rawValue = trimmed.substring(eqIdx + 1).trim()
                val unescaped = unescapeDnValue(rawValue)
                if (unescaped.isNotBlank()) return unescaped
            }
        }
    }
    return null
}

private fun splitUnescaped(input: String, delimiter: Char): List<String> {
    val result = mutableListOf<String>()
    val current = StringBuilder()
    var escaped = false
    for (ch in input) {
        if (escaped) {
            current.append('\\').append(ch)
            escaped = false
        } else if (ch == '\\') {
            escaped = true
        } else if (ch == delimiter) {
            result.add(current.toString())
            current.clear()
        } else {
            current.append(ch)
        }
    }
    if (escaped) current.append('\\')
    result.add(current.toString())
    return result
}

private fun unescapeDnValue(value: String): String {
    val sb = StringBuilder(value.length)
    var i = 0
    while (i < value.length) {
        if (value[i] == '\\' && i + 1 < value.length) {
            sb.append(value[i + 1])
            i += 2
        } else {
            sb.append(value[i])
            i++
        }
    }
    return sb.toString()
}
