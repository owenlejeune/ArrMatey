package com.dnfapps.arrmatey.arr.api.client

import com.dnfapps.arrmatey.arr.api.model.ApplyTags
import com.dnfapps.arrmatey.arr.api.model.ArrDiskSpace
import com.dnfapps.arrmatey.arr.api.model.ArrHealth
import com.dnfapps.arrmatey.arr.api.model.ArrImage
import com.dnfapps.arrmatey.arr.api.model.ArrMedia
import com.dnfapps.arrmatey.arr.api.model.ArrSeries
import com.dnfapps.arrmatey.arr.api.model.ArrSoftwareStatus
import com.dnfapps.arrmatey.arr.api.model.ArrUpdate
import com.dnfapps.arrmatey.arr.api.model.BlocklistPage
import com.dnfapps.arrmatey.arr.api.model.CommandPayload
import com.dnfapps.arrmatey.arr.api.model.CommandResponse
import com.dnfapps.arrmatey.arr.api.model.CoverType
import com.dnfapps.arrmatey.arr.api.model.CustomFilter
import com.dnfapps.arrmatey.arr.api.model.DeleteEpisodeBody
import com.dnfapps.arrmatey.arr.api.model.DownloadReleasePayload
import com.dnfapps.arrmatey.arr.api.model.Episode
import com.dnfapps.arrmatey.arr.api.model.FilesystemItem
import com.dnfapps.arrmatey.arr.api.model.HistoryItem
import com.dnfapps.arrmatey.arr.api.model.IdWrapper
import com.dnfapps.arrmatey.arr.api.model.Language
import com.dnfapps.arrmatey.arr.api.model.ManualImportFile
import com.dnfapps.arrmatey.arr.api.model.MediaStatus
import com.dnfapps.arrmatey.arr.api.model.MetadataProfile
import com.dnfapps.arrmatey.arr.api.model.MonitorNewItems
import com.dnfapps.arrmatey.arr.api.model.MonitoredResponse
import com.dnfapps.arrmatey.arr.api.model.QualityProfile
import com.dnfapps.arrmatey.arr.api.model.QueuePage
import com.dnfapps.arrmatey.arr.api.model.ReleaseParams
import com.dnfapps.arrmatey.arr.api.model.RootFolder
import com.dnfapps.arrmatey.arr.api.model.SeriesEditorBody
import com.dnfapps.arrmatey.arr.api.model.SeriesMonitorOption
import com.dnfapps.arrmatey.arr.api.model.SeriesMonitorType
import com.dnfapps.arrmatey.arr.api.model.SeriesMonitoringBody
import com.dnfapps.arrmatey.arr.api.model.SeriesRelease
import com.dnfapps.arrmatey.arr.api.model.SeriesType
import com.dnfapps.arrmatey.arr.api.model.SonarrHistoryItem
import com.dnfapps.arrmatey.arr.api.model.SonarrHistoryResponse
import com.dnfapps.arrmatey.arr.api.model.SonarrQueueItem
import com.dnfapps.arrmatey.arr.api.model.SonarrWantedPage
import com.dnfapps.arrmatey.arr.api.model.Tag
import com.dnfapps.arrmatey.arr.api.model.WantedPage
import com.dnfapps.arrmatey.instances.model.Instance
import com.dnfapps.networking.NetworkResult
import com.dnfapps.networking.safeGet
import io.ktor.client.HttpClient
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.modules.SerializersModule
import kotlin.time.Instant

enum class SonarrApiVersion(val apiBase: String) {
    V3("api/v3"),
    V5("api/v5"),
}

@Serializable
private data class SonarrQueueBulkPayload(
    val ids: List<Int>,
)

@Serializable
private data class SeriesMonitorPayload(
    val seriesIds: List<Long>,
    val monitored: Boolean,
)

@Serializable
private data class SonarrV5SearchInfo(
    val seriesId: Int? = null,
    val seasonNumber: Int? = null,
    val episodeId: Long? = null,
)

@Serializable
private data class SonarrV5ReleaseGrabPayload(
    val guid: String,
    val indexerId: Int,
    val searchInfo: SonarrV5SearchInfo? = null,
)

class SonarrClient(
    override val instance: Instance,
    httpClient: HttpClient,
    initialApiVersion: SonarrApiVersion? = null,
) : BaseArrClient(httpClient),
    ArrClient {

    private var versionDetermined: Boolean = initialApiVersion != null

    private var _apiVersion: SonarrApiVersion = initialApiVersion ?: SonarrApiVersion.V3

    var apiVersion: SonarrApiVersion
        get() = _apiVersion
        set(value) {
            _apiVersion = value
            versionDetermined = true
        }

    override val apiBase: String
        get() = apiVersion.apiBase

    val isV5: Boolean
        get() = apiVersion == SonarrApiVersion.V5

    private val versionMutex = Mutex()

    private val payloadJson = Json {
        encodeDefaults = true
        explicitNulls = false
        serializersModule = SerializersModule {
            contextual(Instant::class, ListenarrInstantSerializer)
        }
    }

    private fun encodeSeriesPayload(series: ArrSeries): JsonObject {
        val raw = payloadJson.encodeToJsonElement(ArrSeries.serializer(), series) as JsonObject
        val excludedKeys = buildSet {
            add("instanceId")
            add("instanceIds")
            if (!isV5) {
                add("language")
                add("seasonType")
                add("seasonTypes")
                add("pendingPath")
                add("originalTitle")
                add("cleanOriginalTitle")
            }
        }
        return JsonObject(raw.filterKeys { it !in excludedKeys })
    }

    private fun encodeEpisodePayload(episode: Episode): JsonObject {
        val raw = payloadJson.encodeToJsonElement(Episode.serializer(), episode) as JsonObject
        val excludedKeys = buildSet {
            add("instanceId")
            add("instanceIds")
            add("endTimeUtc")
            add("grabDateUtc")
            if (isV5) {
                add("episodeFile")
                add("series")
            }
        }
        return JsonObject(raw.filterKeys { it !in excludedKeys })
    }

    private suspend fun fetchStatusForVersion(version: SonarrApiVersion): NetworkResult<ArrSoftwareStatus> {
        val url = "${instance.getEffectiveBaseUrl().trimEnd('/')}/${version.apiBase}/system/status"
        return httpClient.safeGet<ArrSoftwareStatus>(url) {
            appendInstanceApiKey()
        }
    }

    suspend fun determineApiVersion(): SonarrApiVersion {
        val v5Result = fetchStatusForVersion(SonarrApiVersion.V5)
        if (v5Result is NetworkResult.Success) {
            _apiVersion = SonarrApiVersion.V5
            versionDetermined = true
            return SonarrApiVersion.V5
        }

        versionDetermined = true
        _apiVersion = SonarrApiVersion.V3
        return SonarrApiVersion.V3
    }

    suspend fun ensureApiVersionDetermined() {
        if (versionDetermined) return
        versionMutex.withLock {
            if (!versionDetermined) {
                determineApiVersion()
            }
        }
    }

    override suspend fun testConnection(): NetworkResult<Unit> {
        determineApiVersion()
        return getStatus().map { }
    }

    override suspend fun getStatus(): NetworkResult<ArrSoftwareStatus> {
        ensureApiVersionDetermined()
        return super.getStatus()
    }

    override suspend fun getQualityProfiles(): NetworkResult<List<QualityProfile>> {
        ensureApiVersionDetermined()
        return super.getQualityProfiles()
    }

    override suspend fun getMetadataProfiles(): NetworkResult<List<MetadataProfile>> {
        ensureApiVersionDetermined()
        return super.getMetadataProfiles()
    }

    override suspend fun getRootFolders(): NetworkResult<List<RootFolder>> {
        ensureApiVersionDetermined()
        return super.getRootFolders()
    }

    override suspend fun getTags(): NetworkResult<List<Tag>> {
        ensureApiVersionDetermined()
        return super.getTags()
    }

    override suspend fun getCustomFilters(): NetworkResult<List<CustomFilter>> {
        ensureApiVersionDetermined()
        return super.getCustomFilters()
    }

    override suspend fun command(payload: CommandPayload): NetworkResult<Any> {
        ensureApiVersionDetermined()
        return super.command(payload)
    }

    override suspend fun getBlocklist(
        page: Int,
        pageSize: Int,
    ): NetworkResult<BlocklistPage> {
        ensureApiVersionDetermined()
        return super.getBlocklist(page, pageSize)
    }

    override suspend fun deleteBlocklistItem(id: Long): NetworkResult<Unit> {
        ensureApiVersionDetermined()
        return super.deleteBlocklistItem(id)
    }

    override suspend fun getFilesystem(path: String?): NetworkResult<List<FilesystemItem>> {
        ensureApiVersionDetermined()
        return super.getFilesystem(path)
    }

    override suspend fun downloadRelease(payload: DownloadReleasePayload): NetworkResult<Any> {
        ensureApiVersionDetermined()
        if (isV5 && payload is DownloadReleasePayload.Series) {
            val searchInfo =
                SonarrV5SearchInfo(
                    seriesId = payload.seriesId,
                    seasonNumber = payload.seasonNumber,
                    episodeId = payload.episodeId,
                ).takeIf { it.seriesId != null || it.seasonNumber != null || it.episodeId != null }
            return post(
                endpoint = "release",
                body =
                SonarrV5ReleaseGrabPayload(
                    guid = payload.guid,
                    indexerId = payload.indexerId,
                    searchInfo = searchInfo,
                ),
            )
        }
        return super.downloadRelease(payload)
    }

    override suspend fun getDiskSpace(): NetworkResult<List<ArrDiskSpace>> {
        ensureApiVersionDetermined()
        return super.getDiskSpace()
    }

    override suspend fun getHealth(): NetworkResult<List<ArrHealth>> {
        ensureApiVersionDetermined()
        return super.getHealth()
    }

    override suspend fun getUpdates(): NetworkResult<List<ArrUpdate>> {
        ensureApiVersionDetermined()
        return super<BaseArrClient>.getUpdates()
    }

    override suspend fun getManualImportFiles(
        downloadId: String?,
        folder: String?,
        filterExistingFiles: Boolean,
    ): NetworkResult<List<ManualImportFile>> {
        ensureApiVersionDetermined()
        return super.getManualImportFiles(downloadId, folder, filterExistingFiles)
    }

    private fun buildSubresourceParams(
        v5Subresources: List<String>,
        v3Params: Map<String, Any> = emptyMap(),
        v5Params: Map<String, Any> = emptyMap(),
        additionalParams: Map<String, Any> = emptyMap(),
    ): Map<String, Any> = buildMap {
        putAll(additionalParams)
        if (isV5) {
            if (v5Subresources.isNotEmpty()) {
                put("includeSubresources", v5Subresources)
            }
            putAll(v5Params)
        } else {
            putAll(v3Params)
        }
    }

    override suspend fun getLibrary(): NetworkResult<List<ArrSeries>> {
        ensureApiVersionDetermined()
        return get<List<ArrSeries>>("series")
            .map { shows ->
                shows.map { series ->
                    series.withLocalImages(instance, apiBase).copy(instanceId = instance.id)
                }
            }
    }

    // Sonarr v5 embedded series images often have url=null and only a remote (TVDB) URL. Prefer the
    // instance's local mediacover route (authenticated, cached, same as v3) for the main cover types.
    private fun ArrSeries.withSeriesImagesFallback(fallbackSeriesId: Long? = id): ArrSeries {
        val localized = withLocalImages(instance, apiBase)
        val resolvedId = (localized.id ?: fallbackSeriesId)?.takeIf { it > 0L } ?: return localized
        val localCoverTypes = setOf(CoverType.Poster, CoverType.Banner, CoverType.FanArt)
        val mapped =
            images.map { image ->
                if (image.url.isNullOrBlank() && image.coverType in localCoverTypes) {
                    image
                        .copy(url = "/MediaCover/$resolvedId/${image.coverType.defaultFileName}")
                        .rebuildWithLocalUrls(instance, apiBase)
                } else {
                    image.rebuildWithLocalUrls(instance, apiBase)
                }
            }
        if (mapped.any { it.coverType == CoverType.Poster }) return localized.copy(images = mapped)
        val fallbackPoster =
            ArrImage(
                coverType = CoverType.Poster,
                url = "/MediaCover/$resolvedId/poster.jpg",
                remoteUrl = localized.remotePoster,
            ).rebuildWithLocalUrls(instance, apiBase)
        return localized.copy(images = mapped + fallbackPoster)
    }

    override suspend fun getDetail(id: Long): NetworkResult<ArrSeries> {
        ensureApiVersionDetermined()
        return get("series/$id")
    }

    override suspend fun update(item: ArrMedia): NetworkResult<ArrSeries> {
        ensureApiVersionDetermined()
        val series =
            item as? ArrSeries
                ?: return NetworkResult.Error(message = "Item must be an ArrSeries")
        val prepared =
            if (isV5) {
                series.copy(
                    language = series.language ?: Language(1, "English"),
                    seasonType = series.seasonType?.takeIf { it.isNotBlank() }
                        ?: series.seasonTypes?.firstOrNull()?.type
                        ?: "official",
                )
            } else {
                series
            }
        return put("series/${series.id}", encodeSeriesPayload(prepared))
    }

    override suspend fun edit(
        item: ArrMedia,
        moveFiles: Boolean,
    ): NetworkResult<Unit> {
        ensureApiVersionDetermined()
        val series =
            item as? ArrSeries
                ?: return NetworkResult.Error(message = "Item must be an ArrSeries")
        val id =
            series.id
                ?: return NetworkResult.Error(message = "Item id cannot be null")
        val body =
            SeriesEditorBody(
                seriesIds = listOf(id),
                monitored = series.monitored,
                monitorNewItems = series.monitorNewItems,
                seriesType = series.seriesType,
                seasonFolder = series.seasonFolder,
                qualityProfileId = series.qualityProfileId,
                rootFolderPath = series.rootFolderPath,
                tags = series.tags,
                applyTags = ApplyTags.Replace,
                moveFiles = moveFiles,
            )
        return put("series/editor", body = body)
    }

    override suspend fun delete(
        id: Long,
        deleteFiles: Boolean,
        addImportExclusion: Boolean,
    ): NetworkResult<Unit> {
        ensureApiVersionDetermined()
        return delete(
            endpoint = "series/$id",
            params =
            mapOf(
                "deleteFiles" to deleteFiles,
                "addImportListExclusion" to addImportExclusion,
            ),
        )
    }

    override suspend fun lookup(params: LookupParams): NetworkResult<List<ArrSeries>> {
        ensureApiVersionDetermined()
        return get("series/lookup", mapOf("term" to params.query))
    }

    override suspend fun addItemToLibrary(item: ArrMedia): NetworkResult<ArrSeries> {
        ensureApiVersionDetermined()
        val inputSeries =
            item as? ArrSeries
                ?: return NetworkResult.Error(message = "Item must be an ArrSeries")

        val resolvedSeries =
            if (isV5) {
                val baseSeries =
                    if ((inputSeries.language == null || inputSeries.seasonType.isNullOrBlank()) && inputSeries.tvdbId > 0) {
                        val lookupTerm = "tvdb:${inputSeries.tvdbId}"
                        val lookupResult = lookup(LookupParams(lookupTerm))
                        val matched = (lookupResult as? NetworkResult.Success)?.data?.firstOrNull {
                            it.tvdbId == inputSeries.tvdbId
                        } ?: (lookupResult as? NetworkResult.Success)?.data?.firstOrNull()
                        matched?.copy(
                            id = 0,
                            monitored = inputSeries.monitored,
                            monitorNewItems = inputSeries.monitorNewItems,
                            useSceneNumbering = inputSeries.useSceneNumbering,
                            addOptions = inputSeries.addOptions,
                            qualityProfileId = inputSeries.qualityProfileId,
                            seriesType = inputSeries.seriesType,
                            seasonFolder = inputSeries.seasonFolder,
                            rootFolderPath = inputSeries.rootFolderPath,
                            tags = inputSeries.tags.distinct(),
                        ) ?: inputSeries
                    } else {
                        inputSeries
                    }

                val hasRootFolder = !baseSeries.rootFolderPath.isNullOrBlank()
                baseSeries.copy(
                    id = 0,
                    language = baseSeries.language ?: Language(1, "English"),
                    seasonType = baseSeries.seasonType?.takeIf { it.isNotBlank() }
                        ?: baseSeries.seasonTypes?.firstOrNull()?.type
                        ?: "official",
                    added = baseSeries.added ?: Instant.parse("0001-01-01T00:00:00Z"),
                    path = if (hasRootFolder) null else baseSeries.path,
                    pendingPath = null,
                    folder = if (hasRootFolder) null else baseSeries.folder,
                    statistics = null,
                    tags = baseSeries.tags.distinct(),
                )
            } else {
                val hasRootFolder = !inputSeries.rootFolderPath.isNullOrBlank()
                inputSeries.copy(
                    id = 0,
                    path = if (hasRootFolder) null else inputSeries.path,
                    pendingPath = null,
                    folder = if (hasRootFolder) null else inputSeries.folder,
                    statistics = null,
                    tags = inputSeries.tags.distinct(),
                )
            }

        return post("series", encodeSeriesPayload(resolvedSeries))
    }

    override suspend fun fetchActivityTasks(
        page: Int,
        pageSize: Int,
    ): NetworkResult<QueuePage> {
        ensureApiVersionDetermined()
        return get<QueuePage>(
            "queue",
            buildSubresourceParams(
                v5Subresources = listOf("Series", "Episodes"),
                v3Params = mapOf("includeSeries" to true, "includeEpisode" to true),
                additionalParams = mapOf("page" to page, "pageSize" to pageSize),
            ),
        ).map { pageRes ->
            val localizedRecords =
                pageRes.records.map { record ->
                    if (record is SonarrQueueItem) {
                        val resolvedSeries = record.series?.withSeriesImagesFallback(record.seriesId)
                        record.copy(
                            series = resolvedSeries,
                            episode = record.episode?.copy(series = resolvedSeries)?.withLocalImages(instance, apiBase),
                        )
                    } else {
                        record
                    }
                }
            pageRes.copy(records = localizedRecords).setInstance(instance.id, instance.label, instance.type)
        }
    }

    override suspend fun deleteActivityTask(
        id: Int,
        removeFromClient: Boolean,
        blocklist: Boolean,
        skipRedownload: Boolean,
    ): NetworkResult<Unit> {
        ensureApiVersionDetermined()
        return if (isV5) {
            delete(
                endpoint = "queue/bulk",
                body = SonarrQueueBulkPayload(ids = listOf(id)),
                params = mapOf(
                    "removeFromClient" to removeFromClient,
                    "blocklist" to blocklist,
                    "skipRedownload" to skipRedownload,
                ),
            )
        } else {
            super.deleteActivityTask(id, removeFromClient, blocklist, skipRedownload)
        }
    }

    override suspend fun getReleases(params: ReleaseParams): NetworkResult<List<SeriesRelease>> {
        ensureApiVersionDetermined()
        if (params !is ReleaseParams.Series) {
            return NetworkResult.Error(message = "Non-series params type: $params")
        }

        val paramsMap =
            params.episodeId
                ?.let { epId -> mapOf("episodeId" to epId) }
                ?: buildMap<String, Any> {
                    params.seriesId?.let { put("seriesId", it) }
                    params.seasonNumber?.let { put("seasonNumber", it) }
                }

        return get<List<SeriesRelease>>("release", paramsMap).map { releases ->
            releases.map { release ->
                val resolvedEpisodeId = release.episodeId ?: params.episodeId
                val resolvedEpisodeIds =
                    release.episodeIds.ifEmpty {
                        listOfNotNull(resolvedEpisodeId)
                    }
                val resolvedSeasonNumber =
                    release.mappedSeasonNumber
                        ?: release.seasonNumber.takeIf { it != 0 }
                        ?: params.seasonNumber
                        ?: release.seasonNumber
                release.copy(
                    seriesId = release.seriesId ?: params.seriesId?.toInt(),
                    seasonNumber = resolvedSeasonNumber,
                    episodeId = resolvedEpisodeId,
                    episodeIds = resolvedEpisodeIds,
                )
            }
        }
    }

    override suspend fun setMonitorStatus(
        id: Long,
        monitorStatus: Boolean,
    ): NetworkResult<List<MonitoredResponse>> {
        ensureApiVersionDetermined()
        return put(
            "series/editor",
            SeriesMonitorPayload(
                seriesIds = listOf(id),
                monitored = monitorStatus,
            ),
        )
    }

    override suspend fun getItemHistory(
        id: Long,
        page: Int,
        pageSize: Int,
        altId: Long?,
    ): NetworkResult<List<SonarrHistoryItem>> {
        ensureApiVersionDetermined()
        return get<SonarrHistoryResponse>(
            "history",
            buildSubresourceParams(
                v5Subresources = listOf("Series", "Episode"),
                v3Params = mapOf("includeSeries" to true, "includeEpisode" to true),
                additionalParams = mapOf("page" to page, "pageSize" to pageSize, "episodeId" to id),
            ),
        ).map { response ->
            response.records.map {
                val resolvedSeries = it.series?.withSeriesImagesFallback(it.seriesId)
                it.copy(
                    instanceId = instance.id,
                    instanceName = instance.label,
                    instanceType = instance.type,
                    series = resolvedSeries,
                    episode = it.episode?.copy(series = resolvedSeries)?.withLocalImages(instance, apiBase),
                )
            }
        }
    }

    // Paged /history ignores seriesId (it only accepts seriesIds), so use the per-series endpoint.
    suspend fun getSeriesHistory(seriesId: Long): NetworkResult<List<SonarrHistoryItem>> {
        ensureApiVersionDetermined()
        return get<List<SonarrHistoryItem>>(
            "history/series",
            buildSubresourceParams(
                v5Subresources = listOf("Series", "Episode"),
                v3Params = mapOf("includeSeries" to true, "includeEpisode" to true),
                additionalParams = mapOf("seriesId" to seriesId),
            ),
        ).map { list ->
            list.map {
                val resolvedSeries = it.series?.withSeriesImagesFallback(it.seriesId)
                it.copy(
                    instanceId = instance.id,
                    instanceName = instance.label,
                    instanceType = instance.type,
                    series = resolvedSeries,
                    episode = it.episode?.copy(series = resolvedSeries)?.withLocalImages(instance, apiBase),
                )
            }
        }
    }

    override suspend fun getHistory(
        page: Int,
        pageSize: Int,
    ): NetworkResult<List<HistoryItem>> {
        ensureApiVersionDetermined()
        return get<SonarrHistoryResponse>(
            "history",
            buildSubresourceParams(
                v5Subresources = listOf("Series", "Episode"),
                v3Params = mapOf("includeSeries" to true, "includeEpisode" to true),
                additionalParams = mapOf("page" to page, "pageSize" to pageSize),
            ),
        ).map { response ->
            response.records.map {
                val resolvedSeries = it.series?.withSeriesImagesFallback(it.seriesId)
                it.copy(
                    instanceId = instance.id,
                    instanceName = instance.label,
                    instanceType = instance.type,
                    series = resolvedSeries,
                    episode = it.episode?.copy(series = resolvedSeries)?.withLocalImages(instance, apiBase),
                )
            }
        }
    }

    override suspend fun performAutomaticSearch(id: Long): NetworkResult<CommandResponse> {
        ensureApiVersionDetermined()
        return post("command", CommandPayload.Series(id))
    }

    override suspend fun getCalendar(
        start: LocalDate,
        end: LocalDate,
    ): NetworkResult<List<Episode>> {
        ensureApiVersionDetermined()
        return get<List<Episode>>(
            "calendar",
            buildSubresourceParams(
                v5Subresources = listOf("series", "episodeFile", "images"),
                v5Params = mapOf(
                    "start" to "${start}T00:00:00Z",
                    "end" to "${end}T23:59:59Z",
                    "includeUnmonitored" to true,
                    "includeSpecials" to true,
                ),
                v3Params = mapOf(
                    "start" to start.toString(),
                    "end" to end.toString(),
                    "unmonitored" to true,
                    "includeSeries" to true,
                    "includeEpisodeFile" to true,
                    "includeEpisodeImages" to true,
                ),
            ),
        ).map {
            it.map { ep ->
                ep
                    .withLocalImages(instance, apiBase)
                    .copy(
                        instanceId = instance.id,
                        series = ep.series?.withSeriesImagesFallback(ep.seriesId),
                    )
            }
        }
    }

    override suspend fun updateMonitoring(
        ids: List<Long>,
        monitor: Any,
    ): NetworkResult<Unit> {
        ensureApiVersionDetermined()
        return post(
            endpoint = "seasonPass",
            body =
            SeriesMonitoringBody(
                series = ids.map { IdWrapper(it) },
                monitoringOptions = SeriesMonitorOption(monitor as SeriesMonitorType),
            ),
        )
    }

    suspend fun updateEpisode(item: Episode): NetworkResult<Episode> {
        ensureApiVersionDetermined()
        return put("episode/${item.id}", encodeEpisodePayload(item))
    }

    suspend fun getEpisodes(
        seriesId: Long,
        seasonNumber: Int? = null,
        includeEpisodeFile: Boolean = true,
        includeImages: Boolean = true,
    ): NetworkResult<List<Episode>> {
        ensureApiVersionDetermined()
        return get(
            "episode",
            buildSubresourceParams(
                v5Subresources = buildList {
                    if (includeEpisodeFile) add("episodeFile")
                    if (includeImages) add("images")
                },
                v3Params = buildMap {
                    if (includeEpisodeFile) put("includeEpisodeFile", true)
                    if (includeImages) put("includeImages", true)
                },
                additionalParams = buildMap {
                    put("seriesId", seriesId)
                    seasonNumber?.let { put("seasonNumber", it) }
                },
            ),
        )
    }

    suspend fun deleteEpisodes(fileIds: List<Long>): NetworkResult<Unit> {
        ensureApiVersionDetermined()
        return delete(
            endpoint = "episodefile/bulk",
            body = DeleteEpisodeBody(fileIds),
        )
    }

    suspend fun deleteEpisode(id: Long): NetworkResult<Unit> {
        ensureApiVersionDetermined()
        return delete("episodefile/$id")
    }

    override suspend fun getWantedMissing(
        page: Int,
        pageSize: Int,
    ): NetworkResult<WantedPage> {
        ensureApiVersionDetermined()
        return get<SonarrWantedPage>(
            "wanted/missing",
            buildSubresourceParams(
                v5Subresources = listOf("series", "images"),
                v3Params = mapOf("includeSeries" to true, "includeImages" to true),
                additionalParams = mapOf("page" to page, "pageSize" to pageSize),
            ),
        ).map { pageRes ->
            WantedPage(
                page = pageRes.page,
                pageSize = pageRes.pageSize,
                totalRecords = pageRes.totalRecords,
                records = pageRes.records.map { ep ->
                    val resolvedEp = ep.withLocalImages(instance, apiBase)
                    val series = resolvedEp.series?.withSeriesImagesFallback(ep.seriesId)
                    val episodeTitle = "${series?.title ?: "Series"} - S${ep.seasonNumber.toString().padStart(2, '0')}E${ep.episodeNumber.toString().padStart(2, '0')}${ep.title?.let { " - $it" } ?: ""}"
                    ArrSeries(
                        id = ep.id,
                        title = episodeTitle,
                        originalLanguage = series?.originalLanguage ?: Language(1, "English"),
                        year = ep.airDate?.year ?: series?.year ?: 2026,
                        qualityProfileId = series?.qualityProfileId ?: 1,
                        monitored = ep.monitored,
                        runtime = ep.runtime ?: series?.runtime ?: 30,
                        status = series?.status ?: MediaStatus.Continuing,
                        overview = ep.overview ?: series?.overview,
                        images = resolvedEp.images.ifEmpty { series?.images ?: emptyList() },
                        tvdbId = ep.tvdbId ?: series?.tvdbId ?: 0L,
                        ended = series?.ended ?: false,
                        seasonFolder = series?.seasonFolder ?: true,
                        monitorNewItems = series?.monitorNewItems ?: MonitorNewItems.All,
                        useSceneNumbering = series?.useSceneNumbering ?: false,
                        seriesType = series?.seriesType ?: SeriesType.Standard,
                        instanceId = instance.id,
                    )
                },
            )
        }
    }

    override suspend fun getWantedCutoff(
        page: Int,
        pageSize: Int,
    ): NetworkResult<WantedPage> {
        ensureApiVersionDetermined()
        return get<SonarrWantedPage>(
            "wanted/cutoff",
            buildSubresourceParams(
                v5Subresources = listOf("series", "images"),
                v3Params = mapOf("includeSeries" to true, "includeImages" to true),
                additionalParams = mapOf("page" to page, "pageSize" to pageSize),
            ),
        ).map { pageRes ->
            WantedPage(
                page = pageRes.page,
                pageSize = pageRes.pageSize,
                totalRecords = pageRes.totalRecords,
                records = pageRes.records.map { ep ->
                    val resolvedEp = ep.withLocalImages(instance, apiBase)
                    val series = resolvedEp.series?.withSeriesImagesFallback(ep.seriesId)
                    val episodeTitle = "${series?.title ?: "Series"} - S${ep.seasonNumber.toString().padStart(2, '0')}E${ep.episodeNumber.toString().padStart(2, '0')}${ep.title?.let { " - $it" } ?: ""}"
                    ArrSeries(
                        id = ep.id,
                        title = episodeTitle,
                        originalLanguage = series?.originalLanguage ?: Language(1, "English"),
                        year = ep.airDate?.year ?: series?.year ?: 2026,
                        qualityProfileId = series?.qualityProfileId ?: 1,
                        monitored = ep.monitored,
                        runtime = ep.runtime ?: series?.runtime ?: 30,
                        status = series?.status ?: MediaStatus.Continuing,
                        overview = ep.overview ?: series?.overview,
                        images = resolvedEp.images.ifEmpty { series?.images ?: emptyList() },
                        tvdbId = ep.tvdbId ?: series?.tvdbId ?: 0L,
                        ended = series?.ended ?: false,
                        seasonFolder = series?.seasonFolder ?: true,
                        monitorNewItems = series?.monitorNewItems ?: MonitorNewItems.All,
                        useSceneNumbering = series?.useSceneNumbering ?: false,
                        seriesType = series?.seriesType ?: SeriesType.Standard,
                        instanceId = instance.id,
                    )
                },
            )
        }
    }
}
