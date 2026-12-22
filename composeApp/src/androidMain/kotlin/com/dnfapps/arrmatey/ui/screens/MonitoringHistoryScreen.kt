package com.dnfapps.arrmatey.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dnfapps.arrmatey.arr.viewmodel.InstancesViewModel
import com.dnfapps.arrmatey.datastore.PreferencesStore
import com.dnfapps.arrmatey.instances.model.InstanceType
import com.dnfapps.arrmatey.monitoring.model.PlaybackMediaType
import com.dnfapps.arrmatey.monitoring.state.MonitoringHistoryState
import com.dnfapps.arrmatey.monitoring.viewmodel.MonitoringHistoryViewModel
import com.dnfapps.arrmatey.navigation.navigationManager
import com.dnfapps.arrmatey.shared.*
import com.dnfapps.arrmatey.ui.components.ArrPullToRefreshBox
import com.dnfapps.arrmatey.ui.components.ErrorView
import com.dnfapps.arrmatey.ui.components.InstancePicker
import com.dnfapps.arrmatey.ui.components.NoMonitoringInstanceView
import com.dnfapps.arrmatey.ui.helpers.LocalFloatingBarBottomPadding
import com.dnfapps.arrmatey.ui.helpers.topSafeDrawing
import com.dnfapps.arrmatey.ui.screens.monitoring.PlaybackHistoryCard
import com.dnfapps.arrmatey.ui.screens.monitoring.PlaybackStreamDetailsSheet
import com.dnfapps.arrmatey.utils.mokoString
import com.dnfapps.arrmatey.utils.navigationBarBottomInset
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MonitoringHistoryScreen(
    onNavigateBack: () -> Unit = {},
    onNavigateToDetails: (type: PlaybackMediaType?, tmdbId: Long?) -> Unit = { _, _ -> },
    isLargeScreen: Boolean = false,
    viewModel: MonitoringHistoryViewModel = koinViewModel(),
    instancesViewModel: InstancesViewModel =
        koinViewModel(
            key = "monitoring_instances",
            parameters = { parametersOf(listOf(InstanceType.Tracearr, InstanceType.Tautulli)) },
        ),
    globalPreferencesStore: PreferencesStore = koinInject(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val selectedSession by viewModel.selectedSession.collectAsStateWithLifecycle()
    val instancesState by instancesViewModel.instancesState.collectAsStateWithLifecycle()
    val hideInstancePicker by globalPreferencesStore.hideInstanceSwitcher.collectAsStateWithLifecycle(false)
    val navManager = navigationManager

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = mokoString(MR.strings.history),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = mokoString(MR.strings.back),
                        )
                    }
                },
                actions = {
                    if (instancesState.instances.isNotEmpty() && (!hideInstancePicker || instancesState.instances.size > 1)) {
                        InstancePicker(
                            type = instancesState.selectedInstance?.type ?: InstanceType.Tautulli,
                            currentInstance = instancesState.selectedInstance,
                            typeInstances = instancesState.instances,
                            onInstanceSelected = { instancesViewModel.setInstanceActive(it) },
                        )
                    }
                },
                windowInsets = WindowInsets.topSafeDrawing,
            )
        },
        contentWindowInsets = WindowInsets.topSafeDrawing,
    ) { paddingValues ->
        ArrPullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = { viewModel.refresh() },
            modifier =
            Modifier
                .padding(paddingValues)
                .fillMaxSize(),
        ) {
            when (val currentState = state) {
                is MonitoringHistoryState.Initial,
                is MonitoringHistoryState.Loading,
                -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        LoadingIndicator()
                    }
                }
                is MonitoringHistoryState.NoInstance -> {
                    NoMonitoringInstanceView(
                        modifier = Modifier.fillMaxSize().wrapContentSize(),
                    )
                }
                is MonitoringHistoryState.Error -> {
                    ErrorView(
                        errorType = currentState.type,
                        message = currentState.message,
                        onOpenSettings = {
                            instancesState.selectedInstance?.let {
                                navManager.openEditInstanceScreen(it.id)
                            }
                        },
                        onRetry = {
                            viewModel.refresh()
                        },
                        modifier = Modifier.fillMaxSize().wrapContentSize(),
                    )
                }
                is MonitoringHistoryState.Success -> {
                    val listState = rememberLazyListState()

                    val shouldLoadMore by remember(listState, currentState.items.size, currentState.hasMore, currentState.isLoadingMore) {
                        derivedStateOf {
                            val lastVisibleIndex = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index
                            lastVisibleIndex != null &&
                                lastVisibleIndex >= currentState.items.size - 3 &&
                                currentState.hasMore &&
                                !currentState.isLoadingMore
                        }
                    }

                    LaunchedEffect(shouldLoadMore) {
                        if (shouldLoadMore) {
                            viewModel.loadMore()
                        }
                    }

                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding =
                        PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 16.dp,
                            bottom =
                            16.dp +
                                if (LocalFloatingBarBottomPadding.current >
                                    0.dp
                                ) {
                                    LocalFloatingBarBottomPadding.current
                                } else {
                                    navigationBarBottomInset()
                                },
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (currentState.items.isEmpty()) {
                            item(key = "empty_history") {
                                Box(
                                    modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 24.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = mokoString(MR.strings.no_history),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        } else {
                            items(
                                items = currentState.items,
                                key = { "history_${it.id}" },
                            ) { historyItem ->
                                PlaybackHistoryCard(
                                    item = historyItem,
                                    onClick = { viewModel.setSelectedHistoryStream(historyItem) },
                                )
                            }

                            if (currentState.isLoadingMore) {
                                item(key = "loading_more") {
                                    Box(
                                        modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        LoadingIndicator(modifier = Modifier.size(32.dp))
                                    }
                                }
                            }
                        }
                    }

                    selectedSession?.let { session ->
                        PlaybackStreamDetailsSheet(
                            session = session,
                            onDismissRequest = { viewModel.clearSelected() },
                            onNavigateToDetails = { type, tmdbId ->
                                viewModel.clearSelected()
                                onNavigateToDetails(type, tmdbId)
                            },
                        )
                    }
                }
            }
        }
    }
}
