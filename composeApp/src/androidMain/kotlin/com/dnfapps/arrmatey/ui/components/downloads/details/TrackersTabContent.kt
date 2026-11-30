package com.dnfapps.arrmatey.ui.components.downloads.details

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dnfapps.arrmatey.downloadclient.model.DownloadTracker
import com.dnfapps.arrmatey.shared.MR
import com.dnfapps.arrmatey.shared.downloaded
import com.dnfapps.arrmatey.shared.leeches
import com.dnfapps.arrmatey.shared.peers
import com.dnfapps.arrmatey.shared.seeds
import com.dnfapps.arrmatey.utils.mokoString
import dev.icerock.moko.resources.StringResource

@Composable
fun TrackersTabContent(
    trackers: List<DownloadTracker>,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        trackers.forEach { tracker ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = tracker.url,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TrackerStatColumn(label = MR.strings.peers, value = "${tracker.peers}")
                        TrackerStatColumn(label = MR.strings.seeds, value = "${tracker.seeds}")
                        TrackerStatColumn(label = MR.strings.leeches, value = "${tracker.leeches}")
                        TrackerStatColumn(label = MR.strings.downloaded, value = "${tracker.downloaded}")
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackerStatColumn(
    label: StringResource,
    value: String,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        )
        Text(
            text = mokoString(label),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
