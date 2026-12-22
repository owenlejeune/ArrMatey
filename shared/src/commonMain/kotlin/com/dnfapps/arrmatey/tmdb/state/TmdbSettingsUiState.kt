package com.dnfapps.arrmatey.tmdb.state

data class TmdbSettingsUiState(
    val apiKey: String? = null,
    val region: String = "US",
    val showKeyDialog: Boolean = false,
    val showRegionDialog: Boolean = false,
    val keyInput: String = "",
    val regionFilter: String = "",
)
