package com.dnfapps.arrmatey.instances.model

import kotlinx.serialization.Serializable

@Serializable
data class InstanceHeader(
    val key: String = "",
    val value: String = "",
    val restrictionType: HeaderRestrictionType = HeaderRestrictionType.Always,
    val restrictedSsids: List<String> = emptyList(),
) {
    constructor(key: String, value: String) : this(key, value, HeaderRestrictionType.Always, emptyList())

    fun shouldSend(
        isUsingLocalNetwork: Boolean,
        currentSsid: String?,
    ): Boolean {
        if (key.isBlank() || value.isBlank()) return false
        return when (restrictionType) {
            HeaderRestrictionType.Always -> true
            HeaderRestrictionType.RemoteOnly -> !isUsingLocalNetwork
            HeaderRestrictionType.SpecificSsids ->
                currentSsid != null && restrictedSsids.any { it.equals(currentSsid, ignoreCase = true) }
        }
    }
}

@Serializable
enum class HeaderRestrictionType {
    Always,
    RemoteOnly,
    SpecificSsids,
}
