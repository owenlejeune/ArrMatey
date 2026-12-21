package com.dnfapps.arrmatey.downloadclient.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dnfapps.arrmatey.compose.utils.SortBy
import com.dnfapps.arrmatey.compose.utils.SortOrder
import com.dnfapps.arrmatey.downloadclient.model.DownloadGroupByMode
import com.dnfapps.arrmatey.downloadclient.model.DownloadItem
import com.dnfapps.arrmatey.downloadclient.model.DownloadItemStatus
import com.dnfapps.arrmatey.downloadclient.model.DownloadLayoutMode
import com.dnfapps.arrmatey.downloadclient.model.DownloadQueueAction
import com.dnfapps.arrmatey.downloadclient.repository.DownloadClientRepository
import com.dnfapps.arrmatey.downloadclient.service.DownloadQueueService
import com.dnfapps.arrmatey.downloadclient.state.DownloadClientCommandState
import com.dnfapps.arrmatey.downloadclient.state.DownloadQueueBundle
import com.dnfapps.arrmatey.downloadclient.state.DownloadQueueFilterState
import com.dnfapps.arrmatey.downloadclient.state.DownloadQueueSortState
import com.dnfapps.arrmatey.downloadclient.usecase.AddDownloadUseCase
import com.dnfapps.arrmatey.downloadclient.usecase.DeleteDownloadUseCase
import com.dnfapps.arrmatey.downloadclient.usecase.ForceStartDownloadUseCase
import com.dnfapps.arrmatey.downloadclient.usecase.PauseDownloadUseCase
import com.dnfapps.arrmatey.downloadclient.usecase.ReannounceDownloadUseCase
import com.dnfapps.arrmatey.downloadclient.usecase.RecheckDownloadUseCase
import com.dnfapps.arrmatey.downloadclient.usecase.ResumeDownloadUseCase
import com.dnfapps.arrmatey.downloadclient.usecase.SetDownloadQueuePriorityUseCase
import com.dnfapps.arrmatey.downloadclient.usecase.UpdateDownloadClientPreferencesUseCase
import com.dnfapps.arrmatey.extensions.orderedSortedWith
import com.dnfapps.arrmatey.instances.usecase.ObserveDownloadClientPreferencesUseCase
import com.dnfapps.arrmatey.model.OperationStatus
import com.dnfapps.arrmatey.shared.MR
import com.dnfapps.arrmatey.shared.active
import com.dnfapps.arrmatey.shared.download_item_no_longer_available
import com.dnfapps.arrmatey.shared.inactive
import com.dnfapps.arrmatey.shared.no_items_available_for_action
import com.dnfapps.arrmatey.shared.no_tracker
import com.dnfapps.arrmatey.shared.operation_failed
import com.dnfapps.arrmatey.shared.uncategorized
import com.dnfapps.arrmatey.utils.MultiSelectState
import dev.icerock.moko.resources.StringResource
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DownloadQueueViewModel(
    private val downloadQueueRepository: DownloadClientRepository,
    private val downloadQueueService: DownloadQueueService,
    private val pauseDownloadUseCase: PauseDownloadUseCase,
    private val resumeDownloadUseCase: ResumeDownloadUseCase,
    private val forceStartDownloadUseCase: ForceStartDownloadUseCase,
    private val recheckDownloadUseCase: RecheckDownloadUseCase,
    private val reannounceDownloadUseCase: ReannounceDownloadUseCase,
    private val setDownloadQueuePriorityUseCase: SetDownloadQueuePriorityUseCase,
    private val addDownloadUseCase: AddDownloadUseCase,
    private val deleteDownloadUseCase: DeleteDownloadUseCase,
    private val updateDownloadClientPreferencesUseCase: UpdateDownloadClientPreferencesUseCase,
    observeDownloadClientPreferencesUseCase: ObserveDownloadClientPreferencesUseCase,
) : ViewModel() {
    private val _filterState = MutableStateFlow(DownloadQueueFilterState())
    val filterState: StateFlow<DownloadQueueFilterState> = _filterState.asStateFlow()

    val sortState: StateFlow<DownloadQueueSortState> =
        observeDownloadClientPreferencesUseCase()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = DownloadQueueSortState(),
            )

    val downloadQueueState: StateFlow<DownloadQueueBundle> =
        combine(
            downloadQueueService.allTransfers,
            _filterState,
            sortState,
        ) { queueState, filters, sorting ->
            val filtered =
                queueState.queueItems.filter { item ->
                    val matchesQuery = filters.query.isBlank() || item.name.contains(filters.query, ignoreCase = true)
                    val matchesClient = filters.clientIds.contains(item.client.id)

                    val matchesStatus =
                        if (filters.selectedStatuses.isEmpty()) {
                            true
                        } else {
                            val contains = filters.selectedStatuses.contains(item.status)
                            if (filters.excludeStatuses) !contains else contains
                        }

                    val matchesTags =
                        if (filters.selectedTags.isEmpty()) {
                            true
                        } else {
                            val contains = item.tags.any { filters.selectedTags.contains(it) }
                            if (filters.excludeTags) !contains else contains
                        }

                    val matchesActive = !filters.activeOnly || (item.downloadSpeed > 0 || item.uploadSpeed > 0)
                    val matchesCompleted = !filters.completedOnly || item.progress >= 1.0

                    matchesQuery && matchesClient && matchesStatus && matchesTags && matchesActive && matchesCompleted
                }
            val sorted = applySorting(sorting, filtered)
            queueState.copy(queueItems = sorted)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = DownloadQueueBundle(),
        )

    val selectionState = MultiSelectState<String>()

    val selectedItem: StateFlow<DownloadItem?> =
        combine(
            selectionState.selectedItems,
            downloadQueueState,
        ) { selectedIds, state ->
            if (selectedIds.size == 1) {
                state.queueItems.find { it.id == selectedIds.first() }
            } else {
                null
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null,
        )

    val canForceStartSelected: StateFlow<Boolean> =
        combine(
            selectionState.selectedItems,
            downloadQueueState,
        ) { selectedIds, state ->
            selectedIds.isNotEmpty() &&
                state.queueItems.any {
                    selectedIds.contains(it.id) && it.client.type.supportsForceStart
                }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = false,
        )

    val canRecheckSelected: StateFlow<Boolean> =
        combine(
            selectionState.selectedItems,
            downloadQueueState,
        ) { selectedIds, state ->
            selectedIds.isNotEmpty() &&
                state.queueItems.any {
                    selectedIds.contains(it.id) && it.client.type.supportsRecheck
                }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = false,
        )

    val canReannounceSelected: StateFlow<Boolean> =
        combine(
            selectionState.selectedItems,
            downloadQueueState,
        ) { selectedIds, state ->
            selectedIds.isNotEmpty() &&
                state.queueItems.any {
                    selectedIds.contains(it.id) && it.client.type.supportsReannounce
                }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = false,
        )

    private val _commandState = MutableStateFlow<DownloadClientCommandState>(DownloadClientCommandState.Initial)
    val commandState: StateFlow<DownloadClientCommandState> = _commandState.asStateFlow()

    val layoutMode: StateFlow<DownloadLayoutMode> =
        sortState
            .map { it.layoutMode }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = DownloadLayoutMode.STANDARD,
            )

    val groupByMode: StateFlow<DownloadGroupByMode> =
        sortState
            .map { it.groupByMode }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = DownloadGroupByMode.NONE,
            )

    val groupedQueueItems: StateFlow<List<DownloadItemGroup>> =
        combine(
            downloadQueueState,
            groupByMode,
        ) { queueBundle, mode ->
            applyGrouping(mode, queueBundle.queueItems)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )

    private val _selectedItemForDetails = MutableStateFlow<DownloadItem?>(null)
    val selectedItemForDetails: StateFlow<DownloadItem?> = _selectedItemForDetails.asStateFlow()

    private val speedHistoryMap = mutableMapOf<String, MutableList<Pair<Long, Long>>>()
    private val _speedHistory = MutableStateFlow<Map<String, List<Pair<Long, Long>>>>(emptyMap())
    val speedHistory: StateFlow<Map<String, List<Pair<Long, Long>>>> = _speedHistory.asStateFlow()

    fun setLayoutMode(mode: DownloadLayoutMode) {
        safeSavePreference { it.copy(layoutMode = mode) }
    }

    fun setGroupByMode(mode: DownloadGroupByMode) {
        safeSavePreference { it.copy(groupByMode = mode) }
    }

    fun selectItemForDetails(item: DownloadItem?) {
        _selectedItemForDetails.value = item
    }

    private val _isRefreshing = MutableStateFlow(true)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    val isPolling: StateFlow<Boolean> = downloadQueueService.isPolling
    val hasLoaded: StateFlow<Boolean> = downloadQueueService.hasLoaded

    val errorMessage: StateFlow<String?> =
        combine(
            downloadQueueService.allTransfers,
            _filterState,
            downloadQueueRepository.observeAllDownloadClients(),
        ) { bundle, filters, allClients ->
            if (bundle.clientErrors.isEmpty()) return@combine null

            val selectedClientIds = filters.clientIds
            val errorsInSelected = bundle.clientErrors.filterKeys { it in selectedClientIds }

            when {
                allClients.size == 1 -> bundle.clientErrors.values.firstOrNull()
                selectedClientIds.size == 1 && errorsInSelected.isNotEmpty() -> errorsInSelected.values.first()
                else -> null
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null,
        )

    init {
        downloadQueueService.allTransfers
            .onEach { bundle ->
                bundle.queueItems.forEach { item ->
                    val history = speedHistoryMap.getOrPut(item.id) { mutableListOf() }
                    history.add(Pair(item.downloadSpeed, item.uploadSpeed))
                    if (history.size > 30) {
                        history.removeAt(0)
                    }
                }
                _speedHistory.value = speedHistoryMap.mapValues { it.value.toList() }
            }
            .launchIn(viewModelScope)

        viewModelScope.launch {
            _isRefreshing.value = true
            downloadQueueService.manualRefresh()

            val clients = downloadQueueRepository.getAllDownloadClients()
            _filterState.update { it.copy(clientIds = clients.map { it.id }) }
            _isRefreshing.value = false
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _isRefreshing.value = true
            downloadQueueService.manualRefresh()
            _isRefreshing.value = false
        }
    }

    fun pauseDownload(id: String) {
        runSingleItemOp(id) { clientId ->
            pauseDownloadUseCase(clientId, listOf(id))
        }
    }

    fun resumeDownload(id: String) {
        runSingleItemOp(id) { clientId ->
            resumeDownloadUseCase(clientId, listOf(id))
        }
    }

    fun forceStartDownload(id: String) {
        runSingleItemOp(id) { clientId ->
            forceStartDownloadUseCase(clientId, listOf(id))
        }
    }

    fun recheckDownload(id: String) {
        runSingleItemOp(id) { clientId ->
            recheckDownloadUseCase(clientId, listOf(id))
        }
    }

    fun reannounceDownload(id: String) {
        runSingleItemOp(id) { clientId ->
            reannounceDownloadUseCase(clientId, listOf(id))
        }
    }

    fun setQueuePriority(id: String, action: DownloadQueueAction) {
        runSingleItemOp(id) { clientId ->
            setDownloadQueuePriorityUseCase(clientId, listOf(id), action)
        }
    }

    fun addDownload(
        clientId: Long,
        urlOrMagnet: String? = null,
        fileBytes: ByteArray? = null,
        fileName: String? = null,
        category: String? = null,
        savePath: String? = null,
        paused: Boolean = false,
    ) {
        viewModelScope.launch {
            addDownloadUseCase(
                clientId = clientId,
                urlOrMagnet = urlOrMagnet,
                fileBytes = fileBytes,
                fileName = fileName,
                category = category,
                savePath = savePath,
                paused = paused,
            ).collect { state ->
                _commandState.value = state.toCommandState()
                if (state is OperationStatus.Success) downloadQueueService.manualRefresh()
            }
        }
    }

    fun deleteDownload(
        id: String,
        deleteFiles: Boolean,
    ) {
        runSingleItemOp(id) { clientId ->
            deleteDownloadUseCase(clientId, listOf(id), deleteFiles)
        }
    }

    private fun runSingleItemOp(
        id: String,
        op: (clientId: Long) -> Flow<OperationStatus>,
    ) {
        viewModelScope.launch {
            val clientId =
                downloadQueueState.value.queueItems
                    .firstOrNull { it.id == id }
                    ?.client
                    ?.id
            if (clientId == null) {
                _commandState.value =
                    DownloadClientCommandState.Error(
                        messageResource = MR.strings.download_item_no_longer_available,
                    )
                return@launch
            }
            op(clientId).collect { state ->
                _commandState.value = state.toCommandState()
                if (state is OperationStatus.Success) downloadQueueService.manualRefresh()
            }
        }
    }

    fun resetCommandState() {
        _commandState.value = DownloadClientCommandState.Initial
    }

    fun toggleItemSelection(id: String) {
        selectionState.toggle(id)
    }

    fun selectAllItems() {
        val items = downloadQueueState.value.queueItems.map { it.id }
        selectionState.selectAll(items)
    }

    fun clearSelection() {
        selectionState.clearSelection()
    }

    fun enterSelectionMode() {
        selectionState.enterSelectionMode()
    }

    fun exitSelectionMode() {
        selectionState.exitSelectionMode()
    }

    fun areAllItemsSelected(): Boolean {
        val items = downloadQueueState.value.queueItems.map { it.id }
        val selected = selectionState.selectedItems.value
        return items.isNotEmpty() && items.all { selected.contains(it) }
    }

    fun pauseSelected() {
        runBulkOp { clientId, ids -> pauseDownloadUseCase(clientId, ids) }
    }

    fun resumeSelected() {
        runBulkOp { clientId, ids -> resumeDownloadUseCase(clientId, ids) }
    }

    fun forceStartSelected() {
        runBulkOp(
            itemFilter = { it.client.type.supportsForceStart },
        ) { clientId, ids ->
            forceStartDownloadUseCase(clientId, ids)
        }
    }

    fun recheckSelected() {
        runBulkOp(
            itemFilter = { it.client.type.supportsRecheck },
        ) { clientId, ids ->
            recheckDownloadUseCase(clientId, ids)
        }
    }

    fun reannounceSelected() {
        runBulkOp(
            itemFilter = { it.client.type.supportsReannounce },
        ) { clientId, ids ->
            reannounceDownloadUseCase(clientId, ids)
        }
    }

    fun setSelectedQueuePriority(action: DownloadQueueAction) {
        runBulkOp(
            itemFilter = { it.client.type.supportsQueuePriority },
        ) { clientId, ids ->
            setDownloadQueuePriorityUseCase(clientId, ids, action)
        }
    }

    fun deleteSelected(deleteFiles: Boolean) {
        runBulkOp { clientId, ids -> deleteDownloadUseCase(clientId, ids, deleteFiles) }
    }

    private fun runBulkOp(
        itemFilter: (DownloadItem) -> Boolean = { true },
        op: (clientId: Long, ids: List<String>) -> Flow<OperationStatus>,
    ) {
        viewModelScope.launch {
            val selectedIds = selectionState.selectedItems.value
            if (selectedIds.isEmpty()) return@launch

            val itemsById = downloadQueueState.value.queueItems.associateBy { it.id }
            val idsByClient =
                selectedIds
                    .mapNotNull { id ->
                        itemsById[id]?.takeIf(itemFilter)?.let { it.client.id to id }
                    }
                    .groupBy({ it.first }, { it.second })

            if (idsByClient.isEmpty()) {
                _commandState.value =
                    DownloadClientCommandState.Error(
                        messageResource = MR.strings.no_items_available_for_action,
                    )
                exitSelectionMode()
                return@launch
            }

            _commandState.value = DownloadClientCommandState.Loading

            val results =
                idsByClient.entries
                    .map { (clientId, ids) -> async { op(clientId, ids).last() } }
                    .awaitAll()

            val errors = results.filterIsInstance<OperationStatus.Error>()
            val anySuccess = results.any { it is OperationStatus.Success }

            _commandState.value =
                when {
                    errors.isEmpty() -> DownloadClientCommandState.Success
                    anySuccess ->
                        DownloadClientCommandState.Error(
                            message =
                            "Partial failure on ${errors.size} of ${results.size} clients: " +
                                errors.mapNotNull { it.message }.joinToString("; "),
                        )
                    else ->
                        DownloadClientCommandState.Error(
                            code = errors.first().code,
                            message =
                            errors
                                .mapNotNull { it.message }
                                .joinToString("; ")
                                .ifBlank { null },
                            messageResource = if (errors.any { !it.message.isNullOrBlank() }) null else MR.strings.operation_failed,
                            cause = errors.first().cause,
                        )
                }

            if (anySuccess) downloadQueueService.manualRefresh()
            exitSelectionMode()
        }
    }

    fun updateSearchQuery(query: String) {
        _filterState.update { it.copy(query = query) }
    }

    fun toggleClientIdFilter(id: Long) {
        viewModelScope.launch {
            val clients = downloadQueueRepository.getAllDownloadClients()
            if (clients.size <= 1) return@launch
            _filterState.update { state ->
                val current = state.clientIds.toMutableList()
                if (current.contains(id)) {
                    current.remove(id)
                } else {
                    current.add(id)
                }
                state.copy(clientIds = current)
            }
        }
    }

    fun toggleStatusFilter(status: DownloadItemStatus) {
        _filterState.update { state ->
            val current = state.selectedStatuses.toMutableSet()
            if (current.contains(status)) {
                current.remove(status)
            } else {
                current.add(status)
            }
            state.copy(selectedStatuses = current)
        }
    }

    fun toggleTagFilter(tag: String) {
        _filterState.update { state ->
            val current = state.selectedTags.toMutableSet()
            if (current.contains(tag)) {
                current.remove(tag)
            } else {
                current.add(tag)
            }
            state.copy(selectedTags = current)
        }
    }

    fun updateActiveOnly(activeOnly: Boolean) {
        _filterState.update { it.copy(activeOnly = activeOnly) }
    }

    fun updateCompletedOnly(completedOnly: Boolean) {
        _filterState.update { it.copy(completedOnly = completedOnly) }
    }

    fun updateExcludeTags(exclude: Boolean) {
        _filterState.update { it.copy(excludeTags = exclude) }
    }

    fun updateExcludeStatuses(exclude: Boolean) {
        _filterState.update { it.copy(excludeStatuses = exclude) }
    }

    fun clearFilters() {
        viewModelScope.launch {
            val clients = downloadQueueRepository.getAllDownloadClients()
            _filterState.value = DownloadQueueFilterState(clientIds = clients.map { it.id })
        }
    }

    fun updateSortBy(sortBy: SortBy) {
        safeSavePreference {
            it.copy(sortBy = sortBy)
        }
    }

    fun updateSortOrder(sortOrder: SortOrder) {
        safeSavePreference {
            it.copy(sortOrder = sortOrder)
        }
    }

    private fun applySorting(
        sortState: DownloadQueueSortState,
        items: List<DownloadItem>,
    ): List<DownloadItem> {
        val comparator: Comparator<DownloadItem> =
            when (sortState.sortBy) {
                SortBy.Title -> compareBy { it.name }
                SortBy.Added -> compareBy { it.addedOn }
                SortBy.Size -> compareBy { it.size }
                SortBy.Progress -> compareBy { it.progress }
                SortBy.DownloadSpeed -> compareBy { it.downloadSpeed }
                SortBy.UploadSpeed -> compareBy { it.uploadSpeed }
                SortBy.Eta -> compareBy { it.eta }
                SortBy.SessionUploaded -> compareBy { it.uploadedSession ?: 0L }
                SortBy.SessionDownloaded -> compareBy { it.downloadedSession ?: 0L }
                else -> compareBy { it.name }
            }
        return items.orderedSortedWith(sortState.sortOrder, comparator)
    }

    private fun OperationStatus.toCommandState(): DownloadClientCommandState = when (this) {
        is OperationStatus.Idle -> DownloadClientCommandState.Initial
        is OperationStatus.InProgress -> DownloadClientCommandState.Loading
        is OperationStatus.Success -> DownloadClientCommandState.Success
        is OperationStatus.Error ->
            DownloadClientCommandState.Error(
                code = code,
                message = message,
                cause = cause,
            )
    }

    private fun applyGrouping(
        mode: DownloadGroupByMode,
        items: List<DownloadItem>,
    ): List<DownloadItemGroup> {
        if (items.isEmpty() || mode == DownloadGroupByMode.NONE) {
            return if (items.isEmpty()) emptyList() else listOf(DownloadItemGroup("all", null, null, items))
        }
        return when (mode) {
            DownloadGroupByMode.NONE -> listOf(DownloadItemGroup("all", null, null, items))
            DownloadGroupByMode.CATEGORY -> {
                items
                    .groupBy { it.category.ifBlank { "" } }
                    .entries
                    .sortedWith(compareBy<Map.Entry<String, List<DownloadItem>>> { it.key.isEmpty() }.thenBy { it.key })
                    .map { (cat, groupItems) ->
                        DownloadItemGroup(
                            key = "cat:$cat",
                            label = cat.ifEmpty { null },
                            labelResource = if (cat.isEmpty()) MR.strings.uncategorized else null,
                            items = groupItems,
                        )
                    }
            }
            DownloadGroupByMode.STATUS -> {
                items
                    .groupBy { it.status }
                    .entries
                    .sortedBy { it.key.ordinal }
                    .map { (status, groupItems) ->
                        DownloadItemGroup(
                            key = "status:${status.name}",
                            label = null,
                            labelResource = status.resource,
                            items = groupItems,
                        )
                    }
            }
            DownloadGroupByMode.TRACKER -> {
                items
                    .groupBy { it.tracker?.takeIf { t -> t.isNotBlank() } ?: "" }
                    .entries
                    .sortedWith(compareBy<Map.Entry<String, List<DownloadItem>>> { it.key.isEmpty() }.thenBy { it.key })
                    .map { (tracker, groupItems) ->
                        DownloadItemGroup(
                            key = "tracker:$tracker",
                            label = tracker.ifEmpty { null },
                            labelResource = if (tracker.isEmpty()) MR.strings.no_tracker else null,
                            items = groupItems,
                        )
                    }
            }
            DownloadGroupByMode.SESSION_ACTIVITY -> {
                val (activeItems, inactiveItems) = items.partition { item ->
                    item.downloadSpeed > 0L ||
                        item.uploadSpeed > 0L ||
                        (item.downloadedSession ?: 0L) > 0L ||
                        (item.uploadedSession ?: 0L) > 0L
                }
                buildList {
                    if (activeItems.isNotEmpty()) {
                        add(DownloadItemGroup("activity:active", null, MR.strings.active, activeItems))
                    }
                    if (inactiveItems.isNotEmpty()) {
                        add(DownloadItemGroup("activity:inactive", null, MR.strings.inactive, inactiveItems))
                    }
                }
            }
        }
    }

    private fun safeSavePreference(transform: (DownloadQueueSortState) -> DownloadQueueSortState) {
        viewModelScope.launch {
            val updated = transform(sortState.value)
            updateDownloadClientPreferencesUseCase(updated)
        }
    }
}

data class DownloadItemGroup(
    val key: String,
    val label: String?,
    val labelResource: StringResource?,
    val items: List<DownloadItem>,
)
