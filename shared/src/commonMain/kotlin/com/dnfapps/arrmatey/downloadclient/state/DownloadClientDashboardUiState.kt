package com.dnfapps.arrmatey.downloadclient.state

import com.dnfapps.arrmatey.arr.state.HttpErrorType
import com.dnfapps.arrmatey.downloadclient.model.DownloadClientSystemOverview
import com.dnfapps.arrmatey.downloadclient.model.DownloadGroupByMode
import com.dnfapps.arrmatey.downloadclient.model.DownloadItem
import com.dnfapps.arrmatey.downloadclient.model.DownloadLayoutMode
import com.dnfapps.arrmatey.downloadclient.model.DownloadSort

sealed interface DownloadClientDashboardUiState {
    object Initial : DownloadClientDashboardUiState

    object Loading : DownloadClientDashboardUiState

    data class Error(
        val type: HttpErrorType,
        val message: String?,
    ) : DownloadClientDashboardUiState

    data class Success(
        val overview: DownloadClientSystemOverview,
        val downloads: List<DownloadItem> = emptyList(),
        val sort: DownloadSort = DownloadSort.NAME,
        val isReverseSort: Boolean = false,
        val layoutMode: DownloadLayoutMode = DownloadLayoutMode.STANDARD,
        val groupByMode: DownloadGroupByMode = DownloadGroupByMode.NONE,
        val speedHistory: Map<String, List<Pair<Long, Long>>> = emptyMap(),
        val isRefreshing: Boolean = false,
    ) : DownloadClientDashboardUiState
}
