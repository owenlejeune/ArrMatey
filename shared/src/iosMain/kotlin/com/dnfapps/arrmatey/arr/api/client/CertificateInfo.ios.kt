package com.dnfapps.arrmatey.arr.api.client

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.usePinned
import platform.CoreFoundation.CFDataCreate
import platform.CoreFoundation.CFRelease
import platform.Foundation.CFBridgingRelease
import platform.Security.SecCertificateCopySubjectSummary
import platform.Security.SecCertificateCreateWithData

@OptIn(ExperimentalForeignApi::class)
actual fun parsePemCertificates(pem: String): List<CertificateInfo> {
    if (pem.isBlank()) return emptyList()
    return extractPemCertificateDerBytes(pem).mapNotNull { der ->
        val cfData = der.usePinned { pinned ->
            CFDataCreate(null, pinned.addressOf(0).reinterpret(), der.size.toLong())
        } ?: return@mapNotNull null

        val subjectSummary: String?
        val valid = try {
            val cert = SecCertificateCreateWithData(null, cfData)
            if (cert != null) {
                subjectSummary = try {
                    val summaryRef = SecCertificateCopySubjectSummary(cert)
                    summaryRef?.let { CFBridgingRelease(it) as? String }
                } finally {
                    CFRelease(cert)
                }
                true
            } else {
                subjectSummary = null
                false
            }
        } finally {
            CFRelease(cfData)
        }

        if (!valid) return@mapNotNull null
        parseDerCertificateInfo(der, fallbackCommonName = subjectSummary)
    }
}

private class DerElement(
    val tag: Int,
    val data: ByteArray,
    val contentStart: Int,
    val contentLength: Int,
    val nextOffset: Int,
) {
    fun contentBytes(): ByteArray = data.copyOfRange(contentStart, contentStart + contentLength)

    fun children(): List<DerElement> {
        val list = mutableListOf<DerElement>()
        var offset = contentStart
        val end = contentStart + contentLength
        while (offset < end) {
            val child = readDerElement(data, offset, end) ?: break
            list.add(child)
            offset = child.nextOffset
        }
        return list
    }
}

private fun readDerElement(data: ByteArray, start: Int, limit: Int = data.size): DerElement? {
    if (start >= limit) return null
    val tag = data[start].toInt() and 0xFF
    var pos = start + 1
    if (pos >= limit) return null
    val firstLen = data[pos++].toInt() and 0xFF
    val length: Int
    if ((firstLen and 0x80) == 0) {
        length = firstLen
    } else {
        val numBytes = firstLen and 0x7F
        if (numBytes == 0 || numBytes > 4 || pos + numBytes > limit) return null
        var len = 0
        repeat(numBytes) {
            len = (len shl 8) or (data[pos++].toInt() and 0xFF)
        }
        length = len
    }
    if (length < 0 || pos + length > limit) return null
    return DerElement(tag, data, pos, length, pos + length)
}

private fun parseDerCertificateInfo(der: ByteArray, fallbackCommonName: String?): CertificateInfo {
    val root = readDerElement(der, 0) ?: return CertificateInfo(commonName = fallbackCommonName, issuer = null)
    val tbsCert = root.children().firstOrNull()
        ?: return CertificateInfo(commonName = fallbackCommonName, issuer = null)
    val fields = tbsCert.children()

    var idx = 0
    if (fields.getOrNull(idx)?.tag == 0xA0) {
        idx++ // optional [0] version
    }
    idx++ // serialNumber
    idx++ // signature
    val issuerElem = fields.getOrNull(idx++)
    val validityElem = fields.getOrNull(idx++)
    val subjectElem = fields.getOrNull(idx++)
    // remaining fields include subjectPublicKeyInfo and optional [1], [2], [3] extensions

    val issuer = issuerElem?.let { extractNameField(it) }
    val commonName = subjectElem?.let { extractNameField(it) } ?: fallbackCommonName

    val validityChildren = validityElem?.children().orEmpty()
    val notBefore = validityChildren.getOrNull(0)?.let { parseAsn1Date(it) }
    val notAfter = validityChildren.getOrNull(1)?.let { parseAsn1Date(it) }

    var sans = emptyList<String>()
    var isCa = false

    val extensionsWrapper = fields.drop(idx).firstOrNull { it.tag == 0xA3 }
    val extensionsSeq = extensionsWrapper?.children()?.firstOrNull()
    extensionsSeq?.children()?.forEach { ext ->
        val extParts = ext.children()
        val oidElem = extParts.firstOrNull { it.tag == 0x06 } ?: return@forEach
        val oid = decodeOid(oidElem.contentBytes())
        val octetString = extParts.firstOrNull { it.tag == 0x04 } ?: return@forEach
        when (oid) {
            "2.5.29.17" -> sans = parseSubjectAltNames(octetString.contentBytes())
            "2.5.29.19" -> isCa = parseBasicConstraintsIsCa(octetString.contentBytes())
        }
    }

    return CertificateInfo(
        commonName = commonName,
        issuer = issuer,
        subjectAlternativeNames = sans,
        notBefore = notBefore,
        notAfter = notAfter,
        isCa = isCa,
    )
}

private fun extractNameField(nameSeq: DerElement): String? {
    var cn: String? = null
    var org: String? = null
    for (rdnSet in nameSeq.children()) {
        for (atvSeq in rdnSet.children()) {
            val parts = atvSeq.children()
            if (parts.size < 2 || parts[0].tag != 0x06) continue
            val oid = decodeOid(parts[0].contentBytes())
            val value = parts[1].contentBytes().decodeToString().trim()
            if (value.isEmpty()) continue
            when (oid) {
                "2.5.4.3" -> if (cn == null) cn = value
                "2.5.4.10" -> if (org == null) org = value
            }
        }
    }
    return cn ?: org
}

private fun parseSubjectAltNames(bytes: ByteArray): List<String> {
    val seq = readDerElement(bytes, 0) ?: return emptyList()
    val result = mutableListOf<String>()
    for (elem in seq.children()) {
        when (elem.tag) {
            0x82 -> { // dNSName (context-specific primitive 2)
                val dns = elem.contentBytes().decodeToString().trim()
                if (dns.isNotEmpty()) result.add(dns)
            }
            0x87 -> { // iPAddress (context-specific primitive 7)
                val ipBytes = elem.contentBytes()
                formatIpAddress(ipBytes)?.let { result.add(it) }
            }
        }
    }
    return result.distinct()
}

private fun formatIpAddress(bytes: ByteArray): String? = when (bytes.size) {
    4 -> bytes.joinToString(".") { (it.toInt() and 0xFF).toString() }
    16 -> (0 until 16 step 2).joinToString(":") { i ->
        val word = ((bytes[i].toInt() and 0xFF) shl 8) or (bytes[i + 1].toInt() and 0xFF)
        word.toString(16)
    }
    else -> null
}

private fun parseBasicConstraintsIsCa(bytes: ByteArray): Boolean {
    val seq = readDerElement(bytes, 0) ?: return false
    val first = seq.children().firstOrNull() ?: return false
    // BOOLEAN tag 0x01 with non-zero value means cA = TRUE
    return first.tag == 0x01 && first.contentLength == 1 && first.data[first.contentStart].toInt() != 0
}

private fun parseAsn1Date(elem: DerElement): String? {
    val raw = elem.contentBytes().decodeToString()
    return when (elem.tag) {
        0x17 -> { // UTCTime: YYMMDDHHMMSSZ
            if (raw.length < 6) return null
            val yy = raw.substring(0, 2).toIntOrNull() ?: return null
            val year = if (yy >= 50) 1900 + yy else 2000 + yy
            val month = raw.substring(2, 4)
            val day = raw.substring(4, 6)
            "$year-$month-$day"
        }
        0x18 -> { // GeneralizedTime: YYYYMMDDHHMMSSZ
            if (raw.length < 8) return null
            val year = raw.substring(0, 4)
            val month = raw.substring(4, 6)
            val day = raw.substring(6, 8)
            "$year-$month-$day"
        }
        else -> null
    }
}

private fun decodeOid(bytes: ByteArray): String {
    if (bytes.isEmpty()) return ""
    val first = bytes[0].toInt() and 0xFF
    val sb = StringBuilder()
    sb.append(first / 40).append('.').append(first % 40)
    var value = 0L
    for (i in 1 until bytes.size) {
        val b = bytes[i].toInt() and 0xFF
        value = (value shl 7) or (b and 0x7F).toLong()
        if ((b and 0x80) == 0) {
            sb.append('.').append(value)
            value = 0L
        }
    }
    return sb.toString()
}
