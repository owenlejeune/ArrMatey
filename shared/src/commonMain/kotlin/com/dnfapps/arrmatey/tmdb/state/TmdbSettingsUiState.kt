package com.dnfapps.arrmatey.tmdb.state

import com.dnfapps.arrmatey.utils.getSystemLanguageTag
import com.dnfapps.arrmatey.utils.getSystemRegionCode

data class TmdbSettingsUiState(
    val apiKey: String? = null,
    val region: String = getSystemRegionCode(),
    val language: String = getSystemLanguageTag(),
    val showKeyDialog: Boolean = false,
    val showRegionDialog: Boolean = false,
    val keyInput: String = "",
    val regionFilter: String = "",
)
