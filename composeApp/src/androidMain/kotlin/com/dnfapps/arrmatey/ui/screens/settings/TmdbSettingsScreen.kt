package com.dnfapps.arrmatey.ui.screens.settings

import android.content.Intent
import android.content.pm.verify.domain.DomainVerificationManager
import android.content.pm.verify.domain.DomainVerificationUserState
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dnfapps.arrmatey.arr.viewmodel.MoreScreenViewModel
import com.dnfapps.arrmatey.model.IconSource
import com.dnfapps.arrmatey.model.OperationStatus
import com.dnfapps.arrmatey.model.SettingItem
import com.dnfapps.arrmatey.shared.*
import com.dnfapps.arrmatey.shared.MR
import com.dnfapps.arrmatey.tmdb.api.model.TmdbRegionItem
import com.dnfapps.arrmatey.tmdb.api.model.TmdbRegions
import com.dnfapps.arrmatey.ui.components.AMOutlinedTextField
import com.dnfapps.arrmatey.ui.components.DropdownPicker
import com.dnfapps.arrmatey.ui.components.SettingsGroup
import com.dnfapps.arrmatey.ui.components.navigation.BackButton
import com.dnfapps.arrmatey.ui.helpers.topSafeDrawing
import com.dnfapps.arrmatey.utils.mokoString
import com.dnfapps.arrmatey.utils.navigationBarBottomInset
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TmdbSettingsScreen(
    onBack: () -> Unit,
    viewModel: MoreScreenViewModel = koinViewModel(),
) {
    val context = LocalContext.current
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val scope = rememberCoroutineScope()

    val tmdbState by viewModel.tmdbSettingsUiState.collectAsStateWithLifecycle()
    var isTesting by remember { mutableStateOf(false) }

    val primaryColor = MaterialTheme.colorScheme.primary
    val linkUrl = "https://www.themoviedb.org/settings/api"
    val baseDesc = mokoString(MR.strings.tmdb_api_key_description)
    val obtainDesc = mokoString(MR.strings.obtain_api_key_at, linkUrl)
    val linkIndex = obtainDesc.indexOf(linkUrl)

    val descriptionText = remember(baseDesc, obtainDesc, primaryColor) {
        buildAnnotatedString {
            append(baseDesc)
            append(" ")
            if (linkIndex >= 0) {
                append(obtainDesc.substring(0, linkIndex))
                withLink(
                    LinkAnnotation.Url(
                        url = linkUrl,
                        styles = TextLinkStyles(
                            style = SpanStyle(
                                color = primaryColor,
                                textDecoration = TextDecoration.Underline,
                            ),
                        ),
                    ),
                ) {
                    append(linkUrl)
                }
                append(obtainDesc.substring(linkIndex + linkUrl.length))
            } else {
                append(obtainDesc)
            }
        }
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text(text = mokoString(MR.strings.tmdb_integration)) },
                navigationIcon = { BackButton(onBack) },
                scrollBehavior = scrollBehavior,
                windowInsets = WindowInsets.topSafeDrawing,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        contentWindowInsets = WindowInsets.topSafeDrawing,
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .wrapContentWidth(Alignment.CenterHorizontally)
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = navigationBarBottomInset() + 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Key,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = mokoString(MR.strings.tmdb_api_key),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f),
                        )
                        if (!tmdbState.apiKey.isNullOrBlank()) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    Text(
                        text = descriptionText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    AMOutlinedTextField(
                        value = tmdbState.keyInput,
                        onValueChange = { viewModel.updateTmdbKeyInput(it) },
                        label = mokoString(MR.strings.tmdb_api_key),
                        placeholder = mokoString(MR.strings.tmdb_api_key_placeholder),
                        singleLine = true,
                        trailingIcon = if (tmdbState.keyInput.isNotEmpty()) {
                            {
                                IconButton(onClick = { viewModel.updateTmdbKeyInput("") }) {
                                    Icon(
                                        imageVector = Icons.Default.Clear,
                                        contentDescription = null,
                                    )
                                }
                            }
                        } else null,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (!tmdbState.apiKey.isNullOrBlank()) {
                            TextButton(
                                onClick = {
                                    viewModel.setTmdbApiKey(null)
                                },
                            ) {
                                Text(
                                    text = mokoString(MR.strings.delete),
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }

                        val connSuccessMsg = mokoString(MR.strings.connection_success)
                        val connFailedMsg = mokoString(MR.strings.connection_failed)
                        OutlinedButton(
                            onClick = {
                                if (tmdbState.keyInput.isBlank()) return@OutlinedButton
                                scope.launch {
                                    isTesting = true
                                    viewModel.testTmdbApiKey(tmdbState.keyInput).collect { status ->
                                        if (status is OperationStatus.Success) {
                                            Toast.makeText(context, connSuccessMsg, Toast.LENGTH_SHORT).show()
                                            isTesting = false
                                        } else if (status is OperationStatus.Error) {
                                            Toast.makeText(context, status.message ?: connFailedMsg, Toast.LENGTH_SHORT).show()
                                            isTesting = false
                                        }
                                    }
                                }
                            },
                            enabled = tmdbState.keyInput.isNotBlank() && !isTesting,
                        ) {
                            if (isTesting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Text(mokoString(MR.strings.test))
                            }
                        }

                        val apiKeySavedMsg = mokoString(MR.strings.tmdb_api_key_saved)
                        Button(
                            onClick = {
                                viewModel.saveTmdbApiKey()
                                Toast.makeText(context, apiKeySavedMsg, Toast.LENGTH_SHORT).show()
                            },
                            enabled = tmdbState.keyInput.isNotBlank() && tmdbState.keyInput != (tmdbState.apiKey ?: ""),
                        ) {
                            Text(mokoString(MR.strings.save))
                        }
                    }
                }
            }

            Card(
                shape = MaterialTheme.shapes.extraLarge,
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Public,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = mokoString(MR.strings.tmdb_watch_provider_region),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }

                    Text(
                        text = mokoString(MR.strings.tmdb_watch_provider_region_description),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    val currentRegionItem = remember(tmdbState.region) {
                        TmdbRegions.defaultList.find { it.code == tmdbState.region }
                            ?: TmdbRegionItem(tmdbState.region, tmdbState.region)
                    }

                    DropdownPicker(
                        options = TmdbRegions.defaultList,
                        selectedOption = currentRegionItem,
                        onOptionSelected = { selected ->
                            viewModel.setTmdbRegion(selected.code)
                        },
                        getOptionLabel = { it.name },
                        label = { Text(text = mokoString(MR.strings.tmdb_watch_provider_region)) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            SettingsGroup(
                title = mokoString(MR.strings.deep_links_title),
                items = listOf(
                    SettingItem(
                        icon = IconSource.Vector(Icons.Default.Link),
                        title = mokoString(MR.strings.tmdb_links),
                        onClick = {
                            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                Intent(
                                    Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS,
                                    "package:${context.packageName}".toUri(),
                                )
                            } else {
                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                    data = Uri.fromParts("package", context.packageName, null)
                                }
                            }
                            context.startActivity(intent)
                        },
                        trailingContent = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                val isVerified = remember(context) {
                                    val manager = context.getSystemService(DomainVerificationManager::class.java)
                                    val userState = manager.getDomainVerificationUserState(context.packageName)
                                    userState?.hostToStateMap?.entries?.any { (host, state) ->
                                        host.contains("themoviedb.org") &&
                                            (
                                                state == DomainVerificationUserState.DOMAIN_STATE_VERIFIED ||
                                                    state == DomainVerificationUserState.DOMAIN_STATE_SELECTED
                                                )
                                    } == true
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = if (isVerified) {
                                            mokoString(MR.strings.links_verified)
                                        } else {
                                            mokoString(MR.strings.links_not_verified)
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isVerified) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                    )
                                    if (isVerified) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.ChevronRight,
                                            contentDescription = null,
                                            modifier = Modifier.size(24.dp),
                                        )
                                    }
                                }
                            } else {
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = null,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                        },
                    ),
                ),
                footer = mokoString(MR.strings.tmdb_links_description),
            )
        }
    }
}
