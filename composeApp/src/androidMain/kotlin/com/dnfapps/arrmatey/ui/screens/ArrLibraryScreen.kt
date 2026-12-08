package com.dnfapps.arrmatey.ui.screens

import android.annotation.SuppressLint
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Deselect
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dnfapps.arrmatey.arr.api.model.ArrMedia
import com.dnfapps.arrmatey.arr.api.model.ArrMovie
import com.dnfapps.arrmatey.arr.api.model.ArrSeries
import com.dnfapps.arrmatey.arr.api.model.Arrtist
import com.dnfapps.arrmatey.arr.api.model.ArtistMonitorType
import com.dnfapps.arrmatey.arr.api.model.Audiobook
import com.dnfapps.arrmatey.arr.api.model.Author
import com.dnfapps.arrmatey.arr.api.model.AuthorMonitorOptions
import com.dnfapps.arrmatey.arr.api.model.AuthorMonitorType
import com.dnfapps.arrmatey.arr.api.model.ComicVolume
import com.dnfapps.arrmatey.arr.api.model.MetadataProfile
import com.dnfapps.arrmatey.arr.api.model.MockMedia
import com.dnfapps.arrmatey.arr.api.model.QualityProfile
import com.dnfapps.arrmatey.arr.api.model.RootFolder
import com.dnfapps.arrmatey.arr.api.model.SearchAudiobook
import com.dnfapps.arrmatey.arr.api.model.SeriesMonitorType
import com.dnfapps.arrmatey.arr.api.model.Tag
import com.dnfapps.arrmatey.arr.api.model.getChangedRootFolderPath
import com.dnfapps.arrmatey.arr.api.model.hasRootFolderChanged
import com.dnfapps.arrmatey.arr.state.ArrLibrary
import com.dnfapps.arrmatey.arr.viewmodel.ArrMediaViewModel
import com.dnfapps.arrmatey.arr.viewmodel.InstancesViewModel
import com.dnfapps.arrmatey.compose.utils.breakable
import com.dnfapps.arrmatey.datastore.PreferencesStore
import com.dnfapps.arrmatey.entensions.openLink
import com.dnfapps.arrmatey.instances.model.InstanceType
import com.dnfapps.arrmatey.model.OperationStatus
import com.dnfapps.arrmatey.navigation.navigationManager
import com.dnfapps.arrmatey.shared.*
import com.dnfapps.arrmatey.ui.components.ArrAppBarWithSearch
import com.dnfapps.arrmatey.ui.components.ConfirmDeleteAlert
import com.dnfapps.arrmatey.ui.components.ErrorView
import com.dnfapps.arrmatey.ui.components.InstanceOptionsMenu
import com.dnfapps.arrmatey.ui.components.InstancePicker
import com.dnfapps.arrmatey.ui.components.MediaView
import com.dnfapps.arrmatey.ui.components.NoInstanceView
import com.dnfapps.arrmatey.ui.components.appbar.FloatingBarAction
import com.dnfapps.arrmatey.ui.components.appbar.ProvideFloatingBarAction
import com.dnfapps.arrmatey.ui.components.navigation.NavigationDrawerButton
import com.dnfapps.arrmatey.ui.helpers.LocalFloatingBarVisible
import com.dnfapps.arrmatey.ui.menu.LibraryFilterMenu
import com.dnfapps.arrmatey.ui.sheets.ArrViewCustomizationSheet
import com.dnfapps.arrmatey.ui.sheets.DirectoryManualImportSheet
import com.dnfapps.arrmatey.ui.sheets.EditArtistSheet
import com.dnfapps.arrmatey.ui.sheets.EditAudiobookSheet
import com.dnfapps.arrmatey.ui.sheets.EditAuthorSheet
import com.dnfapps.arrmatey.ui.sheets.EditMovieSheet
import com.dnfapps.arrmatey.ui.sheets.EditSeriesSheet
import com.dnfapps.arrmatey.utils.mokoPlural
import com.dnfapps.arrmatey.utils.mokoString
import com.skydoves.flexible.bottomsheet.material3.FlexibleBottomSheet
import com.skydoves.flexible.core.FlexibleSheetSize
import com.skydoves.flexible.core.FlexibleSheetValue
import com.skydoves.flexible.core.rememberFlexibleBottomSheetState
import dev.icerock.moko.resources.compose.painterResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@SuppressLint("LocalContextGetResourceValueCall")
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ArrLibraryScreen(
    type: InstanceType,
    types: List<InstanceType> = listOf(type),
    isExpanded: Boolean = false,
    wideRailIsVisible: Boolean = false,
    onNavigateToSearch: (String, InstanceType, Long?) -> Unit,
    onNavigateToDetails: (ArrMedia, Long?) -> Unit,
    arrMediaViewModel: ArrMediaViewModel = koinViewModel(
        key = "arrMedia_${types.joinToString("_") { it.name }}",
        parameters = { parametersOf(types) },
    ),
    instancesViewModel: InstancesViewModel = koinViewModel(
        key = "instances_${types.joinToString("_") { it.name }}",
        parameters = { parametersOf(types) },
    ),
    globalPreferencesStore: PreferencesStore = koinInject(),
) {
    val context = LocalContext.current
    val navigationManager = navigationManager

    val activeMediaIds by arrMediaViewModel.activeMediaIds.collectAsStateWithLifecycle()
    val uiState by arrMediaViewModel.uiState.collectAsStateWithLifecycle()
    val instancesState by instancesViewModel.instancesState.collectAsStateWithLifecycle()
    val instanceData by arrMediaViewModel.instanceData.collectAsStateWithLifecycle()
    val preferences by arrMediaViewModel.preferences.collectAsStateWithLifecycle()

    val isInSelectionMode by arrMediaViewModel.selectionState.isInSelectionMode.collectAsStateWithLifecycle()
    val selectionCount by arrMediaViewModel.selectionState.selectionCount.collectAsStateWithLifecycle()
    val selectedItem by arrMediaViewModel.selectedItem.collectAsStateWithLifecycle()

    val hideInstancePicker by globalPreferencesStore.hideInstanceSwitcher.collectAsStateWithLifecycle(false)

    val errorMessage by arrMediaViewModel.errorMessage.collectAsStateWithLifecycle()
    val deleteStatus by arrMediaViewModel.deleteStatus.collectAsStateWithLifecycle()
    val editStatus by arrMediaViewModel.editItemStatus.collectAsStateWithLifecycle()
    val lastSearchResult by arrMediaViewModel.lastSearchResult.collectAsStateWithLifecycle()
    val hasBazarr by arrMediaViewModel.hasBazarr.collectAsStateWithLifecycle()

    var showViewCustomizationSheet by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf<ArrMedia?>(null) }
    var showEditSheet by remember { mutableStateOf<ArrMedia?>(null) }
    var moveFilesItem by remember { mutableStateOf<ArrMedia?>(null) }
    var confirmBulkDelete by remember { mutableStateOf(false) }
    var showMonitorOptionsSheet by remember { mutableStateOf(false) }
    var showManualImportSheet by remember { mutableStateOf(false) }

    LaunchedEffect(errorMessage) {
        errorMessage?.takeUnless { it.isEmpty() }?.let { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
        arrMediaViewModel.resetErrorMessage()
    }

    val monitorStatus by arrMediaViewModel.monitorStatus.collectAsStateWithLifecycle()

    val searchQueuedMessage = mokoString(MR.strings.search_queued)
    val searchErrorMessage = mokoString(MR.strings.search_error)
    LaunchedEffect(lastSearchResult) {
        when (lastSearchResult) {
            true -> {
                Toast.makeText(context, searchQueuedMessage, Toast.LENGTH_SHORT).show()
                arrMediaViewModel.resetSearchStatus()
            }
            false -> {
                Toast.makeText(context, searchErrorMessage, Toast.LENGTH_SHORT).show()
                arrMediaViewModel.resetSearchStatus()
            }
            else -> {}
        }
    }

    LaunchedEffect(monitorStatus) {
        when (val status = monitorStatus) {
            is OperationStatus.Success -> {
                status.message?.let { message ->
                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                }
                showMonitorOptionsSheet = false
                arrMediaViewModel.resetMonitorStatus()
                arrMediaViewModel.exitSelectionMode()
            }
            is OperationStatus.Error -> {
                status.message?.let { message ->
                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                }
                arrMediaViewModel.resetMonitorStatus()
            }
            else -> {}
        }
    }

    LaunchedEffect(deleteStatus) {
        if (deleteStatus is OperationStatus.Success) {
            arrMediaViewModel.resetDeleteStatus()
            confirmDelete = null
        }
    }

    LaunchedEffect(editStatus) {
        if (editStatus is OperationStatus.Success) {
            arrMediaViewModel.resetEditItemStatus()
            showEditSheet = null
            arrMediaViewModel.exitSelectionMode()
        }
    }

    val textFieldState = rememberTextFieldState()

    LaunchedEffect(textFieldState.text) {
        arrMediaViewModel.updateSearchQuery(textFieldState.text.toString())
    }

    val activeType = instancesState.selectedInstance?.type ?: type
    val showFab = !wideRailIsVisible && !isInSelectionMode && instancesState.selectedInstance != null
    val isFloatingBarVisible = LocalFloatingBarVisible.current

    ProvideFloatingBarAction(
        visible = isFloatingBarVisible && showFab,
        action =
        FloatingBarAction(
            icon = { Icon(Icons.Default.Add, contentDescription = mokoString(MR.strings.add)) },
            contentDescription = mokoString(MR.strings.add),
            onClick = { onNavigateToSearch("", activeType, instancesState.selectedInstance?.id) },
        ),
    )

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        floatingActionButton = {
            if (!isFloatingBarVisible) {
                AnimatedVisibility(
                    visible = showFab,
                    enter = scaleIn(animationSpec = tween(200)) + fadeIn(animationSpec = tween(200)),
                    exit = scaleOut(animationSpec = tween(200)) + fadeOut(animationSpec = tween(200)),
                ) {
                    FloatingActionButton(
                        onClick = { onNavigateToSearch("", activeType, instancesState.selectedInstance?.id) },
                    ) {
                        Icon(Icons.Default.Add, contentDescription = mokoString(MR.strings.add))
                    }
                }
            }
        },
        topBar = {
            AnimatedContent(
                targetState = isInSelectionMode,
                transitionSpec = {
                    (
                        fadeIn(animationSpec = tween(200, delayMillis = 50)) +
                            slideInVertically(animationSpec = tween(200, delayMillis = 50)) { -it / 2 }
                        ).togetherWith(
                        fadeOut(animationSpec = tween(150)) +
                            slideOutVertically(animationSpec = tween(150)) { -it / 2 },
                    )
                },
                label = "SelectionTopBarAnimation",
            ) { inSelection ->
                if (inSelection) {
                    SelectionTopBar(
                        count = selectionCount,
                        onClose = { arrMediaViewModel.exitSelectionMode() },
                        onSelectAll = {
                            if (arrMediaViewModel.areAllItemsSelected()) {
                                arrMediaViewModel.clearSelection()
                            } else {
                                arrMediaViewModel.selectAllItems()
                            }
                        },
                        isAllSelected = arrMediaViewModel.areAllItemsSelected(),
                    )
                } else {
                    ArrAppBarWithSearch(
                        textFieldState = textFieldState,
                        textFieldEnabled = instancesState.selectedInstance != null,
                        searchPlaceholder =
                        mokoString(
                            MR.strings.search_placeholder,
                            instancesState.selectedInstance?.label ?: "",
                        ),
                        trailingIcon = {
                            InstanceOptionsMenu(
                                onViewWebGui = {
                                    instancesState.selectedInstance?.url?.let { context.openLink(it) }
                                },
                                onRunRssSync = { arrMediaViewModel.runRssSync() },
                                onSearchAllMissing = { arrMediaViewModel.searchAllMissing() },
                                onSearchFiltered = { arrMediaViewModel.searchFiltered() },
                                onUpdateLibrary = { arrMediaViewModel.updateLibrary() },
                                onBackupDatabase = { arrMediaViewModel.backupDatabase() },
                                onManualImport = if (instancesState.selectedInstance?.supportsManualImport == true) {
                                    { showManualImportSheet = true }
                                } else {
                                    null
                                },
                                trigger = { onClick ->
                                    IconButton(onClick = onClick) {
                                        Image(
                                            painter = painterResource(activeType.icon),
                                            contentDescription = mokoString(activeType.resource),
                                            modifier = Modifier.size(24.dp),
                                        )
                                    }
                                },
                            )
                        },
                        navigationIcon = {
                            if (!wideRailIsVisible) {
                                NavigationDrawerButton()
                            }
                        },
                        actions = {
                            if (!hideInstancePicker || instancesState.instances.size > 1) {
                                InstancePicker(
                                    type = activeType,
                                    currentInstance = instancesState.selectedInstance,
                                    typeInstances = instancesState.instances,
                                    onInstanceSelected = { instancesViewModel.setInstanceActive(it) },
                                )
                            }
                            LibraryFilterMenu(
                                type = activeType,
                                filterBy = preferences.filterBy,
                                onFilterByChanged = { arrMediaViewModel.updateFilterBy(it) },
                                customFilters = instanceData?.customFilters ?: emptyList(),
                                selectedCustomFilterId = preferences.customFilterId,
                                onCustomFilterChanged = { arrMediaViewModel.updateCustomFilter(it) },
                                sortBy = preferences.sortBy,
                                onSortByChanged = { arrMediaViewModel.updateSortBy(it) },
                                sortOrder = preferences.sortOrder,
                                onSortOrderChanged = { arrMediaViewModel.updateSortOrder(it) },
                                onOpenViewCustomization = { showViewCustomizationSheet = true },
                            )
                        },
                    )
                }
            }
        },
        contentWindowInsets = WindowInsets(0.dp),
    ) { paddingValues ->
        Box(
            modifier =
            Modifier
                .padding(paddingValues)
                .fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            if (instancesState.instances.isEmpty()) {
                NoInstanceView(type)
            } else if (instancesState.selectedInstance == null) {
                LoadingIndicator(
                    modifier = Modifier.size(96.dp),
                )
            } else {
                when (val state = uiState) {
                    is ArrLibrary.Initial -> {
                        LoadingIndicator(
                            modifier = Modifier.size(96.dp),
                        )
                    }

                    is ArrLibrary.Loading -> {
                        LoadingIndicator(
                            modifier = Modifier.size(96.dp),
                        )
                    }

                    is ArrLibrary.Error -> {
                        ErrorView(
                            errorType = state.type,
                            message = state.message,
                            onOpenSettings = {
                                instancesState.selectedInstance?.let {
                                    navigationManager.openEditInstanceScreen(it.id)
                                }
                            },
                            onRetry = {
                                arrMediaViewModel.refresh()
                            },
                        )
                    }

                    is ArrLibrary.Success -> {
                        val isRefreshing by arrMediaViewModel.isRefreshing.collectAsStateWithLifecycle()
                        PullToRefreshBox(
                            isRefreshing = isRefreshing,
                            onRefresh = {
                                arrMediaViewModel.refresh()
                            },
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            val items = state.items
                            if (items.isEmpty() && textFieldState.text.isEmpty()) {
                                EmptyLibraryView(modifier = Modifier.align(Alignment.Center))
                            } else if (items.isNotEmpty()) {
                                MediaView(
                                    type = activeType,
                                    items = items,
                                    onItemClick = {
                                        onNavigateToDetails(it, instancesState.selectedInstance?.id)
                                    },
                                    preferences = preferences,
                                    itemIsActive = { item ->
                                        item.id in activeMediaIds
                                    },
                                    multiSelectState = arrMediaViewModel.selectionState,
                                    qualityProfiles = instanceData?.qualityProfiles ?: emptyList(),
                                    tags = instanceData?.tags ?: emptyList(),
                                    scrollResetKey = listOf(
                                        state.preferences.filterBy,
                                        state.preferences.customFilterId,
                                        state.preferences.sortBy,
                                        state.preferences.sortOrder,
                                    ),
                                )
                            } else {
                                EmptySearchResultsView(activeType, textFieldState.text.toString()) {
                                    onNavigateToSearch(textFieldState.text.toString(), activeType, instancesState.selectedInstance?.id)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showViewCustomizationSheet) {
            ArrViewCustomizationSheet(
                onDismissRequest = { showViewCustomizationSheet = false },
                preferences = preferences,
                type = activeType,
                onViewTypeChanged = { arrMediaViewModel.updateViewType(it) },
                onShowFullDetailsChanged = { arrMediaViewModel.updateShowFullDetails(it) },
                onShowOverlayChanged = { arrMediaViewModel.updateShowOverlay(it) },
                onShowBannerBackgroundChanged = { arrMediaViewModel.updateShowBannerBackground(it) },
                onIncludeOverviewChanged = { arrMediaViewModel.updateIncludeOverview(it) },
                onBannerBlurChanged = { arrMediaViewModel.updateBannerBlur(it) },
                onGridDensityChanged = { arrMediaViewModel.updateGridDensity(it) },
                onGridSpacingChanged = { arrMediaViewModel.updateGridSpacing(it) },
                onPosterElevationChanged = { arrMediaViewModel.updatePosterElevation(it) },
                onPosterRadiusChanged = { arrMediaViewModel.updatePosterRadius(it) },
                onApplyGloballyChanged = { arrMediaViewModel.updateApplyGlobally(it) },
            )
        }

        if (isInSelectionMode) {
            FlexibleBottomSheet(
                onDismissRequest = { arrMediaViewModel.exitSelectionMode() },
                sheetState =
                rememberFlexibleBottomSheetState(
                    isModal = false,
                    initialValue = FlexibleSheetValue.IntermediatelyExpanded,
                    flexibleSheetSize =
                    FlexibleSheetSize(
                        fullyExpanded = FlexibleSheetSize.WrapContent,
                        intermediatelyExpanded = 0.15f,
                        slightlyExpanded = 0.15f,
                    ),
                ),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                SelectionBottomBar(
                    count = selectionCount,
                    type = activeType,
                    hasBazarr = hasBazarr,
                    isMonitored = selectedItem?.monitored == true,
                    onEdit = {
                        showEditSheet = selectedItem
                    },
                    onToggleMonitor = { arrMediaViewModel.toggleMonitoringForSelected() },
                    onRefresh = { arrMediaViewModel.refreshSelected() },
                    onSearchMonitored = { arrMediaViewModel.performAutomaticLookupSelected() },
                    onSearchSubtitles = { arrMediaViewModel.performSubtitleSearchSelected() },
                    onUpdateMonitoring = { showMonitorOptionsSheet = true },
                    onDelete = { confirmBulkDelete = true },
                )
            }
        }

        confirmDelete?.let { item ->
            val isKapowarr = item is ComicVolume
            ConfirmDeleteAlert(
                deleteInProgress = deleteStatus is OperationStatus.InProgress,
                initialAddExclusion = preferences.deleteAddExclusion,
                initialDeleteFiles = preferences.deleteDeleteFiles,
                showAddExclusion = !isKapowarr,
                onDismiss = { confirmDelete = null },
                onDelete = { deleteFiles, addExclusion ->
                    arrMediaViewModel.deleteMedia(item, deleteFiles, addExclusion)
                },
            )
        }

        showEditSheet?.let { item ->
            val data = instanceData ?: return@let
            EditMediaSheet(
                item = item,
                qualityProfiles = data.qualityProfiles,
                metadataProfiles = data.metadataProfiles,
                rootFolders = data.rootFolders,
                tags = data.tags,
                editInProgress = editStatus is OperationStatus.InProgress,
                onEditItem = {
                    if (item.hasRootFolderChanged(it)) {
                        moveFilesItem = it
                    } else {
                        arrMediaViewModel.editItem(it)
                    }
                },
                onDismiss = { showEditSheet = null },
            )
        }

        moveFilesItem?.let { editedItem ->
            val changedPath = showEditSheet?.getChangedRootFolderPath(editedItem) ?: editedItem.rootFolderPath ?: ""
            AlertDialog(
                onDismissRequest = { moveFilesItem = null },
                title = {
                    Text(mokoString(MR.strings.move_files_confirm, changedPath))
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            arrMediaViewModel.editItem(editedItem, moveFiles = true)
                            moveFilesItem = null
                        },
                    ) {
                        Text(mokoString(MR.strings.yes))
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            arrMediaViewModel.editItem(editedItem)
                            moveFilesItem = null
                        },
                    ) {
                        Text(mokoString(MR.strings.no))
                    }
                },
            )
        }

        if (confirmBulkDelete) {
            val isKapowarr = arrMediaViewModel.instanceType == InstanceType.Kapowarr
            ConfirmDeleteAlert(
                deleteInProgress = false,
                initialAddExclusion = preferences.deleteAddExclusion,
                initialDeleteFiles = preferences.deleteDeleteFiles,
                showAddExclusion = !isKapowarr,
                onDismiss = { confirmBulkDelete = false },
                onDelete = { deleteFiles, addExclusion ->
                    arrMediaViewModel.deleteSelected(deleteFiles, addExclusion)
                    confirmBulkDelete = false
                },
            )
        }

        if (showMonitorOptionsSheet) {
            MonitorOptionsSheet(
                type = activeType,
                onDismissRequest = { showMonitorOptionsSheet = false },
                onOptionSelected = {
                    arrMediaViewModel.updateMonitoringSelected(it)
                    showMonitorOptionsSheet = false
                },
            )
        }

        if (showManualImportSheet && instancesState.selectedInstance != null) {
            DirectoryManualImportSheet(
                instances = listOf(instancesState.selectedInstance!!),
                initialInstanceId = instancesState.selectedInstance!!.id,
                onDismiss = { showManualImportSheet = false },
                onSuccess = { arrMediaViewModel.refresh() },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SelectionTopBar(
    count: Int,
    onClose: () -> Unit,
    onSelectAll: () -> Unit,
    isAllSelected: Boolean,
) {
    TopAppBar(
        title = {
            Text(
                text = mokoPlural(MR.plurals.selected_count, count),
            )
        },
        navigationIcon = {
            IconButton(onClick = onClose) {
                Icon(Icons.Default.Close, contentDescription = mokoString(MR.strings.close))
            }
        },
        actions = {
            IconButton(onClick = onSelectAll) {
                Icon(
                    imageVector = if (isAllSelected) Icons.Default.Deselect else Icons.Default.SelectAll,
                    contentDescription = mokoString(if (isAllSelected) MR.strings.deselect_all else MR.strings.select_all),
                )
            }
        },
    )
}

@Composable
internal fun SelectionBottomBar(
    count: Int,
    type: InstanceType,
    hasBazarr: Boolean,
    isMonitored: Boolean,
    onEdit: () -> Unit,
    onToggleMonitor: () -> Unit,
    onRefresh: () -> Unit,
    onSearchMonitored: () -> Unit,
    onSearchSubtitles: () -> Unit,
    onUpdateMonitoring: () -> Unit,
    onDelete: () -> Unit,
) {
    FlowRow(
        modifier =
        Modifier
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp)
            .fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalArrangement = Arrangement.SpaceEvenly,
    ) {
        SelectionActionItem(
            icon = Icons.Default.Edit,
            label = mokoString(MR.strings.edit),
            onClick = onEdit,
            enabled = count == 1,
        )
        SelectionActionItem(
            icon = if (isMonitored) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
            label = mokoString(if (isMonitored) MR.strings.monitored else MR.strings.unmonitored),
            onClick = onToggleMonitor,
            enabled = count == 1,
        )

        SelectionActionItem(
            icon = Icons.Default.Refresh,
            label = mokoString(MR.strings.refresh),
            onClick = onRefresh,
            enabled = count > 0,
        )
        SelectionActionItem(
            icon = Icons.Default.Search,
            label = mokoString(MR.strings.search_monitored),
            onClick = onSearchMonitored,
            enabled = count > 0,
        )

        if (hasBazarr && (type == InstanceType.Sonarr || type == InstanceType.Radarr)) {
            SelectionActionItem(
                icon = Icons.Default.Search,
                label = mokoString(MR.strings.bazarr_search_subtitles),
                onClick = onSearchSubtitles,
                enabled = count > 0,
            )
        }

        if (type != InstanceType.Radarr) {
            SelectionActionItem(
                icon = Icons.Default.Bookmark,
                label = mokoString(MR.strings.update_monitoring),
                onClick = onUpdateMonitoring,
                enabled = count > 0,
            )
        }

        SelectionActionItem(
            icon = Icons.Default.Delete,
            label = mokoString(MR.strings.delete),
            onClick = onDelete,
            isError = true,
            enabled = count > 0,
        )
    }
}

@Composable
private fun SelectionActionItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    isError: Boolean = false,
) {
    Button(
        onClick = onClick,
        colors =
        if (isError) {
            ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError,
            )
        } else {
            ButtonDefaults.buttonColors()
        },
        enabled = enabled,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            modifier = Modifier.padding(end = 4.dp),
        )
        Text(
            text = label.breakable(),
        )
    }
}

@Composable
internal fun EditMediaSheet(
    item: ArrMedia,
    qualityProfiles: List<QualityProfile>,
    metadataProfiles: List<MetadataProfile> = emptyList(),
    rootFolders: List<RootFolder>,
    tags: List<Tag>,
    editInProgress: Boolean,
    onEditItem: (ArrMedia) -> Unit,
    onDismiss: () -> Unit,
) {
    when (item) {
        is ArrMovie ->
            EditMovieSheet(
                item = item,
                qualityProfiles = qualityProfiles,
                rootFolders = rootFolders,
                tags = tags,
                editInProgress = editInProgress,
                onEditItem = onEditItem,
                onDismiss = onDismiss,
            )
        is ArrSeries ->
            EditSeriesSheet(
                item = item,
                qualityProfiles = qualityProfiles,
                rootFolders = rootFolders,
                tags = tags,
                editInProgress = editInProgress,
                onEditItem = onEditItem,
                onDismiss = onDismiss,
            )
        is Arrtist ->
            EditArtistSheet(
                item = item,
                qualityProfiles = qualityProfiles,
                rootFolders = rootFolders,
                tags = tags,
                editInProgress = editInProgress,
                onEditItem = onEditItem,
                onDismiss = onDismiss,
            )
        is Author ->
            EditAuthorSheet(
                item = item,
                qualityProfiles = qualityProfiles,
                metadataProfiles = metadataProfiles,
                rootFolders = rootFolders,
                tags = tags,
                editInProgress = editInProgress,
                onEditItem = onEditItem,
                onDismiss = onDismiss,
            )
        is Audiobook ->
            EditAudiobookSheet(
                item = item,
                qualityProfiles = qualityProfiles,
                rootFolders = rootFolders,
                editInProgress = editInProgress,
                onEditItem = onEditItem,
                onDismiss = onDismiss,
            )
        is ComicVolume,
        is SearchAudiobook,
        is MockMedia,
        -> {}
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MonitorOptionsSheet(
    type: InstanceType,
    onDismissRequest: () -> Unit,
    onOptionSelected: (Any) -> Unit,
) {
    if (type == InstanceType.Bookshelf || type == InstanceType.Chaptarr) {
        BookshelfMonitorOptionsSheet(onDismissRequest, onOptionSelected)
        return
    }

    ModalBottomSheet(onDismissRequest = onDismissRequest) {
        Column(
            modifier =
            Modifier
                .padding(bottom = 24.dp)
                .fillMaxWidth(),
        ) {
            Text(
                text = mokoString(MR.strings.monitor),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(16.dp),
            )
            HorizontalDivider()

            val options: List<Any> =
                when (type) {
                    InstanceType.Sonarr -> SeriesMonitorType.entries.filter { it != SeriesMonitorType.Unknown }
                    InstanceType.Lidarr -> ArtistMonitorType.entries.filter { it != ArtistMonitorType.Unknown }
                    else -> emptyList()
                }

            options.forEach { option ->
                val label =
                    when (option) {
                        is SeriesMonitorType -> mokoString(option.resource)
                        is ArtistMonitorType -> mokoString(option.resource)
                        is AuthorMonitorType -> mokoString(option.resource)
                        else -> ""
                    }
                ListItem(
                    headlineContent = { Text(label) },
                    modifier = Modifier.clickable { onOptionSelected(option) },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BookshelfMonitorOptionsSheet(
    onDismissRequest: () -> Unit,
    onOptionSelected: (Any) -> Unit,
) {
    var monitorAuthor by remember { mutableStateOf<Boolean?>(null) }
    var monitorNewBooks by remember { mutableStateOf<AuthorMonitorType?>(null) }

    ModalBottomSheet(onDismissRequest = onDismissRequest) {
        Column(
            modifier =
            Modifier
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = mokoString(MR.strings.update_monitoring),
                style = MaterialTheme.typography.titleLarge,
            )
            HorizontalDivider()

            Text(
                text = mokoString(MR.strings.monitor_author),
                style = MaterialTheme.typography.titleMedium,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(null, true, false).forEach { value ->
                    val label =
                        when (value) {
                            null -> mokoString(MR.strings.no_change)
                            true -> mokoString(MR.strings.monitored)
                            false -> mokoString(MR.strings.unmonitored)
                        }
                    val isSelected = monitorAuthor == value
                    Button(
                        onClick = { monitorAuthor = value },
                        colors = if (isSelected) ButtonDefaults.buttonColors() else ButtonDefaults.outlinedButtonColors(),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(label, textAlign = TextAlign.Center, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            Text(
                text = mokoString(MR.strings.monitor_new_books),
                style = MaterialTheme.typography.titleMedium,
            )

            val bookOptions = listOf(null, AuthorMonitorType.All, AuthorMonitorType.None, AuthorMonitorType.New)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                bookOptions.forEach { value ->
                    val label =
                        when (value) {
                            null -> mokoString(MR.strings.no_change)
                            else -> mokoString(value.resource)
                        }
                    val isSelected = monitorNewBooks == value
                    Button(
                        onClick = { monitorNewBooks = value },
                        colors = if (isSelected) ButtonDefaults.buttonColors() else ButtonDefaults.outlinedButtonColors(),
                    ) {
                        Text(label, textAlign = TextAlign.Center, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    onOptionSelected(
                        AuthorMonitorOptions(
                            monitored = monitorAuthor,
                            monitorNewItems = monitorNewBooks,
                        ),
                    )
                    onDismissRequest()
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = monitorAuthor != null || monitorNewBooks != null,
            ) {
                Text(mokoString(MR.strings.save))
            }
        }
    }
}

@Composable
internal fun EmptySearchResultsView(
    type: InstanceType,
    query: String,
    onShouldSearch: () -> Unit,
) {
    val mediaType =
        when (type) {
            InstanceType.Sonarr -> mokoString(MR.strings.type_series)
            InstanceType.Radarr -> mokoString(MR.strings.type_movie)
            InstanceType.Lidarr -> mokoString(MR.strings.type_artist)
            InstanceType.Bookshelf, InstanceType.Chaptarr -> mokoString(MR.strings.type_author)
            else -> mokoString(MR.strings.unknown)
        }
    Column(
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier =
        Modifier
            .padding(horizontal = 16.dp)
            .fillMaxSize(),
    ) {
        Text(
            text = mokoString(MR.strings.no_query_results, query),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Text(
            text =
            buildAnnotatedString {
                append(mokoString(MR.strings.no_query_results_label))
                append(" ")
                withLink(
                    link =
                    LinkAnnotation.Clickable(tag = "new_entry") {
                        onShouldSearch()
                    },
                ) {
                    withStyle(
                        SpanStyle(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        ),
                    ) {
                        append(mokoString(MR.strings.no_query_results_link, mediaType))
                    }
                }
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
internal fun EmptyLibraryView(modifier: Modifier = Modifier) {
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier,
    ) {
        Icon(
            imageVector = Icons.Default.VideoLibrary,
            contentDescription = null,
            modifier = Modifier.size(128.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = mokoString(MR.strings.empty_library),
            style = MaterialTheme.typography.titleLarge,
        )
        Text(
            text = mokoString(MR.strings.empty_library_message),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
