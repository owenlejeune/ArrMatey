package com.dnfapps.arrmatey.tmdb.api.model

import com.dnfapps.arrmatey.seerr.api.model.Credits
import com.dnfapps.arrmatey.seerr.api.model.ExternalIds
import com.dnfapps.arrmatey.seerr.api.model.Genre
import com.dnfapps.arrmatey.seerr.api.model.ProductionCompany
import com.dnfapps.arrmatey.seerr.api.model.ProductionCountry
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class TmdbMovieDetails(
    val id: Long = 0L,
    val title: String = "",
    @SerialName("original_title") val originalTitle: String = "",
    val overview: String? = null,
    val tagline: String? = null,
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null,
    @SerialName("release_date") val releaseDate: String? = null,
    val runtime: Int? = null,
    @SerialName("vote_average") val voteAverage: Double = 0.0,
    @SerialName("vote_count") val voteCount: Int = 0,
    val genres: List<Genre> = emptyList(),
    @SerialName("production_companies") val productionCompanies: List<ProductionCompany> = emptyList(),
    @SerialName("production_countries") val productionCountries: List<ProductionCountry> = emptyList(),
    @SerialName("belongs_to_collection") val belongsToCollection: TmdbCollectionSummary? = null,
    @SerialName("imdb_id") val imdbId: String? = null,
    val budget: Long = 0L,
    val revenue: Long = 0L,
    val status: String = "",
    val credits: Credits? = null,
    val images: TmdbImages? = null,
    val videos: TmdbVideosResponse? = null,
    val reviews: TmdbReviewsResponse? = null,
    @SerialName("watch/providers") val watchProviders: TmdbWatchProvidersResponse? = null,
    @SerialName("external_ids") val externalIds: ExternalIds? = null,
    val keywords: TmdbKeywordsResponse? = null,
    @SerialName("release_dates") val releaseDates: TmdbReleaseDatesResponse? = null,
) {
    val fullPosterPath: String?
        get() = tmdbImageUrl(posterPath, "w500")

    val fullBackdropPath: String?
        get() = tmdbImageUrl(backdropPath, "original")
}
