package com.dnfapps.arrmatey.ui.tabs

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.window.core.layout.WindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dnfapps.arrmatey.compose.utils.SortBy
import com.dnfapps.arrmatey.datastore.PreferencesStore
import com.dnfapps.arrmatey.downloadclient.model.DownloadItem
import com.dnfapps.arrmatey.downloadclient.model.DownloadLayoutMode
import com.dnfapps.arrmatey.downloadclient.model.DownloadSort
import com.dnfapps.arrmatey.downloadclient.state.DownloadClientCommandState
import com.dnfapps.arrmatey.downloadclient.viewmodel.DownloadClientsViewModel
import com.dnfapps.arrmatey.downloadclient.viewmodel.DownloadQueueViewModel
import com.dnfapps.arrmatey.entensions.showErrorImmediately
import com.dnfapps.arrmatey.navigation.NavigationManager
import com.dnfapps.arrmatey.shared.MR
import com.dnfapps.arrmatey.shared.error
import com.dnfapps.arrmatey.shared.no_activity
import com.dnfapps.arrmatey.shared.retry
import com.dnfapps.arrmatey.shared.search_downloads
import com.dnfapps.arrmatey.ui.components.ArrAppBarWithSearch
import com.dnfapps.arrmatey.ui.components.ArrPullToRefreshBox
import com.dnfapps.arrmatey.ui.components.SelectionFloatingToolbar
import com.dnfapps.arrmatey.ui.components.downloads.CompactDownloadItem
import com.dnfapps.arrmatey.ui.components.downloads.DeleteDownloadDialog
import com.dnfapps.arrmatey.ui.components.downloads.DownloadDetailsContent
import com.dnfapps.arrmatey.ui.components.downloads.DownloadDetailsSheet
import com.dnfapps.arrmatey.ui.components.downloads.DownloadSelectionBottomBar
import com.dnfapps.arrmatey.ui.components.downloads.DownloadSelectionTopBar
import com.dnfapps.arrmatey.ui.components.downloads.DownloadTableView
import com.dnfapps.arrmatey.ui.components.downloads.DownloadTransferSpeedChips
import com.dnfapps.arrmatey.ui.components.downloads.GridDownloadItem
import com.dnfapps.arrmatey.ui.components.downloads.NoDownloadClientsView
import com.dnfapps.arrmatey.ui.components.downloads.TorrentActionsCard
import com.dnfapps.arrmatey.ui.components.navigation.BackButton
import com.dnfapps.arrmatey.ui.components.navigation.NavigationDrawerButton
import com.dnfapps.arrmatey.ui.menu.DownloadQueueFilterMenu
import com.dnfapps.arrmatey.utils.MokoStrings
import com.dnfapps.arrmatey.utils.effectiveBottomInset
import com.dnfapps.arrmatey.utils.mokoPlural
import com.dnfapps.arrmatey.utils.mokoString
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

import com.dnfapps.arrmatey.ui.helpers.FoldablePosture
import com.dnfapps.arrmatey.ui.helpers.LocalFoldablePosture
import com.dnfapps.arrmatey.ui.helpers.LocalIsInTwoPane
import com.dnfapps.arrmatey.ui.helpers.isMultiPaneSupported
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Surface
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import com.dnfapps.arrmatey.downloadclient.model.DownloadGroupByMode
import com.dnfapps.arrmatey.downloadclient.viewmodel.DownloadItemGroup

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DownloadsTab(
    wideRailIsVisible: Boolean,
    windowSizeClass: WindowSizeClass,
    onBack: (() -> Unit)? = null,
    viewModel: DownloadQueueViewModel = koinViewModel(),
    clientsViewModel: DownloadClientsViewModel = koinViewModel(),
    navigationManager: NavigationManager = koinInject(),
    preferencesStore: PreferencesStore = koinInject(),
    mokoStrings: MokoStrings = koinInject(),
) {
    val queueState by viewModel.downloadQueueState.collectAsStateWithLifecycle()
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()
    val commandState by viewModel.commandState.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val hasLoaded by viewModel.hasLoaded.collectAsStateWithLifecycle()
    val sortState by viewModel.sortState.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val swipeSensitivity by preferencesStore.swipeSensitivity.collectAsStateWithLifecycle(initialValue = 0.60f)
    val dualPanelSupport by preferencesStore.dualPanelSupport.collectAsStateWithLifecycle(initialValue = true)

    val isLargeScreen = windowSizeClass.isMultiPaneSupported
    val supportsDualPanel = (windowSizeClass.isMultiPaneSupported || LocalIsInTwoPane.current) && dualPanelSupport
    val foldablePosture = LocalFoldablePosture.current

    val layoutMode by viewModel.layoutMode.collectAsStateWithLifecycle()
    val effectiveLayoutMode = if (layoutMode.isLargeScreenOnly && !isLargeScreen) {
        DownloadLayoutMode.STANDARD
    } else {
        layoutMode
    }
    val groupByMode by viewModel.groupByMode.collectAsStateWithLifecycle()
    val groupedQueueItems by viewModel.groupedQueueItems.collectAsStateWithLifecycle()
    val selectedItemForDetails by viewModel.selectedItemForDetails.collectAsStateWithLifecycle()
    val speedHistory by viewModel.speedHistory.collectAsStateWithLifecycle()
    val downloadClientState by clientsViewModel.downloadClientsState.collectAsStateWithLifecycle()

    val isInSelectionMode by viewModel.selectionState.isInSelectionMode.collectAsStateWithLifecycle()
    val selectionCount by viewModel.selectionState.selectionCount.collectAsStateWithLifecycle()
    val selectedItems by viewModel.selectionState.selectedItems.collectAsStateWithLifecycle()
    val canForceStartSelected by viewModel.canForceStartSelected.collectAsStateWithLifecycle()

    var deleteTarget by remember { mutableStateOf<DownloadItem?>(null) }
    var bulkDeleteTarget by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val genericErrorMessage = mokoString(MR.strings.error)

    val textFieldState = rememberTextFieldState()

    val availableTags =
        remember(queueState.queueItems) {
            queueState.queueItems
                .flatMap { it.tags }
                .distinct()
                .sorted()
        }

    LaunchedEffect(textFieldState.text) {
        viewModel.updateSearchQuery(textFieldState.text.toString())
    }

    LaunchedEffect(commandState) {
        when (val state = commandState) {
            is DownloadClientCommandState.Success -> {
                deleteTarget = null
                bulkDeleteTarget = false
                viewModel.resetCommandState()
            }

            is DownloadClientCommandState.Error -> {
                deleteTarget = null
                bulkDeleteTarget = false
                snackbarHostState.showErrorImmediately(
                    message = state.messageResource?.let { mokoStrings.getString(it) } ?: state.message ?: genericErrorMessage,
                )
                viewModel.resetCommandState()
            }

            else -> {}
        }
    }

    val listState = rememberLazyListState()

    BackHandler(enabled = isInSelectionMode) {
        viewModel.exitSelectionMode()
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (isInSelectionMode) {
                DownloadSelectionTopBar(
                    count = selectionCount,
                    onClose = { viewModel.exitSelectionMode() },
                    onSelectAll = {
                        if (viewModel.areAllItemsSelected()) {
                            viewModel.clearSelection()
                        } else {
                            viewModel.selectAllItems()
                        }
                    },
                    isAllSelected = viewModel.areAllItemsSelected(),
                )
            } else {
                val count = queueState.queueItems.size
                val placeholderLabel = mokoPlural(MR.plurals.search_downloads, count)

                ArrAppBarWithSearch(
                    textFieldState = textFieldState,
                    searchPlaceholder = placeholderLabel,
                    navigationIcon = {
                        if (onBack != null) {
                            BackButton(onClick = onBack)
                        } else if (!wideRailIsVisible) {
                            NavigationDrawerButton()
                        }
                    },
                    actions = {
                        DownloadQueueFilterMenu(
                            filterState = filterState,
                            sortBy = sortState.sortBy,
                            onSortByChanged = { viewModel.updateSortBy(it) },
                            sortOrder = sortState.sortOrder,
                            onSortOrderChanged = { viewModel.updateSortOrder(it) },
                            availableTags = availableTags,
                            onToggleStatus = viewModel::toggleStatusFilter,
                            onToggleTag = viewModel::toggleTagFilter,
                            onUpdateActiveOnly = viewModel::updateActiveOnly,
                            onUpdateCompletedOnly = viewModel::updateCompletedOnly,
                            onUpdateExcludeStatuses = viewModel::updateExcludeStatuses,
                            onUpdateExcludeTags = viewModel::updateExcludeTags,
                            onClearFilters = viewModel::clearFilters,
                            layoutMode = effectiveLayoutMode,
                            onLayoutModeChanged = viewModel::setLayoutMode,
                            groupByMode = groupByMode,
                            onGroupByModeChanged = viewModel::setGroupByMode,
                            isLargeScreen = isLargeScreen,
                        )
                    },
                )
            }
        },
        contentWindowInsets = WindowInsets.statusBars,
    ) { paddingValues ->
        Box(
            modifier =
            Modifier
                .padding(paddingValues)
                .fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            if (downloadClientState.downloadClients.isEmpty()) {
                NoDownloadClientsView(
                    onAddDownloadClientClick = {
                        navigationManager.openNewDownloadClientScreen()
                    },
                )
            } else if (!hasLoaded || (queueState.queueItems.isEmpty() && isRefreshing)) {
                LoadingIndicator()
            } else {
                ArrPullToRefreshBox(
                    modifier = Modifier.fillMaxSize(),
                    isRefreshing = isRefreshing,
                    onRefresh = { viewModel.refresh() },
                    contentAlignment = Alignment.Center,
                ) {
                    if (queueState.queueItems.isEmpty()) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            DownloadTransferSpeedChips(
                                downloadClients = downloadClientState.downloadClients,
                                transferInfo = queueState.transferInfo,
                                selectedClientIds = filterState.clientIds,
                                onToggleClientIdFilter = viewModel::toggleClientIdFilter,
                            )
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                if (errorMessage != null) {
                                    Icon(
                                        imageVector = Icons.Default.ErrorOutline,
                                        contentDescription = null,
                                        modifier = Modifier.size(64.dp),
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = errorMessage!!,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.error,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(horizontal = 32.dp),
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                    OutlinedButton(onClick = { viewModel.refresh() }) {
                                        Text(text = mokoString(MR.strings.retry))
                                    }
                                } else if (isRefreshing) {
                                    LoadingIndicator()
                                } else {
                                    Text(text = mokoString(MR.strings.no_activity))
                                }
                            }
                        }
                    } else {
                            val baseBottomPadding = effectiveBottomInset()
                            val animatedBottomPadding by animateDpAsState(
                                targetValue = if (isInSelectionMode) {
                                    maxOf(baseBottomPadding, 100.dp)
                                } else {
                                    baseBottomPadding
                                },
                                label = "downloads_bottom_padding",
                            )

                            val showDetailsPanel = supportsDualPanel && selectedItemForDetails != null
                            val detailsWeight by animateFloatAsState(
                                targetValue = if (showDetailsPanel) 1.2f else 0.001f,
                                label = "DownloadsDetailsWeight",
                            )
                            val dividerThickness = if (foldablePosture is FoldablePosture.Book) 16.dp else 1.dp

                            BackHandler(enabled = showDetailsPanel) {
                                viewModel.selectItemForDetails(null)
                            }

                            val lastValidDetailItem = remember { mutableStateOf<DownloadItem?>(null) }
                            if (selectedItemForDetails != null) {
                                lastValidDetailItem.value = selectedItemForDetails
                            }

                            val activeDownloadSort = when (sortState.sortBy) {
                                SortBy.SessionUploaded -> DownloadSort.SESSION_UPLOADED
                                SortBy.SessionDownloaded -> DownloadSort.SESSION_DOWNLOADED
                                else -> DownloadSort.NAME
                            }

                            if (supportsDualPanel && foldablePosture is FoldablePosture.Tabletop && showDetailsPanel) {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth(),
                                        contentAlignment = Alignment.TopStart,
                                    ) {
                                        val activeItem = selectedItemForDetails ?: lastValidDetailItem.value
                                        if (activeItem != null) {
                                            DownloadDetailsContent(
                                                item = activeItem,
                                                speedHistory = speedHistory[activeItem.id] ?: emptyList(),
                                                onPause = { viewModel.pauseDownload(activeItem.id) },
                                                onResume = { viewModel.resumeDownload(activeItem.id) },
                                                onForceStart = { viewModel.forceStartDownload(activeItem.id) },
                                                onDelete = { deleteTarget = activeItem },
                                                onClose = { viewModel.selectItemForDetails(null) },
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        }
                                    }

                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant,
                                        thickness = 16.dp,
                                    )

                                    Column(modifier = Modifier.weight(1f)) {
                                        DownloadTransferSpeedChips(
                                            downloadClients = downloadClientState.downloadClients,
                                            transferInfo = queueState.transferInfo,
                                            selectedClientIds = filterState.clientIds,
                                            onToggleClientIdFilter = viewModel::toggleClientIdFilter,
                                        )
                                        DownloadItemsList(
                                            items = queueState.queueItems,
                                            groups = groupedQueueItems,
                                            isGrouped = groupByMode != DownloadGroupByMode.NONE,
                                            layoutMode = effectiveLayoutMode,
                                            activeSort = activeDownloadSort,
                                            selectedItems = selectedItems,
                                            selectedItemForDetails = selectedItemForDetails,
                                            isInSelectionMode = isInSelectionMode,
                                            showClientInfo = downloadClientState.downloadClients.size > 1,
                                            swipeSensitivity = swipeSensitivity,
                                            animatedBottomPadding = animatedBottomPadding,
                                            listState = listState,
                                            isLargeScreen = isLargeScreen,
                                            showDetailsPanel = true,
                                            onSelectItemForDetails = { viewModel.selectItemForDetails(it) },
                                            onToggleSelection = { viewModel.toggleItemSelection(it) },
                                            onEnterSelectionMode = { viewModel.enterSelectionMode() },
                                            onPause = { viewModel.pauseDownload(it) },
                                            onResume = { viewModel.resumeDownload(it) },
                                            onDelete = { deleteTarget = it },
                                        )
                                    }
                                }
                            } else if (supportsDualPanel) {
                                Row(modifier = Modifier.fillMaxSize()) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        DownloadTransferSpeedChips(
                                            downloadClients = downloadClientState.downloadClients,
                                            transferInfo = queueState.transferInfo,
                                            selectedClientIds = filterState.clientIds,
                                            onToggleClientIdFilter = viewModel::toggleClientIdFilter,
                                        )
                                        DownloadItemsList(
                                            items = queueState.queueItems,
                                            groups = groupedQueueItems,
                                            isGrouped = groupByMode != DownloadGroupByMode.NONE,
                                            layoutMode = effectiveLayoutMode,
                                            activeSort = activeDownloadSort,
                                            selectedItems = selectedItems,
                                            selectedItemForDetails = selectedItemForDetails,
                                            isInSelectionMode = isInSelectionMode,
                                            showClientInfo = downloadClientState.downloadClients.size > 1,
                                            swipeSensitivity = swipeSensitivity,
                                            animatedBottomPadding = animatedBottomPadding,
                                            listState = listState,
                                            isLargeScreen = isLargeScreen,
                                            showDetailsPanel = showDetailsPanel,
                                            onSelectItemForDetails = { viewModel.selectItemForDetails(it) },
                                            onToggleSelection = { viewModel.toggleItemSelection(it) },
                                            onEnterSelectionMode = { viewModel.enterSelectionMode() },
                                            onPause = { viewModel.pauseDownload(it) },
                                            onResume = { viewModel.resumeDownload(it) },
                                            onDelete = { deleteTarget = it },
                                        )
                                    }

                                    if (showDetailsPanel) {
                                        VerticalDivider(
                                            color = MaterialTheme.colorScheme.outlineVariant,
                                            thickness = dividerThickness,
                                        )
                                    }

                                    AnimatedVisibility(
                                        visible = showDetailsPanel,
                                        enter = slideInHorizontally { it } + fadeIn(),
                                        exit = slideOutHorizontally { it } + fadeOut(),
                                        modifier = Modifier.weight(detailsWeight),
                                    ) {
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.TopStart,
                                        ) {
                                            val activeItem = selectedItemForDetails ?: lastValidDetailItem.value
                                            if (activeItem != null) {
                                                DownloadDetailsContent(
                                                    item = activeItem,
                                                    speedHistory = speedHistory[activeItem.id] ?: emptyList(),
                                                    onPause = { viewModel.pauseDownload(activeItem.id) },
                                                    onResume = { viewModel.resumeDownload(activeItem.id) },
                                                    onForceStart = { viewModel.forceStartDownload(activeItem.id) },
                                                    onDelete = { deleteTarget = activeItem },
                                                    onClose = { viewModel.selectItemForDetails(null) },
                                                    modifier = Modifier.fillMaxSize(),
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    DownloadTransferSpeedChips(
                                        downloadClients = downloadClientState.downloadClients,
                                        transferInfo = queueState.transferInfo,
                                        selectedClientIds = filterState.clientIds,
                                        onToggleClientIdFilter = viewModel::toggleClientIdFilter,
                                    )
                                    DownloadItemsList(
                                        items = queueState.queueItems,
                                        groups = groupedQueueItems,
                                        isGrouped = groupByMode != DownloadGroupByMode.NONE,
                                        layoutMode = effectiveLayoutMode,
                                        activeSort = activeDownloadSort,
                                        selectedItems = selectedItems,
                                        selectedItemForDetails = selectedItemForDetails,
                                        isInSelectionMode = isInSelectionMode,
                                        showClientInfo = downloadClientState.downloadClients.size > 1,
                                        swipeSensitivity = swipeSensitivity,
                                        animatedBottomPadding = animatedBottomPadding,
                                        listState = listState,
                                        isLargeScreen = isLargeScreen,
                                        showDetailsPanel = false,
                                        onSelectItemForDetails = { viewModel.selectItemForDetails(it) },
                                        onToggleSelection = { viewModel.toggleItemSelection(it) },
                                        onEnterSelectionMode = { viewModel.enterSelectionMode() },
                                        onPause = { viewModel.pauseDownload(it) },
                                        onResume = { viewModel.resumeDownload(it) },
                                        onDelete = { deleteTarget = it },
                                    )
                                }
                            }
                        }
                    }
                }
            }

        SelectionFloatingToolbar(
            visible = isInSelectionMode,
        ) {
            DownloadSelectionBottomBar(
                onPause = { viewModel.pauseSelected() },
                onResume = { viewModel.resumeSelected() },
                onDelete = { bulkDeleteTarget = true },
                showForceStart = canForceStartSelected,
                onForceStart = { viewModel.forceStartSelected() },
            )
        }

        if (!supportsDualPanel) {
            selectedItemForDetails?.let { detailsItem ->
                DownloadDetailsSheet(
                    item = detailsItem,
                    speedHistory = speedHistory[detailsItem.id] ?: emptyList(),
                    onDismiss = { viewModel.selectItemForDetails(null) },
                    onPause = { viewModel.pauseDownload(detailsItem.id) },
                    onResume = { viewModel.resumeDownload(detailsItem.id) },
                    onForceStart = { viewModel.forceStartDownload(detailsItem.id) },
                    onDelete = {
                        viewModel.selectItemForDetails(null)
                        deleteTarget = detailsItem
                    },
                )
            }
        }

        deleteTarget?.let { item ->
            DeleteDownloadDialog(
                commandState = commandState,
                itemName = item.name,
                onDismiss = {
                    deleteTarget = null
                },
                onConfirm = { deleteFiles ->
                    viewModel.deleteDownload(item.id, deleteFiles)
                },
            )
        }

        if (bulkDeleteTarget) {
            DeleteDownloadDialog(
                commandState = commandState,
                selectedCount = selectionCount,
                onDismiss = { bulkDeleteTarget = false },
                onConfirm = { deleteFiles ->
                    viewModel.deleteSelected(deleteFiles)
                },
            )
        }
    }
}

@Composable
private fun DownloadItemsList(
    items: List<DownloadItem>,
    groups: List<DownloadItemGroup>,
    isGrouped: Boolean,
    layoutMode: DownloadLayoutMode,
    activeSort: DownloadSort,
    selectedItems: Set<String>,
    selectedItemForDetails: DownloadItem?,
    isInSelectionMode: Boolean,
    showClientInfo: Boolean,
    swipeSensitivity: Float,
    animatedBottomPadding: Dp,
    listState: LazyListState,
    isLargeScreen: Boolean,
    showDetailsPanel: Boolean,
    onSelectItemForDetails: (DownloadItem) -> Unit,
    onToggleSelection: (String) -> Unit,
    onEnterSelectionMode: () -> Unit,
    onPause: (String) -> Unit,
    onResume: (String) -> Unit,
    onDelete: (DownloadItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (layoutMode == DownloadLayoutMode.TABLE && isLargeScreen) {
        DownloadTableView(
            items = items,
            selectedItems = selectedItems,
            selectedItemForDetails = selectedItemForDetails,
            isInSelectionMode = isInSelectionMode,
            showClientInfo = showClientInfo,
            animatedBottomPadding = animatedBottomPadding,
            listState = listState,
            onSelectItemForDetails = onSelectItemForDetails,
            onToggleSelection = onToggleSelection,
            onEnterSelectionMode = onEnterSelectionMode,
            onPause = onPause,
            onResume = onResume,
            onDelete = onDelete,
            modifier = modifier,
        )
    } else if (layoutMode == DownloadLayoutMode.DETAILED_GRID) {
        val minSize = if (isLargeScreen && showDetailsPanel) 260.dp else 300.dp
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = minSize),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 16.dp,
                bottom = 16.dp + animatedBottomPadding,
            ),
        ) {
            if (isGrouped) {
                groups.forEach { group ->
                    item(
                        key = "header:${group.key}",
                        span = { GridItemSpan(maxLineSpan) },
                    ) {
                        DownloadGroupHeader(
                            title = group.labelResource?.let { mokoString(it) } ?: group.label.orEmpty(),
                            count = group.items.size,
                        )
                    }
                    items(
                        items = group.items,
                        key = { "${group.key}:${it.client.id}:${it.id}" },
                    ) { item ->
                        val isSelected = selectedItems.contains(item.id) || selectedItemForDetails?.id == item.id
                        GridDownloadItem(
                            item = item,
                            isSelected = isSelected,
                            isInSelectionMode = isInSelectionMode,
                            showClientInfo = showClientInfo,
                            onPause = { onPause(item.id) },
                            onResume = { onResume(item.id) },
                            onDelete = { onDelete(item) },
                            onLongClick = {
                                onToggleSelection(item.id)
                                onEnterSelectionMode()
                            },
                            onClick = {
                                if (isInSelectionMode) {
                                    onToggleSelection(item.id)
                                } else {
                                    onSelectItemForDetails(item)
                                }
                            },
                        )
                    }
                }
            } else {
                items(
                    items = items,
                    key = { "${it.client.id}:${it.id}" },
                ) { item ->
                    val isSelected = selectedItems.contains(item.id) || selectedItemForDetails?.id == item.id
                    GridDownloadItem(
                        item = item,
                        isSelected = isSelected,
                        isInSelectionMode = isInSelectionMode,
                        showClientInfo = showClientInfo,
                        onPause = { onPause(item.id) },
                        onResume = { onResume(item.id) },
                        onDelete = { onDelete(item) },
                        onLongClick = {
                            onToggleSelection(item.id)
                            onEnterSelectionMode()
                        },
                        onClick = {
                            if (isInSelectionMode) {
                                onToggleSelection(item.id)
                            } else {
                                onSelectItemForDetails(item)
                            }
                        },
                    )
                }
            }
        }
    } else {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 16.dp,
                bottom = 16.dp + animatedBottomPadding,
            ),
            state = listState,
        ) {
            if (isGrouped) {
                groups.forEach { group ->
                    item(key = "header:${group.key}") {
                        DownloadGroupHeader(
                            title = group.labelResource?.let { mokoString(it) } ?: group.label.orEmpty(),
                            count = group.items.size,
                        )
                    }
                    items(
                        items = group.items,
                        key = { "${group.key}:${it.client.id}:${it.id}" },
                    ) { item ->
                        val isSelected = selectedItems.contains(item.id) || selectedItemForDetails?.id == item.id
                        DownloadListRowItem(
                            item = item,
                            layoutMode = layoutMode,
                            activeSort = activeSort,
                            isSelected = isSelected,
                            isInSelectionMode = isInSelectionMode,
                            showClientInfo = showClientInfo,
                            swipeSensitivity = swipeSensitivity,
                            onSelectItemForDetails = onSelectItemForDetails,
                            onToggleSelection = onToggleSelection,
                            onEnterSelectionMode = onEnterSelectionMode,
                            onPause = onPause,
                            onResume = onResume,
                            onDelete = onDelete,
                        )
                    }
                }
            } else {
                items(
                    items = items,
                    key = { "${it.client.id}:${it.id}" },
                ) { item ->
                    val isSelected = selectedItems.contains(item.id) || selectedItemForDetails?.id == item.id
                    DownloadListRowItem(
                        item = item,
                        layoutMode = layoutMode,
                        activeSort = activeSort,
                        isSelected = isSelected,
                        isInSelectionMode = isInSelectionMode,
                        showClientInfo = showClientInfo,
                        swipeSensitivity = swipeSensitivity,
                        onSelectItemForDetails = onSelectItemForDetails,
                        onToggleSelection = onToggleSelection,
                        onEnterSelectionMode = onEnterSelectionMode,
                        onPause = onPause,
                        onResume = onResume,
                        onDelete = onDelete,
                    )
                }
            }
        }
    }
}

@Composable
private fun DownloadGroupHeader(
    title: String,
    count: Int,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
    }
}

@Composable
private fun DownloadListRowItem(
    item: DownloadItem,
    layoutMode: DownloadLayoutMode,
    activeSort: DownloadSort,
    isSelected: Boolean,
    isInSelectionMode: Boolean,
    showClientInfo: Boolean,
    swipeSensitivity: Float,
    onSelectItemForDetails: (DownloadItem) -> Unit,
    onToggleSelection: (String) -> Unit,
    onEnterSelectionMode: () -> Unit,
    onPause: (String) -> Unit,
    onResume: (String) -> Unit,
    onDelete: (DownloadItem) -> Unit,
) {
    when (layoutMode) {
        DownloadLayoutMode.COMPACT -> {
            CompactDownloadItem(
                item = item,
                activeSort = activeSort,
                isSelected = isSelected,
                isInSelectionMode = isInSelectionMode,
                onLongClick = {
                    onToggleSelection(item.id)
                    onEnterSelectionMode()
                },
                onClick = {
                    if (isInSelectionMode) {
                        onToggleSelection(item.id)
                    } else {
                        onSelectItemForDetails(item)
                    }
                },
                modifier = Modifier.padding(vertical = 4.dp),
            )
        }
        DownloadLayoutMode.STANDARD,
        DownloadLayoutMode.DETAILED_GRID,
        DownloadLayoutMode.TABLE -> {
            TorrentActionsCard(
                item = item,
                showClientInfo = showClientInfo,
                isInSelectionMode = isInSelectionMode,
                isSelected = isSelected,
                onPause = { onPause(item.id) },
                onResume = { onResume(item.id) },
                onDelete = { onDelete(item) },
                onLongClick = {
                    onToggleSelection(item.id)
                    onEnterSelectionMode()
                },
                onClick = {
                    if (isInSelectionMode) {
                        onToggleSelection(item.id)
                    } else {
                        onSelectItemForDetails(item)
                    }
                },
                swipeSensitivity = swipeSensitivity,
            )
        }
    }
}
