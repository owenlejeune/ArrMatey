package com.dnfapps.arrmatey.ui.components.downloads

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import com.dnfapps.arrmatey.shared.pause
import com.dnfapps.arrmatey.shared.resume
import com.dnfapps.arrmatey.ui.components.downloads.details.FilesTabContent
import com.dnfapps.arrmatey.ui.components.downloads.details.OverviewTabContent
import com.dnfapps.arrmatey.ui.components.downloads.details.PeersTabContent
import com.dnfapps.arrmatey.ui.components.downloads.details.TrackersTabContent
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
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
        )
    }
}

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

    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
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
                modifier = Modifier.weight(1f),
            )
        }

        PrimaryScrollableTabRow(
            selectedTabIndex = tabs.indexOf(selectedTab).coerceAtLeast(0),
            modifier = Modifier.fillMaxWidth(),
            edgePadding = 0.dp,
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

        when (selectedTab) {
            DownloadDetailsTab.OVERVIEW -> OverviewTabContent(item = item, details = details)
            DownloadDetailsTab.FILES -> FilesTabContent(files = files)
            DownloadDetailsTab.TRACKERS -> TrackersTabContent(trackers = trackers)
            DownloadDetailsTab.PEERS -> PeersTabContent(peers = peers)
            DownloadDetailsTab.HTTP_SOURCES -> OverviewTabContent(item = item, details = details)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (item.status.isPaused) {
                Button(onClick = onResume, modifier = Modifier.weight(1f)) {
                    Text(mokoString(MR.strings.resume))
                }
            } else {
                Button(onClick = onPause, modifier = Modifier.weight(1f)) {
                    Text(mokoString(MR.strings.pause))
                }
            }

            if (item.client.type.supportsForceStart && !item.status.isForced && onForceStart != null) {
                FilledTonalButton(onClick = onForceStart, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Default.Bolt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = mokoString(MR.strings.force_start),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            OutlinedButton(
                onClick = onDelete,
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error,
                ),
                modifier = Modifier.weight(1f),
            ) {
                Text(mokoString(MR.strings.delete))
            }
        }
    }
}
