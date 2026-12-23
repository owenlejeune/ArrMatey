package com.dnfapps.arrmatey.utils

import java.util.Locale

actual fun getSystemRegionCode(): String {
    val country = Locale.getDefault().country
    return country.takeIf { it.isNotBlank() }?.uppercase() ?: "US"
}

actual fun getSystemLanguageTag(): String {
    val tag = Locale.getDefault().toLanguageTag()
    return tag.takeIf { it.isNotBlank() && it != "und" } ?: "en-US"
}
