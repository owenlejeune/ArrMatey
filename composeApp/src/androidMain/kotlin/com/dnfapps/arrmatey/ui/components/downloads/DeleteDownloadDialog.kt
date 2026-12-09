package com.dnfapps.arrmatey.ui.components.downloads

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dnfapps.arrmatey.datastore.PreferencesStore
import com.dnfapps.arrmatey.downloadclient.state.DownloadClientCommandState
import com.dnfapps.arrmatey.shared.MR
import com.dnfapps.arrmatey.shared.confirm
import com.dnfapps.arrmatey.shared.delete_files
import com.dnfapps.arrmatey.shared.no
import com.dnfapps.arrmatey.shared.remove_download_generic
import com.dnfapps.arrmatey.shared.remove_download_named
import com.dnfapps.arrmatey.shared.remove_downloads_count
import com.dnfapps.arrmatey.shared.yes
import com.dnfapps.arrmatey.ui.components.LabelledCheckbox
import com.dnfapps.arrmatey.ui.components.sheets.ArrDestructiveConfirmationSheet
import com.dnfapps.arrmatey.utils.mokoString
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeleteDownloadDialog(
    commandState: DownloadClientCommandState,
    onDismiss: () -> Unit,
    onConfirm: (Boolean) -> Unit,
    itemName: String? = null,
    selectedCount: Int? = null,
    preferencesStore: PreferencesStore = koinInject(),
) {
    val savedDeleteFiles by preferencesStore.downloadDeleteFiles.collectAsStateWithLifecycle(false)
    var deleteFiles by remember(savedDeleteFiles) { mutableStateOf(savedDeleteFiles) }

    val confirmationText = when {
        !itemName.isNullOrBlank() -> mokoString(MR.strings.remove_download_named, itemName)
        selectedCount != null && selectedCount > 0 -> mokoString(MR.strings.remove_downloads_count, selectedCount)
        else -> mokoString(MR.strings.remove_download_generic)
    }

    ArrDestructiveConfirmationSheet(
        onDismissRequest = onDismiss,
        onConfirm = {
            preferencesStore.setDownloadDeleteFiles(deleteFiles)
            onConfirm(deleteFiles)
        },
        title = mokoString(MR.strings.confirm),
        text = confirmationText,
        confirmText = mokoString(MR.strings.yes),
        dismissText = mokoString(MR.strings.no),
        confirmEnabled = commandState !is DownloadClientCommandState.Loading,
        inProgress = commandState is DownloadClientCommandState.Loading,
        content = {
            LabelledCheckbox(
                label = mokoString(MR.strings.delete_files),
                checked = deleteFiles,
                onCheckedChange = { deleteFiles = it },
            )
        },
    )
}
