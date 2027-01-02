package com.dnfapps.arrmatey.arr.api.model

import androidx.compose.ui.graphics.Color
import com.dnfapps.arrmatey.arr.api.client.HasArrImages
import com.dnfapps.arrmatey.arr.api.client.ListenarrNullableInstantSerializer
import com.dnfapps.arrmatey.instances.model.Instance
import com.dnfapps.arrmatey.shared.*
import com.dnfapps.arrmatey.shared.MR.strings
import com.dnfapps.arrmatey.shared.digital_release
import com.dnfapps.arrmatey.shared.in_cinemas
import com.dnfapps.arrmatey.shared.physical_release
import com.dnfapps.arrmatey.shared.release_date
import com.dnfapps.arrmatey.ui.theme.ArrBlue
import com.dnfapps.arrmatey.ui.theme.ArrGreen
import com.dnfapps.arrmatey.ui.theme.ArrGrey
import com.dnfapps.arrmatey.ui.theme.ArrOrange
import com.dnfapps.arrmatey.ui.theme.ArrRed
import com.dnfapps.arrmatey.utils.MokoStrings
import com.dnfapps.arrmatey.utils.format
import dev.icerock.moko.resources.StringResource
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import kotlin.time.Clock
import kotlin.time.Instant

@Serializable
data class ArrMovie(
    override val id: Long? = null,
    override val title: String? = null,
    override val originalLanguage: Language,
    override val year: Int,
    override val qualityProfileId: Int,
    override val monitored: Boolean,
    override val runtime: Int,
    override val status: MediaStatus,
    override val sortTitle: String? = null,
    override val overview: String? = null,
    override val path: String? = null,
    override val cleanTitle: String? = null,
    override val titleSlug: String? = null,
    override val rootFolderPath: String = "",
    override val folder: String? = null,
    override val certification: String? = null,
    override val images: List<ArrImage> = emptyList(),
    override val alternateTitles: List<AlternateTitle> = emptyList(),
    override val genres: List<String> = emptyList(),
    override val tags: List<Int> = emptyList(),
    override val ratings: MovieRatings? = null,
    override val statistics: MovieStatistics? = null,
    @Serializable(with = ListenarrNullableInstantSerializer::class)
    override val added: Instant? = null,
    val imdbId: String? = null,
    val tmdbId: Long,
    val originalTitle: String? = null,
    val secondaryYear: Int? = null,
    val secondaryYearSourceId: Int = 0,
    val sizeOnDisk: Long = 0,
    @Serializable(with = ListenarrNullableInstantSerializer::class)
    val inCinemas: Instant? = null,
    @Serializable(with = ListenarrNullableInstantSerializer::class)
    val physicalRelease: Instant? = null,
    @Serializable(with = ListenarrNullableInstantSerializer::class)
    val digitalRelease: Instant? = null,
    @Serializable(with = ListenarrNullableInstantSerializer::class)
    val releaseDate: Instant? = null,
    val physicalReleaseNote: String? = null,
    val website: String? = null,
    val remotePoster: String? = null,
    val youTubeTrailerId: String? = null,
    val studio: String? = null,
    val hasFile: Boolean = false,
    val movieFileId: Int? = null,
    val minimumAvailability: MediaStatus,
    val isAvailable: Boolean = false,
    val folderName: String? = null,
    val keywords: List<String> = emptyList(),
    val movieFile: MovieFile? = null,
    val collection: MovieCollection? = null,
    val popularity: Double = 0.toDouble(),
    val lastSearchTime: String? = null,
    override val instanceId: Long? = null,
    override val instanceIds: List<Long> = listOfNotNull(instanceId),
) : ArrMedia,
    HasArrImages<ArrMovie>,
    CalendarItem,
    InstanceTypeIdentifiable {
    override fun withLocalImages(
        instance: Instance,
        apiBase: String?,
    ): ArrMovie = copy(images = images.map { it.rebuildWithLocalUrls(instance, apiBase) })

    override val calendarId: Long
        get() = tmdbId

    // Radarr sends release dates as midnight UTC (e.g. "2026-11-30T00:00:00Z")
    @Transient
    val inCinemasDate: LocalDate? = inCinemas?.toUtcReleaseDate()

    @Transient
    val physicalReleaseDate: LocalDate? = physicalRelease?.toUtcReleaseDate()

    @Transient
    val digitalReleaseDate: LocalDate? = digitalRelease?.toUtcReleaseDate()

    @Transient
    val movieReleaseDate: LocalDate? = releaseDate?.toUtcReleaseDate()

    @Transient
    val releaseYear: Int? = (movieReleaseDate ?: digitalReleaseDate ?: physicalReleaseDate ?: inCinemasDate)?.year
        ?: year.takeIf { it > 0 }

    @Transient
    val earliestReleaseYear: Int? = listOfNotNull(
        inCinemasDate?.year,
        digitalReleaseDate?.year,
        physicalReleaseDate?.year,
        movieReleaseDate?.year,
        year.takeIf { it > 0 },
        secondaryYear?.takeIf { it > 0 },
    ).filter { it > 0 }.minOrNull()

    override fun getCalendarDates(): List<Instant> = listOfNotNull(digitalRelease, physicalRelease, inCinemas)

    override fun getCalendarLocalDates(timeZone: TimeZone): List<LocalDate> = listOfNotNull(digitalReleaseDate, physicalReleaseDate, inCinemasDate).distinct()

    fun releaseTypesOn(date: LocalDate): List<StringResource> = buildList {
        if (inCinemasDate == date) add(strings.in_cinemas)
        if (digitalReleaseDate == date) add(strings.digital_release)
        if (physicalReleaseDate == date) add(strings.physical_release)
    }

    fun dashboardReleaseTypeOn(date: LocalDate): StringResource = when {
        physicalReleaseDate == date -> strings.physical_release
        digitalReleaseDate == date -> strings.digital_release
        inCinemasDate == date -> strings.in_cinemas
        else -> strings.release_date
    }

    fun formatPrimaryReleaseDate(mokoStrings: MokoStrings): String? = digitalReleaseDate?.format("MMM d, yyyy")?.let { "${mokoStrings.getString(strings.digital_release)}: $it" }
        ?: physicalReleaseDate?.format("MMM d, yyyy")?.let { "${mokoStrings.getString(strings.physical_release)}: $it" }
        ?: inCinemasDate?.format("MMM d, yyyy")?.let { "${mokoStrings.getString(strings.in_cinemas)}: $it" }
        ?: movieReleaseDate?.format("MMMM d, yyyy")
        ?: year.takeIf { it > 0 }?.toString()

    fun formatPrimaryReleaseDate(): String? = formatPrimaryReleaseDate(MokoStrings())

    override val notificationScheduledTime: Instant?
        get() = closestFutureRelease?.second

    override val notificationMessage: String
        get() = title ?: "Unknown Movie"

    override val notificationReleaseType: StringResource?
        get() = closestFutureRelease?.first

    override val guid: Long
        get() = id ?: tmdbId.takeIf { it > 0 }?.plus(100_000)
            ?: imdbId?.hashCode()?.toLong()?.let { (it and 0x7FFFFFFF) + 200_000 }
            ?: (titleSlug ?: cleanTitle ?: title)?.hashCode()?.toLong()?.let { (it and 0x7FFFFFFF) + 300_000 }
            ?: 100_000L

    val isWaiting: Boolean
        get() =
            when (status) {
                MediaStatus.Tba, MediaStatus.Announced -> true
                MediaStatus.InCinemas -> minimumAvailability == MediaStatus.Released
                else -> false
            }

    val grabbed: Instant?
        get() = movieFile?.dateAdded

    override fun ratingScore(): Double {
        val imdb = ratings?.imdb?.value
        val rt = ratings?.rottenTomatoes?.value?.apply { this / 10 }
        val tmdb = ratings?.tmdb?.value
        val mtc = ratings?.metacritic?.value?.apply { this / 10 }
        val trakt = ratings?.trakt?.value

        val avail = listOfNotNull(imdb, rt, tmdb, mtc, trakt)
        return avail.sum() / avail.size
    }

    override val statusString: String
        get() = status.name

    override val statusProgress: Float
        get() = 1f

    override val statusColor: Color
        get() =
            when {
                status == MediaStatus.Tba || status == MediaStatus.Announced -> ArrBlue
                movieFile != null && monitored -> ArrGreen
                movieFile != null && !monitored -> ArrGrey
                movieFile == null && monitored -> ArrRed
                movieFile == null && !monitored -> ArrOrange
                else -> Color.Unspecified
            }

    override val fileSize: Long?
        get() = movieFile?.size ?: super.fileSize

    override val releasedBy: String?
        get() = studio

    override fun setMonitored(monitored: Boolean): ArrMovie = copy(monitored = monitored)

    override val isMissing: Boolean
        get() = movieFile == null

    override val isDownloaded: Boolean
        get() = movieFile != null

    override val isWanted: Boolean
        get() = monitored && movieFile == null

    fun closestFutureRelease(
        now: Instant = Clock.System.now(),
        timeZone: TimeZone = TimeZone.currentSystemDefault(),
    ): Pair<StringResource, Instant>? = listOfNotNull(
        inCinemasDate?.let { strings.in_cinemas to it },
        digitalReleaseDate?.let { strings.digital_release to it },
        physicalReleaseDate?.let { strings.physical_release to it },
    ).map { (resource, date) ->
        resource to LocalDateTime(date.year, date.month, date.day, 9, 0).toInstant(timeZone)
    }.filter { it.second > now }
        .minByOrNull { it.second }

    val closestFutureRelease: Pair<StringResource, Instant>?
        get() = closestFutureRelease()

    fun copyForCreation(
        monitored: Boolean,
        minimumAvailability: MediaStatus,
        qualityProfileId: Int,
        rootFolderPath: String,
        tags: List<Int>,
    ) = copy(
        id = 0,
        alternateTitles = alternateTitles.filter { it.title != null },
        monitored = monitored,
        minimumAvailability = minimumAvailability,
        qualityProfileId = qualityProfileId,
        rootFolderPath = rootFolderPath,
        tags = tags,
    )

    fun copyForUpdate(
        monitored: Boolean,
        minimumAvailability: MediaStatus,
        qualityProfileId: Int,
        rootFolderPath: String,
        tags: List<Int>,
    ) = copy(
        monitored = monitored,
        minimumAvailability = minimumAvailability,
        qualityProfileId = qualityProfileId,
        rootFolderPath = rootFolderPath,
        tags = tags,
    )

    override fun withNewRoot(
        rootFolderPath: String,
        currentRootFolderPath: String?,
    ): ArrMedia = copy(rootFolderPath = rootFolderPath)
}

private fun Instant.toUtcReleaseDate(): LocalDate? = toLocalDateTime(TimeZone.UTC).date.takeIf { it.year > 1 }
