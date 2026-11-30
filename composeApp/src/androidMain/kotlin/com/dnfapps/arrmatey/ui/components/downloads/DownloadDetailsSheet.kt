package com.dnfapps.arrmatey.ui.components.downloads

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.dnfapps.arrmatey.compose.utils.bytesAsFileSizeString
import com.dnfapps.arrmatey.downloadclient.model.DownloadDetailsTab
import com.dnfapps.arrmatey.downloadclient.model.DownloadFile
import com.dnfapps.arrmatey.downloadclient.model.DownloadItem
import com.dnfapps.arrmatey.downloadclient.model.DownloadItemDetails
import com.dnfapps.arrmatey.downloadclient.model.DownloadPeer
import com.dnfapps.arrmatey.downloadclient.model.DownloadTracker
import com.dnfapps.arrmatey.model.InfoItem
import com.dnfapps.arrmatey.shared.*
import com.dnfapps.arrmatey.ui.components.InfoArea
import com.dnfapps.arrmatey.ui.components.downloads.details.FilesTabContent
import com.dnfapps.arrmatey.ui.components.downloads.details.OverviewTabContent
import com.dnfapps.arrmatey.ui.components.downloads.details.PeersTabContent
import com.dnfapps.arrmatey.ui.components.downloads.details.TrackersTabContent
import com.dnfapps.arrmatey.utils.mokoString

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadDetailsSheet(
    item: DownloadItem,
    speedHistory: List<Pair<Long, Long>>,
    onDismiss: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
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
    details: DownloadItemDetails? = null,
    files: List<DownloadFile> = emptyList(),
    trackers: List<DownloadTracker> = emptyList(),
    peers: List<DownloadPeer> = emptyList(),
    onClose: (() -> Unit)? = null,
) {
    var selectedTab by remember { mutableStateOf(DownloadDetailsTab.OVERVIEW) }
    val tabs = remember { DownloadDetailsTab.entries }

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
            edgePadding = 16.dp
        ) {
            tabs.forEach { tab ->
                Tab(
                    selected = selectedTab == tab,
                    onClick = { selectedTab = tab },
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
            horizontalArrangement = Arrangement.spacedBy(12.dp),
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

            OutlinedButton(onClick = onDelete, modifier = Modifier.weight(1f)) {
                Text(mokoString(MR.strings.delete), color = MaterialTheme.colorScheme.error)
            }
        }
    }
}
