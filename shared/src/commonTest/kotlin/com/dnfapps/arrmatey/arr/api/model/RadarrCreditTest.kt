package com.dnfapps.arrmatey.arr.api.model

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RadarrCreditTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun testRadarrCreditDeserialization() {
        val jsonText = """
            [
              {
                "personName": "Joseph Zada",
                "creditTmdbId": "6809664e271ecb3ae08a057c",
                "personTmdbId": 4744857,
                "movieMetadataId": 2925,
                "images": [
                  {
                    "coverType": "headshot",
                    "url": "/MediaCoverProxy/headshot.jpg",
                    "remoteUrl": "https://image.tmdb.org/t/p/h632/9im3Kn4J41tK2j90E3YhKbjd8qg.jpg"
                  }
                ],
                "character": "Haymitch Abernathy",
                "order": 0,
                "type": "cast",
                "id": 326574
              },
              {
                "personName": "Francis Lawrence",
                "creditTmdbId": "6661dea44995e5edbcf2a1c6",
                "personTmdbId": 10943,
                "movieMetadataId": 2925,
                "images": [],
                "department": "Directing",
                "job": "Director",
                "order": 0,
                "type": "crew",
                "id": 326604
              }
            ]
        """.trimIndent()

        val credits: List<RadarrCredit> = json.decodeFromString(jsonText)
        assertEquals(2, credits.size)

        val cast = credits[0]
        assertEquals("Joseph Zada", cast.personName)
        assertEquals(4744857L, cast.personTmdbId)
        assertEquals("Haymitch Abernathy", cast.character)
        assertTrue(cast.isCast)
        assertFalse(cast.isCrew)
        assertEquals("https://image.tmdb.org/t/p/h632/9im3Kn4J41tK2j90E3YhKbjd8qg.jpg", cast.headshotUrl)

        val crew = credits[1]
        assertEquals("Francis Lawrence", crew.personName)
        assertEquals(10943L, crew.personTmdbId)
        assertEquals("Director", crew.job)
        assertEquals("Directing", crew.department)
        assertTrue(crew.isCrew)
        assertFalse(crew.isCast)

        val mapped = credits.toCredits()
        assertEquals(1, mapped.cast.size)
        assertEquals(1, mapped.crew.size)
        assertEquals(4744857L, mapped.cast[0].id)
        assertEquals("Joseph Zada", mapped.cast[0].name)
        assertEquals("Haymitch Abernathy", mapped.cast[0].character)
        assertEquals("https://image.tmdb.org/t/p/h632/9im3Kn4J41tK2j90E3YhKbjd8qg.jpg", mapped.cast[0].fullProfilePath)

        assertEquals(10943L, mapped.crew[0].id)
        assertEquals("Francis Lawrence", mapped.crew[0].name)
        assertEquals("Director", mapped.crew[0].job)
    }
}
