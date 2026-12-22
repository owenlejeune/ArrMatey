package com.dnfapps.arrmatey.ui.screens.settings

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.toAndroidDragEvent
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dnfapps.arrmatey.backup.viewmodel.BackupViewModel
import com.dnfapps.arrmatey.model.IconSource
import com.dnfapps.arrmatey.model.SettingItem
import com.dnfapps.arrmatey.shared.*
import com.dnfapps.arrmatey.shared.MR
import com.dnfapps.arrmatey.ui.components.SettingsGroup
import com.dnfapps.arrmatey.ui.components.navigation.BackButton
import com.dnfapps.arrmatey.ui.helpers.topSafeDrawing
import com.dnfapps.arrmatey.utils.MokoStrings
import com.dnfapps.arrmatey.utils.mokoString
import com.dnfapps.arrmatey.utils.navigationBarBottomInset
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupRestoreSettingsScreen(
    onBack: () -> Unit,
    onNavigateToOnboarding: () -> Unit,
    backupViewModel: BackupViewModel = koinViewModel(),
    moko: MokoStrings = koinInject(),
) {
    val context = LocalContext.current
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    var showExportDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var showGenerateQrSheet by remember { mutableStateOf(false) }
    var showScanQrSheet by remember { mutableStateOf(false) }
    var pendingImportData by remember { mutableStateOf<String?>(null) }
    var isQrImport by remember { mutableStateOf(false) }

    val exportLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.CreateDocument("application/json"),
            onResult = { uri ->
                uri?.let {
                    backupViewModel.exportData { encryptedData ->
                        context.contentResolver.openOutputStream(it)?.use { outputStream ->
                            outputStream.write(encryptedData.toByteArray())
                        }
                        Toast.makeText(context, moko.getString(MR.strings.export_ready), Toast.LENGTH_SHORT).show()
                    }
                }
            },
        )

    val importLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument(),
            onResult = { uri ->
                uri?.let {
                    val encryptedData =
                        context.contentResolver.openInputStream(it)?.use { inputStream ->
                            inputStream.readBytes().decodeToString()
                        }
                    if (encryptedData != null) {
                        backupViewModel.resetImportState()
                        pendingImportData = encryptedData
                        showImportDialog = true
                    }
                }
            },
        )

    @OptIn(ExperimentalFoundationApi::class)
    val dropTarget = remember {
        object : DragAndDropTarget {
            override fun onDrop(event: DragAndDropEvent): Boolean {
                val clipData = event.toAndroidDragEvent().clipData
                if (clipData != null && clipData.itemCount > 0) {
                    val uri = clipData.getItemAt(0).uri
                    if (uri != null) {
                        val encryptedData =
                            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                                inputStream.readBytes().decodeToString()
                            }
                        if (encryptedData != null) {
                            backupViewModel.resetImportState()
                            pendingImportData = encryptedData
                            isQrImport = false
                            showImportDialog = true
                            return true
                        }
                    }
                }
                return false
            }
        }
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text(text = mokoString(MR.strings.backup_restore)) },
                navigationIcon = { BackButton(onBack) },
                scrollBehavior = scrollBehavior,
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
        Column(
            modifier =
            Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .dragAndDropTarget(
                    shouldStartDragAndDrop = { true },
                    target = dropTarget,
                )
                .verticalScroll(rememberScrollState())
                .wrapContentWidth(Alignment.CenterHorizontally)
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = navigationBarBottomInset() + 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SettingsGroup(
                title = mokoString(MR.strings.backup_restore),
                items =
                listOf(
                    SettingItem(
                        icon = IconSource.Vector(Icons.Default.Upload),
                        title = mokoString(MR.strings.backup),
                        subtitle = mokoString(MR.strings.backup_description),
                        onClick = { showExportDialog = true },
                    ),
                    SettingItem(
                        icon = IconSource.Vector(Icons.Default.Download),
                        title = mokoString(MR.strings.restore),
                        subtitle = mokoString(MR.strings.restore_description),
                        onClick = { importLauncher.launch(arrayOf("application/json")) },
                    ),
                    SettingItem(
                        icon = IconSource.Vector(Icons.Default.QrCode),
                        title = mokoString(MR.strings.generate_qr_code),
                        subtitle = mokoString(MR.strings.generate_qr_code_description),
                        onClick = { showGenerateQrSheet = true },
                    ),
                    SettingItem(
                        icon = IconSource.Vector(Icons.Default.QrCodeScanner),
                        title = mokoString(MR.strings.scan_qr_code),
                        subtitle = mokoString(MR.strings.scan_qr_code_description),
                        onClick = { showScanQrSheet = true },
                    ),
                ),
            )

            SettingsGroup(
                title = mokoString(MR.strings.onboarding),
                items =
                listOf(
                    SettingItem(
                        icon = IconSource.Vector(Icons.Default.RocketLaunch),
                        title = mokoString(MR.strings.dev_settings_launch_onboarding),
                        onClick = onNavigateToOnboarding,
                    ),
                ),
            )
        }

        if (showExportDialog) {
            val exportState by backupViewModel.exportUiState.collectAsStateWithLifecycle()

            ExportDialog(
                exportState = exportState,
                onDismiss = { showExportDialog = false },
                onConfirm = {
                    showExportDialog = false
                    exportLauncher.launch(backupViewModel.getBackupFilename())
                },
                onPasswordChanged = { backupViewModel.setExportPassword(it) },
                onToggleIncludeInstancePreferences = { backupViewModel.toggleIncludePreferences() },
                onToggleIncludeTabPreferences = { backupViewModel.toggleIncludeTabPreferences() },
                onToggleIncludeUiPreferences = { backupViewModel.toggleIncludeUiPreferences() },
                onToggleIncludeIntegrationsPreferences = { backupViewModel.toggleIncludeIntegrationsPreferences() },
                onToggleInstanceSelection = { backupViewModel.toggleInstanceSelection(it) },
                onToggleDownloadClientSelection = { backupViewModel.toggleDownloadClientSelection(it) },
                onToggleCustomWebpageSelection = { backupViewModel.toggleCustomWebpageSelection(it) },
                onToggleMediaServerSelection = { backupViewModel.toggleMediaServerSelection(it) },
            )
        }

        if (showGenerateQrSheet) {
            val exportState by backupViewModel.exportUiState.collectAsStateWithLifecycle()

            GenerateQrCodeSheet(
                exportState = exportState,
                onDismiss = { showGenerateQrSheet = false },
                onGenerateExportData = { onReady ->
                    backupViewModel.exportQrData(onReady)
                },
                onToggleIncludeInstancePreferences = { backupViewModel.toggleIncludePreferences() },
                onToggleIncludeTabPreferences = { backupViewModel.toggleIncludeTabPreferences() },
                onToggleIncludeUiPreferences = { backupViewModel.toggleIncludeUiPreferences() },
                onToggleIncludeIntegrationsPreferences = { backupViewModel.toggleIncludeIntegrationsPreferences() },
                onToggleInstanceSelection = { backupViewModel.toggleInstanceSelection(it) },
                onToggleDownloadClientSelection = { backupViewModel.toggleDownloadClientSelection(it) },
                onToggleCustomWebpageSelection = { backupViewModel.toggleCustomWebpageSelection(it) },
                onToggleMediaServerSelection = { backupViewModel.toggleMediaServerSelection(it) },
            )
        }

        if (showScanQrSheet) {
            ScanQrCodeSheet(
                onDismiss = { showScanQrSheet = false },
                onQrScanned = { scannedString ->
                    showScanQrSheet = false
                    backupViewModel.resetImportState()
                    pendingImportData = scannedString
                    isQrImport = true
                    showImportDialog = true
                },
            )
        }

        if (showImportDialog) {
            val importState by backupViewModel.importUiState.collectAsStateWithLifecycle()

            ImportDialog(
                importState = importState,
                isQrImport = isQrImport,
                onDismiss = {
                    showImportDialog = false
                    pendingImportData = null
                    isQrImport = false
                    backupViewModel.resetImportState()
                },
                onPasswordChanged = { backupViewModel.setImportPassword(it) },
                onToggleInstanceSelection = { backupViewModel.toggleImportInstanceSelection(it) },
                onToggleDownloadClientSelection = { backupViewModel.toggleImportDownloadClientSelection(it) },
                onToggleCustomWebpageSelection = { backupViewModel.toggleImportCustomWebpageSelection(it) },
                onToggleImportMediaServerSelection = { backupViewModel.toggleImportMediaServerSelection(it) },
                onToggleImportInstancePreferences = { backupViewModel.toggleImportInstancePreferences() },
                onToggleImportTabPreferences = { backupViewModel.toggleImportTabPreferences() },
                onToggleImportUiPreferences = { backupViewModel.toggleImportUiPreferences() },
                onToggleImportIntegrationsPreferences = { backupViewModel.toggleImportIntegrationsPreferences() },
                onConfirmDecrypt = {
                    pendingImportData?.let { data ->
                        if (isQrImport) {
                            backupViewModel.prepareImportFromQr(data)
                        } else {
                            backupViewModel.prepareImport(data)
                        }
                    }
                },
                onConfirmImport = {
                    backupViewModel.executeImport {
                        showImportDialog = false
                        pendingImportData = null
                        isQrImport = false
                        Toast.makeText(context, moko.getString(MR.strings.import_complete), Toast.LENGTH_SHORT).show()
                    }
                },
            )
        }
    }
}
