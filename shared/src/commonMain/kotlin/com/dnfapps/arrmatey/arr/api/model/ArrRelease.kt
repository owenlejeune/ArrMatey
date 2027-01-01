@file:OptIn(ExperimentalSerializationApi::class)

package com.dnfapps.arrmatey.arr.api.model

import androidx.compose.ui.graphics.Color
import com.dnfapps.arrmatey.ui.theme.ArrBlue
import com.dnfapps.arrmatey.ui.theme.ArrGreen
import com.dnfapps.arrmatey.ui.theme.ArrOrange
import com.dnfapps.arrmatey.ui.theme.ArrRed
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.json.JsonNames
import kotlin.time.Instant

sealed interface ArrRelease {
    val id: Int?
    val guid: String
    val quality: QualityInfo?
    val qualityWeight: Float
    val age: Float
    val ageHours: Float
    val ageMinutes: Float
    val size: Long
    val indexerId: Int
    val indexer: String?
    val releaseGroup: String?
    val subGroup: String?
    val releaseHash: String?
    val title: String
    val sceneSource: Boolean
    val languages: List<Language>
    val approved: Boolean
    val temporarilyRejected: Boolean
    val rejected: Boolean
    val rejections: List<String>
    val publishDate: Instant?
    val commentUrl: String?
    val downloadUrl: String?
    val infoUrl: String?
    val downloadAllowed: Boolean
    val releaseWeight: Float
    val customFormats: List<CustomFormat>
    val customFormatScore: Float
    val magnetUrl: String?
    val infoHash: String?
    val seeders: Int
    val leechers: Int
    val protocol: ReleaseProtocol
    val downloadClientId: Int?
    val downloadClient: String?
    val shouldOverride: Boolean?

    var mediaId: Long?

    val typeLabel: String
        get() {
            if (protocol == ReleaseProtocol.Torrent) {
                return "${protocol.name} ($seeders/$leechers)"
            }
            return protocol.name
        }

    val indexerLabel: String
        get() = indexer ?: "Unknown"

    val peerColor: Color
        get() =
            when {
                protocol == ReleaseProtocol.Usenet || protocol == ReleaseProtocol.Soulseek -> ArrGreen
                rejections.any { it.contains("Not enough seeders", ignoreCase = true) || it.equals("minimumSeeders", ignoreCase = true) } -> ArrRed
                seeders >= 50 -> ArrGreen
                seeders >= 10 -> ArrBlue
                seeders >= 1 -> ArrOrange
                else -> ArrRed
            }

    val peerColorHex: String
        get() =
            when {
                protocol == ReleaseProtocol.Usenet || protocol == ReleaseProtocol.Soulseek -> "#01b801"
                rejections.any { it.contains("Not enough seeders", ignoreCase = true) || it.equals("minimumSeeders", ignoreCase = true) } -> "#ff3e3e"
                seeders >= 50 -> "#01b801"
                seeders >= 10 -> "#00b2ff"
                seeders >= 1 -> "#FFA505"
                else -> "#ff3e3e"
            }
}

enum class ReleaseProtocol {
    @SerialName("usenet")
    @JsonNames("Usenet", "UsenetDownloadProtocol")
    Usenet,

    @JsonNames("torrent", "TorrentDownloadProtocol")
    Torrent,

    @JsonNames("SoulseekDownloadProtocol", "SlskdDownloadProtocol")
    Soulseek,

    @SerialName("unknown")
    @JsonNames("Unknown")
    Unknown,
}

sealed interface ReleaseParams {
    val mediaId: Long?

    data class Movie(
        override val mediaId: Long,
    ) : ReleaseParams

    data class Series(
        val seriesId: Long? = null,
        val seasonNumber: Int? = null,
        val episodeId: Long? = null,
    ) : ReleaseParams {
        override val mediaId: Long?
            get() = seriesId ?: episodeId
    }

    data class Album(
        override val mediaId: Long,
        val artistId: Long? = null,
    ) : ReleaseParams

    data class Book(
        override val mediaId: Long,
    ) : ReleaseParams

    data class Audiobook(
        override val mediaId: Long?,
        val query: String,
    ) : ReleaseParams

    data class ComicVolume(
        override val mediaId: Long,
    ) : ReleaseParams

    data class ComicIssue(
        override val mediaId: Long,
    ) : ReleaseParams
}
