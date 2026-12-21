package com.dnfapps.arrmatey.arr.api.model

import androidx.compose.ui.graphics.Color
import com.dnfapps.arrmatey.arr.api.client.HasArrImages
import com.dnfapps.arrmatey.instances.model.Instance
import com.dnfapps.arrmatey.ui.theme.ArrBlue
import com.dnfapps.arrmatey.ui.theme.ArrGreen
import com.dnfapps.arrmatey.ui.theme.ArrOrange
import com.dnfapps.arrmatey.ui.theme.ArrRed
import kotlinx.serialization.Contextual
import kotlinx.serialization.Serializable
import kotlin.time.Instant

@Serializable
data class SeriesSeasonType(
    val name: String? = null,
    val type: String? = null,
    val seasonNumbers: List<Int> = emptyList(),
    val episodeCount: Int = 0,
)

@Serializable
data class ArrSeries(
    override val id: Long? = null,
    override val title: String? = null,
    override val originalLanguage: Language = Language(1, "English"),
    val language: Language? = null,
    override val year: Int = 0,
    override val qualityProfileId: Int = 0,
    override var monitored: Boolean = false,
    override val runtime: Int = 0,
    override val status: MediaStatus = MediaStatus.Continuing,
    override val sortTitle: String? = null,
    override val overview: String? = null,
    override val path: String? = null,
    val pendingPath: String? = null,
    val originalTitle: String? = null,
    override val cleanTitle: String? = null,
    val cleanOriginalTitle: String? = null,
    override val titleSlug: String? = null,
    override val rootFolderPath: String? = null,
    override val folder: String? = null,
    override val certification: String? = null,
    override val images: List<ArrImage> = emptyList(),
    override val alternateTitles: List<AlternateTitle> = emptyList(),
    override val genres: List<String> = emptyList(),
    override val tags: List<Int> = emptyList(),
    override val ratings: SeriesRatings? = null,
    override val statistics: SeriesStatistics? = null,
    @Contextual override val added: Instant? = null,
    val addOptions: SeriesAddOptions? = null,
    val ended: Boolean = false,
    val seasonFolder: Boolean = false,
    val monitorNewItems: MonitorNewItems = MonitorNewItems.All,
    val useSceneNumbering: Boolean = false,
    val imdbId: String? = null,
    val tmdbId: Long? = null,
    val tvdbId: Long = 0,
    val tvRageId: Int? = null,
    val tvMazeId: Int? = null,
    val seriesType: SeriesType = SeriesType.Standard,
    val seasonType: String? = null,
    val seasonTypes: List<SeriesSeasonType>? = null,
    val seasons: List<Season> = emptyList(),
    val profileName: String? = null,
    @Contextual val nextAiring: Instant? = null,
    @Contextual val previousAiring: Instant? = null,
    val network: String? = null,
    val airTime: String? = null,
    val remotePoster: String? = null,
    val firstAired: String? = null,
    val lastAired: String? = null,
    val episodesChanged: Boolean? = null,
    val malIds: List<Int> = emptyList(),
    val aniListIds: List<Int> = emptyList(),
    val originalCountry: String? = null,
    val instanceId: Long? = null,
    val instanceIds: List<Long> = listOfNotNull(instanceId),
) : ArrMedia,
    HasArrImages<ArrSeries>,
    InstanceTypeIdentifiable {
    override fun withLocalImages(
        instance: Instance,
        apiBase: String?,
    ): ArrSeries = copy(
        images = images.map { it.rebuildWithLocalUrls(instance, apiBase) },
        seasons = seasons.map { season ->
            season.copy(images = season.images.map { it.rebuildWithLocalUrls(instance, apiBase) })
        },
    )

    override val guid: Long
        get() = id ?: tvdbId.takeIf { it > 0 }?.plus(100_000)
            ?: tmdbId?.takeIf { it > 0 }?.plus(200_000)
            ?: imdbId?.hashCode()?.toLong()?.let { (it and 0x7FFFFFFF) + 300_000 }
            ?: (titleSlug ?: cleanTitle ?: title)?.hashCode()?.toLong()?.let { (it and 0x7FFFFFFF) + 400_000 }
            ?: 100_000L

    override fun ratingScore(): Double = ratings?.value ?: 0.toDouble()

    val episodeFileCount: Int
        get() = statistics?.episodeFileCount ?: 0

    val episodeCount: Int
        get() = statistics?.episodeCount ?: 0

    val seasonCount: Int
        get() = seasons.size

    override val statusString: String
        get() = status.name

    override val statusProgress: Float
        get() = (statistics?.percentOfEpisodes?.toFloat() ?: 0f) / 100f

    override val statusColor: Color
        get() =
            when {
                status == MediaStatus.Ended && statistics?.percentOfEpisodes == 100.toDouble() -> ArrGreen
                status == MediaStatus.Continuing && statistics?.percentOfEpisodes == 100.toDouble() -> ArrBlue
                statistics?.percentOfEpisodes != 100.toDouble() && monitored -> ArrRed
                statistics?.percentOfEpisodes != 100.toDouble() && !monitored -> ArrOrange
                else -> Color.Unspecified
            }

    override val releasedBy: String?
        get() = network

    override fun setMonitored(monitored: Boolean): ArrSeries = copy(monitored = monitored)

    override val isMissing: Boolean
        get() = episodeCount > episodeFileCount

    fun copyForCreation(
        monitor: SeriesMonitorType,
        qualityProfileId: Int,
        seriesType: SeriesType,
        seasonFolder: Boolean,
        rootFolderPath: String?,
        tags: List<Int>,
    ) = copy(
        id = 0,
        monitored = monitor != SeriesMonitorType.None,
        addOptions = SeriesAddOptions(monitor = monitor),
        qualityProfileId = qualityProfileId,
        seriesType = seriesType,
        seasonFolder = seasonFolder,
        rootFolderPath = rootFolderPath,
        path = null,
        pendingPath = null,
        folder = null,
        statistics = null,
        tags = tags.distinct(),
    )

    fun copyForEdit(
        monitored: Boolean,
        monitorNewSeasons: MonitorNewItems,
        qualityProfileId: Int,
        seriesType: SeriesType,
        seasonFolder: Boolean,
        rootFolderPath: String?,
        tags: List<Int>,
    ) = copy(
        monitored = monitored,
        monitorNewItems = monitorNewSeasons,
        qualityProfileId = qualityProfileId,
        seriesType = seriesType,
        seasonFolder = seasonFolder,
        rootFolderPath = rootFolderPath,
        tags = tags,
    )

    override fun withNewRoot(
        rootFolderPath: String,
        currentRootFolderPath: String?,
    ): ArrMedia = copy(rootFolderPath = rootFolderPath)
}
