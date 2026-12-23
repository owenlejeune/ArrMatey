package com.dnfapps.arrmatey.discover.mapper

import com.dnfapps.arrmatey.client.paging.BasePagingSource
import com.dnfapps.arrmatey.client.paging.PageResult
import com.dnfapps.arrmatey.client.paging.PagingSource
import com.dnfapps.arrmatey.seerr.api.model.DiscoverResponse
import com.dnfapps.arrmatey.seerr.api.model.DiscoverResult
import com.dnfapps.arrmatey.seerr.api.model.Genre
import com.dnfapps.arrmatey.seerr.api.model.RequestType
import com.dnfapps.arrmatey.tmdb.api.model.TmdbDiscoverItem
import com.dnfapps.arrmatey.tmdb.api.model.TmdbDiscoverResponse
import com.dnfapps.arrmatey.tmdb.api.model.TmdbGenre
import com.dnfapps.networking.NetworkResult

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

fun TmdbGenre.toGenre(): Genre = Genre(id = id, name = name)

fun NetworkResult<List<TmdbGenre>>.toGenreListResult(): NetworkResult<List<Genre>> = when (this) {
    is NetworkResult.Success -> NetworkResult.Success(data.map { it.toGenre() })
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
