package com.dnfapps.arrmatey.tmdb.api.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class TmdbEpisode(
    val id: Long = 0L,
    val name: String = "",
    @SerialName("air_date") val airDate: String? = null,
    @SerialName("episode_number") val episodeNumber: Int = 0,
    val overview: String? = null,
    @SerialName("production_code") val productionCode: String? = null,
    @SerialName("season_number") val seasonNumber: Int = 0,
    @SerialName("show_id") val showId: Long = 0L,
    @SerialName("still_path") val stillPath: String? = null,
    @SerialName("vote_average") val voteAverage: Double = 0.0,
    @SerialName("vote_count") val voteCount: Int = 0,
)
