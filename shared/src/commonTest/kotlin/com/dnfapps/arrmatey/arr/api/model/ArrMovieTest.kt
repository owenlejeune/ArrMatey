package com.dnfapps.arrmatey.arr.api.model

import com.dnfapps.arrmatey.arr.api.client.ListenarrInstantSerializer
import com.dnfapps.arrmatey.shared.MR
import com.dnfapps.arrmatey.shared.digital_release
import com.dnfapps.arrmatey.shared.in_cinemas
import com.dnfapps.arrmatey.shared.physical_release
import com.dnfapps.arrmatey.shared.release_date
import com.dnfapps.arrmatey.utils.fakeMokoStrings
import com.dnfapps.arrmatey.utils.format
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.json.Json
import kotlinx.serialization.modules.SerializersModule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Instant

class ArrMovieTest {
    private fun movie(
        inCinemas: String? = null,
        physicalRelease: String? = null,
        digitalRelease: String? = null,
        releaseDate: String? = null,
        year: Int = 2024,
        secondaryYear: Int? = null,
    ) = ArrMovie(
        id = 1,
        tmdbId = 1,
        originalLanguage = Language(1, "English"),
        year = year,
        secondaryYear = secondaryYear,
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

    @Test
    fun testCalendarLocalDatesDoNotShiftInNegativeUtcOffsetsAndDeduplicate() {
        val movie = movie(
            inCinemas = "2024-03-15T00:00:00Z",
            digitalRelease = "2024-05-10T00:00:00Z",
            physicalRelease = "2024-05-10T00:00:00Z",
        )
        val newYork = TimeZone.of("America/New_York")
        val calendarDates = movie.getCalendarLocalDates(newYork)

        assertEquals(
            listOf(LocalDate(2024, 5, 10), LocalDate(2024, 3, 15)),
            calendarDates,
        )
        assertEquals(
            listOf(MR.strings.digital_release, MR.strings.physical_release),
            movie.releaseTypesOn(LocalDate(2024, 5, 10)),
        )
        assertEquals(
            listOf(MR.strings.in_cinemas),
            movie.releaseTypesOn(LocalDate(2024, 3, 15)),
        )
        assertEquals(
            MR.strings.physical_release,
            movie.dashboardReleaseTypeOn(LocalDate(2024, 5, 10)),
        )
        assertEquals(
            MR.strings.release_date,
            movie.dashboardReleaseTypeOn(LocalDate(2024, 3, 14)),
        )
    }

    @Test
    fun testClosestFutureReleaseSchedulesAt9AmLocalOnUtcReleaseDate() {
        val movie = movie(
            inCinemas = "2024-03-15T00:00:00Z",
            digitalRelease = "2024-04-01T00:00:00Z",
        )
        val newYork = TimeZone.of("America/New_York")
        // 9:30 PM EDT on March 14 is already 01:30Z on March 15 in UTC,
        // but 9:00 AM EDT on March 15 has NOT occurred yet.
        val eveningBeforeInNewYork = Instant.parse("2024-03-15T01:30:00Z")

        val nextRelease = movie.closestFutureRelease(now = eveningBeforeInNewYork, timeZone = newYork)
        assertNotNull(nextRelease)
        assertEquals(MR.strings.in_cinemas, nextRelease.first)
        val localScheduled = nextRelease.second.toLocalDateTime(newYork)
        assertEquals(LocalDate(2024, 3, 15), localScheduled.date)
        assertEquals(9, localScheduled.hour)
        assertEquals(0, localScheduled.minute)
    }

    @Test
    fun testEarliestReleaseYear() {
        val movie = movie(
            inCinemas = "2023-12-31T00:00:00Z",
            digitalRelease = "2024-02-01T00:00:00Z",
            year = 2024,
            secondaryYear = 2022,
        )
        assertEquals(2022, movie.earliestReleaseYear)
    }

    @Test
    fun testJsonDeserializationPreservesRadarrUtcReleaseTimestamps() {
        val defaultJson = Json { ignoreUnknownKeys = true }
        val networkJson = Json {
            isLenient = true
            ignoreUnknownKeys = true
            encodeDefaults = true
            explicitNulls = false
            coerceInputValues = true
            serializersModule = SerializersModule {
                contextual(Instant::class, ListenarrInstantSerializer)
            }
        }
        val radarrJson = """
            {
              "id": 101,
              "title": "Sample Movie",
              "tmdbId": 555,
              "originalLanguage": { "id": 1, "name": "English" },
              "year": 2026,
              "qualityProfileId": 4,
              "monitored": true,
              "runtime": 115,
              "status": "released",
              "minimumAvailability": "released",
              "inCinemas": "0001-01-01T00:00:00Z",
              "physicalRelease": "",
              "digitalRelease": "2026-11-30T00:00:00Z"
            }
        """.trimIndent()

        // Works with both plain Json (no SerializersModule) and networkModule Json
        val fromDefaultJson: ArrMovie = defaultJson.decodeFromString(radarrJson)
        assertEquals(LocalDate(2026, 11, 30), fromDefaultJson.digitalReleaseDate)
        assertNull(fromDefaultJson.inCinemasDate)
        assertNull(fromDefaultJson.physicalReleaseDate)

        val deserialized: ArrMovie = networkJson.decodeFromString(radarrJson)
        assertEquals(Instant.parse("2026-11-30T00:00:00Z"), deserialized.digitalRelease)
        assertEquals(LocalDate(2026, 11, 30), deserialized.digitalReleaseDate)
        assertNull(deserialized.inCinemasDate)
        assertNull(deserialized.physicalReleaseDate)
        assertEquals("Nov 30, 2026", deserialized.digitalReleaseDate?.format("MMM d, yyyy"))
        assertEquals(
            listOf(LocalDate(2026, 11, 30)),
            deserialized.getCalendarLocalDates(TimeZone.of("America/New_York")),
        )
        assertEquals(2026, deserialized.releaseYear)
        assertEquals(2026, deserialized.earliestReleaseYear)
        assertNotNull(deserialized.formatPrimaryReleaseDate(fakeMokoStrings))

        // Round-trip serialization back to Radarr preserves "2026-11-30T00:00:00Z" and null fields
        val encoded = networkJson.encodeToString(ArrMovie.serializer(), deserialized)
        kotlin.test.assertTrue(encoded.contains("\"digitalRelease\":\"2026-11-30T00:00:00Z\""))
        val roundTripped: ArrMovie = networkJson.decodeFromString(encoded)
        assertEquals(LocalDate(2026, 11, 30), roundTripped.digitalReleaseDate)

        // Custom filter comparisons against Radarr UTC timestamp strings
        val filterUseCase = com.dnfapps.arrmatey.arr.usecase.ApplyCustomFilterItemUseCase()
        kotlin.test.assertTrue(
            filterUseCase(
                deserialized.digitalReleaseDate,
                CustomFilterItem(
                    key = "digitalRelease",
                    type = "on",
                    value = kotlinx.serialization.json.JsonPrimitive("2026-11-30T00:00:00Z"),
                ),
            ),
        )
        kotlin.test.assertTrue(
            filterUseCase(
                deserialized.digitalReleaseDate,
                CustomFilterItem(
                    key = "digitalRelease",
                    type = "before",
                    value = kotlinx.serialization.json.JsonPrimitive("2026-12-01T00:00:00Z"),
                ),
            ),
        )
    }
}
