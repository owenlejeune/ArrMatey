package com.dnfapps.arrmatey.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dnfapps.arrmatey.arr.viewmodel.EditInstanceViewModel
import com.dnfapps.arrmatey.database.dao.InsertResult
import com.dnfapps.arrmatey.shared.*
import com.dnfapps.arrmatey.shared.MR
import com.dnfapps.arrmatey.ui.helpers.topSafeDrawing
import com.dnfapps.arrmatey.utils.mokoString
import com.dnfapps.arrmatey.utils.navigationBarBottomInset
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditInstanceScreen(
    id: Long,
    viewModel: EditInstanceViewModel = koinViewModel(key = id.toString(), parameters = { parametersOf(id) }),
    onBack: () -> Unit = {},
    onDelete: () -> Unit = onBack,
) {
    val scope = rememberCoroutineScope()
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val instance by viewModel.instance.collectAsStateWithLifecycle()

    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.editResult) {
        if (uiState.editResult is InsertResult.Success) {
            onBack()
        }
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                scrollBehavior = scrollBehavior,
                title = { Text(text = mokoString(MR.strings.edit_instance)) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Default.ArrowBack,
                            contentDescription = mokoString(MR.strings.back),
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            confirmDelete = true
                        },
                        colors =
                        IconButtonDefaults.iconButtonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        ),
                        modifier = Modifier.padding(end = 4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = mokoString(MR.strings.delete),
                        )
                    }

                    Button(
                        onClick = {
                            scope.launch {
                                viewModel.updateInstance()
                            }
                        },
                        enabled = uiState.saveButtonEnabled && !uiState.testing,
                        modifier = Modifier.padding(end = 12.dp),
                    ) {
                        AnimatedContent(
                            targetState = uiState.testing,
                            label = "save_button",
                        ) { isTesting ->
                            if (isTesting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Text(text = mokoString(MR.strings.save))
                            }
                        }
                    }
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
    ) { contentPadding ->
        Column(
            modifier =
            Modifier
                .padding(contentPadding)
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .wrapContentWidth(Alignment.CenterHorizontally)
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = navigationBarBottomInset() + 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            instance?.let { instance ->
                ArrConfigurationScreen(
                    instanceType = instance.type,
                    uiState = uiState,
                    onApiEndpointChanged = { viewModel.setApiEndpoint(it) },
                    onApiKeyChanged = { viewModel.setApiKey(it) },
                    onNoApiKeyRequiredChanged = { viewModel.setNoApiKeyRequired(it) },
                    onInstanceLabelChanged = { viewModel.setInstanceLabel(it) },
                    onIsSlowInstanceChanged = { viewModel.setIsSlowInstance(it) },
                    onCustomTimeoutChanged = { viewModel.setCustomTimeout(it) },
                    onHeadersChanged = { viewModel.updateHeaders(it) },
                    onLocalNetworkEnabledChanged = { viewModel.setLocalNetworkEnabled(it) },
                    onLocalNetworkUrlChanged = { viewModel.setLocalNetworkUrl(it) },
                    onLocalNetworkSsidChanged = { viewModel.setLocalNetworkSsids(it) },
                    onTestLocalConnection = { viewModel.testLocalConnection() },
                    onToggleNotificationsEnabled = { viewModel.toggleNotificationsEnabled() },
                    onSeerrAuthTypeChanged = { viewModel.setSeerrAuthType(it) },
                    onLoginLocal = { email, pass -> viewModel.loginLocal(email, pass) },
                    onLoginPlex = { token -> viewModel.loginPlex(token) },
                    onLoginJellyfin = { user, pass -> viewModel.loginJellyfin(user, pass) },
                    onStartQuickConnect = { viewModel.startJellyfinQuickConnect() },
                    onCancelQuickConnect = { viewModel.cancelJellyfinQuickConnect() },
                    onPlexTokenChange = { viewModel.setPlexToken(it) },
                    onStartPlexSignIn = { onOpenUrl -> viewModel.startPlexSignIn(onOpenUrl) },
                    onCancelPlexSignIn = { viewModel.cancelPlexSignIn() },
                    onClearAuthSession = { viewModel.clearAuthSession() },
                    onTlsTrustModeChanged = { viewModel.setTlsTrustMode(it) },
                    onCustomCaCertificateChanged = { viewModel.setCustomCaCertificate(it) },
                )
            }

            if (confirmDelete) {
                AlertDialog(
                    onDismissRequest = { confirmDelete = false },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                scope.launch {
                                    instance?.let { instance ->
                                        viewModel.deleteInstance(instance)
                                        onDelete()
                                    }
                                }
                            },
                        ) { Text(mokoString(MR.strings.yes)) }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = {
                                confirmDelete = false
                            },
                        ) { Text(mokoString(MR.strings.no)) }
                    },
                    title = { Text(mokoString(MR.strings.confirm)) },
                    text = {
                        Text(mokoString(MR.strings.confirm_delete_instance, instance?.label ?: ""))
                    },
                )
            }
        }
    }
}
