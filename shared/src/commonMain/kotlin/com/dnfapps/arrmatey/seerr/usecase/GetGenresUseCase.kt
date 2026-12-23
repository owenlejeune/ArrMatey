package com.dnfapps.arrmatey.seerr.usecase

import com.dnfapps.arrmatey.discover.mapper.toGenreListResult
import com.dnfapps.arrmatey.instances.repository.SeerrInstanceRepository
import com.dnfapps.arrmatey.seerr.api.model.Genre
import com.dnfapps.arrmatey.tmdb.repository.TmdbRepository
import com.dnfapps.networking.NetworkResult

class GetGenresUseCase {
    suspend fun getMovieGenres(
        repository: SeerrInstanceRepository?,
        tmdbRepository: TmdbRepository,
    ): NetworkResult<List<Genre>> {
        val seerrResult = repository?.getMovieGenres()
        if (seerrResult is NetworkResult.Success) return seerrResult
        return tmdbRepository.getMovieGenres().toGenreListResult()
    }

    suspend fun getTvGenres(
        repository: SeerrInstanceRepository?,
        tmdbRepository: TmdbRepository,
    ): NetworkResult<List<Genre>> {
        val seerrResult = repository?.getTvGenres()
        if (seerrResult is NetworkResult.Success) return seerrResult
        return tmdbRepository.getTvGenres().toGenreListResult()
    }
}
