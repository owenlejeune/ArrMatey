package com.dnfapps.arrmatey.downloadclient.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dnfapps.arrmatey.downloadclient.model.DownloadDetailsTab
import com.dnfapps.arrmatey.downloadclient.model.DownloadFile
import com.dnfapps.arrmatey.downloadclient.model.DownloadItem
import com.dnfapps.arrmatey.downloadclient.model.DownloadItemDetails
import com.dnfapps.arrmatey.downloadclient.model.DownloadPeer
import com.dnfapps.arrmatey.downloadclient.model.DownloadTracker
import com.dnfapps.arrmatey.downloadclient.repository.DownloadClientManager
import com.dnfapps.networking.NetworkResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface DownloadDetailsUiState {
    object Loading : DownloadDetailsUiState
    data class Success(
        val item: DownloadItem,
        val details: DownloadItemDetails? = null,
        val files: List<DownloadFile> = emptyList(),
        val trackers: List<DownloadTracker> = emptyList(),
        val peers: List<DownloadPeer> = emptyList(),
        val activeTab: DownloadDetailsTab = DownloadDetailsTab.OVERVIEW,
        val isLoadingDetails: Boolean = false,
    ) : DownloadDetailsUiState
    data class Error(val message: String) : DownloadDetailsUiState
}

class DownloadDetailsViewModel(
    private val item: DownloadItem,
    private val downloadClientManager: DownloadClientManager,
) : ViewModel() {
    private val _uiState = MutableStateFlow<DownloadDetailsUiState>(
        DownloadDetailsUiState.Success(item = item, isLoadingDetails = true),
    )
    val uiState: StateFlow<DownloadDetailsUiState> = _uiState.asStateFlow()

    init {
        loadDetails()
    }

    fun selectTab(tab: DownloadDetailsTab) {
        val current = _uiState.value
        if (current is DownloadDetailsUiState.Success) {
            _uiState.value = current.copy(activeTab = tab)
        }
    }

    fun loadDetails() {
        viewModelScope.launch {
            val current = _uiState.value as? DownloadDetailsUiState.Success ?: DownloadDetailsUiState.Success(item = item)
            _uiState.value = current.copy(isLoadingDetails = true)

            val api = downloadClientManager.getOrCreateApi(item.client.id)
            if (api == null) {
                _uiState.value = current.copy(isLoadingDetails = false)
                return@launch
            }

            val detailsResult = api.getDownloadDetails(item.id)
            val filesResult = api.getDownloadFiles(item.id)
            val trackersResult = api.getDownloadTrackers(item.id)
            val peersResult = api.getDownloadPeers(item.id)

            val updated = _uiState.value as? DownloadDetailsUiState.Success ?: DownloadDetailsUiState.Success(item = item)
            _uiState.value = updated.copy(
                details = (detailsResult as? NetworkResult.Success)?.data,
                files = (filesResult as? NetworkResult.Success)?.data ?: emptyList(),
                trackers = (trackersResult as? NetworkResult.Success)?.data ?: emptyList(),
                peers = (peersResult as? NetworkResult.Success)?.data ?: emptyList(),
                isLoadingDetails = false,
            )
        }
    }
}
