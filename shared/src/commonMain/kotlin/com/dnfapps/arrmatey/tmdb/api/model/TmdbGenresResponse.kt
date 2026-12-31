package com.dnfapps.arrmatey.tmdb.api.model

import com.dnfapps.arrmatey.seerr.api.model.Genre
import kotlinx.serialization.Serializable

@Serializable
data class TmdbGenresResponse(
    val genres: List<Genre> = emptyList(),
)
