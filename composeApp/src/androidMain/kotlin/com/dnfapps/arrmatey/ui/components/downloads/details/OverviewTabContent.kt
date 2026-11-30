package com.dnfapps.arrmatey.ui.components.downloads.details

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dnfapps.arrmatey.compose.utils.bytesAsFileSizeString
import com.dnfapps.arrmatey.downloadclient.model.DownloadItem
import com.dnfapps.arrmatey.downloadclient.model.DownloadItemDetails
import com.dnfapps.arrmatey.model.InfoItem
import com.dnfapps.arrmatey.shared.*
import com.dnfapps.arrmatey.ui.components.InfoArea
import com.dnfapps.arrmatey.utils.mokoString

@Composable
fun OverviewTabContent(
    item: DownloadItem,
    details: DownloadItemDetails?,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Top Status Progress Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                if (item.category.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = item.category,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                Text(
                    text = "${item.downloaded.bytesAsFileSizeString()} / ${item.size.bytesAsFileSizeString()} • ${(item.progress * 100).toInt()}% • ${String.format("%.2f", item.ratio ?: 0.0)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(modifier = Modifier.height(8.dp))

                LinearProgressIndicator(
                    progress = { item.progress.toFloat() },
                    modifier = Modifier.fillMaxWidth().height(6.dp),
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = mokoString(item.status.resource),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        // Pieces Visualizer
        details?.pieces?.let { pieces ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = mokoString(MR.strings.pieces),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(20.dp)
                            .background(
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                                shape = RoundedCornerShape(4.dp),
                            ),
                    )
                }
            }
        }

        // Information Section
        val infoList = buildList {
            add(InfoItem(mokoString(MR.strings.total_size), item.size.bytesAsFileSizeString()))
            add(InfoItem(mokoString(MR.strings.added_on_label), "${item.addedOn}"))
            details?.isPrivate?.let { add(InfoItem(mokoString(MR.strings.is_private), if (it) mokoString(MR.strings.yes) else mokoString(MR.strings.no))) }
            details?.hashV1?.let { add(InfoItem(mokoString(MR.strings.hash_v1), it)) }
            details?.hashV2?.let { add(InfoItem(mokoString(MR.strings.hash_v2), it.ifBlank { "-" })) }
            details?.savePath?.let { add(InfoItem(mokoString(MR.strings.save_path), it)) }
            details?.comment?.let { add(InfoItem(mokoString(MR.strings.comment), it.ifBlank { "-" })) }
            details?.pieces?.let { add(InfoItem(mokoString(MR.strings.pieces), it)) }
        }

        if (infoList.isNotEmpty()) {
            InfoArea(infoList, title = MR.strings.information)
        }

        // Transfer Section
        val transferList = buildList {
            details?.timeActive?.let { add(InfoItem(mokoString(MR.strings.time_active), "${it / 60}m")) }
            item.downloadedSession?.let { add(InfoItem(mokoString(MR.strings.session_downloaded), it.bytesAsFileSizeString())) }
            item.uploadedSession?.let { add(InfoItem(mokoString(MR.strings.session_uploaded), it.bytesAsFileSizeString())) }
            details?.seedsConnected?.let { add(InfoItem(mokoString(MR.strings.seeds), "$it (${details.seedsTotal ?: 0} total)")) }
            details?.peersConnected?.let { add(InfoItem(mokoString(MR.strings.peers), "$it (${details.peersTotal ?: 0} total)")) }
            details?.availability?.let { add(InfoItem(mokoString(MR.strings.availability), String.format("%.2f", it))) }
            details?.popularity?.let { add(InfoItem(mokoString(MR.strings.popularity), String.format("%.2f", it))) }
        }

        if (transferList.isNotEmpty()) {
            InfoArea(transferList, title = MR.strings.transfer)
        }
    }
}
