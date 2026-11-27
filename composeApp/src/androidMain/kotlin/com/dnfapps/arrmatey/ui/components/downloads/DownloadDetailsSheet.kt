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
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dnfapps.arrmatey.compose.utils.bytesAsFileSizeString
import com.dnfapps.arrmatey.downloadclient.model.DownloadItem
import com.dnfapps.arrmatey.model.InfoItem
import com.dnfapps.arrmatey.shared.*
import com.dnfapps.arrmatey.ui.components.InfoArea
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
    onClose: (() -> Unit)? = null,
) {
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

        LinearProgressIndicator(
            progress = { item.progress.toFloat() },
            modifier = Modifier.fillMaxWidth().height(8.dp),
        )

        if (speedHistory.size >= 2) {
            Text(
                text = mokoString(MR.strings.activity),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            SpeedSparklineCanvas(
                speedHistory = speedHistory,
                modifier = Modifier.fillMaxWidth().height(60.dp),
            )
        }

        val details = buildList {
            add(InfoItem(mokoString(MR.strings.status), mokoString(item.status.resource)))
            add(InfoItem(mokoString(MR.strings.progress), "${(item.progress * 100).toInt()}%"))
            add(InfoItem(mokoString(MR.strings.size), item.size.bytesAsFileSizeString()))
            add(InfoItem(mokoString(MR.strings.downloaded), item.downloaded.bytesAsFileSizeString()))
            add(InfoItem(mokoString(MR.strings.download_speed), "${item.downloadSpeed.bytesAsFileSizeString()}/s"))
            add(InfoItem(mokoString(MR.strings.upload_speed), "${item.uploadSpeed.bytesAsFileSizeString()}/s"))

            item.uploadedSession?.let {
                add(InfoItem(mokoString(MR.strings.session_uploaded), it.bytesAsFileSizeString()))
            }
            item.downloadedSession?.let {
                add(InfoItem(mokoString(MR.strings.session_downloaded), it.bytesAsFileSizeString()))
            }
            if (item.category.isNotBlank()) {
                add(InfoItem(mokoString(MR.strings.category), item.category))
            }
        }

        InfoArea(details, title = MR.strings.session)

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
