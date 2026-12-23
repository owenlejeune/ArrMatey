package com.dnfapps.arrmatey.ui.screens.settings

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dnfapps.arrmatey.arr.viewmodel.MoreScreenViewModel
import com.dnfapps.arrmatey.model.OperationStatus
import com.dnfapps.arrmatey.shared.*
import com.dnfapps.arrmatey.shared.MR
import com.dnfapps.arrmatey.tmdb.api.model.TmdbLanguageItem
import com.dnfapps.arrmatey.tmdb.api.model.TmdbLanguages
import com.dnfapps.arrmatey.tmdb.api.model.TmdbRegionItem
import com.dnfapps.arrmatey.tmdb.api.model.TmdbRegions
import com.dnfapps.arrmatey.ui.components.AMOutlinedTextField
import com.dnfapps.arrmatey.ui.components.DropdownPicker
import com.dnfapps.arrmatey.ui.components.navigation.BackButton
import com.dnfapps.arrmatey.ui.helpers.topSafeDrawing
import com.dnfapps.arrmatey.utils.mokoString
import com.dnfapps.arrmatey.utils.navigationBarBottomInset
import dev.icerock.moko.resources.compose.painterResource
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
    val isApiKeyPresent = !tmdbState.apiKey.isNullOrBlank()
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
                        if (isApiKeyPresent) {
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
                        } else {
                            null
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (isApiKeyPresent) {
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
                    contentColor = if (isApiKeyPresent) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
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
                            tint = if (isApiKeyPresent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                        )
                        Text(
                            text = mokoString(MR.strings.tmdb_watch_provider_region),
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isApiKeyPresent) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                        )
                    }

                    Text(
                        text = mokoString(MR.strings.tmdb_watch_provider_region_description),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (isApiKeyPresent) 1f else 0.38f),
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
                        enabled = isApiKeyPresent,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Card(
                shape = MaterialTheme.shapes.extraLarge,
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = if (isApiKeyPresent) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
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
                            imageVector = Icons.Default.Language,
                            contentDescription = null,
                            tint = if (isApiKeyPresent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                        )
                        Text(
                            text = mokoString(MR.strings.tmdb_language),
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isApiKeyPresent) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                        )
                    }

                    Text(
                        text = mokoString(MR.strings.tmdb_language_description),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (isApiKeyPresent) 1f else 0.38f),
                    )

                    val currentLanguageItem = remember(tmdbState.language) {
                        TmdbLanguages.defaultList.find { it.code.equals(tmdbState.language, ignoreCase = true) }
                            ?: TmdbLanguageItem(tmdbState.language, tmdbState.language)
                    }

                    DropdownPicker(
                        options = TmdbLanguages.defaultList,
                        selectedOption = currentLanguageItem,
                        onOptionSelected = { selected ->
                            viewModel.setTmdbLanguage(selected.code)
                        },
                        getOptionLabel = { it.name },
                        label = { Text(text = mokoString(MR.strings.tmdb_language)) },
                        enabled = isApiKeyPresent,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Image(
                    painter = painterResource(MR.images.tmdb_alt),
                    contentDescription = "TMDB",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.height(14.dp),
                )
                Text(
                    text = mokoString(MR.strings.tmdb_attribution),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
