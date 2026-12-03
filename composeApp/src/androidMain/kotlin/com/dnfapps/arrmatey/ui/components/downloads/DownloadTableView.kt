package com.dnfapps.arrmatey.ui.components.downloads

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dnfapps.arrmatey.compose.utils.bytesAsFileSizeString
import com.dnfapps.arrmatey.downloadclient.model.DownloadItem
import com.dnfapps.arrmatey.downloadclient.model.DownloadItemStatus
import com.dnfapps.arrmatey.entensions.ARROW_DOWN
import com.dnfapps.arrmatey.entensions.ARROW_UP
import com.dnfapps.arrmatey.shared.MR
import com.dnfapps.arrmatey.shared.actions
import com.dnfapps.arrmatey.shared.client
import com.dnfapps.arrmatey.shared.delete
import com.dnfapps.arrmatey.shared.duration_seconds
import com.dnfapps.arrmatey.shared.eta_ratio
import com.dnfapps.arrmatey.shared.name
import com.dnfapps.arrmatey.shared.pause
import com.dnfapps.arrmatey.shared.progress
import com.dnfapps.arrmatey.shared.ratio
import com.dnfapps.arrmatey.shared.resume
import com.dnfapps.arrmatey.shared.size
import com.dnfapps.arrmatey.shared.speeds
import com.dnfapps.arrmatey.shared.status
import com.dnfapps.arrmatey.ui.theme.ArrBlue
import com.dnfapps.arrmatey.ui.theme.ArrGreen
import com.dnfapps.arrmatey.ui.theme.ArrGrey
import com.dnfapps.arrmatey.ui.theme.ArrPurple
import com.dnfapps.arrmatey.ui.theme.ArrRed
import com.dnfapps.arrmatey.utils.mokoString
import dev.icerock.moko.resources.compose.painterResource
import kotlin.math.round

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DownloadTableView(
    items: List<DownloadItem>,
    selectedItems: Set<String>,
    selectedItemForDetails: DownloadItem?,
    isInSelectionMode: Boolean,
    showClientInfo: Boolean,
    animatedBottomPadding: Dp,
    listState: LazyListState,
    onSelectItemForDetails: (DownloadItem) -> Unit,
    onToggleSelection: (String) -> Unit,
    onEnterSelectionMode: () -> Unit,
    onPause: (String) -> Unit,
    onResume: (String) -> Unit,
    onDelete: (DownloadItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
    ) {
        val showEtaRatio = maxWidth >= 660.dp
        val showClientColumn = showClientInfo && maxWidth >= 760.dp
        val showActionsColumn = maxWidth >= 520.dp

        Card(
            modifier = Modifier.fillMaxSize(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            shape = MaterialTheme.shapes.medium,
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (isInSelectionMode) {
                        Spacer(modifier = Modifier.width(28.dp))
                    }
                    Text(
                        text = mokoString(MR.strings.name),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(2.5f),
                    )
                    Text(
                        text = mokoString(MR.strings.status),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1.2f),
                    )
                    Text(
                        text = "${mokoString(MR.strings.progress)} / ${mokoString(MR.strings.size)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1.8f),
                    )
                    Text(
                        text = mokoString(MR.strings.speeds),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1.6f),
                    )
                    if (showEtaRatio) {
                        Text(
                            text = mokoString(MR.strings.eta_ratio),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1.2f),
                        )
                    }
                    if (showClientColumn) {
                        Text(
                            text = mokoString(MR.strings.client),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1.2f),
                        )
                    }
                    if (showActionsColumn) {
                        Text(
                            text = mokoString(MR.strings.actions),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(80.dp),
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = animatedBottomPadding),
                ) {
                    items(
                        items = items,
                        key = { "${it.client.id}:${it.id}" },
                    ) { item ->
                        val isSelected = selectedItems.contains(item.id) || selectedItemForDetails?.id == item.id
                        val statusColor = when (item.status) {
                            DownloadItemStatus.Downloading,
                            DownloadItemStatus.DownloadingForced,
                            DownloadItemStatus.DownloadingMetadataForced,
                            DownloadItemStatus.Checking,
                            DownloadItemStatus.CheckingResumeData,
                            DownloadItemStatus.Moving,
                            DownloadItemStatus.DownloadingStalled,
                            -> ArrGreen

                            DownloadItemStatus.Uploading,
                            DownloadItemStatus.UploadingForced,
                            -> ArrBlue

                            DownloadItemStatus.DownloadingPaused,
                            DownloadItemStatus.UploadingPaused,
                            -> ArrPurple

                            DownloadItemStatus.Queued,
                            DownloadItemStatus.Allocating,
                            DownloadItemStatus.Propagating,
                            DownloadItemStatus.Fetching,
                            -> ArrGrey

                            DownloadItemStatus.Error,
                            DownloadItemStatus.MissingFiles,
                            DownloadItemStatus.Unknown,
                            -> ArrRed
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (isSelected) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                    } else {
                                        Color.Transparent
                                    },
                                )
                                .combinedClickable(
                                    onClick = {
                                        if (isInSelectionMode) {
                                            onToggleSelection(item.id)
                                        } else {
                                            onSelectItemForDetails(item)
                                        }
                                    },
                                    onLongClick = {
                                        onToggleSelection(item.id)
                                        onEnterSelectionMode()
                                    },
                                )
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            if (isInSelectionMode) {
                                Checkbox(
                                    checked = isSelected,
                                    onCheckedChange = { onToggleSelection(item.id) },
                                    modifier = Modifier.size(28.dp),
                                )
                            }

                            Column(modifier = Modifier.weight(2.5f)) {
                                Text(
                                    text = item.name,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (item.category.isNotBlank()) {
                                    Text(
                                        text = item.category,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            Box(modifier = Modifier.weight(1.2f)) {
                                Surface(
                                    shape = MaterialTheme.shapes.extraSmall,
                                    color = statusColor.copy(alpha = 0.15f),
                                ) {
                                    Text(
                                        text = mokoString(item.status.resource),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = statusColor,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1.8f)) {
                                LinearProgressIndicator(
                                    progress = { item.progress.toFloat() },
                                    modifier = Modifier.fillMaxWidth().height(4.dp),
                                    color = statusColor,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${(item.progress * 100).toInt()}% • ${item.size.bytesAsFileSizeString()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            Column(modifier = Modifier.weight(1.6f)) {
                                Text(
                                    text = "$ARROW_DOWN ${item.downloadSpeed.bytesAsFileSizeString()}/s",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (item.downloadSpeed > 0L) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "$ARROW_UP ${item.uploadSpeed.bytesAsFileSizeString()}/s",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (item.uploadSpeed > 0L) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            if (showEtaRatio) {
                                Column(modifier = Modifier.weight(1.2f)) {
                                    val etaText = if (item.eta > 0) {
                                        item.etaString.ifBlank { mokoString(MR.strings.duration_seconds, item.eta.toInt()) }
                                    } else {
                                        "—"
                                    }
                                    Text(
                                        text = etaText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    item.ratio?.let { r ->
                                        if (r > 0.0) {
                                            Text(
                                                text = "${mokoString(MR.strings.ratio)} ${(round(r * 100.0) / 100.0)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }

                            if (showClientColumn) {
                                Row(
                                    modifier = Modifier.weight(1.2f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Image(
                                        painter = painterResource(item.client.type.icon),
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = item.client.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            if (showActionsColumn) {
                                Row(
                                    modifier = Modifier.width(80.dp),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (item.status.isPaused) {
                                        IconButton(
                                            onClick = { onResume(item.id) },
                                            modifier = Modifier.size(32.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.PlayArrow,
                                                contentDescription = mokoString(MR.strings.resume),
                                                modifier = Modifier.size(18.dp),
                                                tint = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    } else {
                                        IconButton(
                                            onClick = { onPause(item.id) },
                                            modifier = Modifier.size(32.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Pause,
                                                contentDescription = mokoString(MR.strings.pause),
                                                modifier = Modifier.size(18.dp),
                                                tint = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    }

                                    IconButton(
                                        onClick = { onDelete(item) },
                                        modifier = Modifier.size(32.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = mokoString(MR.strings.delete),
                                            modifier = Modifier.size(16.dp),
                                            tint = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                            modifier = Modifier.padding(horizontal = 8.dp),
                        )
                    }
                }
            }
        }
    }
}
