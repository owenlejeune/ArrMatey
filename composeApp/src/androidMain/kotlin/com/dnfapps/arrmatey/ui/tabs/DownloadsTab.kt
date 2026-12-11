package com.dnfapps.arrmatey.ui.tabs

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.window.core.layout.WindowSizeClass
import com.dnfapps.arrmatey.compose.utils.SortBy
import com.dnfapps.arrmatey.datastore.PreferencesStore
import com.dnfapps.arrmatey.downloadclient.model.DownloadGroupByMode
import com.dnfapps.arrmatey.downloadclient.model.DownloadItem
import com.dnfapps.arrmatey.downloadclient.model.DownloadLayoutMode
import com.dnfapps.arrmatey.downloadclient.model.DownloadSort
import com.dnfapps.arrmatey.downloadclient.state.DownloadClientCommandState
import com.dnfapps.arrmatey.downloadclient.viewmodel.DownloadClientsViewModel
import com.dnfapps.arrmatey.downloadclient.viewmodel.DownloadItemGroup
import com.dnfapps.arrmatey.downloadclient.viewmodel.DownloadQueueViewModel
import com.dnfapps.arrmatey.entensions.showErrorImmediately
import com.dnfapps.arrmatey.navigation.DownloadsScreen
import com.dnfapps.arrmatey.navigation.DownloadsTabNavigator
import com.dnfapps.arrmatey.navigation.NavigationManager
import com.dnfapps.arrmatey.navigation.Navigator
import com.dnfapps.arrmatey.shared.MR
import com.dnfapps.arrmatey.shared.add_download
import com.dnfapps.arrmatey.shared.error
import com.dnfapps.arrmatey.shared.no_activity
import com.dnfapps.arrmatey.shared.retry
import com.dnfapps.arrmatey.shared.search_downloads
import com.dnfapps.arrmatey.ui.components.ArrAppBarWithSearch
import com.dnfapps.arrmatey.ui.components.ArrPullToRefreshBox
import com.dnfapps.arrmatey.ui.components.SelectionFloatingToolbar
import com.dnfapps.arrmatey.ui.components.appbar.FloatingBarAction
import com.dnfapps.arrmatey.ui.components.appbar.ProvideFloatingBarAction
import com.dnfapps.arrmatey.ui.components.downloads.AddDownloadSheet
import com.dnfapps.arrmatey.ui.components.downloads.CompactDownloadItem
import com.dnfapps.arrmatey.ui.components.downloads.DeleteDownloadDialog
import com.dnfapps.arrmatey.ui.components.downloads.DownloadSelectionBottomBar
import com.dnfapps.arrmatey.ui.components.downloads.DownloadSelectionTopBar
import com.dnfapps.arrmatey.ui.components.downloads.DownloadTableView
import com.dnfapps.arrmatey.ui.components.downloads.DownloadTransferSpeedChips
import com.dnfapps.arrmatey.ui.components.downloads.GridDownloadItem
import com.dnfapps.arrmatey.ui.components.downloads.NoDownloadClientsView
import com.dnfapps.arrmatey.ui.components.downloads.TorrentActionsCard
import com.dnfapps.arrmatey.ui.components.navigation.BackButton
import com.dnfapps.arrmatey.ui.components.navigation.NavigationDrawerButton
import com.dnfapps.arrmatey.ui.components.navigation.TwoPaneMasterDetailNavDisplay
import com.dnfapps.arrmatey.ui.helpers.LocalFloatingBarVisible
import com.dnfapps.arrmatey.ui.helpers.isExpandedWidth
import com.dnfapps.arrmatey.ui.helpers.isMultiPaneSupported
import com.dnfapps.arrmatey.ui.menu.DownloadQueueFilterMenu
import com.dnfapps.arrmatey.ui.screens.DownloadDetailsScreen
import com.dnfapps.arrmatey.utils.MokoStrings
import com.dnfapps.arrmatey.utils.effectiveBottomInset
import com.dnfapps.arrmatey.utils.mokoPlural
import com.dnfapps.arrmatey.utils.mokoString
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Suppress("UNCHECKED_CAST")
@Composable
fun DownloadsTab(
    wideRailIsVisible: Boolean,
    windowSizeClass: WindowSizeClass,
    onBack: (() -> Unit)? = null,
    onNavigateToDetails: ((DownloadItem) -> Unit)? = null,
    navigationManager: NavigationManager = koinInject(),
    navigation: DownloadsTabNavigator = navigationManager.downloads,
) {
    if (onBack != null || onNavigateToDetails != null) {
        DownloadsListScreen(
            wideRailIsVisible = wideRailIsVisible,
            windowSizeClass = windowSizeClass,
            onBack = onBack,
            onNavigateToDetails = onNavigateToDetails ?: {},
            navigationManager = navigationManager,
        )
        return
    }

    val isExpanded = windowSizeClass.isExpandedWidth
    val activeDetailItemId = (navigation.backStack.lastOrNull() as? DownloadsScreen.Details)?.itemId

    TwoPaneMasterDetailNavDisplay(
        navigation = navigation as Navigator<NavKey>,
        isExpanded = isExpanded,
        wideRailIsVisible = wideRailIsVisible,
        isMasterScreen = { it is DownloadsScreen.List },
        entryProvider = entryProvider {
            entry<DownloadsScreen.List> {
                DownloadsListScreen(
                    wideRailIsVisible = wideRailIsVisible,
                    windowSizeClass = windowSizeClass,
                    selectedDetailItemId = if (isExpanded) activeDetailItemId else null,
                    onNavigateToDetails = { item ->
                        if (navigation.backStack.lastOrNull() is DownloadsScreen.Details) {
                            navigation.popBackStack()
                        }
                        navigation.navigateTo(DownloadsScreen.Details(item.client.id, item.id))
                    },
                    navigationManager = navigationManager,
                )
            }
            entry<DownloadsScreen.Details> { details ->
                DownloadDetailsScreen(
                    clientId = details.clientId,
                    itemId = details.itemId,
                    onBack = { navigation.popBackStack() },
                )
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DownloadsListScreen(
    wideRailIsVisible: Boolean,
    windowSizeClass: WindowSizeClass,
    onBack: (() -> Unit)? = null,
    selectedDetailItemId: String? = null,
    onNavigateToDetails: (DownloadItem) -> Unit,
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

    val isLargeScreen = windowSizeClass.isMultiPaneSupported

    val layoutMode by viewModel.layoutMode.collectAsStateWithLifecycle()
    val effectiveLayoutMode = if (layoutMode.isLargeScreenOnly && !isLargeScreen) {
        DownloadLayoutMode.STANDARD
    } else {
        layoutMode
    }
    val groupByMode by viewModel.groupByMode.collectAsStateWithLifecycle()
    val groupedQueueItems by viewModel.groupedQueueItems.collectAsStateWithLifecycle()
    val downloadClientState by clientsViewModel.downloadClientsState.collectAsStateWithLifecycle()

    val isInSelectionMode by viewModel.selectionState.isInSelectionMode.collectAsStateWithLifecycle()
    val selectionCount by viewModel.selectionState.selectionCount.collectAsStateWithLifecycle()
    val selectedItems by viewModel.selectionState.selectedItems.collectAsStateWithLifecycle()
    val canForceStartSelected by viewModel.canForceStartSelected.collectAsStateWithLifecycle()
    val canRecheckSelected by viewModel.canRecheckSelected.collectAsStateWithLifecycle()

    var deleteTarget by remember { mutableStateOf<DownloadItem?>(null) }
    var bulkDeleteTarget by remember { mutableStateOf(false) }
    val showAddDownloadSheet by navigationManager.showAddDownloadSheet.collectAsStateWithLifecycle()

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
                navigationManager.closeAddDownloadSheet()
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

    val showFab = !wideRailIsVisible && !isInSelectionMode && downloadClientState.downloadClients.isNotEmpty()
    val isFloatingBarVisible = LocalFloatingBarVisible.current
    val motionScheme = MaterialTheme.motionScheme

    ProvideFloatingBarAction(
        visible = isFloatingBarVisible && showFab,
        action = FloatingBarAction(
            icon = {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = mokoString(MR.strings.add_download),
                )
            },
            contentDescription = mokoString(MR.strings.add_download),
            onClick = { navigationManager.openAddDownloadSheet() },
        ),
    )

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (!isFloatingBarVisible) {
                AnimatedVisibility(
                    visible = showFab,
                    enter = scaleIn(animationSpec = motionScheme.fastSpatialSpec()) + fadeIn(animationSpec = motionScheme.fastEffectsSpec()),
                    exit = scaleOut(animationSpec = motionScheme.fastSpatialSpec()) + fadeOut(animationSpec = motionScheme.fastEffectsSpec()),
                ) {
                    FloatingActionButton(
                        onClick = { navigationManager.openAddDownloadSheet() },
                        modifier = Modifier.padding(bottom = effectiveBottomInset()),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = mokoString(MR.strings.add_download),
                        )
                    }
                }
            }
        },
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

                            val activeDownloadSort = when (sortState.sortBy) {
                                SortBy.SessionUploaded -> DownloadSort.SESSION_UPLOADED
                                SortBy.SessionDownloaded -> DownloadSort.SESSION_DOWNLOADED
                                else -> DownloadSort.NAME
                            }

                            val selectedItemForDetails = remember(queueState.queueItems, selectedDetailItemId) {
                                selectedDetailItemId?.let { id -> queueState.queueItems.firstOrNull { it.id == id } }
                            }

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
                                    showDetailsPanel = selectedDetailItemId != null,
                                    onSelectItemForDetails = onNavigateToDetails,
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

        SelectionFloatingToolbar(
            visible = isInSelectionMode,
        ) {
            DownloadSelectionBottomBar(
                onPause = { viewModel.pauseSelected() },
                onResume = { viewModel.resumeSelected() },
                onDelete = { bulkDeleteTarget = true },
                showForceStart = canForceStartSelected,
                onForceStart = { viewModel.forceStartSelected() },
                showRecheck = canRecheckSelected,
                onRecheck = { viewModel.recheckSelected() },
            )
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

        if (showAddDownloadSheet) {
            AddDownloadSheet(
                clients = downloadClientState.downloadClients,
                commandState = commandState,
                onDismiss = { navigationManager.closeAddDownloadSheet() },
                onConfirm = { clientId, urlOrMagnet, fileBytes, fileName, category, savePath, paused ->
                    viewModel.addDownload(
                        clientId = clientId,
                        urlOrMagnet = urlOrMagnet,
                        fileBytes = fileBytes,
                        fileName = fileName,
                        category = category,
                        savePath = savePath,
                        paused = paused,
                    )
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
