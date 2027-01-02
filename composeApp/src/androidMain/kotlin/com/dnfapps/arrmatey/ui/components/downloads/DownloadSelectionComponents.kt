package com.dnfapps.arrmatey.ui.components.downloads

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Deselect
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.dnfapps.arrmatey.compose.utils.breakable
import com.dnfapps.arrmatey.shared.*
import com.dnfapps.arrmatey.shared.MR
import com.dnfapps.arrmatey.ui.components.SelectionToolbarIconAction
import com.dnfapps.arrmatey.ui.helpers.topSafeDrawing
import com.dnfapps.arrmatey.utils.mokoPlural
import com.dnfapps.arrmatey.utils.mokoString

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadSelectionTopBar(
    count: Int,
    onClose: () -> Unit,
    onSelectAll: () -> Unit,
    isAllSelected: Boolean,
) {
    TopAppBar(
        title = {
            Text(
                text = mokoPlural(MR.plurals.selected_count, count),
            )
        },
        navigationIcon = {
            IconButton(onClick = onClose) {
                Icon(Icons.Default.Close, contentDescription = mokoString(MR.strings.close))
            }
        },
        actions = {
            IconButton(onClick = onSelectAll) {
                Icon(
                    imageVector = if (isAllSelected) Icons.Default.Deselect else Icons.Default.SelectAll,
                    contentDescription = mokoString(if (isAllSelected) MR.strings.deselect_all else MR.strings.select_all),
                )
            }
        },
        windowInsets = WindowInsets.topSafeDrawing,
    )
}

@Composable
fun DownloadSelectionBottomBar(
    onPause: () -> Unit,
    onResume: () -> Unit,
    onDelete: () -> Unit,
    showForceStart: Boolean = false,
    onForceStart: (() -> Unit)? = null,
    showRecheck: Boolean = false,
    onRecheck: (() -> Unit)? = null,
) {
    SelectionToolbarIconAction(
        icon = Icons.Default.Pause,
        label = mokoString(MR.strings.pause),
        onClick = onPause,
    )
    SelectionToolbarIconAction(
        icon = Icons.Default.PlayArrow,
        label = mokoString(MR.strings.resume),
        onClick = onResume,
    )
    if (showForceStart && onForceStart != null) {
        SelectionToolbarIconAction(
            icon = Icons.Default.Bolt,
            label = mokoString(MR.strings.force_start),
            onClick = onForceStart,
        )
    }
    if (showRecheck && onRecheck != null) {
        SelectionToolbarIconAction(
            icon = Icons.Default.Sync,
            label = mokoString(MR.strings.recheck),
            onClick = onRecheck,
        )
    }
    SelectionToolbarIconAction(
        icon = Icons.Default.Delete,
        label = mokoString(MR.strings.delete),
        onClick = onDelete,
        isDestructive = true,
    )
}

@Composable
fun DownloadSelectionActionItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    isError: Boolean = false,
) {
    Button(
        onClick = onClick,
        colors =
        if (isError) {
            ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
            )
        } else {
            ButtonDefaults.filledTonalButtonColors()
        },
        enabled = enabled,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.padding(end = 6.dp),
        )
        Text(
            text = label.breakable(),
        )
    }
}
