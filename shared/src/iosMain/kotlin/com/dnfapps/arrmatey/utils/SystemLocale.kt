package com.dnfapps.arrmatey.utils

import platform.Foundation.NSLocale
import platform.Foundation.countryCode
import platform.Foundation.currentLocale

actual fun getSystemRegionCode(): String {
    val country = NSLocale.currentLocale.countryCode
    return country?.takeIf { it.isNotBlank() }?.uppercase() ?: "US"
}
