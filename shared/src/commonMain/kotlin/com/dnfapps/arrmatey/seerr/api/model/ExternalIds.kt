package com.dnfapps.arrmatey.seerr.api.model

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class ExternalIds(
    val id: Long = 0L,
    @JsonNames("facebook_id") val facebookId: String? = null,
    @JsonNames("freebase_id") val freebaseId: String? = null,
    @JsonNames("freebase_mid") val freebaseMid: String? = null,
    @JsonNames("imdb_id") val imdbId: String? = null,
    @JsonNames("instagram_id") val instagramId: String? = null,
    @JsonNames("tvdb_id") val tvdbId: Long? = null,
    @JsonNames("tvrage_id") val tvrageId: Long? = null,
    @JsonNames("twitter_id") val twitterId: String? = null,
    @JsonNames("wikidata_id") val wikidataId: String? = null,
)
