package com.dnfapps.arrmatey.arr.api.model

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class ArrMovieTest {
    private fun movie(
        inCinemas: String? = null,
        physicalRelease: String? = null,
        digitalRelease: String? = null,
        releaseDate: String? = null,
        year: Int = 2024,
    ) = ArrMovie(
        id = 1,
        tmdbId = 1,
        originalLanguage = Language(1, "English"),
        year = year,
        qualityProfileId = 1,
        monitored = true,
        runtime = 120,
        status = MediaStatus.Released,
        minimumAvailability = MediaStatus.Released,
        inCinemas = inCinemas?.let { Instant.parse(it) },
        physicalRelease = physicalRelease?.let { Instant.parse(it) },
        digitalRelease = digitalRelease?.let { Instant.parse(it) },
        releaseDate = releaseDate?.let { Instant.parse(it) },
    )

    @Test
    fun testReleaseDatesInUtc() {
        val movie = movie(
            inCinemas = "2024-03-15T00:00:00Z",
            physicalRelease = "2024-05-10T00:00:00Z",
            digitalRelease = "2024-04-01T00:00:00Z",
            releaseDate = "2024-03-15T00:00:00Z",
        )
        assertEquals(LocalDate(2024, 3, 15), movie.inCinemasDate)
        assertEquals(LocalDate(2024, 5, 10), movie.physicalReleaseDate)
        assertEquals(LocalDate(2024, 4, 1), movie.digitalReleaseDate)
        assertEquals(LocalDate(2024, 3, 15), movie.movieReleaseDate)
        assertEquals(2024, movie.releaseYear)
    }

    @Test
    fun testReleaseDatesWithoutDates() {
        val movie = movie()
        assertNull(movie.inCinemasDate)
        assertNull(movie.physicalReleaseDate)
        assertNull(movie.digitalReleaseDate)
        assertNull(movie.movieReleaseDate)
        assertEquals(2024, movie.releaseYear)
    }
}
