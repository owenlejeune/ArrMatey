package com.dnfapps.arrmatey.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RssFeed
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.dnfapps.arrmatey.shared.*
import com.dnfapps.arrmatey.shared.MR
import com.dnfapps.arrmatey.utils.mokoString

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun InstanceOptionsMenu(
    modifier: Modifier = Modifier,
    onViewWebGui: () -> Unit,
    onRunRssSync: () -> Unit,
    onSearchAllMissing: () -> Unit,
    onSearchFiltered: (() -> Unit)? = null,
    onUpdateLibrary: () -> Unit,
    onBackupDatabase: () -> Unit,
    onManualImport: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    trigger: @Composable (onClick: () -> Unit) -> Unit = { onClick ->
        IconButton(onClick = onClick) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = mokoString(MR.strings.more_options),
            )
        }
    },
) {
    var expanded by remember { mutableStateOf(false) }
    val groupInteractionSource = remember { MutableInteractionSource() }

    Box(modifier = modifier) {
        trigger { expanded = true }

        DropdownMenuPopup(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            DropdownMenuGroup(
                shapes = MenuDefaults.groupShape(0, 1),
                interactionSource = groupInteractionSource,
            ) {
                DropdownMenuItem(
                    text = { Text(mokoString(MR.strings.view_web_gui)) },
                    shapes = MenuDefaults.itemShape(0, 1),
                    selected = false,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Language,
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        expanded = false
                        onViewWebGui()
                    },
                )

                DropdownMenuItem(
                    text = { Text(mokoString(MR.strings.run_rss_sync)) },
                    shapes = MenuDefaults.itemShape(0, 1),
                    selected = false,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.RssFeed,
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        expanded = false
                        onRunRssSync()
                    },
                )

                DropdownMenuItem(
                    text = { Text(mokoString(MR.strings.search_all_missing)) },
                    shapes = MenuDefaults.itemShape(0, 1),
                    selected = false,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        expanded = false
                        onSearchAllMissing()
                    },
                )

                if (onSearchFiltered != null) {
                    DropdownMenuItem(
                        text = { Text(mokoString(MR.strings.search_filtered)) },
                        shapes = MenuDefaults.itemShape(0, 1),
                        selected = false,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.FilterAlt,
                                contentDescription = null,
                            )
                        },
                        onClick = {
                            expanded = false
                            onSearchFiltered()
                        },
                    )
                }

                if (onManualImport != null) {
                    DropdownMenuItem(
                        text = { Text(mokoString(MR.strings.manual_import)) },
                        shapes = MenuDefaults.itemShape(0, 1),
                        selected = false,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = null,
                            )
                        },
                        onClick = {
                            expanded = false
                            onManualImport()
                        },
                    )
                }

                DropdownMenuItem(
                    text = { Text(mokoString(MR.strings.update_library)) },
                    shapes = MenuDefaults.itemShape(0, 1),
                    selected = false,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        expanded = false
                        onUpdateLibrary()
                    },
                )

                DropdownMenuItem(
                    text = { Text(mokoString(MR.strings.backup_database)) },
                    shapes = MenuDefaults.itemShape(0, 1),
                    selected = false,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Backup,
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        expanded = false
                        onBackupDatabase()
                    },
                )

                if (onDelete != null) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = mokoString(MR.strings.delete),
                                color = MaterialTheme.colorScheme.error,
                            )
                        },
                        shapes = MenuDefaults.itemShape(0, 1),
                        selected = false,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                            )
                        },
                        onClick = {
                            expanded = false
                            onDelete()
                        },
                    )
                }
            }
        }
    }
}
