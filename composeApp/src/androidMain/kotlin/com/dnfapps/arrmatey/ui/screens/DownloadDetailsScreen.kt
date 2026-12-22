package com.dnfapps.arrmatey.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.VerticalAlignBottom
import androidx.compose.material.icons.filled.VerticalAlignTop
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dnfapps.arrmatey.downloadclient.model.DownloadDetailsTab
import com.dnfapps.arrmatey.downloadclient.model.DownloadItem
import com.dnfapps.arrmatey.downloadclient.model.DownloadQueueAction
import com.dnfapps.arrmatey.downloadclient.state.DownloadClientCommandState
import com.dnfapps.arrmatey.downloadclient.viewmodel.DownloadDetailsUiState
import com.dnfapps.arrmatey.downloadclient.viewmodel.DownloadDetailsViewModel
import com.dnfapps.arrmatey.downloadclient.viewmodel.DownloadQueueViewModel
import com.dnfapps.arrmatey.entensions.showErrorImmediately
import com.dnfapps.arrmatey.shared.MR
import com.dnfapps.arrmatey.shared.close
import com.dnfapps.arrmatey.shared.delete
import com.dnfapps.arrmatey.shared.download_item_no_longer_available
import com.dnfapps.arrmatey.shared.error
import com.dnfapps.arrmatey.shared.force_start
import com.dnfapps.arrmatey.shared.more_options
import com.dnfapps.arrmatey.shared.pause
import com.dnfapps.arrmatey.shared.reannounce
import com.dnfapps.arrmatey.shared.recheck
import com.dnfapps.arrmatey.shared.resume
import com.dnfapps.arrmatey.ui.components.downloads.DeleteDownloadDialog
import com.dnfapps.arrmatey.ui.components.downloads.details.FilesTabContent
import com.dnfapps.arrmatey.ui.components.downloads.details.OverviewTabContent
import com.dnfapps.arrmatey.ui.components.downloads.details.PeersTabContent
import com.dnfapps.arrmatey.ui.components.downloads.details.TrackersTabContent
import com.dnfapps.arrmatey.ui.components.navigation.BackButton
import com.dnfapps.arrmatey.ui.helpers.LocalIsInTwoPane
import com.dnfapps.arrmatey.ui.helpers.topSafeDrawing
import com.dnfapps.arrmatey.utils.effectiveBottomInset
import com.dnfapps.arrmatey.utils.mokoString
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DownloadDetailsScreen(
    clientId: Long,
    itemId: String,
    onBack: () -> Unit,
    queueViewModel: DownloadQueueViewModel = koinViewModel(),
) {
    val queueState by queueViewModel.downloadQueueState.collectAsStateWithLifecycle()
    val speedHistory by queueViewModel.speedHistory.collectAsStateWithLifecycle()
    val commandState by queueViewModel.commandState.collectAsStateWithLifecycle()

    val item = remember(queueState.queueItems, clientId, itemId) {
        queueState.queueItems.firstOrNull { it.client.id == clientId && it.id == itemId }
    }

    var lastValidItem by remember { mutableStateOf<DownloadItem?>(null) }
    if (item != null) {
        lastValidItem = item
    }
    val activeItem = item ?: lastValidItem

    var showDeleteDialog by remember { mutableStateOf(false) }
    var pendingDeletePop by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val genericErrorMessage = mokoString(MR.strings.error)

    LaunchedEffect(commandState) {
        when (val state = commandState) {
            is DownloadClientCommandState.Success -> {
                val shouldPop = pendingDeletePop
                showDeleteDialog = false
                pendingDeletePop = false
                queueViewModel.resetCommandState()
                if (shouldPop) {
                    onBack()
                }
            }
            is DownloadClientCommandState.Error -> {
                showDeleteDialog = false
                pendingDeletePop = false
                snackbarHostState.showErrorImmediately(
                    message = state.message ?: genericErrorMessage,
                )
                queueViewModel.resetCommandState()
            }
            else -> {}
        }
    }

    val isInTwoPane = LocalIsInTwoPane.current
    var showActionsMenu by remember { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets.topSafeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = activeItem?.name ?: "",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    if (isInTwoPane) {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = mokoString(MR.strings.close),
                            )
                        }
                    } else {
                        BackButton(onClick = onBack)
                    }
                },
                actions = {
                    if (activeItem != null) {
                        Box {
                            IconButton(onClick = { showActionsMenu = true }) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = mokoString(MR.strings.more_options),
                                )
                            }
                            DropdownMenuPopup(
                                expanded = showActionsMenu,
                                onDismissRequest = { showActionsMenu = false },
                            ) {
                                val hasQueueGroup = activeItem.client.type.supportsQueuePriority
                                val totalGroups = if (hasQueueGroup) 3 else 2
                                var groupIdx = 0

                                DropdownMenuGroup(shapes = MenuDefaults.groupShape(groupIdx++, totalGroups)) {
                                    if (activeItem.status.isPaused) {
                                        DropdownMenuItem(
                                            text = { Text(mokoString(MR.strings.resume)) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Default.PlayArrow,
                                                    contentDescription = null,
                                                )
                                            },
                                            onClick = {
                                                showActionsMenu = false
                                                queueViewModel.resumeDownload(activeItem.id)
                                            },
                                        )
                                    } else {
                                        DropdownMenuItem(
                                            text = { Text(mokoString(MR.strings.pause)) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Default.Pause,
                                                    contentDescription = null,
                                                )
                                            },
                                            onClick = {
                                                showActionsMenu = false
                                                queueViewModel.pauseDownload(activeItem.id)
                                            },
                                        )
                                    }

                                    if (activeItem.client.type.supportsForceStart && !activeItem.status.isForced) {
                                        DropdownMenuItem(
                                            text = { Text(mokoString(MR.strings.force_start)) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Default.Bolt,
                                                    contentDescription = null,
                                                )
                                            },
                                            onClick = {
                                                showActionsMenu = false
                                                queueViewModel.forceStartDownload(activeItem.id)
                                            },
                                        )
                                    }

                                    if (activeItem.client.type.supportsRecheck) {
                                        DropdownMenuItem(
                                            text = { Text(mokoString(MR.strings.recheck)) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Default.Sync,
                                                    contentDescription = null,
                                                )
                                            },
                                            onClick = {
                                                showActionsMenu = false
                                                queueViewModel.recheckDownload(activeItem.id)
                                            },
                                        )
                                    }

                                    if (activeItem.client.type.supportsReannounce) {
                                        DropdownMenuItem(
                                            text = { Text(mokoString(MR.strings.reannounce)) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Default.Refresh,
                                                    contentDescription = null,
                                                )
                                            },
                                            onClick = {
                                                showActionsMenu = false
                                                queueViewModel.reannounceDownload(activeItem.id)
                                            },
                                        )
                                    }
                                }

                                if (hasQueueGroup) {
                                    Spacer(modifier = Modifier.height(MenuDefaults.GroupSpacing))
                                    DropdownMenuGroup(shapes = MenuDefaults.groupShape(groupIdx++, totalGroups)) {
                                        DownloadQueueAction.entries.forEach { action ->
                                            val icon = when (action) {
                                                DownloadQueueAction.TOP -> Icons.Default.VerticalAlignTop
                                                DownloadQueueAction.UP -> Icons.Default.ArrowUpward
                                                DownloadQueueAction.DOWN -> Icons.Default.ArrowDownward
                                                DownloadQueueAction.BOTTOM -> Icons.Default.VerticalAlignBottom
                                            }
                                            DropdownMenuItem(
                                                text = { Text(mokoString(action.resource)) },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = icon,
                                                        contentDescription = null,
                                                    )
                                                },
                                                onClick = {
                                                    showActionsMenu = false
                                                    queueViewModel.setQueuePriority(activeItem.id, action)
                                                },
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(MenuDefaults.GroupSpacing))

                                DropdownMenuGroup(shapes = MenuDefaults.groupShape(groupIdx, totalGroups)) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = mokoString(MR.strings.delete),
                                                color = MaterialTheme.colorScheme.error,
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error,
                                            )
                                        },
                                        onClick = {
                                            showActionsMenu = false
                                            showDeleteDialog = true
                                        },
                                    )
                                }
                            }
                        }
                    }
                },
                windowInsets = WindowInsets.topSafeDrawing,
            )
        },
    ) { paddingValues ->
        if (activeItem == null) {
            Box(
                modifier = Modifier
                    .padding(paddingValues)
                    .fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = mokoString(MR.strings.download_item_no_longer_available),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            DownloadDetailsScreenBody(
                item = activeItem,
                speedHistory = speedHistory[activeItem.id] ?: emptyList(),
                modifier = Modifier
                    .padding(paddingValues)
                    .fillMaxSize(),
            )
        }
    }

    if (showDeleteDialog && activeItem != null) {
        DeleteDownloadDialog(
            commandState = commandState,
            itemName = activeItem.name,
            onDismiss = { showDeleteDialog = false },
            onConfirm = { deleteFiles ->
                pendingDeletePop = true
                queueViewModel.deleteDownload(activeItem.id, deleteFiles)
            },
        )
    }
}

@Composable
private fun DownloadDetailsScreenBody(
    item: DownloadItem,
    speedHistory: List<Pair<Long, Long>>,
    modifier: Modifier = Modifier,
    viewModel: DownloadDetailsViewModel = koinViewModel(
        key = "${item.client.id}:${item.id}",
        parameters = { parametersOf(item) },
    ),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val successState = uiState as? DownloadDetailsUiState.Success
    val selectedTab = successState?.activeTab ?: DownloadDetailsTab.OVERVIEW
    val tabs = remember { DownloadDetailsTab.entries }
    val details = successState?.details
    val files = successState?.files ?: emptyList()
    val trackers = successState?.trackers ?: emptyList()
    val peers = successState?.peers ?: emptyList()

    val tabScrollState = rememberScrollState()
    LaunchedEffect(item.id) {
        tabScrollState.scrollTo(0)
    }

    Column(modifier = modifier) {
        PrimaryScrollableTabRow(
            selectedTabIndex = tabs.indexOf(selectedTab).coerceAtLeast(0),
            scrollState = tabScrollState,
            modifier = Modifier.fillMaxWidth(),
            edgePadding = 16.dp,
        ) {
            tabs.forEach { tab ->
                Tab(
                    selected = selectedTab == tab,
                    onClick = { viewModel.selectTab(tab) },
                    text = {
                        Text(
                            text = mokoString(tab.resource),
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
        ) {
            when (selectedTab) {
                DownloadDetailsTab.OVERVIEW -> OverviewTabContent(
                    item = item,
                    details = details,
                    speedHistory = speedHistory,
                )
                DownloadDetailsTab.FILES -> FilesTabContent(files = files)
                DownloadDetailsTab.TRACKERS -> TrackersTabContent(trackers = trackers)
                DownloadDetailsTab.PEERS -> PeersTabContent(peers = peers)
                DownloadDetailsTab.HTTP_SOURCES -> OverviewTabContent(
                    item = item,
                    details = details,
                    speedHistory = speedHistory,
                )
            }

            Spacer(modifier = Modifier.height(effectiveBottomInset()))
        }
    }
}
