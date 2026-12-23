package com.dnfapps.arrmatey.tmdb.api.model

import com.dnfapps.arrmatey.seerr.api.model.DiscoverResult
import com.dnfapps.arrmatey.seerr.api.model.RequestType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class TmdbDiscoverResponse(
    val page: Int = 1,
    @SerialName("total_pages")
    val totalPages: Int = 1,
    @SerialName("total_results")
    val totalResults: Int = 0,
    val results: List<TmdbDiscoverItem> = emptyList(),
)

@Serializable
data class TmdbGenresResponse(
    val genres: List<TmdbGenre> = emptyList(),
)

@Serializable
data class TmdbDiscoverItem(
    val id: Long,
    @SerialName("media_type")
    val mediaType: String? = null,
    val title: String? = null,
    val name: String? = null,
    @SerialName("original_title")
    val originalTitle: String? = null,
    @SerialName("original_name")
    val originalName: String? = null,
    @SerialName("original_language")
    val originalLanguage: String? = null,
    val overview: String? = null,
    @SerialName("poster_path")
    val posterPath: String? = null,
    @SerialName("backdrop_path")
    val backdropPath: String? = null,
    @SerialName("profile_path")
    val profilePath: String? = null,
    @SerialName("release_date")
    val releaseDate: String? = null,
    @SerialName("first_air_date")
    val firstAirDate: String? = null,
    @SerialName("vote_average")
    val voteAverage: Double = 0.0,
    @SerialName("vote_count")
    val voteCount: Int = 0,
    val popularity: Double = 0.0,
    @SerialName("genre_ids")
    val genreIds: List<Int> = emptyList(),
    val adult: Boolean = false,
) {
    fun toDiscoverResult(fallbackMediaType: RequestType = RequestType.Movie): DiscoverResult {
        val resolvedMediaType = when (mediaType) {
            "movie" -> RequestType.Movie
            "tv" -> RequestType.Tv
            "person" -> RequestType.Person
            else -> fallbackMediaType
        }
        return DiscoverResult(
            id = id,
            mediaType = resolvedMediaType,
            adult = adult,
            genreIds = genreIds,
            originalLanguage = originalLanguage,
            originalTitle = originalTitle,
            originalName = originalName,
            overview = overview,
            popularity = popularity,
            releaseDate = releaseDate,
            firstAirDate = firstAirDate,
            title = title,
            name = name,
            voteAverage = voteAverage,
            voteCount = voteCount,
            backdropPath = backdropPath,
            posterPath = posterPath,
            profilePath = profilePath,
        )
    }
}
