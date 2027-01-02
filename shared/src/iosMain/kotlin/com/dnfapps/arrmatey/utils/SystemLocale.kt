package com.dnfapps.arrmatey.utils

import platform.Foundation.NSLocale
import platform.Foundation.countryCode
import platform.Foundation.currentLocale
import platform.Foundation.languageCode

actual fun getSystemRegionCode(): String {
    val country = NSLocale.currentLocale.countryCode
    return country?.takeIf { it.isNotBlank() }?.uppercase() ?: "US"
}

actual fun getSystemLanguageTag(): String {
    val locale = NSLocale.currentLocale
    val lang = locale.languageCode?.takeIf { it.isNotBlank() } ?: return "en-US"
    val country = locale.countryCode?.takeIf { it.isNotBlank() }
    return if (country != null) "$lang-${country.uppercase()}" else lang
}
