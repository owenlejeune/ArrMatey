package com.dnfapps.arrmatey.arr.api.client

import com.dnfapps.arrmatey.arr.api.model.ArrDiskSpace
import com.dnfapps.arrmatey.arr.api.model.ArrHealth
import com.dnfapps.arrmatey.arr.api.model.ArrSoftwareStatus
import com.dnfapps.arrmatey.arr.api.model.ArrUpdate
import com.dnfapps.arrmatey.arr.api.model.BlocklistPage
import com.dnfapps.arrmatey.arr.api.model.BookshelfBlocklistItem
import com.dnfapps.arrmatey.arr.api.model.CommandPayload
import com.dnfapps.arrmatey.arr.api.model.CommandResponse
import com.dnfapps.arrmatey.arr.api.model.CustomFilter
import com.dnfapps.arrmatey.arr.api.model.DownloadReleasePayload
import com.dnfapps.arrmatey.arr.api.model.FilesystemItem
import com.dnfapps.arrmatey.arr.api.model.FilesystemResponse
import com.dnfapps.arrmatey.arr.api.model.HistoryItem
import com.dnfapps.arrmatey.arr.api.model.LidarrBlocklistItem
import com.dnfapps.arrmatey.arr.api.model.ManualImportFile
import com.dnfapps.arrmatey.arr.api.model.MetadataProfile
import com.dnfapps.arrmatey.arr.api.model.QualityProfile
import com.dnfapps.arrmatey.arr.api.model.QueuePage
import com.dnfapps.arrmatey.arr.api.model.RadarrBlocklistItem
import com.dnfapps.arrmatey.arr.api.model.RootFolder
import com.dnfapps.arrmatey.arr.api.model.SonarrBlocklistItem
import com.dnfapps.arrmatey.arr.api.model.Tag
import com.dnfapps.arrmatey.arr.api.model.WantedPage
import com.dnfapps.arrmatey.instances.model.Instance
import com.dnfapps.arrmatey.instances.model.InstanceType
import com.dnfapps.networking.NetworkResult
import com.dnfapps.networking.safeDelete
import com.dnfapps.networking.safeGet
import com.dnfapps.networking.safePost
import com.dnfapps.networking.safePut
import io.ktor.client.HttpClient
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import org.koin.core.component.KoinComponent

abstract class BaseArrClient(
    protected val httpClient: HttpClient,
) : KoinComponent,
    ArrClient {
    protected abstract val instance: Instance

    protected open val apiBase: String
        get() = instance.type.apiBase

    protected val baseUrl: String
        get() = "${instance.getEffectiveBaseUrl().trimEnd('/')}/${apiBase.trim('/')}"

    override suspend fun testConnection(): NetworkResult<Unit> = get(instance.type.testEndpoint)

    override suspend fun getQualityProfiles(): NetworkResult<List<QualityProfile>> = get("qualityprofile")

    override suspend fun getMetadataProfiles(): NetworkResult<List<MetadataProfile>> = get("metadataprofile")

    override suspend fun getRootFolders(): NetworkResult<List<RootFolder>> = get("rootfolder")

    override suspend fun getTags(): NetworkResult<List<Tag>> = get("tag")

    override suspend fun getCustomFilters(): NetworkResult<List<CustomFilter>> = get("customFilter")

    override suspend fun command(payload: CommandPayload): NetworkResult<Any> = post<CommandPayload, CommandResponse>("command", payload)

    override suspend fun fetchActivityTasks(
        page: Int,
        pageSize: Int,
    ): NetworkResult<QueuePage> = get<QueuePage>(
        "queue",
        mapOf(
            "page" to page,
            "pageSize" to pageSize,
            "includeMovie" to true,
            "includeSeries" to true,
            "includeEpisode" to true,
            "includeAlbum" to true,
            "includeArtist" to true,
            "includeUnknownAuthorItems" to true,
            "includeBook" to true,
            "includeAuthor" to true,
        ),
    ).map { it.setInstance(instance.id, instance.label, instance.type) }

    override suspend fun getBlocklist(
        page: Int,
        pageSize: Int,
    ): NetworkResult<BlocklistPage> = get<BlocklistPage>(
        "blocklist",
        mapOf(
            "page" to page,
            "pageSize" to pageSize,
            "includeMovie" to true,
            "includeSeries" to true,
            "includeEpisode" to true,
            "includeAlbum" to true,
            "includeArtist" to true,
            "includeBook" to true,
            "includeAuthor" to true,
        ),
    ).map { pageResult ->
        pageResult.copy(
            records =
            pageResult.records.map { r ->
                when (r) {
                    is SonarrBlocklistItem ->
                        r.copy(
                            instanceId = instance.id,
                            instanceName = instance.label,
                            instanceType = instance.type,
                            series = r.series?.withLocalImages(instance, apiBase),
                            episode = r.episode?.copy(series = r.series)?.withLocalImages(instance, apiBase),
                        )
                    is RadarrBlocklistItem ->
                        r.copy(
                            instanceId = instance.id,
                            instanceName = instance.label,
                            instanceType = instance.type,
                            movie = r.movie?.withLocalImages(instance),
                        )
                    is LidarrBlocklistItem ->
                        r.copy(
                            instanceId = instance.id,
                            instanceName = instance.label,
                            instanceType = instance.type,
                            album = r.album?.withLocalImages(instance),
                            artist = r.artist?.withLocalImages(instance),
                        )
                    is BookshelfBlocklistItem ->
                        r.copy(
                            instanceId = instance.id,
                            instanceName = instance.label,
                            instanceType = instance.type,
                            author = r.author?.withLocalImages(instance),
                            book = r.book?.withLocalImages(instance),
                        )
                }
            },
        )
    }

    override suspend fun deleteBlocklistItem(id: Long): NetworkResult<Unit> = delete("blocklist/$id")

    override suspend fun getWantedMissing(
        page: Int,
        pageSize: Int,
    ): NetworkResult<WantedPage> = get<WantedPage>(
        "wanted/missing",
        mapOf(
            "page" to page,
            "pageSize" to pageSize,
            "includeSeries" to true,
            "includeMovie" to true,
            "includeAlbum" to true,
            "includeArtist" to true,
            "includeBook" to true,
            "includeAuthor" to true,
        ),
    ).rebuild()

    override suspend fun getWantedCutoff(
        page: Int,
        pageSize: Int,
    ): NetworkResult<WantedPage> = get<WantedPage>(
        "wanted/cutoff",
        mapOf(
            "page" to page,
            "pageSize" to pageSize,
            "includeSeries" to true,
            "includeMovie" to true,
            "includeAlbum" to true,
            "includeArtist" to true,
            "includeBook" to true,
            "includeAuthor" to true,
        ),
    ).rebuild()

    override suspend fun getFilesystem(path: String?): NetworkResult<List<FilesystemItem>> {
        val params = buildMap {
            path?.let { put("path", it) }
        }
        val response = get<FilesystemResponse>("filesystem", params)
        if (response is NetworkResult.Success) {
            val parent = response.data.parent
            val dirs = response.data.directories.map { it.toFilesystemItem(parent, isDir = true) }
            val files = response.data.files.map { it.toFilesystemItem(parent, isDir = false) }
            return NetworkResult.Success(dirs + files)
        }
        if (response is NetworkResult.Error) {
            val listResponse = get<List<FilesystemItem>>("filesystem", params)
            if (listResponse is NetworkResult.Success) {
                return listResponse
            }
        }
        return response.map { emptyList() }
    }

    override suspend fun downloadRelease(payload: DownloadReleasePayload): NetworkResult<Any> = post("release", payload)

    override suspend fun deleteActivityTask(
        id: Int,
        removeFromClient: Boolean,
        blocklist: Boolean,
        skipRedownload: Boolean,
    ): NetworkResult<Unit> = delete(
        "queue/$id",
        mapOf(
            "removeFromClient" to removeFromClient,
            "blocklist" to blocklist,
            "skipRedownload" to skipRedownload,
        ),
    )

    override suspend fun getStatus(): NetworkResult<ArrSoftwareStatus> = get("system/status")

    override suspend fun getDiskSpace(): NetworkResult<List<ArrDiskSpace>> = get("diskspace")

    override suspend fun getHealth(): NetworkResult<List<ArrHealth>> = get("health")

    override suspend fun getUpdates(): NetworkResult<List<ArrUpdate>> = get("update")

    override suspend fun updateMonitoring(
        ids: List<Long>,
        monitor: Any,
    ): NetworkResult<Unit> = NetworkResult.Success(Unit)

    override suspend fun getHistory(
        page: Int,
        pageSize: Int,
    ): NetworkResult<List<HistoryItem>> = NetworkResult.Success(emptyList())

    override suspend fun getManualImportFiles(
        downloadId: String?,
        folder: String?,
        filterExistingFiles: Boolean,
    ): NetworkResult<List<ManualImportFile>> {
        val params = buildMap {
            downloadId?.let { put("downloadId", it) }
            folder?.let { put("folder", it) }
            put("filterExistingFiles", filterExistingFiles)
        }
        return get("manualimport", params)
    }

    /**
     * Helpers
     */

    protected fun HttpRequestBuilder.appendInstanceApiKey() {
        if (instance.type == InstanceType.Kapowarr && !instance.noApiKeyRequired && instance.apiKey.value.isNotEmpty()) {
            if (!url.parameters.contains("api_key")) {
                url.parameters.append("api_key", instance.apiKey.value)
            }
        }
    }

    protected suspend inline fun <reified T> get(
        endpoint: String,
        params: Map<String, Any> = emptyMap(),
    ): NetworkResult<T> = httpClient
        .safeGet<T>("$baseUrl/${endpoint.trimStart('/')}") {
            appendInstanceApiKey()
            url {
                params.forEach { (key, value) ->
                    if (value is Iterable<*>) {
                        value.forEach { item ->
                            if (item != null) parameters.append(key, item.toString())
                        }
                    } else {
                        parameters.append(key, value.toString())
                    }
                }
            }
        }.rebuild()

    protected suspend inline fun <reified T, reified R> post(
        endpoint: String,
        body: T,
    ): NetworkResult<R> = httpClient
        .safePost<R>("$baseUrl/${endpoint.trimStart('/')}") {
            appendInstanceApiKey()
            contentType(ContentType.Application.Json)
            setBody(body)
        }.rebuild()

    protected suspend inline fun <reified T, reified R> put(
        endpoint: String,
        body: T,
    ): NetworkResult<R> = httpClient
        .safePut<R>("$baseUrl/${endpoint.trimStart('/')}") {
            appendInstanceApiKey()
            contentType(ContentType.Application.Json)
            setBody(body)
        }.rebuild()

    protected suspend inline fun <reified T, reified R> delete(
        endpoint: String,
        body: T,
        params: Map<String, Any> = emptyMap(),
    ): NetworkResult<R> = httpClient.safeDelete("$baseUrl/${endpoint.trimStart('/')}") {
        appendInstanceApiKey()
        contentType(ContentType.Application.Json)
        url {
            params.forEach { (key, value) ->
                if (value is Iterable<*>) {
                    value.forEach { item ->
                        if (item != null) parameters.append(key, item.toString())
                    }
                } else {
                    parameters.append(key, value.toString())
                }
            }
        }
        setBody(body)
    }

    protected suspend inline fun <reified T> delete(
        endpoint: String,
        params: Map<String, Any> = emptyMap(),
    ): NetworkResult<T> = httpClient.safeDelete("$baseUrl/${endpoint.trimStart('/')}") {
        appendInstanceApiKey()
        url {
            params.forEach { (key, value) ->
                if (value is Iterable<*>) {
                    value.forEach { item ->
                        if (item != null) parameters.append(key, item.toString())
                    }
                } else {
                    parameters.append(key, value.toString())
                }
            }
        }
    }

    @Suppress("UNCHECKED_CAST")
    protected fun <T> NetworkResult<T>.rebuild(): NetworkResult<T> = this.map { data ->
        when (data) {
            is HasArrImages<*> -> data.withLocalImages(instance, apiBase) as T
            is List<*> ->
                data.map { item ->
                    if (item is HasArrImages<*>) item.withLocalImages(instance, apiBase) else item
                } as T
            else -> data
        }
    }
}
