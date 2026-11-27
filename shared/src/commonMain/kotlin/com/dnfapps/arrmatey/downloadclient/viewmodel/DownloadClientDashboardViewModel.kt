package com.dnfapps.arrmatey.downloadclient.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dnfapps.arrmatey.arr.state.HttpErrorType
import com.dnfapps.arrmatey.arr.state.toHttpError
import com.dnfapps.arrmatey.downloadclient.api.DownloadClientApi
import com.dnfapps.arrmatey.downloadclient.model.DownloadClient
import com.dnfapps.arrmatey.downloadclient.model.DownloadGroupByMode
import com.dnfapps.arrmatey.downloadclient.model.DownloadItem
import com.dnfapps.arrmatey.downloadclient.model.DownloadLayoutMode
import com.dnfapps.arrmatey.downloadclient.model.DownloadSort
import com.dnfapps.arrmatey.downloadclient.repository.DownloadClientManager
import com.dnfapps.arrmatey.downloadclient.state.DownloadClientDashboardUiState
import com.dnfapps.networking.NetworkResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class DownloadClientDashboardViewModel(
    private val clientId: Long,
    private val downloadClientManager: DownloadClientManager,
) : ViewModel() {
    private val _state = MutableStateFlow<DownloadClientDashboardUiState>(DownloadClientDashboardUiState.Initial)
    val state: StateFlow<DownloadClientDashboardUiState> = _state.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _client = MutableStateFlow<DownloadClient?>(null)
    val client: StateFlow<DownloadClient?> = _client.asStateFlow()

    private var api: DownloadClientApi? = null

    private var currentSort = DownloadSort.NAME
    private var isReverseSort = false
    private var currentLayoutMode = DownloadLayoutMode.STANDARD
    private var currentGroupByMode = DownloadGroupByMode.NONE
    private val speedHistoryMap = mutableMapOf<String, MutableList<Pair<Long, Long>>>()

    init {
        loadClientAndObserve()
    }

    private fun loadClientAndObserve() {
        viewModelScope.launch {
            _state.value = DownloadClientDashboardUiState.Loading
            val client = downloadClientManager.getDownloadClientById(clientId)
            if (client == null) {
                _state.value = DownloadClientDashboardUiState.Error(
                    type = HttpErrorType.Unexpected,
                    message = "Download client not found",
                )
                return@launch
            }
            _client.value = client
            api = downloadClientManager.getOrCreateApi(clientId)
            refresh()
        }
    }

    fun setSort(sort: DownloadSort) {
        if (currentSort == sort) {
            isReverseSort = !isReverseSort
        } else {
            currentSort = sort
            isReverseSort = false
        }
        updateStateDownloads()
    }

    private fun updateStateDownloads() {
        val currentState = _state.value
        if (currentState is DownloadClientDashboardUiState.Success) {
            val sorted = sortDownloads(currentState.downloads, currentSort, isReverseSort)
            _state.value = currentState.copy(
                downloads = sorted,
                sort = currentSort,
                isReverseSort = isReverseSort,
                layoutMode = currentLayoutMode,
                groupByMode = currentGroupByMode,
                speedHistory = speedHistoryMap.mapValues { it.value.toList() },
            )
        }
    }

    fun refresh() {
        if (_isRefreshing.value) return

        viewModelScope.launch {
            _isRefreshing.value = true
            val currentApi = api ?: downloadClientManager.getOrCreateApi(clientId)
            if (currentApi == null) {
                _state.value = DownloadClientDashboardUiState.Error(
                    type = HttpErrorType.Unexpected,
                    message = "Could not initialize download client API",
                )
                _isRefreshing.value = false
                return@launch
            }
            api = currentApi

            val overviewResult = currentApi.getSystemOverview()
            val downloadsResult = currentApi.getDownloads()

            if (overviewResult is NetworkResult.Success) {
                val rawDownloads = (downloadsResult as? NetworkResult.Success)?.data ?: emptyList()

                rawDownloads.forEach { item ->
                    val history = speedHistoryMap.getOrPut(item.id) { mutableListOf() }
                    history.add(Pair(item.downloadSpeed, item.uploadSpeed))
                    if (history.size > 30) {
                        history.removeAt(0)
                    }
                }

                val sortedDownloads = sortDownloads(rawDownloads, currentSort, isReverseSort)

                _state.value = DownloadClientDashboardUiState.Success(
                    overview = overviewResult.data,
                    downloads = sortedDownloads,
                    sort = currentSort,
                    isReverseSort = isReverseSort,
                    layoutMode = currentLayoutMode,
                    groupByMode = currentGroupByMode,
                    speedHistory = speedHistoryMap.mapValues { it.value.toList() },
                    isRefreshing = false,
                )
            } else if (overviewResult is NetworkResult.Error) {
                if (_state.value !is DownloadClientDashboardUiState.Success) {
                    _state.value = DownloadClientDashboardUiState.Error(
                        type = overviewResult.errorType.toHttpError(),
                        message = overviewResult.message,
                    )
                }
            }
            _isRefreshing.value = false
        }
    }

    private fun sortDownloads(
        downloads: List<DownloadItem>,
        sort: DownloadSort,
        reverse: Boolean,
    ): List<DownloadItem> {
        val comparator: Comparator<DownloadItem> = when (sort) {
            DownloadSort.NAME -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.name }
            DownloadSort.STATUS -> compareBy { it.status.ordinal }
            DownloadSort.PROGRESS -> compareBy { it.progress }
            DownloadSort.DOWNLOAD_SPEED -> compareBy { it.downloadSpeed }
            DownloadSort.UPLOAD_SPEED -> compareBy { it.uploadSpeed }
            DownloadSort.SIZE -> compareBy { it.size }
            DownloadSort.ETA -> compareBy { it.eta }
            DownloadSort.ADDED_DATE -> compareBy { it.addedOn }
            DownloadSort.RATIO -> compareBy { it.ratio ?: 0.0 }
            DownloadSort.SESSION_UPLOADED -> compareBy { it.uploadedSession ?: 0L }
            DownloadSort.SESSION_DOWNLOADED -> compareBy { it.downloadedSession ?: 0L }
        }
        return if (reverse) downloads.sortedWith(comparator.reversed()) else downloads.sortedWith(comparator)
    }

    fun deleteClient() {
        viewModelScope.launch {
            _client.value?.let { client ->
                downloadClientManager.deleteClient(client)
            }
        }
    }
}
