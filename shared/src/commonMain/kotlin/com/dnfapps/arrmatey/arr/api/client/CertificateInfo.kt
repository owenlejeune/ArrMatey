package com.dnfapps.arrmatey.arr.api.client

data class CertificateInfo(
    val commonName: String?,
    val issuer: String?,
    val subjectAlternativeNames: List<String> = emptyList(),
    val notBefore: String? = null,
    val notAfter: String? = null,
    val isCa: Boolean = false,
) {
    val hosts: List<String>
        get() = subjectAlternativeNames.ifEmpty { listOfNotNull(commonName) }

    companion object {
        fun parsePem(pem: String): List<CertificateInfo> = parsePemCertificates(pem)
    }
}

expect fun parsePemCertificates(pem: String): List<CertificateInfo>
