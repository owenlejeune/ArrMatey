package com.dnfapps.arrmatey.ui.components.downloads

import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dnfapps.arrmatey.downloadclient.model.DownloadClient
import com.dnfapps.arrmatey.downloadclient.state.DownloadClientCommandState
import com.dnfapps.arrmatey.shared.MR
import com.dnfapps.arrmatey.shared.add_download
import com.dnfapps.arrmatey.shared.category_optional
import com.dnfapps.arrmatey.shared.close
import com.dnfapps.arrmatey.shared.magnet_or_url
import com.dnfapps.arrmatey.shared.save_path_optional
import com.dnfapps.arrmatey.shared.select_file
import com.dnfapps.arrmatey.shared.start_paused
import com.dnfapps.arrmatey.utils.mokoString
import dev.icerock.moko.resources.compose.painterResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddDownloadSheet(
    clients: List<DownloadClient>,
    commandState: DownloadClientCommandState,
    onDismiss: () -> Unit,
    onConfirm: (
        clientId: Long,
        urlOrMagnet: String?,
        fileBytes: ByteArray?,
        fileName: String?,
        category: String?,
        savePath: String?,
        paused: Boolean,
    ) -> Unit,
) {
    val context = LocalContext.current
    var selectedClientId by remember(clients) { mutableStateOf(clients.firstOrNull()?.id) }
    val selectedClient = clients.firstOrNull { it.id == selectedClientId } ?: clients.firstOrNull()

    var urlOrMagnet by remember { mutableStateOf("") }
    var selectedFileBytes by remember { mutableStateOf<ByteArray?>(null) }
    var selectedFileName by remember { mutableStateOf<String?>(null) }
    var category by remember { mutableStateOf("") }
    var savePath by remember { mutableStateOf("") }
    var startPaused by remember { mutableStateOf(false) }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            if (bytes != null) {
                selectedFileBytes = bytes
                var name: String? = null
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                            if (idx >= 0) name = cursor.getString(idx)
                        }
                    }
                selectedFileName = name ?: uri.lastPathSegment ?: "download"
            }
        }
    }

    val isSubmitting = commandState is DownloadClientCommandState.Loading
    val canSubmit = selectedClient != null &&
        (urlOrMagnet.isNotBlank() || selectedFileBytes != null) &&
        !isSubmitting

    ModalBottomSheet(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = mokoString(MR.strings.add_download),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )

            if (clients.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    clients.forEach { client ->
                        FilterChip(
                            selected = selectedClient?.id == client.id,
                            onClick = { selectedClientId = client.id },
                            leadingIcon = {
                                Image(
                                    painter = painterResource(client.type.icon),
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            label = { Text(client.label) },
                        )
                    }
                }
            }

            OutlinedTextField(
                value = urlOrMagnet,
                onValueChange = { urlOrMagnet = it },
                label = { Text(mokoString(MR.strings.magnet_or_url)) },
                singleLine = false,
                maxLines = 3,
                modifier = Modifier.fillMaxWidth(),
                enabled = !isSubmitting,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { filePicker.launch(arrayOf("*/*")) },
                    enabled = !isSubmitting,
                ) {
                    Icon(
                        imageVector = Icons.Default.AttachFile,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(mokoString(MR.strings.select_file))
                }

                selectedFileName?.let { fileName ->
                    InputChip(
                        selected = true,
                        onClick = {
                            selectedFileBytes = null
                            selectedFileName = null
                        },
                        label = {
                            Text(
                                text = fileName,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = mokoString(MR.strings.close),
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        modifier = Modifier.weight(1f, fill = false),
                    )
                }
            }

            OutlinedTextField(
                value = category,
                onValueChange = { category = it },
                label = { Text(mokoString(MR.strings.category_optional)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                enabled = !isSubmitting,
            )

            if (selectedClient?.type?.isTorrent != false) {
                OutlinedTextField(
                    value = savePath,
                    onValueChange = { savePath = it },
                    label = { Text(mokoString(MR.strings.save_path_optional)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isSubmitting,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = mokoString(MR.strings.start_paused),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Switch(
                    checked = startPaused,
                    onCheckedChange = { startPaused = it },
                    enabled = !isSubmitting,
                )
            }

            Button(
                onClick = {
                    val client = selectedClient ?: return@Button
                    onConfirm(
                        client.id,
                        urlOrMagnet.takeIf { it.isNotBlank() },
                        selectedFileBytes,
                        selectedFileName,
                        category.takeIf { it.isNotBlank() },
                        savePath.takeIf { it.isNotBlank() },
                        startPaused,
                    )
                },
                enabled = canSubmit,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(mokoString(MR.strings.add_download))
            }

            Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
        }
    }
}
