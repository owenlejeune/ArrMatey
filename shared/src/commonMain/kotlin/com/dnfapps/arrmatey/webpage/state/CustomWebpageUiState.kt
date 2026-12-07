package com.dnfapps.arrmatey.webpage.state

import com.dnfapps.arrmatey.database.dao.InsertResult
import com.dnfapps.arrmatey.instances.model.InstanceHeader
import com.dnfapps.arrmatey.instances.model.TlsTrustMode

data class CustomWebpageUiState(
    val id: Long = 0,
    val name: String = "",
    val url: String = "",
    val headers: List<InstanceHeader> = emptyList(),
    val allowSelfSignedCerts: Boolean = false,
    val tlsTrustMode: TlsTrustMode = TlsTrustMode.SystemDefault,
    val customCaCertificate: String? = null,
    val isEditing: Boolean = false,
    val error: String? = null,
    val saveButtonEnabled: Boolean = false,
    val saveResult: InsertResult? = null,
    val endpointError: Boolean = false,
) {
    val hasUnsavedDraft: Boolean
        get() = name.isNotBlank() ||
            url.isNotBlank() ||
            headers.isNotEmpty() ||
            allowSelfSignedCerts ||
            tlsTrustMode != TlsTrustMode.SystemDefault ||
            !customCaCertificate.isNullOrBlank()

    constructor() : this(0) // empty ios constructor
}
