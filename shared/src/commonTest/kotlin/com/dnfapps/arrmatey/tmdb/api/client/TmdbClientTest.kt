package com.dnfapps.arrmatey.tmdb.api.client

import com.dnfapps.arrmatey.tmdb.api.model.TmdbImages
import com.dnfapps.arrmatey.tmdb.api.model.TmdbMovieDetails
import com.dnfapps.arrmatey.tmdb.api.model.TmdbReviewsResponse
import com.dnfapps.arrmatey.tmdb.api.model.TmdbVideosResponse
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class TmdbClientTest {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    @Test
    fun testMovieDetailsDeserialization() {
        val payload = """
            {
              "id": 550,
              "title": "Fight Club",
              "original_title": "Fight Club",
              "overview": "A ticking-time-bomb insomniac and a slippery soap salesman...",
              "tagline": "Mischief. Mayhem. Soap.",
              "poster_path": "/pB8BM7pdSp6B6Ih7QZ4DrQ3PmJK.jpg",
              "backdrop_path": "/hZk233A24S2R99m9.jpg",
              "release_date": "1999-10-15",
              "runtime": 139,
              "vote_average": 8.4,
              "vote_count": 28000,
              "genres": [
                { "id": 18, "name": "Drama" }
              ]
            }
        """.trimIndent()

        val details = json.decodeFromString<TmdbMovieDetails>(payload)
        assertEquals(550L, details.id)
        assertEquals("Fight Club", details.title)
        assertEquals("Mischief. Mayhem. Soap.", details.tagline)
        assertEquals(139, details.runtime)
        assertEquals(8.4, details.voteAverage)
        assertEquals("https://image.tmdb.org/t/p/w500/pB8BM7pdSp6B6Ih7QZ4DrQ3PmJK.jpg", details.fullPosterPath)
    }

    @Test
    fun testReviewsResponseDeserialization() {
        val payload = """
            {
              "id": 550,
              "page": 1,
              "results": [
                {
                  "id": "12345",
                  "author": "Goddard",
                  "author_details": {
                    "name": "Goddard",
                    "username": "goddard",
                    "avatar_path": "/avatar.jpg",
                    "rating": 9.0
                  },
                  "content": "Pretty good movie.",
                  "created_at": "2021-01-01T00:00:00.000Z"
                }
              ],
              "total_pages": 1,
              "total_results": 1
            }
        """.trimIndent()

        val response = json.decodeFromString<TmdbReviewsResponse>(payload)
        assertEquals(1, response.results.size)
        assertEquals("Goddard", response.results[0].author)
        assertEquals(9.0, response.results[0].authorDetails?.rating)
    }

    @Test
    fun testVideosResponseDeserialization() {
        val payload = """
            {
              "id": 550,
              "results": [
                {
                  "id": "vid123",
                  "key": "dQw4w9WgXcQ",
                  "name": "Official Trailer",
                  "site": "YouTube",
                  "size": 1080,
                  "type": "Trailer",
                  "official": true
                }
              ]
            }
        """.trimIndent()

        val response = json.decodeFromString<TmdbVideosResponse>(payload)
        assertEquals(1, response.results.size)
        assertEquals("https://www.youtube.com/watch?v=dQw4w9WgXcQ", response.results[0].youtubeUrl)
    }
}
