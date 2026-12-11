package com.dnfapps.arrmatey.compose.utils

import com.dnfapps.arrmatey.instances.model.InstanceType
import com.dnfapps.arrmatey.shared.*
import com.dnfapps.arrmatey.shared.MR
import com.dnfapps.arrmatey.shared.added
import com.dnfapps.arrmatey.shared.digital_release
import com.dnfapps.arrmatey.shared.download_speed
import com.dnfapps.arrmatey.shared.eta
import com.dnfapps.arrmatey.shared.file_size
import com.dnfapps.arrmatey.shared.grabbed
import com.dnfapps.arrmatey.shared.name
import com.dnfapps.arrmatey.shared.next_airing
import com.dnfapps.arrmatey.shared.previous_airing
import com.dnfapps.arrmatey.shared.priority
import com.dnfapps.arrmatey.shared.privacy
import com.dnfapps.arrmatey.shared.progress
import com.dnfapps.arrmatey.shared.protocol
import com.dnfapps.arrmatey.shared.rating
import com.dnfapps.arrmatey.shared.relevance
import com.dnfapps.arrmatey.shared.size
import com.dnfapps.arrmatey.shared.sort_ascending
import com.dnfapps.arrmatey.shared.sort_descending
import com.dnfapps.arrmatey.shared.title
import com.dnfapps.arrmatey.shared.title_last_first
import com.dnfapps.arrmatey.shared.upload_speed
import com.dnfapps.arrmatey.shared.year
import dev.icerock.moko.resources.StringResource
import kotlinx.serialization.Serializable

@Serializable
enum class SortBy(
    val iosIcon: String,
    val resource: StringResource,
) {
    Title("textformat", MR.strings.title),
    Year("calendar", MR.strings.year),
    Added("clock.fill", MR.strings.added),
    Rating("star.fill", MR.strings.rating),
    FileSize("opticaldiscdrive.fill", MR.strings.file_size),

    // Movies
    Grabbed("arrow.down.circle.fill", MR.strings.grabbed),
    DigitalRelease("play.tv", MR.strings.digital_release),

    // TV
    NextAiring("clock", MR.strings.next_airing),
    PreviousAiring("clock.arrow.trianglehead.counterclockwise.rotate.90", MR.strings.previous_airing),

    // Lookup
    Relevance("star", MR.strings.relevance),

    // Download Client
    Size("opticaldiscdrive.fill", MR.strings.size),
    Progress("progress.indicator", MR.strings.progress),
    DownloadSpeed("arrow.down.to.line", MR.strings.download_speed),
    UploadSpeed("arrow.up", MR.strings.upload_speed),
    Eta("clock", MR.strings.eta),
    SessionUploaded("arrow.up.circle.fill", MR.strings.session_uploaded),
    SessionDownloaded("arrow.down.circle.fill", MR.strings.session_downloaded),

    // Prowlarr
    Name("textformat", MR.strings.name),
    Priority("star", MR.strings.priority),
    Protocol("arrow.down.circle", MR.strings.protocol),
    Privacy("hand.raised", MR.strings.privacy),

    // Readarr
    TitleLastFirst("textformat", MR.strings.title_last_first),
    ;

    companion object {
        private val sonarrOps by lazy {
            listOf(Title, Year, Added, Rating, FileSize, NextAiring, PreviousAiring)
        }
        private val radarrOps by lazy {
            listOf(Title, Year, Added, Rating, FileSize, Grabbed, DigitalRelease)
        }
        private val lidarrOps by lazy {
            listOf(Title, Year, Added, Rating, FileSize)
        }
        private val prowlarrOps by lazy {
            listOf(Name, Added, Protocol, Priority, Privacy)
        }

        private val readarrOps by lazy {
            listOf(TitleLastFirst, Title, Added, Rating, FileSize)
        }

        fun typeEntries(type: InstanceType) = when (type) {
            InstanceType.Sonarr -> sonarrOps
            InstanceType.Radarr -> radarrOps
            InstanceType.Lidarr -> lidarrOps
            InstanceType.Bookshelf,
            InstanceType.Chaptarr,
            -> readarrOps
            InstanceType.Prowlarr -> prowlarrOps
            else -> emptyList()
        }

        fun lookupEntries() = listOf(Relevance, Year, Rating)

        fun downloadClientEntries() = listOf(Title, Added, Size, Progress, DownloadSpeed, UploadSpeed, Eta, SessionUploaded, SessionDownloaded)

        fun defaultFor(type: InstanceType?): SortBy = when (type) {
            InstanceType.Bookshelf, InstanceType.Chaptarr -> TitleLastFirst
            InstanceType.Prowlarr -> Name
            else -> Title
        }
    }
}

val SortBy.isTitleSort: Boolean
    get() = this == SortBy.Title || this == SortBy.TitleLastFirst || this == SortBy.Name

@Serializable
enum class SortOrder(
    val iosIcon: String,
    val resource: StringResource,
) {
    Asc("arrow.up", MR.strings.sort_ascending),
    Desc("arrow.down", MR.strings.sort_descending),
}

val SortOrder.alphabet: List<String>
    get() = if (this == SortOrder.Desc) {
        ('Z' downTo 'A').map { it.toString() } + "#"
    } else {
        listOf("#") + ('A'..'Z').map { it.toString() }
    }
