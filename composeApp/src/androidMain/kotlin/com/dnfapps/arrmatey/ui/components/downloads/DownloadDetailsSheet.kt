package com.dnfapps.arrmatey.ui.components.downloads

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.dnfapps.arrmatey.downloadclient.viewmodel.DownloadDetailsUiState
import com.dnfapps.arrmatey.downloadclient.viewmodel.DownloadDetailsViewModel
import com.dnfapps.arrmatey.shared.MR
import com.dnfapps.arrmatey.shared.close
import com.dnfapps.arrmatey.shared.delete
import com.dnfapps.arrmatey.shared.force_start
import com.dnfapps.arrmatey.shared.more_options
import com.dnfapps.arrmatey.shared.pause
import com.dnfapps.arrmatey.shared.resume
import com.dnfapps.arrmatey.ui.components.downloads.details.FilesTabContent
import com.dnfapps.arrmatey.ui.components.downloads.details.OverviewTabContent
import com.dnfapps.arrmatey.ui.components.downloads.details.PeersTabContent
import com.dnfapps.arrmatey.ui.components.downloads.details.TrackersTabContent
import com.dnfapps.arrmatey.utils.effectiveBottomInset
import com.dnfapps.arrmatey.utils.mokoString
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadDetailsSheet(
    item: DownloadItem,
    speedHistory: List<Pair<Long, Long>>,
    onDismiss: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onDelete: () -> Unit,
    onForceStart: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    viewModel: DownloadDetailsViewModel = koinViewModel(
        key = "${item.client.id}:${item.id}",
        parameters = { parametersOf(item) },
    ),
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        modifier = modifier,
    ) {
        DownloadDetailsContent(
            item = item,
            speedHistory = speedHistory,
            onPause = onPause,
            onResume = onResume,
            onDelete = onDelete,
            onForceStart = onForceStart,
            viewModel = viewModel,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DownloadDetailsContent(
    item: DownloadItem,
    speedHistory: List<Pair<Long, Long>>,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    onForceStart: (() -> Unit)? = null,
    viewModel: DownloadDetailsViewModel = koinViewModel(
        key = "${item.client.id}:${item.id}",
        parameters = { parametersOf(item) },
    ),
    onClose: (() -> Unit)? = null,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val successState = uiState as? DownloadDetailsUiState.Success
    val selectedTab = successState?.activeTab ?: DownloadDetailsTab.OVERVIEW
    val tabs = remember { DownloadDetailsTab.entries }
    val details = successState?.details
    val files = successState?.files ?: emptyList()
    val trackers = successState?.trackers ?: emptyList()
    val peers = successState?.peers ?: emptyList()

    var showActionsMenu by remember { mutableStateOf(false) }
    val tabScrollState = rememberScrollState()

    LaunchedEffect(item.id) {
        tabScrollState.scrollTo(0)
    }

    Column(
        modifier = modifier,
    ) {
        // Persistent header app bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = if (onClose != null) 4.dp else 16.dp,
                    end = 4.dp,
                    top = 8.dp,
                    bottom = 4.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onClose != null) {
                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = mokoString(MR.strings.close),
                    )
                }
            }
            Text(
                text = item.name,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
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
                    DropdownMenuGroup(shapes = MenuDefaults.groupShape(0, 2)) {
                        if (item.status.isPaused) {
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
                                    onResume()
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
                                    onPause()
                                },
                            )
                        }

                        if (item.client.type.supportsForceStart && !item.status.isForced && onForceStart != null) {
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
                                    onForceStart()
                                },
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(MenuDefaults.GroupSpacing))

                    DropdownMenuGroup(shapes = MenuDefaults.groupShape(1, 2)) {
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
                                onDelete()
                            },
                        )
                    }
                }
            }
        }

        // Persistent tab row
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

        // Scrollable tab body (edge-to-edge behind navigation bar)
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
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
