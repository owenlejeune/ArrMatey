package com.dnfapps.arrmatey.discover.model

import com.dnfapps.arrmatey.arr.api.model.ArrMedia
import com.dnfapps.arrmatey.arr.api.model.ArrMovie
import com.dnfapps.arrmatey.arr.api.model.ArrSeries
import com.dnfapps.arrmatey.arr.api.model.Arrtist
import com.dnfapps.arrmatey.arr.api.model.Audiobook
import com.dnfapps.arrmatey.arr.api.model.Author
import com.dnfapps.arrmatey.arr.api.model.ComicVolume
import com.dnfapps.arrmatey.arr.api.model.LidarrRatings
import com.dnfapps.arrmatey.arr.api.model.MockMedia
import com.dnfapps.arrmatey.arr.api.model.MovieRatings
import com.dnfapps.arrmatey.arr.api.model.SearchAudiobook
import com.dnfapps.arrmatey.arr.api.model.SeriesRatings
import com.dnfapps.arrmatey.instances.model.InstanceType
import com.dnfapps.arrmatey.mediaserver.model.MediaServerType
import com.dnfapps.arrmatey.mediaserver.model.UnifiedMediaItem
import com.dnfapps.arrmatey.seerr.api.model.DiscoverResult
import com.dnfapps.arrmatey.utils.AspectRatio
import kotlinx.serialization.Serializable

@Serializable
sealed interface SearchResult {
    val id: String
    val title: String
    val cleanTitle: String
    val year: Int?
    val voteCount: Int
    val voteAverage: Double
    val popularity: Double
    var originalRank: Int

    val instanceType: InstanceType?

    val searchFilter: SearchFilter

    @Serializable
    data class ArrMediaResult(
        val media: ArrMedia,
        val instanceId: Long? = null,
        override var originalRank: Int = 0,
        val instanceTypeOverride: InstanceType? = null,
        val mediaServerType: MediaServerType? = null,
        val mediaServerLabel: String? = null,
    ) : SearchResult {
        override val id: String = "arr_${instanceId ?: 0}_${media.guid}"
        override val title: String = media.title.orEmpty()
        override val cleanTitle: String = media.cleanTitle ?: media.title.orEmpty()
        override val year: Int? = media.year
        override val voteCount: Int =
            when (val ratings = media.ratings) {
                is MovieRatings -> ratings.tmdb?.votes ?: ratings.imdb?.votes ?: 0
                is SeriesRatings -> ratings.votes
                is LidarrRatings -> ratings.votes
                else -> 0
            }
        override val voteAverage: Double = media.ratingScore()
        override val popularity: Double =
            when (media) {
                is ArrMovie -> media.popularity
                else -> 0.0
            }
        override val instanceType: InstanceType
            get() = instanceTypeOverride ?: when (media) {
                is ArrSeries,
                is MockMedia.Sonarr,
                is MockMedia.Default,
                -> InstanceType.Sonarr
                is ArrMovie,
                is MockMedia.Radarr,
                -> InstanceType.Radarr
                is Arrtist,
                is MockMedia.Lidarr,
                -> InstanceType.Lidarr
                is Author,
                is MockMedia.Readarr,
                -> InstanceType.Bookshelf
                is MockMedia.Chaptarr,
                -> InstanceType.Chaptarr
                is Audiobook,
                is SearchAudiobook,
                is MockMedia.Listenarr,
                -> InstanceType.Listenarr
                is ComicVolume,
                is MockMedia.Kapowarr,
                -> InstanceType.Kapowarr
            }
        override val searchFilter: SearchFilter
            get() = SearchFilter.Instance(instanceType)
        val aspectRatio: AspectRatio =
            when (media) {
                is SearchAudiobook, Audiobook, Author, Arrtist -> AspectRatio.Cover
                else -> AspectRatio.Poster
            }
    }

    @Serializable
    data class MediaServerResult(
        val item: UnifiedMediaItem,
        val serverType: MediaServerType,
        val serverLabel: String,
        override var originalRank: Int = 0,
    ) : SearchResult {
        override val id: String = "mediaserver_${serverType.name.lowercase()}_${item.id}"
        override val title: String = item.title
        override val cleanTitle: String = item.title
        override val year: Int? = item.year
        override val voteCount: Int = 0
        override val voteAverage: Double = item.rating ?: 0.0
        override val popularity: Double = 0.0
        override val instanceType: InstanceType? = null
        override val searchFilter: SearchFilter
            get() = SearchFilter.MediaServer(serverType)
    }

    @Serializable
    data class SeerrMediaResult(
        val result: DiscoverResult,
        override var originalRank: Int = 0,
        val isTmdb: Boolean = false,
    ) : SearchResult {
        override val id: String = if (isTmdb) "tmdb_media_${result.id}" else "seerr_media_${result.id}"
        override val title: String = result.title ?: result.name.orEmpty()
        override val cleanTitle: String = result.title ?: result.name.orEmpty()
        override val year: Int? = result.releaseDate?.take(4)?.toIntOrNull() ?: result.firstAirDate?.take(4)?.toIntOrNull()
        override val voteCount: Int = result.voteCount
        override val voteAverage: Double = result.voteAverage
        override val popularity: Double = result.popularity
        override val instanceType: InstanceType = InstanceType.Seerr
        override val searchFilter: SearchFilter
            get() = if (isTmdb) SearchFilter.Tmdb else SearchFilter.Instance(InstanceType.Seerr)
    }

    @Serializable
    data class SeerrPersonResult(
        val result: DiscoverResult,
        override var originalRank: Int = 0,
        val isTmdb: Boolean = false,
    ) : SearchResult {
        override val id: String = if (isTmdb) "tmdb_person_${result.id}" else "seerr_person_${result.id}"
        override val title: String = result.name.orEmpty()
        override val cleanTitle: String = result.name.orEmpty()
        override val year: Int? = null
        override val voteCount: Int = 0
        override val voteAverage: Double = 0.0
        override val popularity: Double = result.popularity
        override val instanceType: InstanceType = InstanceType.Seerr
        override val searchFilter: SearchFilter
            get() = if (isTmdb) SearchFilter.Tmdb else SearchFilter.Instance(InstanceType.Seerr)
    }
}
