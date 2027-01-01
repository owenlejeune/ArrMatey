package com.dnfapps.arrmatey.arr.api.model

import com.dnfapps.arrmatey.arr.api.client.ListenarrNullableInstantSerializer
import kotlinx.serialization.Contextual
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonObject
import kotlin.time.Instant

@Serializable(with = SeriesReleaseSerializer::class)
data class SeriesRelease(
    override val id: Int? = null,
    override val guid: String,
    override val quality: QualityInfo? = null,
    override val customFormats: List<CustomFormat> = emptyList(),
    override val customFormatScore: Float = 0f,
    override val qualityWeight: Float = 0f,
    override val age: Float = 0f,
    override val ageHours: Float = 0f,
    override val ageMinutes: Float = 0f,
    override val size: Long = 0,
    override val indexerId: Int,
    override val indexer: String? = null,
    override val releaseGroup: String? = null,
    override val subGroup: String? = null,
    override val releaseHash: String? = null,
    override val title: String,
    override val sceneSource: Boolean = false,
    override val approved: Boolean = true,
    override val temporarilyRejected: Boolean = false,
    override val rejected: Boolean = false,
    override val rejections: List<String> = emptyList(),
    @Contextual override val publishDate: Instant? = null,
    override val commentUrl: String? = null,
    override val downloadUrl: String? = null,
    override val infoUrl: String? = null,
    override val downloadAllowed: Boolean = true,
    override val releaseWeight: Float = 0f,
    override val infoHash: String? = null,
    override val seeders: Int = 0,
    override val leechers: Int = 0,
    override val protocol: ReleaseProtocol,
    override val downloadClientId: Int? = null,
    override val downloadClient: String? = null,
    override val shouldOverride: Boolean = false,
    override val languages: List<Language> = emptyList(),
    override val magnetUrl: String? = null,
    override var mediaId: Long? = null,
    val tmdbId: Int? = null,
    val imdbId: String? = null,
    val indexerFlags: Int? = null,
    val fullSeason: Boolean = false,
    val seasonNumber: Int = 0,
    val languageWeight: Float = 0f,
    @Contextual val airDate: Instant? = null,
    val seriesTitle: String? = null,
    val episodeNumbers: List<Long> = emptyList(),
    val absoluteEpisodeNumbers: List<Long> = emptyList(),
    val mappedSeasonNumber: Int? = null,
    val mappedEpisodeNumbers: List<Long> = emptyList(),
    val mappedAbsoluteEpisodeNumbers: List<Long> = emptyList(),
    val mappedSeriesId: Int? = null,
//    val mappedEpisodeInfo: List<Any>, // todo
    val tvdbId: Int? = null,
    val tvRageId: Int? = null,
    val episodeRequested: Boolean = false,
//    val sceneMapping: Any, // todo
    val isDaily: Boolean = false,
    val isAbsoluteNumbering: Boolean = false,
    val isPossibleSpecialEpisode: Boolean = false,
    val special: Boolean = false,
    val seriesId: Int? = null,
    val episodeId: Long? = null,
    val episodeIds: List<Long> = emptyList(),
) : ArrRelease

@Serializable
private data class RawSeriesRelease(
    val id: Int? = null,
    val guid: String,
    val quality: QualityInfo? = null,
    val customFormats: List<CustomFormat> = emptyList(),
    val customFormatScore: Float = 0f,
    val qualityWeight: Float = 0f,
    val age: Float = 0f,
    val ageHours: Float = 0f,
    val ageMinutes: Float = 0f,
    val size: Long = 0,
    val indexerId: Int,
    val indexer: String? = null,
    val releaseGroup: String? = null,
    val subGroup: String? = null,
    val releaseHash: String? = null,
    val title: String,
    val sceneSource: Boolean = false,
    val approved: Boolean = true,
    val temporarilyRejected: Boolean = false,
    val rejected: Boolean = false,
    val rejections: List<String> = emptyList(),
    @Contextual val publishDate: Instant? = null,
    val commentUrl: String? = null,
    val downloadUrl: String? = null,
    val infoUrl: String? = null,
    val downloadAllowed: Boolean = true,
    val releaseWeight: Float = 0f,
    val infoHash: String? = null,
    val seeders: Int = 0,
    val leechers: Int = 0,
    val protocol: ReleaseProtocol,
    val downloadClientId: Int? = null,
    val downloadClient: String? = null,
    val shouldOverride: Boolean = false,
    val languages: List<Language> = emptyList(),
    val magnetUrl: String? = null,
    val mediaId: Long? = null,
    val tmdbId: Int? = null,
    val imdbId: String? = null,
    val indexerFlags: Int? = null,
    val fullSeason: Boolean = false,
    val seasonNumber: Int = 0,
    val languageWeight: Float = 0f,
    @Contextual val airDate: Instant? = null,
    val seriesTitle: String? = null,
    val episodeNumbers: List<Long> = emptyList(),
    val absoluteEpisodeNumbers: List<Long> = emptyList(),
    val mappedSeasonNumber: Int? = null,
    val mappedEpisodeNumbers: List<Long> = emptyList(),
    val mappedAbsoluteEpisodeNumbers: List<Long> = emptyList(),
    val mappedSeriesId: Int? = null,
    val tvdbId: Int? = null,
    val tvRageId: Int? = null,
    val episodeRequested: Boolean = false,
    val isDaily: Boolean = false,
    val isAbsoluteNumbering: Boolean = false,
    val isPossibleSpecialEpisode: Boolean = false,
    val special: Boolean = false,
    val seriesId: Int? = null,
    val episodeId: Long? = null,
    val episodeIds: List<Long> = emptyList(),
) {
    fun toSeriesRelease(): SeriesRelease = SeriesRelease(
        id = id,
        guid = guid,
        quality = quality,
        customFormats = customFormats,
        customFormatScore = customFormatScore,
        qualityWeight = qualityWeight,
        age = age,
        ageHours = ageHours,
        ageMinutes = ageMinutes,
        size = size,
        indexerId = indexerId,
        indexer = indexer,
        releaseGroup = releaseGroup,
        subGroup = subGroup,
        releaseHash = releaseHash,
        title = title,
        sceneSource = sceneSource,
        approved = approved,
        temporarilyRejected = temporarilyRejected,
        rejected = rejected,
        rejections = rejections,
        publishDate = publishDate,
        commentUrl = commentUrl,
        downloadUrl = downloadUrl,
        infoUrl = infoUrl,
        downloadAllowed = downloadAllowed,
        releaseWeight = releaseWeight,
        infoHash = infoHash,
        seeders = seeders,
        leechers = leechers,
        protocol = protocol,
        downloadClientId = downloadClientId,
        downloadClient = downloadClient,
        shouldOverride = shouldOverride,
        languages = languages,
        magnetUrl = magnetUrl,
        mediaId = mediaId,
        tmdbId = tmdbId,
        imdbId = imdbId,
        indexerFlags = indexerFlags,
        fullSeason = fullSeason,
        seasonNumber = seasonNumber,
        languageWeight = languageWeight,
        airDate = airDate,
        seriesTitle = seriesTitle,
        episodeNumbers = episodeNumbers,
        absoluteEpisodeNumbers = absoluteEpisodeNumbers,
        mappedSeasonNumber = mappedSeasonNumber,
        mappedEpisodeNumbers = mappedEpisodeNumbers,
        mappedAbsoluteEpisodeNumbers = mappedAbsoluteEpisodeNumbers,
        mappedSeriesId = mappedSeriesId,
        tvdbId = tvdbId,
        tvRageId = tvRageId,
        episodeRequested = episodeRequested,
        isDaily = isDaily,
        isAbsoluteNumbering = isAbsoluteNumbering,
        isPossibleSpecialEpisode = isPossibleSpecialEpisode,
        special = special,
        seriesId = seriesId,
        episodeId = episodeId,
        episodeIds = episodeIds,
    )
}

private fun SeriesRelease.toRaw(): RawSeriesRelease = RawSeriesRelease(
    id = id,
    guid = guid,
    quality = quality,
    customFormats = customFormats,
    customFormatScore = customFormatScore,
    qualityWeight = qualityWeight,
    age = age,
    ageHours = ageHours,
    ageMinutes = ageMinutes,
    size = size,
    indexerId = indexerId,
    indexer = indexer,
    releaseGroup = releaseGroup,
    subGroup = subGroup,
    releaseHash = releaseHash,
    title = title,
    sceneSource = sceneSource,
    approved = approved,
    temporarilyRejected = temporarilyRejected,
    rejected = rejected,
    rejections = rejections,
    publishDate = publishDate,
    commentUrl = commentUrl,
    downloadUrl = downloadUrl,
    infoUrl = infoUrl,
    downloadAllowed = downloadAllowed,
    releaseWeight = releaseWeight,
    infoHash = infoHash,
    seeders = seeders,
    leechers = leechers,
    protocol = protocol,
    downloadClientId = downloadClientId,
    downloadClient = downloadClient,
    shouldOverride = shouldOverride,
    languages = languages,
    magnetUrl = magnetUrl,
    mediaId = mediaId,
    tmdbId = tmdbId,
    imdbId = imdbId,
    indexerFlags = indexerFlags,
    fullSeason = fullSeason,
    seasonNumber = seasonNumber,
    languageWeight = languageWeight,
    airDate = airDate,
    seriesTitle = seriesTitle,
    episodeNumbers = episodeNumbers,
    absoluteEpisodeNumbers = absoluteEpisodeNumbers,
    mappedSeasonNumber = mappedSeasonNumber,
    mappedEpisodeNumbers = mappedEpisodeNumbers,
    mappedAbsoluteEpisodeNumbers = mappedAbsoluteEpisodeNumbers,
    mappedSeriesId = mappedSeriesId,
    tvdbId = tvdbId,
    tvRageId = tvRageId,
    episodeRequested = episodeRequested,
    isDaily = isDaily,
    isAbsoluteNumbering = isAbsoluteNumbering,
    isPossibleSpecialEpisode = isPossibleSpecialEpisode,
    special = special,
    seriesId = seriesId,
    episodeId = episodeId,
    episodeIds = episodeIds,
)

@Serializable
private data class SonarrV5ParsedEpisodeInfo(
    val quality: QualityInfo? = null,
    val releaseGroup: String? = null,
    val releaseHash: String? = null,
    val fullSeason: Boolean = false,
    val seasonNumbers: List<Int>? = null,
    @Serializable(with = ListenarrNullableInstantSerializer::class)
    val airDate: Instant? = null,
    val seriesTitle: String? = null,
    val episodeNumbers: List<Long>? = null,
    val absoluteEpisodeNumbers: List<Long>? = null,
    val isDaily: Boolean = false,
    val isAbsoluteNumbering: Boolean = false,
    val isPossibleSpecialEpisode: Boolean = false,
    val special: Boolean = false,
)

@Serializable
private data class SonarrV5ReleaseInfo(
    val guid: String,
    val age: Float = 0f,
    val ageHours: Float = 0f,
    val ageMinutes: Float = 0f,
    val size: Long = 0,
    val indexerId: Int,
    val indexer: String? = null,
    val title: String,
    val tvdbId: Int? = null,
    val tvRageId: Int? = null,
    val imdbId: String? = null,
    val tmdbId: Int? = null,
    @Serializable(with = ListenarrNullableInstantSerializer::class)
    val publishDate: Instant? = null,
    val commentUrl: String? = null,
    val downloadUrl: String? = null,
    val infoUrl: String? = null,
    val magnetUrl: String? = null,
    val infoHash: String? = null,
    val seeders: Int? = null,
    val leechers: Int? = null,
    val protocol: ReleaseProtocol,
    val indexerFlags: Int? = null,
)

@Serializable
private data class SonarrV5DownloadRejection(
    val message: String? = null,
    val reason: String? = null,
    val type: String? = null,
)

@Serializable
private data class SonarrV5ReleaseDecision(
    val approved: Boolean = true,
    val temporarilyRejected: Boolean = false,
    val rejected: Boolean = false,
    val rejections: List<SonarrV5DownloadRejection>? = null,
)

@Serializable
private data class SonarrV5ReleaseEpisode(
    val id: Long,
    val seasonNumber: Int = 0,
    val episodeNumber: Int = 0,
    val absoluteEpisodeNumber: Int? = null,
    val title: String? = null,
)

@Serializable
private data class SonarrV5ReleaseResource(
    val id: Int? = null,
    val parsedInfo: SonarrV5ParsedEpisodeInfo? = null,
    val release: SonarrV5ReleaseInfo,
    val decision: SonarrV5ReleaseDecision? = null,
    val qualityWeight: Float = 0f,
    val languages: List<Language>? = null,
    val mappedSeasonNumber: Int? = null,
    val mappedEpisodeNumbers: List<Long>? = null,
    val mappedAbsoluteEpisodeNumbers: List<Long>? = null,
    val mappedSeriesId: Int? = null,
    val mappedEpisodeInfo: List<SonarrV5ReleaseEpisode>? = null,
    val episodeRequested: Boolean = false,
    val downloadAllowed: Boolean = true,
    val releaseWeight: Float = 0f,
    val customFormats: List<CustomFormat>? = null,
    val customFormatScore: Float = 0f,
) {
    fun toSeriesRelease(): SeriesRelease {
        val mappedEpisodes = mappedEpisodeInfo.orEmpty()
        val parsedEpisodes = parsedInfo?.episodeNumbers.orEmpty()
        val parsedAbsoluteEpisodes = parsedInfo?.absoluteEpisodeNumbers.orEmpty()
        val resolvedSeasonNumber =
            mappedSeasonNumber
                ?: parsedInfo?.seasonNumbers?.firstOrNull()
                ?: mappedEpisodes.firstOrNull()?.seasonNumber
                ?: 0

        return SeriesRelease(
            id = id,
            guid = release.guid,
            quality = parsedInfo?.quality,
            customFormats = customFormats.orEmpty(),
            customFormatScore = customFormatScore,
            qualityWeight = qualityWeight,
            age = release.age,
            ageHours = release.ageHours,
            ageMinutes = release.ageMinutes,
            size = release.size,
            indexerId = release.indexerId,
            indexer = release.indexer,
            releaseGroup = parsedInfo?.releaseGroup,
            releaseHash = parsedInfo?.releaseHash,
            title = release.title,
            approved = decision?.approved ?: true,
            temporarilyRejected = decision?.temporarilyRejected ?: false,
            rejected = decision?.rejected ?: false,
            rejections =
            decision?.rejections.orEmpty().mapNotNull { rejection ->
                rejection.message?.takeIf { it.isNotBlank() }
                    ?: rejection.reason?.takeIf { it.isNotBlank() }
            },
            publishDate = release.publishDate,
            commentUrl = release.commentUrl,
            downloadUrl = release.downloadUrl,
            infoUrl = release.infoUrl,
            downloadAllowed = downloadAllowed,
            releaseWeight = releaseWeight,
            infoHash = release.infoHash,
            seeders = release.seeders ?: 0,
            leechers = release.leechers ?: 0,
            protocol = release.protocol,
            languages = languages.orEmpty(),
            magnetUrl = release.magnetUrl,
            tmdbId = release.tmdbId,
            imdbId = release.imdbId,
            indexerFlags = release.indexerFlags,
            fullSeason = parsedInfo?.fullSeason ?: false,
            seasonNumber = resolvedSeasonNumber,
            airDate = parsedInfo?.airDate,
            seriesTitle = parsedInfo?.seriesTitle,
            episodeNumbers = parsedEpisodes.ifEmpty { mappedEpisodeNumbers.orEmpty() },
            absoluteEpisodeNumbers = parsedAbsoluteEpisodes.ifEmpty { mappedAbsoluteEpisodeNumbers.orEmpty() },
            mappedSeasonNumber = mappedSeasonNumber,
            mappedEpisodeNumbers = mappedEpisodeNumbers.orEmpty(),
            mappedAbsoluteEpisodeNumbers = mappedAbsoluteEpisodeNumbers.orEmpty(),
            mappedSeriesId = mappedSeriesId,
            tvdbId = release.tvdbId,
            tvRageId = release.tvRageId,
            episodeRequested = episodeRequested,
            isDaily = parsedInfo?.isDaily ?: false,
            isAbsoluteNumbering = parsedInfo?.isAbsoluteNumbering ?: false,
            isPossibleSpecialEpisode = parsedInfo?.isPossibleSpecialEpisode ?: false,
            special = parsedInfo?.special ?: false,
            seriesId = mappedSeriesId,
            episodeId = mappedEpisodes.singleOrNull()?.id,
            episodeIds = mappedEpisodes.map { it.id },
        )
    }
}

object SeriesReleaseSerializer : KSerializer<SeriesRelease> {
    override val descriptor: SerialDescriptor =
        SerialDescriptor("com.dnfapps.arrmatey.arr.api.model.SeriesRelease", RawSeriesRelease.serializer().descriptor)

    override fun deserialize(decoder: Decoder): SeriesRelease {
        val jsonDecoder =
            decoder as? JsonDecoder
                ?: return RawSeriesRelease.serializer().deserialize(decoder).toSeriesRelease()
        val element = jsonDecoder.decodeJsonElement()
        val obj =
            element as? JsonObject
                ?: return jsonDecoder.json.decodeFromJsonElement(RawSeriesRelease.serializer(), element).toSeriesRelease()

        return if (obj["release"] is JsonObject && "guid" !in obj) {
            jsonDecoder.json.decodeFromJsonElement(SonarrV5ReleaseResource.serializer(), obj).toSeriesRelease()
        } else {
            jsonDecoder.json.decodeFromJsonElement(RawSeriesRelease.serializer(), obj).toSeriesRelease()
        }
    }

    override fun serialize(
        encoder: Encoder,
        value: SeriesRelease,
    ) {
        RawSeriesRelease.serializer().serialize(encoder, value.toRaw())
    }
}
