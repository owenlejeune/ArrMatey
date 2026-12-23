package com.dnfapps.arrmatey.tmdb.api.model

import com.dnfapps.arrmatey.seerr.api.model.Keyword
import kotlinx.serialization.Serializable

@Serializable
data class TmdbKeywordsResponse(
    val id: Long = 0L,
    val keywords: List<Keyword> = emptyList(),
    val results: List<Keyword> = emptyList(),
) {
    val allKeywords: List<Keyword>
        get() = keywords.ifEmpty { results }
}
