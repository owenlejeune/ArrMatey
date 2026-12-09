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
import com.dnfapps.arrmatey.entensions.ARROW_DOWN
import com.dnfapps.arrmatey.entensions.ARROW_UP
import com.dnfapps.arrmatey.model.InfoItem
import com.dnfapps.arrmatey.shared.MR
import com.dnfapps.arrmatey.shared.added_on_label
import com.dnfapps.arrmatey.shared.availability
import com.dnfapps.arrmatey.shared.comment
import com.dnfapps.arrmatey.shared.duration_minutes
import com.dnfapps.arrmatey.shared.hash_v1
import com.dnfapps.arrmatey.shared.hash_v2
import com.dnfapps.arrmatey.shared.information
import com.dnfapps.arrmatey.shared.is_private
import com.dnfapps.arrmatey.shared.no
import com.dnfapps.arrmatey.shared.peers
import com.dnfapps.arrmatey.shared.pieces
import com.dnfapps.arrmatey.shared.popularity
import com.dnfapps.arrmatey.shared.save_path
import com.dnfapps.arrmatey.shared.seeds
import com.dnfapps.arrmatey.shared.session_downloaded
import com.dnfapps.arrmatey.shared.session_uploaded
import com.dnfapps.arrmatey.shared.time_active
import com.dnfapps.arrmatey.shared.total
import com.dnfapps.arrmatey.shared.total_size
import com.dnfapps.arrmatey.shared.transfer
import com.dnfapps.arrmatey.shared.yes
import com.dnfapps.arrmatey.ui.components.InfoArea
import com.dnfapps.arrmatey.ui.components.downloads.SpeedSparklineCanvas
import com.dnfapps.arrmatey.utils.mokoString

@Composable
fun OverviewTabContent(
    item: DownloadItem,
    details: DownloadItemDetails?,
    speedHistory: List<Pair<Long, Long>> = emptyList(),
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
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

                if (speedHistory.size >= 2) {
                    Spacer(modifier = Modifier.height(12.dp))
                    SpeedSparklineCanvas(speedHistory = speedHistory)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "$ARROW_DOWN ${item.downloadSpeed.bytesAsFileSizeString()}/s",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        if (item.client.type.supportsUpload) {
                            Text(
                                text = "$ARROW_UP ${item.uploadSpeed.bytesAsFileSizeString()}/s",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary,
                            )
                        }
                    }
                }
            }
        }

        details?.pieces?.let {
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

        val transferList = buildList {
            details?.timeActive?.let { add(InfoItem(mokoString(MR.strings.time_active), mokoString(MR.strings.duration_minutes, (it / 60).toInt()))) }
            item.downloadedSession?.let { add(InfoItem(mokoString(MR.strings.session_downloaded), it.bytesAsFileSizeString())) }
            item.uploadedSession?.let { add(InfoItem(mokoString(MR.strings.session_uploaded), it.bytesAsFileSizeString())) }
            details?.seedsConnected?.let { add(InfoItem(mokoString(MR.strings.seeds), "$it (${details.seedsTotal ?: 0} ${mokoString(MR.strings.total).lowercase()})")) }
            details?.peersConnected?.let { add(InfoItem(mokoString(MR.strings.peers), "$it (${details.peersTotal ?: 0} ${mokoString(MR.strings.total).lowercase()})")) }
            details?.availability?.let { add(InfoItem(mokoString(MR.strings.availability), String.format("%.2f", it))) }
            details?.popularity?.let { add(InfoItem(mokoString(MR.strings.popularity), String.format("%.2f", it))) }
        }

        if (transferList.isNotEmpty()) {
            InfoArea(transferList, title = MR.strings.transfer)
        }
    }
}
