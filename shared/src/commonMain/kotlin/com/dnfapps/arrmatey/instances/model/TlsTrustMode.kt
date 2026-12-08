package com.dnfapps.arrmatey.instances.model

import com.dnfapps.arrmatey.shared.*
import com.dnfapps.arrmatey.shared.MR
import dev.icerock.moko.resources.StringResource
import kotlinx.serialization.Serializable

@Serializable
enum class TlsTrustMode(val resource: StringResource) {
    SystemDefault(MR.strings.tls_system_default),
    TrustUserCerts(MR.strings.trust_user_certificates),
    CustomCaCertificate(MR.strings.tls_custom_ca),
}
