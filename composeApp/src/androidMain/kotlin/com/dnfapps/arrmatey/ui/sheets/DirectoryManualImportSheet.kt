package com.dnfapps.arrmatey.ui.sheets

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dnfapps.arrmatey.arr.api.model.ManualImportFile
import com.dnfapps.arrmatey.arr.api.model.ManualImportMode
import com.dnfapps.arrmatey.arr.viewmodel.ActivityQueueViewModel
import com.dnfapps.arrmatey.database.InstanceRepository
import com.dnfapps.arrmatey.instances.model.Instance
import com.dnfapps.arrmatey.shared.MR
import com.dnfapps.arrmatey.shared.browse_folder
import com.dnfapps.arrmatey.shared.cancel
import com.dnfapps.arrmatey.shared.close
import com.dnfapps.arrmatey.shared.error_enter_folder_path
import com.dnfapps.arrmatey.shared.filter_existing_files
import com.dnfapps.arrmatey.shared.filter_existing_files_description
import com.dnfapps.arrmatey.shared.folder_path
import com.dnfapps.arrmatey.shared.folder_path_placeholder
import com.dnfapps.arrmatey.shared.import_mode
import com.dnfapps.arrmatey.shared.interactive_import
import com.dnfapps.arrmatey.shared.manual_import
import com.dnfapps.arrmatey.shared.manual_import_directory_description
import com.dnfapps.arrmatey.shared.service
import com.dnfapps.arrmatey.ui.components.ArrFullScreenDialog
import com.dnfapps.arrmatey.ui.components.DropdownPicker
import com.dnfapps.arrmatey.ui.components.navigation.BackButton
import com.dnfapps.arrmatey.ui.helpers.topSafeDrawing
import com.dnfapps.arrmatey.utils.MokoStrings
import com.dnfapps.arrmatey.utils.mokoString
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/**
 * Full-screen Navigation 3 screen for multi-step Directory Manual Import -> Interactive Import.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManualImportScreen(
    initialInstanceId: Long? = null,
    onBack: () -> Unit,
    instanceRepository: InstanceRepository = koinInject(),
    viewModel: ActivityQueueViewModel = koinViewModel(),
) {
    val allInstances by instanceRepository.allInstancesFlow.collectAsStateWithLifecycle()
    val supportedInstances = remember(allInstances) { allInstances.filter { it.supportsManualImport } }
    var scannedFiles by remember { mutableStateOf<List<ManualImportFile>?>(null) }

    BackHandler(enabled = scannedFiles != null) {
        scannedFiles = null
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    BackButton(
                        onClick = {
                            if (scannedFiles != null) {
                                scannedFiles = null
                            } else {
                                onBack()
                            }
                        },
                    )
                },
                title = {
                    Text(
                        text =
                        mokoString(
                            if (scannedFiles != null) MR.strings.interactive_import else MR.strings.manual_import,
                        ),
                    )
                },
                windowInsets = WindowInsets.topSafeDrawing,
                colors =
                TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        contentWindowInsets = WindowInsets.topSafeDrawing,
    ) { paddingValues ->
        Box(
            modifier =
            Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentAlignment = Alignment.TopCenter,
        ) {
            Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxSize()) {
                DirectoryManualImportFlowContent(
                    instances = supportedInstances,
                    initialInstanceId = initialInstanceId,
                    scannedFiles = scannedFiles,
                    onScannedFilesChanged = { scannedFiles = it },
                    onDismiss = onBack,
                    onSuccess = {
                        viewModel.refresh()
                        onBack()
                    },
                    viewModel = viewModel,
                    showHeader = false,
                )
            }
        }
    }
}

@Composable
fun DirectoryManualImportSheet(
    instances: List<Instance>,
    initialInstanceId: Long? = null,
    onDismiss: () -> Unit,
    onSuccess: () -> Unit,
    viewModel: ActivityQueueViewModel = koinViewModel(),
) {
    var scannedFiles by remember { mutableStateOf<List<ManualImportFile>?>(null) }

    ArrFullScreenDialog(
        onDismissRequest = {
            if (scannedFiles != null) {
                scannedFiles = null
            } else {
                onDismiss()
            }
        },
    ) {
        DirectoryManualImportFlowContent(
            instances = instances,
            initialInstanceId = initialInstanceId,
            scannedFiles = scannedFiles,
            onScannedFilesChanged = { scannedFiles = it },
            onDismiss = onDismiss,
            onSuccess = {
                onSuccess()
                onDismiss()
            },
            viewModel = viewModel,
            showHeader = true,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DirectoryManualImportFlowContent(
    instances: List<Instance>,
    initialInstanceId: Long?,
    scannedFiles: List<ManualImportFile>?,
    onScannedFilesChanged: (List<ManualImportFile>?) -> Unit,
    onDismiss: () -> Unit,
    onSuccess: () -> Unit,
    viewModel: ActivityQueueViewModel,
    showHeader: Boolean,
    moko: MokoStrings = koinInject(),
) {
    var selectedInstanceId by rememberSaveable {
        mutableLongStateOf(initialInstanceId ?: instances.firstOrNull()?.id ?: 0L)
    }
    LaunchedEffect(instances, initialInstanceId) {
        if (instances.none { it.id == selectedInstanceId }) {
            selectedInstanceId = initialInstanceId?.takeIf { id -> instances.any { it.id == id } }
                ?: instances.firstOrNull()?.id
                ?: 0L
        }
    }
    var folderPath by rememberSaveable { mutableStateOf("") }
    var importMode by rememberSaveable { mutableStateOf(ManualImportMode.Move) }
    var filterExisting by rememberSaveable { mutableStateOf(true) }
    var showFilesystemBrowser by rememberSaveable { mutableStateOf(false) }
    var isWorking by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val selectedInstance = instances.firstOrNull { it.id == selectedInstanceId }

    if (scannedFiles != null) {
        InteractiveImportContent(
            instance = selectedInstance,
            folderPath = folderPath,
            importMode = importMode,
            initialFiles = scannedFiles,
            onSuccess = onSuccess,
            viewModel = viewModel,
            onDismiss = if (showHeader) onDismiss else null,
            showHeader = showHeader,
            modifier = Modifier.padding(top = if (showHeader) 16.dp else 8.dp),
        )
    } else {
        Column(
            modifier =
            Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(top = if (showHeader) 16.dp else 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (showHeader) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = mokoString(MR.strings.manual_import),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = mokoString(MR.strings.close))
                    }
                }
            }

            Text(
                text = mokoString(MR.strings.manual_import_directory_description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (instances.isNotEmpty()) {
                DropdownPicker(
                    options = instances,
                    selectedOption = selectedInstance,
                    onOptionSelected = { selectedInstanceId = it.id },
                    label = { Text(mokoString(MR.strings.service)) },
                    getOptionLabel = { it.label },
                    enabled = instances.size > 1,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            OutlinedTextField(
                value = folderPath,
                onValueChange = { folderPath = it },
                label = { Text(mokoString(MR.strings.folder_path)) },
                placeholder = { Text(mokoString(MR.strings.folder_path_placeholder)) },
                modifier = Modifier.fillMaxWidth(),
                trailingIcon = {
                    IconButton(onClick = { showFilesystemBrowser = true }) {
                        Icon(Icons.Default.Folder, contentDescription = mokoString(MR.strings.browse_folder))
                    }
                },
            )

            val importModes = ManualImportMode.entries
            DropdownPicker(
                options = importModes,
                selectedOption = importMode,
                onOptionSelected = { importMode = it },
                label = { Text(mokoString(MR.strings.import_mode)) },
                getOptionLabel = { mokoString(it.label) },
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = mokoString(MR.strings.filter_existing_files),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = mokoString(MR.strings.filter_existing_files_description),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = filterExisting,
                    onCheckedChange = { filterExisting = it },
                )
            }

            if (errorMessage != null) {
                Text(
                    text = errorMessage ?: "",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(onClick = onDismiss) {
                    Text(mokoString(MR.strings.cancel))
                }
                Spacer(Modifier.width(12.dp))
                Button(
                    shapes = ButtonDefaults.shapes(),
                    onClick = {
                        val trimmed = folderPath.trim()
                        if (trimmed.isBlank()) {
                            errorMessage = moko.getString(MR.strings.error_enter_folder_path)
                            return@Button
                        }
                        isWorking = true
                        errorMessage = null
                        viewModel.scanManualImportFolder(
                            instanceId = selectedInstanceId,
                            folderPath = trimmed,
                            filterExisting = filterExisting,
                            onSuccess = { files ->
                                isWorking = false
                                onScannedFilesChanged(files)
                            },
                            onError = { msg ->
                                isWorking = false
                                errorMessage = msg
                            },
                        )
                    },
                    enabled = folderPath.isNotBlank() && !isWorking,
                ) {
                    if (isWorking) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = LocalContentColor.current,
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(mokoString(MR.strings.interactive_import))
                }
            }
        }
    }

    if (showFilesystemBrowser) {
        RemoteFilesystemBrowserSheet(
            instanceId = selectedInstanceId,
            initialPath = folderPath.takeIf { it.isNotBlank() },
            onSelectPath = { folderPath = it },
            onDismiss = { showFilesystemBrowser = false },
        )
    }
}
