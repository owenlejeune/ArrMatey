package com.dnfapps.arrmatey.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dnfapps.arrmatey.arr.viewmodel.AddInstanceViewModel
import com.dnfapps.arrmatey.database.dao.InsertResult
import com.dnfapps.arrmatey.instances.model.InstanceType
import com.dnfapps.arrmatey.shared.*
import com.dnfapps.arrmatey.shared.MR
import com.dnfapps.arrmatey.ui.components.DropdownPicker
import com.dnfapps.arrmatey.ui.components.InstanceInfoCard
import com.dnfapps.arrmatey.ui.helpers.safeSystemAndCutout
import com.dnfapps.arrmatey.ui.helpers.topSafeDrawing
import com.dnfapps.arrmatey.utils.mokoString
import dev.icerock.moko.resources.compose.painterResource
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddInstanceScreen(
    initialType: InstanceType = InstanceType.Sonarr,
    isTypeLocked: Boolean = false,
    viewModel: AddInstanceViewModel = koinViewModel(),
    onBack: () -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedInstanceType = uiState.selectedInstanceType

    LaunchedEffect(initialType, isTypeLocked) {
        viewModel.ensureInitialized(initialType, isTypeLocked)
    }

    LaunchedEffect(uiState.createResult) {
        if (uiState.createResult is InsertResult.Success) {
            viewModel.reset()
            onBack()
        }
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text(text = mokoString(MR.strings.add_instance)) },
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
                    if (uiState.hasUnsavedDraft) {
                        TextButton(
                            onClick = { viewModel.clearForm() },
                            enabled = !uiState.testing,
                        ) {
                            Text(text = mokoString(MR.strings.clear))
                        }
                    }
                    FilledTonalButton(
                        onClick = {
                            scope.launch {
                                viewModel.createInstance(selectedInstanceType)
                            }
                        },
                        enabled = uiState.saveButtonEnabled && !uiState.testing,
                        modifier = Modifier.padding(end = 16.dp),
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
                scrollBehavior = scrollBehavior,
                windowInsets = WindowInsets.topSafeDrawing,
                colors =
                TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        contentWindowInsets = WindowInsets.safeSystemAndCutout,
    ) { contentPadding ->
        Column(
            modifier =
            Modifier
                .fillMaxSize()
                .padding(contentPadding)
                .imePadding()
                .padding(horizontal = 24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            AnimatedVisibility(
                visible = uiState.shouldShowInfoCard(selectedInstanceType),
            ) {
                InstanceInfoCard(selectedInstanceType) {
                    viewModel.dismissInfoCard(selectedInstanceType)
                }
            }

            DropdownPicker(
                modifier = Modifier.fillMaxWidth(),
                options = InstanceType.entries,
                selectedOption = selectedInstanceType,
                onOptionSelected = { viewModel.selectInstanceType(it) },
                optionLeadingContent = { instanceType ->
                    Icon(
                        painter = painterResource(instanceType.icon),
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        tint = Color.Unspecified,
                    )
                },
                enabled = !isTypeLocked,
                label = {
                    Text(
                        text = mokoString(MR.strings.instance_type),
                        style = MaterialTheme.typography.labelLarge,
                    )
                },
            )

            ArrConfigurationScreen(
                instanceType = selectedInstanceType,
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
                onLocalNetworkSsidChanged = { viewModel.setLocalNetworkSsid(it) },
                onTestLocalConnection = { viewModel.testLocalConnection(selectedInstanceType) },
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
    }
}
