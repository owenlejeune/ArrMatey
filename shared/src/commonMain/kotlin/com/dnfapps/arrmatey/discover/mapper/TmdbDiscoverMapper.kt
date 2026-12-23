package com.dnfapps.arrmatey.discover.mapper

import com.dnfapps.arrmatey.client.paging.BasePagingSource
import com.dnfapps.arrmatey.client.paging.PageResult
import com.dnfapps.arrmatey.client.paging.PagingSource
import com.dnfapps.arrmatey.seerr.api.model.DiscoverResponse
import com.dnfapps.arrmatey.seerr.api.model.DiscoverResult
import com.dnfapps.arrmatey.seerr.api.model.Episode
import com.dnfapps.arrmatey.seerr.api.model.MovieDetails
import com.dnfapps.arrmatey.seerr.api.model.PersonCredits
import com.dnfapps.arrmatey.seerr.api.model.PersonDetails
import com.dnfapps.arrmatey.seerr.api.model.ReleaseInfo
import com.dnfapps.arrmatey.seerr.api.model.Releases
import com.dnfapps.arrmatey.seerr.api.model.RequestType
import com.dnfapps.arrmatey.seerr.api.model.Season
import com.dnfapps.arrmatey.seerr.api.model.TvDetails
import com.dnfapps.arrmatey.tmdb.api.model.TmdbDiscoverItem
import com.dnfapps.arrmatey.tmdb.api.model.TmdbDiscoverResponse
import com.dnfapps.arrmatey.tmdb.api.model.TmdbEpisode
import com.dnfapps.arrmatey.tmdb.api.model.TmdbMovieDetails
import com.dnfapps.arrmatey.tmdb.api.model.TmdbPersonCredits
import com.dnfapps.arrmatey.tmdb.api.model.TmdbPersonDetails
import com.dnfapps.arrmatey.tmdb.api.model.TmdbSeasonDetails
import com.dnfapps.arrmatey.tmdb.api.model.TmdbSeasonSummary
import com.dnfapps.arrmatey.tmdb.api.model.TmdbTvDetails
import com.dnfapps.networking.NetworkResult
import kotlinx.datetime.LocalDate

fun TmdbDiscoverItem.toDiscoverResult(fallbackMediaType: RequestType = RequestType.Movie): DiscoverResult {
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
        character = character,
        job = job,
    )
}

fun TmdbDiscoverResponse.toDiscoverResponse(
    fallbackMediaType: RequestType = RequestType.Movie,
): DiscoverResponse = DiscoverResponse(
    page = page,
    totalPages = totalPages,
    totalResults = totalResults,
    results = results.map { it.toDiscoverResult(fallbackMediaType) },
)

fun NetworkResult<TmdbDiscoverResponse>.toDiscoverResultResponse(
    fallbackMediaType: RequestType = RequestType.Movie,
): NetworkResult<DiscoverResponse> = when (this) {
    is NetworkResult.Success -> NetworkResult.Success(data.toDiscoverResponse(fallbackMediaType))
    is NetworkResult.Error -> this
    is NetworkResult.Loading -> NetworkResult.Loading
}

fun tmdbPagingSource(
    fallbackMediaType: RequestType = RequestType.Movie,
    fetcher: suspend (page: Int) -> NetworkResult<TmdbDiscoverResponse>,
): PagingSource<DiscoverResult> = BasePagingSource(
    fetcher = { page -> fetcher(page).toDiscoverResultResponse(fallbackMediaType) },
    processor = { response ->
        PageResult(
            items = response.results,
            totalItemCount = response.totalResults,
            hasNextPage = response.page < response.totalPages,
        )
    },
)

private fun parseLocalDateOrNull(value: String?): LocalDate? = value?.takeIf { it.isNotBlank() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

fun TmdbPersonDetails.toPersonDetails(): PersonDetails = PersonDetails(
    id = id,
    name = name,
    birthday = parseLocalDateOrNull(birthday),
    deathday = parseLocalDateOrNull(deathday),
    knownForDepartment = knownForDepartment,
    alsoKnownAs = alsoKnownAs,
    gender = gender,
    biography = biography,
    popularity = popularity,
    placeOfBirth = placeOfBirth,
    profilePath = profilePath,
    adult = adult,
    imdbId = imdbId,
    homepage = homepage,
)

fun TmdbPersonCredits.toPersonCredits(): PersonCredits = PersonCredits(
    id = id,
    cast = cast.map { it.toDiscoverResult() },
    crew = crew.map { it.toDiscoverResult() },
)

fun TmdbEpisode.toEpisode(): Episode = Episode(
    id = id,
    name = name,
    airDate = parseLocalDateOrNull(airDate),
    episodeNumber = episodeNumber,
    overview = overview,
    productionCode = productionCode,
    seasonNumber = seasonNumber,
    showId = showId,
    stillPath = stillPath,
    voteAverage = voteAverage,
    voteCount = voteCount,
)

fun TmdbSeasonSummary.toSeason(): Season = Season(
    id = id,
    airDate = parseLocalDateOrNull(airDate),
    name = name,
    overview = overview,
    posterPath = posterPath,
    seasonNumber = seasonNumber,
    episodeCount = episodeCount,
)

fun TmdbSeasonDetails.toSeason(): Season = Season(
    id = id,
    airDate = parseLocalDateOrNull(airDate),
    name = name,
    overview = overview,
    posterPath = posterPath,
    seasonNumber = seasonNumber,
    episodes = episodes.map { it.toEpisode() },
    episodeCount = episodes.size,
)

fun TmdbMovieDetails.toSeerrMovieDetails(): MovieDetails = MovieDetails(
    id = id,
    backdropPath = backdropPath,
    posterPath = posterPath,
    genres = genres,
    overview = overview,
    productionCompanies = productionCompanies,
    productionCountries = productionCountries,
    keywords = keywords?.allKeywords ?: emptyList(),
    status = status,
    tagline = tagline,
    voteAverage = voteAverage,
    voteCount = voteCount,
    credits = credits,
    externalIds = externalIds,
    relatedVideos = videos?.results ?: emptyList(),
    imdbId = imdbId,
    budget = budget,
    originalTitle = originalTitle,
    releaseDate = parseLocalDateOrNull(releaseDate),
    releases = releaseDates?.let { rd ->
        Releases(
            results = rd.results.mapNotNull { entry ->
                val cert = entry.releaseDates.firstOrNull { it.certification.isNotBlank() }?.certification
                cert?.let { ReleaseInfo(iso_3166_1 = entry.iso31661, rating = it) }
            },
        )
    },
    revenue = revenue,
    runtime = runtime,
    title = title,
)

fun TmdbTvDetails.toSeerrTvDetails(detailedSeasons: List<Season> = emptyList()): TvDetails = TvDetails(
    id = id,
    backdropPath = backdropPath,
    posterPath = posterPath,
    genres = genres,
    overview = overview,
    productionCompanies = productionCompanies,
    productionCountries = productionCountries,
    keywords = keywords?.allKeywords ?: emptyList(),
    status = status,
    tagline = tagline,
    voteAverage = voteAverage,
    voteCount = voteCount,
    credits = credits,
    externalIds = externalIds,
    relatedVideos = videos?.results ?: emptyList(),
    contentRatings = contentRatings,
    episodeRunTime = episodeRunTime,
    firstAirDate = parseLocalDateOrNull(firstAirDate),
    lastAirDate = parseLocalDateOrNull(lastAirDate),
    name = name,
    networks = networks,
    numberOfEpisodes = numberOfEpisodes,
    numberOfSeasons = numberOfSeasons,
    originalName = originalName,
    seasons = detailedSeasons.ifEmpty { seasons.map { it.toSeason() } },
)
