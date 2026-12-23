package com.dnfapps.arrmatey.tmdb.api.model

internal fun tmdbImageUrl(path: String?, size: String = "w500"): String? =
    path?.let { "https://image.tmdb.org/t/p/$size$it" }
