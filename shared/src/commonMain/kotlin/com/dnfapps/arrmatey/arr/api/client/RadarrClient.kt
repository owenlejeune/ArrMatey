package com.dnfapps.arrmatey.arr.api.client

import com.dnfapps.arrmatey.arr.api.model.ApplyTags
import com.dnfapps.arrmatey.arr.api.model.ArrMedia
import com.dnfapps.arrmatey.arr.api.model.ArrMovie
import com.dnfapps.arrmatey.arr.api.model.CommandPayload
import com.dnfapps.arrmatey.arr.api.model.CommandResponse
import com.dnfapps.arrmatey.arr.api.model.ExtraFile
import com.dnfapps.arrmatey.arr.api.model.HistoryItem
import com.dnfapps.arrmatey.arr.api.model.MonitoredResponse
import com.dnfapps.arrmatey.arr.api.model.MovieEditorBody
import com.dnfapps.arrmatey.arr.api.model.MovieRelease
import com.dnfapps.arrmatey.arr.api.model.RadarrCredit
import com.dnfapps.arrmatey.arr.api.model.RadarrHistoryItem
import com.dnfapps.arrmatey.arr.api.model.RadarrHistoryResponse
import com.dnfapps.arrmatey.arr.api.model.RadarrWantedPage
import com.dnfapps.arrmatey.arr.api.model.ReleaseParams
import com.dnfapps.arrmatey.arr.api.model.WantedPage
import com.dnfapps.arrmatey.instances.model.Instance
import com.dnfapps.networking.NetworkResult
import io.ktor.client.HttpClient
import kotlinx.datetime.LocalDate

class RadarrClient(
    override val instance: Instance,
    httpClient: HttpClient,
) : BaseArrClient(httpClient),
    ArrClient {
    override suspend fun getLibrary(): NetworkResult<List<ArrMovie>> = get<List<ArrMovie>>("movie")
        .map { movies ->
            movies.map { movie ->
                movie.withLocalImages(instance).copy(instanceId = instance.id)
            }
        }

    override suspend fun getDetail(id: Long): NetworkResult<ArrMovie> = get("movie/$id")

    override suspend fun update(item: ArrMedia): NetworkResult<ArrMovie> = put("movie/${item.id}", item)

    override suspend fun edit(
        item: ArrMedia,
        moveFiles: Boolean,
    ): NetworkResult<Unit> {
        val movie =
            item as? ArrMovie
                ?: return NetworkResult.Error(message = "Item must be an ArrMovie")
        val id =
            item.id
                ?: return NetworkResult.Error(message = "Id must not be null")
        val body =
            MovieEditorBody(
                movieIds = listOf(id),
                monitored = movie.monitored,
                qualityProfileId = movie.qualityProfileId,
                minimumAvailability = movie.minimumAvailability,
                rootFolderPath = movie.rootFolderPath,
                tags = movie.tags,
                applyTags = ApplyTags.Replace,
                moveFiles = moveFiles,
            )
        return put("movie/editor", body = body)
    }

    override suspend fun delete(
        id: Long,
        deleteFiles: Boolean,
        addImportExclusion: Boolean,
    ): NetworkResult<Unit> = delete(
        endpoint = "movie/$id",
        params =
        mapOf(
            "deleteFiles" to deleteFiles,
            "addImportExclusion" to addImportExclusion,
        ),
    )

    override suspend fun setMonitorStatus(
        id: Long,
        monitorStatus: Boolean,
    ): NetworkResult<List<MonitoredResponse>> = put(
        "movie/editor",
        mapOf(
            "monitored" to monitorStatus,
            "movieIds" to listOf(id),
        ),
    )

    override suspend fun lookup(params: LookupParams): NetworkResult<List<ArrMovie>> = get("movie/lookup", mapOf("term" to params.query))

    override suspend fun addItemToLibrary(item: ArrMedia): NetworkResult<ArrMovie> = post("movie", item)

    override suspend fun getReleases(params: ReleaseParams): NetworkResult<List<MovieRelease>> {
        if (params !is ReleaseParams.Movie) {
            return NetworkResult.Error(message = "Non-movie params type: $params")
        }
        return get("release", mapOf("movieId" to params.mediaId))
    }

    override suspend fun getItemHistory(
        id: Long,
        page: Int,
        pageSize: Int,
        altId: Long?,
    ): NetworkResult<List<RadarrHistoryItem>> = get<List<RadarrHistoryItem>>(
        "history/movie",
        mapOf<String, Any>(
            "page" to page,
            "pageSize" to pageSize,
            "movieId" to id,
            "includeMovie" to true,
        ),
    ).map { list ->
        list.map {
            it.copy(
                instanceId = instance.id,
                instanceName = instance.label,
                instanceType = instance.type,
                movie = it.movie?.withLocalImages(instance),
            )
        }
    }

    override suspend fun getHistory(
        page: Int,
        pageSize: Int,
    ): NetworkResult<List<HistoryItem>> = get<RadarrHistoryResponse>(
        "history",
        mapOf<String, Any>(
            "page" to page,
            "pageSize" to pageSize,
            "includeMovie" to true,
        ),
    ).map { response ->
        response.records.map {
            it.copy(
                instanceId = instance.id,
                instanceName = instance.label,
                instanceType = instance.type,
                movie = it.movie?.withLocalImages(instance),
            )
        }
    }

    override suspend fun performAutomaticSearch(id: Long): NetworkResult<CommandResponse> = post("command", CommandPayload.Movie(listOf(id)))

    override suspend fun getCalendar(
        start: LocalDate,
        end: LocalDate,
    ): NetworkResult<List<ArrMovie>> = get<List<ArrMovie>>(
        "calendar",
        mapOf(
            "start" to start.toString(),
            "end" to end.toString(),
            "unmonitored" to true,
            "includeMoveiFile" to true,
        ),
    ).map { it.map { movie -> movie.copy(instanceId = instance.id) } }

    suspend fun getMovieExtraFile(id: Long): NetworkResult<List<ExtraFile>> = get("extrafile", mapOf("movieId" to id))

    suspend fun getCredits(movieId: Long): NetworkResult<List<RadarrCredit>> = get<List<RadarrCredit>>(
        "credit",
        mapOf("movieId" to movieId),
    ).map { list -> list.map { it.withLocalImages(instance) } }

    suspend fun deleteMovieFile(id: Long): NetworkResult<Unit> = delete("movieFile/$id")

    override suspend fun getWantedMissing(
        page: Int,
        pageSize: Int,
    ): NetworkResult<WantedPage> = get<RadarrWantedPage>(
        "wanted/missing",
        mapOf(
            "page" to page,
            "pageSize" to pageSize,
        ),
    ).map { pageRes ->
        WantedPage(
            page = pageRes.page,
            pageSize = pageRes.pageSize,
            totalRecords = pageRes.totalRecords,
            records = pageRes.records.map { movie ->
                movie.withLocalImages(instance).copy(instanceId = instance.id)
            },
        )
    }

    override suspend fun getWantedCutoff(
        page: Int,
        pageSize: Int,
    ): NetworkResult<WantedPage> = get<RadarrWantedPage>(
        "wanted/cutoff",
        mapOf(
            "page" to page,
            "pageSize" to pageSize,
        ),
    ).map { pageRes ->
        WantedPage(
            page = pageRes.page,
            pageSize = pageRes.pageSize,
            totalRecords = pageRes.totalRecords,
            records = pageRes.records.map { movie ->
                movie.withLocalImages(instance).copy(instanceId = instance.id)
            },
        )
    }
}
