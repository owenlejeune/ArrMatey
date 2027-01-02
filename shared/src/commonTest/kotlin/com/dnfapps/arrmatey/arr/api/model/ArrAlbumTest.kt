package com.dnfapps.arrmatey.arr.api.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class ArrAlbumTest {
    private fun album(releaseDate: String?) = ArrAlbum(
        id = 1,
        releaseDate = releaseDate?.let { Instant.parse(it) },
        artistId = 1,
        foreignAlbumId = "id",
        anyReleaseOk = true,
        profileId = 1,
        duration = 0,
    )

    @Test
    fun testReleaseYearAroundNewYear() {
        // The first days of January and the last days of December can belong to a week of another year
        assertEquals(2011, album("2011-01-01T00:00:00Z").releaseYear)
        assertEquals(1971, album("1971-01-02T00:00:00Z").releaseYear)
        assertEquals(1976, album("1976-12-27T00:00:00Z").releaseYear)
        assertEquals(1986, album("1986-12-31T00:00:00Z").releaseYear)
    }

    @Test
    fun testReleaseYearWithoutDate() {
        assertNull(album(null).releaseYear)
    }
}
