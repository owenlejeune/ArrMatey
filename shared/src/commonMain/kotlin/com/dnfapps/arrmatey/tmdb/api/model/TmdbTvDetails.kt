package com.dnfapps.arrmatey.tmdb.api.model

import com.dnfapps.arrmatey.seerr.api.model.ContentRatings
import com.dnfapps.arrmatey.seerr.api.model.Credits
import com.dnfapps.arrmatey.seerr.api.model.ExternalIds
import com.dnfapps.arrmatey.seerr.api.model.Genre
import com.dnfapps.arrmatey.seerr.api.model.Network
import com.dnfapps.arrmatey.seerr.api.model.ProductionCompany
import com.dnfapps.arrmatey.seerr.api.model.ProductionCountry
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class TmdbTvDetails(
    val id: Long = 0L,
    val name: String = "",
    @SerialName("original_name") val originalName: String = "",
    val overview: String? = null,
    val tagline: String? = null,
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null,
    @SerialName("first_air_date") val firstAirDate: String? = null,
    @SerialName("last_air_date") val lastAirDate: String? = null,
    @SerialName("episode_run_time") val episodeRunTime: List<Int> = emptyList(),
    @SerialName("number_of_episodes") val numberOfEpisodes: Int = 0,
    @SerialName("number_of_seasons") val numberOfSeasons: Int = 0,
    @SerialName("vote_average") val voteAverage: Double = 0.0,
    @SerialName("vote_count") val voteCount: Int = 0,
    val genres: List<Genre> = emptyList(),
    val networks: List<Network> = emptyList(),
    @SerialName("production_companies") val productionCompanies: List<ProductionCompany> = emptyList(),
    @SerialName("production_countries") val productionCountries: List<ProductionCountry> = emptyList(),
    val seasons: List<TmdbSeasonSummary> = emptyList(),
    val status: String = "",
    val credits: Credits? = null,
    val images: TmdbImages? = null,
    val videos: TmdbVideosResponse? = null,
    val reviews: TmdbReviewsResponse? = null,
    @SerialName("watch/providers") val watchProviders: TmdbWatchProvidersResponse? = null,
    @SerialName("external_ids") val externalIds: ExternalIds? = null,
    val keywords: TmdbKeywordsResponse? = null,
    @SerialName("content_ratings") val contentRatings: ContentRatings? = null,
) {
    val fullPosterPath: String?
        get() = tmdbImageUrl(posterPath, "w500")

    val fullBackdropPath: String?
        get() = tmdbImageUrl(backdropPath, "original")
}
