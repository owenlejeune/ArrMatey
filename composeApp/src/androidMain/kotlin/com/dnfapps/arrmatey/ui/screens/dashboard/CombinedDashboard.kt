package com.dnfapps.arrmatey.ui.screens.dashboard

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSearchBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.core.layout.WindowSizeClass
import com.dnfapps.arrmatey.arr.api.model.ArrAlbum
import com.dnfapps.arrmatey.arr.api.model.ArrMedia
import com.dnfapps.arrmatey.arr.api.model.ArrMovie
import com.dnfapps.arrmatey.arr.api.model.Audiobook
import com.dnfapps.arrmatey.arr.api.model.Book
import com.dnfapps.arrmatey.arr.api.model.CalendarItem
import com.dnfapps.arrmatey.arr.api.model.Episode
import com.dnfapps.arrmatey.arr.api.model.EpisodeGroup
import com.dnfapps.arrmatey.arr.api.model.QueueItem
import com.dnfapps.arrmatey.arr.state.CombinedDashboardState
import com.dnfapps.arrmatey.arr.viewmodel.CombinedDashboardViewModel
import com.dnfapps.arrmatey.compose.DashboardCards
import com.dnfapps.arrmatey.datastore.PreferencesStore
import com.dnfapps.arrmatey.discover.model.DiscoverCategory
import com.dnfapps.arrmatey.discover.model.SearchResult
import com.dnfapps.arrmatey.discover.viewmodel.DiscoverViewModel
import com.dnfapps.arrmatey.entensions.PaddingValues
import com.dnfapps.arrmatey.entensions.isExpanded
import com.dnfapps.arrmatey.instances.model.InstanceType
import com.dnfapps.arrmatey.mediaserver.model.UnifiedMediaItem
import com.dnfapps.arrmatey.model.OperationStatus
import com.dnfapps.arrmatey.monitoring.model.PlaybackStreamSession
import com.dnfapps.arrmatey.seerr.api.model.DiscoverResult
import com.dnfapps.arrmatey.seerr.api.model.MediaIssuePackage
import com.dnfapps.arrmatey.seerr.api.model.MediaRequestPackage
import com.dnfapps.arrmatey.seerr.api.model.RequestType
import com.dnfapps.arrmatey.seerr.state.toMediaProvider
import com.dnfapps.arrmatey.seerr.viewmodel.RequestsViewModel
import com.dnfapps.arrmatey.shared.*
import com.dnfapps.arrmatey.shared.MR
import com.dnfapps.arrmatey.tracearr.api.model.TracearrStreamSession
import com.dnfapps.arrmatey.ui.components.ArrAppBarWithSearch
import com.dnfapps.arrmatey.ui.components.ArrPullToRefreshBox
import com.dnfapps.arrmatey.ui.components.DashboardSkeleton
import com.dnfapps.arrmatey.ui.components.appbar.FloatingBarAction
import com.dnfapps.arrmatey.ui.components.appbar.ProvideFloatingBarAction
import com.dnfapps.arrmatey.ui.components.navigation.NavigationDrawerButton
import com.dnfapps.arrmatey.ui.helpers.LocalFloatingBarBottomPadding
import com.dnfapps.arrmatey.ui.helpers.LocalFloatingBarVisible
import com.dnfapps.arrmatey.ui.helpers.LocalIsInTwoPane
import com.dnfapps.arrmatey.ui.helpers.isCompactWidth
import com.dnfapps.arrmatey.ui.helpers.topSafeDrawing
import com.dnfapps.arrmatey.ui.screens.monitoring.PlaybackStreamDetailsSheet
import com.dnfapps.arrmatey.ui.screens.requests.IssueDetailsSheet
import com.dnfapps.arrmatey.ui.screens.requests.IssuesList
import com.dnfapps.arrmatey.ui.screens.requests.RequestsList
import com.dnfapps.arrmatey.ui.screens.tracearr.DashboardTracearrSection
import com.dnfapps.arrmatey.ui.screens.tracearr.TracearrStreamDetailsSheet
import com.dnfapps.arrmatey.ui.sheets.ConfirmDeleteItemSheet
import com.dnfapps.arrmatey.ui.sheets.HealthNoticesSheet
import com.dnfapps.arrmatey.ui.sheets.MediaRequestOrAddSheet
import com.dnfapps.arrmatey.ui.sheets.QueueItemInfoSheet
import com.dnfapps.arrmatey.ui.sheets.SeerrViewRequestSheet
import com.dnfapps.arrmatey.ui.tabs.DiscoverSearchOverlay
import com.dnfapps.arrmatey.utils.MokoStrings
import com.dnfapps.arrmatey.utils.handleWatchClick
import com.dnfapps.arrmatey.utils.mokoString
import com.dnfapps.arrmatey.utils.navigationBarBottomInset
import com.dnfapps.arrmatey.wol.model.WolDevice
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

internal fun resolveDashboardColumnCount(
    isCompact: Boolean,
    isInTwoPane: Boolean,
): Int = if (isCompact || isInTwoPane) 1 else 2

fun navigateCalendarItem(
    onNavigateToMediaDetails: (id: Long, instanceType: InstanceType) -> Unit,
    item: CalendarItem,
) {
    when (item) {
        is Episode -> onNavigateToMediaDetails(item.seriesId, InstanceType.Sonarr)
        is EpisodeGroup -> onNavigateToMediaDetails(item.first.seriesId, InstanceType.Sonarr)
        is ArrMovie -> item.id?.let { onNavigateToMediaDetails(it, InstanceType.Radarr) }
        is ArrAlbum -> onNavigateToMediaDetails(item.artistId, InstanceType.Lidarr)
        is Book -> item.authorId?.let { onNavigateToMediaDetails(it, InstanceType.Bookshelf) }
        is Audiobook -> item.id?.let { onNavigateToMediaDetails(it, InstanceType.Listenarr) }
    }
}

@Composable
fun DashboardCardContent(
    cardType: DashboardCards,
    currentState: CombinedDashboardState.Success,
    isEditing: Boolean,
    enabled: Boolean = true,
    onNavigateToArrDashboard: (Long) -> Unit = {},
    onNavigateToMediaDetails: (id: Long, instanceType: InstanceType) -> Unit = { _, _ -> },
    onNavigateToSeerrMediaDetails: (tmdbId: Long, requestType: RequestType) -> Unit = { _, _ -> },
    onNavigateToDiscoverTab: () -> Unit = {},
    onRequestClick: (MediaRequestPackage) -> Unit = {},
    onIssueClick: (MediaIssuePackage) -> Unit = {},
    onRequestActivityItem: (QueueItem) -> Unit = {},
    onRequestStreamSession: (TracearrStreamSession) -> Unit = {},
    onRequestPlaybackStreamSession: (PlaybackStreamSession) -> Unit = {},
    onHealthClick: () -> Unit = {},
    onSeerrRequestsStatClick: () -> Unit = {},
    onSeerrIssuesStatClick: () -> Unit = {},
    onNavigateToTracearrHistory: () -> Unit = {},
    onNavigateToTracearrUsers: () -> Unit = {},
    onNavigateToTracearrViolations: () -> Unit = {},
    onNavigateToTracearrActivity: () -> Unit = {},
    onShuffleQuickPick: () -> Unit = {},
    onMediaRequestClick: (DiscoverResult) -> Unit = {},
    onLoadMoreDiscoverFeed: (DiscoverCategory) -> Unit = {},
    onSendWol: (WolDevice) -> Unit = {},
    onNavigateToMediaServerDetails: (UnifiedMediaItem) -> Unit = {},
    onPlayMediaServerItem: (UnifiedMediaItem) -> Unit = {},
) {
    when (cardType) {
        DashboardCards.ArrOverview ->
            DashboardOverviewCards(
                state = currentState,
                isEditing = isEditing,
                onHealthClick = {
                    if (!isEditing && enabled) onHealthClick()
                },
            )

        DashboardCards.SeerrOverview ->
            SeerrSection(
                state = currentState,
                isEditing = isEditing,
                onRequestClick = {
                    if (!isEditing && enabled) onSeerrRequestsStatClick()
                },
                onIssueClick = {
                    if (!isEditing && enabled) onSeerrIssuesStatClick()
                },
            )

        DashboardCards.ProwlarrOverview ->
            DashboardProwlarrSection(
                state = currentState,
                isEditing = isEditing,
            )

        DashboardCards.Network ->
            DashboardNetworkSection(
                state = currentState,
                isEditing = isEditing,
            )

        DashboardCards.RecentlyAdded ->
            RecentlyAddedSection(
                enabled = !isEditing && enabled,
                state = currentState,
                onOpenItem = { id, type ->
                    onNavigateToMediaDetails(id, type)
                },
            )

        DashboardCards.ContinueWatching ->
            ContinueWatchingSection(
                state = currentState,
                enabled = !isEditing && enabled,
                isEditing = isEditing,
                onItemClick = { item ->
                    if (!isEditing && enabled) onNavigateToMediaServerDetails(item)
                },
                onPlayItem = { item ->
                    if (!isEditing && enabled) onPlayMediaServerItem(item)
                },
            )

        DashboardCards.DownloadClients ->
            DashboardDownloadClientsSection(
                state = currentState,
                isEditing = isEditing,
            )

        DashboardCards.ActivityQueue ->
            DashboardActivityQueueSection(
                state = currentState,
                isEditing = isEditing,
                enabled = enabled,
                onItemClick = { item ->
                    if (!isEditing && enabled) onRequestActivityItem(item)
                },
            )

        DashboardCards.OnToday ->
            DashboardTodaySection(
                state = currentState,
                isEditing = isEditing,
                enabled = enabled,
                onItemClick = { calendarItem ->
                    if (!isEditing && enabled) navigateCalendarItem(onNavigateToMediaDetails, calendarItem)
                },
            )

        DashboardCards.UpcomingReleases ->
            DashboardUpcomingSection(
                state = currentState,
                isEditing = isEditing,
                enabled = enabled,
                onItemClick = { calendarItem ->
                    if (!isEditing && enabled) navigateCalendarItem(onNavigateToMediaDetails, calendarItem)
                },
            )

        DashboardCards.BazarrOverview ->
            BazarrSection(
                state = currentState,
                isEditing = isEditing,
            )

        DashboardCards.PendingRequests ->
            DashboardPendingRequestsSection(
                state = currentState,
                enabled = !isEditing && enabled,
                onRequestClick = { mediaPackage ->
                    if (!isEditing && enabled) {
                        if (currentState.canManageRequests) {
                            onRequestClick(mediaPackage)
                        } else {
                            onNavigateToSeerrMediaDetails(
                                mediaPackage.request.media.tmdbId,
                                mediaPackage.request.type,
                            )
                        }
                    }
                },
            )

        DashboardCards.PendingIssues ->
            if (currentState.canViewIssues) {
                DashboardPendingIssuesSection(
                    state = currentState,
                    enabled = !isEditing && enabled,
                    onIssueClick = { mediaPackage ->
                        if (!isEditing && enabled) onIssueClick(mediaPackage)
                    },
                )
            }

        DashboardCards.InstanceDashboard ->
            InstanceDashboardSection(
                state = currentState,
                enabled = !isEditing && enabled,
                onInstanceClicked = { id ->
                    onNavigateToArrDashboard(id)
                },
            )

        DashboardCards.WolDevices ->
            DashboardWolSection(
                wolDevices = currentState.wolDevices,
                onSendWol = onSendWol,
            )

        DashboardCards.PlaybackOverview ->
            DashboardTracearrSection(
                state = currentState,
                isExpanded = false,
                isEditing = isEditing,
                onNavigateToHistory = {
                    if (!isEditing && enabled) onNavigateToTracearrHistory()
                },
                onNavigateToAllUsers = {
                    if (!isEditing && enabled) onNavigateToTracearrUsers()
                },
                onNavigateToViolations = {
                    if (!isEditing && enabled) onNavigateToTracearrViolations()
                },
                onNavigateToActivity = {
                    if (!isEditing && enabled) onNavigateToTracearrActivity()
                },
            )

        DashboardCards.ActiveStreams ->
            DashboardActiveStreamsSection(
                state = currentState,
                isEditing = isEditing,
                enabled = enabled,
                onItemClick = { session ->
                    if (!isEditing && enabled) onRequestPlaybackStreamSession(session)
                },
            )

        DashboardCards.DiscoverFeed ->
            DashboardDiscoverFeedSection(
                state = currentState,
                isEditing = isEditing,
                enabled = !isEditing && enabled,
                onMediaClick = { tmdbId, type ->
                    if (!isEditing && enabled) onNavigateToSeerrMediaDetails(tmdbId, type)
                },
                onLoadMore = { category ->
                    if (!isEditing && enabled) onLoadMoreDiscoverFeed(category)
                },
            )

        DashboardCards.DiscoverSpotlight ->
            DashboardDiscoverSpotlightSection(
                state = currentState,
                enabled = !isEditing && enabled,
                isEditing = isEditing,
                onMediaClick = { tmdbId, type ->
                    if (!isEditing && enabled) onNavigateToSeerrMediaDetails(tmdbId, type)
                },
                onRequestClick = { item ->
                    if (!isEditing && enabled) onMediaRequestClick(item)
                },
                onPlayItem = { item ->
                    if (!isEditing && enabled) onPlayMediaServerItem(item)
                },
            )

        DashboardCards.DiscoverQuickPick ->
            DashboardDiscoverQuickPickSection(
                state = currentState,
                onShuffleClick = onShuffleQuickPick,
                isEditing = isEditing,
                enabled = !isEditing && enabled,
                onMediaClick = { tmdbId, type ->
                    if (!isEditing && enabled) onNavigateToSeerrMediaDetails(tmdbId, type)
                },
                onRequestClick = { item ->
                    if (!isEditing && enabled) onMediaRequestClick(item)
                },
                onPlayItem = { item ->
                    if (!isEditing && enabled) onPlayMediaServerItem(item)
                },
            )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CombinedDashboard(
    windowSizeClass: WindowSizeClass,
    viewModel: CombinedDashboardViewModel = koinViewModel(),
    discoverViewModel: DiscoverViewModel = koinViewModel(),
    requestsViewModel: RequestsViewModel = koinViewModel(),
    preferencesStore: PreferencesStore = koinInject(),
    moko: MokoStrings = koinInject(),
    onNavigateToArrDashboard: (Long) -> Unit = {},
    onNavigateToMediaDetails: (id: Long, instanceType: InstanceType) -> Unit = { _, _ -> },
    onNavigateToSeerrMediaDetails: (tmdbId: Long, requestType: RequestType) -> Unit = { _, _ -> },
    onNavigateToSeerrPersonDetails: (personId: Long) -> Unit = {},
    onNavigateToArrMediaDetailsOrPreview: (media: ArrMedia, instanceType: InstanceType) -> Unit = { _, _ -> },
    onNavigateToMediaServerDetails: (UnifiedMediaItem) -> Unit = {},
    onNavigateToSettings: () -> Unit = {},
    onNavigateToRequestsTab: () -> Unit = {},
    onNavigateToProwlarrTab: () -> Unit = {},
    onNavigateToDownloadsTab: () -> Unit = {},
    onNavigateToActivityTab: () -> Unit = {},
    onNavigateToScheduleTab: () -> Unit = {},
    onNavigateToBazarrTab: () -> Unit = {},
    onNavigateToTracearrTab: () -> Unit = {},
    onNavigateToTracearrHistory: () -> Unit = {},
    onNavigateToTracearrUsers: () -> Unit = {},
    onNavigateToTracearrViolations: () -> Unit = {},
    onNavigateToTracearrActivity: () -> Unit = {},
    onNavigateToDiscoverTab: () -> Unit = {},
) {
    val isCompact = windowSizeClass.isCompactWidth
    val isInTwoPane = LocalIsInTwoPane.current
    val columnCount = resolveDashboardColumnCount(isCompact = isCompact, isInTwoPane = isInTwoPane)
    val hapticFeedback = LocalHapticFeedback.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val showFirstLaunchToast by viewModel.showFirstLaunchToast.collectAsStateWithLifecycle()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val cards by viewModel.cards.collectAsStateWithLifecycle()
    val isEditing by viewModel.isEditing.collectAsStateWithLifecycle()
    val removeItemStatus by viewModel.removeItemState.collectAsStateWithLifecycle()
    val availableCards = remember(cards) { DashboardCards.entries.filter { it !in cards } }

    val searchQuery by discoverViewModel.searchQuery.collectAsStateWithLifecycle()
    val searchState by discoverViewModel.searchState.collectAsStateWithLifecycle()
    val isSearching by discoverViewModel.isSearching.collectAsStateWithLifecycle()
    val searchShowBanners by discoverViewModel.searchShowBanners.collectAsStateWithLifecycle()

    val requestsState by requestsViewModel.requestsState.collectAsStateWithLifecycle()
    val issuesState by requestsViewModel.issuesState.collectAsStateWithLifecycle()
    val userState by requestsViewModel.userState.collectAsStateWithLifecycle()
    val operationsState by requestsViewModel.operationsState.collectAsStateWithLifecycle()

    val textFieldState = rememberTextFieldState(searchQuery)
    val searchBarState = rememberSearchBarState()

    LaunchedEffect(textFieldState.text) {
        discoverViewModel.updateSearchQuery(textFieldState.text.toString())
    }

    val gridState = rememberLazyStaggeredGridState()

    var showAddCardSheet by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState()

    var selectedRequestForSheet by remember { mutableStateOf<MediaRequestPackage?>(null) }
    var selectedIssueForSheet by remember { mutableStateOf<MediaIssuePackage?>(null) }
    var selectedActivityItem by remember { mutableStateOf<QueueItem?>(null) }
    var selectedTracearrStreamSession by remember { mutableStateOf<TracearrStreamSession?>(null) }
    var selectedPlaybackStreamSession by remember { mutableStateOf<PlaybackStreamSession?>(null) }
    var selectedMediaForRequest by remember { mutableStateOf<DiscoverResult?>(null) }
    var showConfirmRemoveActivity by remember { mutableStateOf(false) }
    var showHealthNoticesSheet by remember { mutableStateOf(false) }
    var showSeerrRequestsSheet by remember { mutableStateOf(false) }
    var showSeerrIssuesSheet by remember { mutableStateOf(false) }

    LaunchedEffect(removeItemStatus) {
        if (removeItemStatus is OperationStatus.Success) {
            selectedActivityItem = null
            showConfirmRemoveActivity = false
            viewModel.resetRemoveItemState()
        }
    }

    LaunchedEffect(showFirstLaunchToast) {
        if (showFirstLaunchToast) {
            Toast.makeText(context, moko.getString(MR.strings.dashboard_first_launch), Toast.LENGTH_LONG).show()
            viewModel.setFirstLaunchComplete()
        }
    }

    LaunchedEffect(isEditing) {
        if (isEditing && searchBarState.isExpanded()) {
            searchBarState.animateToCollapsed()
        }
    }

    BackHandler(enabled = isEditing) {
        viewModel.toggleEditing()
    }

    Scaffold(
        topBar = {
            ArrAppBarWithSearch(
                textFieldEnabled = !isEditing,
                textFieldState = textFieldState,
                searchBarState = searchBarState,
                searchPlaceholder = mokoString(MR.strings.search),
                navigationIcon = {
                    if (isEditing) {
                        IconButton(onClick = { viewModel.toggleEditing() }) {
                            Icon(Icons.Default.Close, contentDescription = mokoString(MR.strings.close))
                        }
                    } else if (isCompact) {
                        NavigationDrawerButton()
                    }
                },
                actions = {
                    if (isEditing) {
                        IconButton(onClick = {
                            viewModel.resetCardsOrder()
                            scope.launch {
                                gridState.animateScrollToItem(0)
                            }
                        }) {
                            Icon(Icons.Default.Restore, contentDescription = mokoString(MR.strings.restore_defaults))
                        }
                    } else {
                        IconButton(onClick = { viewModel.toggleEditing() }) {
                            Icon(
                                imageVector = Icons.Default.DashboardCustomize,
                                contentDescription = mokoString(MR.strings.edit),
                            )
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            val showFab = isEditing && availableCards.isNotEmpty()
            val isFloatingBarVisible = LocalFloatingBarVisible.current

            ProvideFloatingBarAction(
                visible = isFloatingBarVisible && showFab,
                action =
                FloatingBarAction(
                    icon = { Icon(Icons.Default.Add, contentDescription = mokoString(MR.strings.add)) },
                    contentDescription = mokoString(MR.strings.add),
                    onClick = { showAddCardSheet = true },
                ),
            )

            if (!isFloatingBarVisible && showFab) {
                ExtendedFloatingActionButton(
                    onClick = { showAddCardSheet = true },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text(mokoString(MR.strings.add)) },
                )
            }
        },
        contentWindowInsets = WindowInsets.topSafeDrawing,
    ) { contentPadding ->
        Box(
            modifier =
            Modifier
                .padding(contentPadding)
                .fillMaxSize(),
        ) {
            if (searchBarState.isExpanded()) {
                DiscoverSearchOverlay(
                    items = searchState,
                    isLoading = isSearching,
                    showBanners = searchShowBanners,
                    onItemClick = { result ->
                        when (result) {
                            is SearchResult.ArrMediaResult -> {
                                onNavigateToArrMediaDetailsOrPreview(result.media, result.instanceType)
                            }

                            is SearchResult.MediaServerResult -> {
                                onNavigateToMediaServerDetails(result.item)
                            }

                            is SearchResult.SeerrMediaResult -> {
                                onNavigateToSeerrMediaDetails(result.result.id, result.result.mediaType)
                            }

                            is SearchResult.SeerrPersonResult -> {
                                onNavigateToSeerrPersonDetails(result.result.id)
                            }
                        }
                    },
                )
            } else {
                ArrPullToRefreshBox(
                    isRefreshing = (state as? CombinedDashboardState.Success)?.isRefreshing == true,
                    onRefresh = { if (!isEditing) viewModel.refresh() },
                    modifier = Modifier.fillMaxSize(),
                ) {
                    when (val currentState = state) {
                        is CombinedDashboardState.Initial -> {}
                        is CombinedDashboardState.Loading -> {
                            DashboardSkeleton(columns = columnCount)
                        }

                        is CombinedDashboardState.Success -> {
                            if (cards.isEmpty()) {
                                Column(
                                    modifier =
                                    Modifier
                                        .fillMaxSize()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text(
                                        text = mokoString(MR.strings.empty_library),
                                        style = MaterialTheme.typography.titleLarge,
                                    )
                                    Text(
                                        text = mokoString(MR.strings.empty_dashboard_message),
                                        style = MaterialTheme.typography.bodyMedium,
                                        textAlign = TextAlign.Center,
                                    )
                                    Button(
                                        onClick = { showAddCardSheet = true },
                                        modifier = Modifier.padding(top = 16.dp),
                                    ) {
                                        Text(mokoString(MR.strings.add))
                                    }
                                }
                            } else {
                                LazyVerticalStaggeredGrid(
                                    state = gridState,
                                    columns = StaggeredGridCells.Fixed(columnCount),
                                    verticalItemSpacing = 16.dp,
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    contentPadding =
                                    PaddingValues(
                                        all = 16.dp,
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
                                    modifier = Modifier.fillMaxSize(),
                                ) {
                                    itemsIndexed(cards, key = { _, it -> it }) { index, dashboardCard ->
                                        val innerPadding by animateDpAsState(if (isEditing) 4.dp else 0.dp)

                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.animateItem(),
                                        ) {
                                            val cardOnClick: (() -> Unit)? =
                                                when (dashboardCard) {
                                                    DashboardCards.ArrOverview -> {
                                                        { onNavigateToSettings() }
                                                    }

                                                    DashboardCards.SeerrOverview,
                                                    DashboardCards.PendingRequests,
                                                    -> {
                                                        { showSeerrRequestsSheet = true }
                                                    }

                                                    DashboardCards.PendingIssues -> {
                                                        { showSeerrIssuesSheet = true }
                                                    }

                                                    DashboardCards.ProwlarrOverview -> {
                                                        { onNavigateToProwlarrTab() }
                                                    }

                                                    DashboardCards.DownloadClients -> {
                                                        { onNavigateToDownloadsTab() }
                                                    }

                                                    DashboardCards.ActivityQueue -> {
                                                        { onNavigateToActivityTab() }
                                                    }

                                                    DashboardCards.OnToday,
                                                    DashboardCards.UpcomingReleases,
                                                    -> {
                                                        { onNavigateToScheduleTab() }
                                                    }

                                                    DashboardCards.BazarrOverview -> {
                                                        { onNavigateToBazarrTab() }
                                                    }

                                                    DashboardCards.PlaybackOverview,
                                                    DashboardCards.ActiveStreams,
                                                    -> {
                                                        { onNavigateToTracearrTab() }
                                                    }

                                                    DashboardCards.DiscoverFeed -> {
                                                        { onNavigateToDiscoverTab() }
                                                    }

                                                    else -> null
                                                }

                                            Surface(
                                                modifier =
                                                Modifier
                                                    .padding(innerPadding)
                                                    .clip(MaterialTheme.shapes.large)
                                                    .combinedClickable(
                                                        enabled = !isEditing,
                                                        onClick = { cardOnClick?.invoke() },
                                                        onLongClick = {
                                                            if (!isEditing) {
                                                                viewModel.toggleEditing()
                                                                hapticFeedback.performHapticFeedback(
                                                                    HapticFeedbackType.GestureThresholdActivate,
                                                                )
                                                            }
                                                        },
                                                    ),
                                            ) {
                                                DashboardCardContent(
                                                    cardType = dashboardCard,
                                                    currentState = currentState,
                                                    isEditing = isEditing,
                                                    onNavigateToArrDashboard = onNavigateToArrDashboard,
                                                    onNavigateToMediaDetails = onNavigateToMediaDetails,
                                                    onNavigateToSeerrMediaDetails = onNavigateToSeerrMediaDetails,
                                                    onNavigateToDiscoverTab = onNavigateToDiscoverTab,
                                                    onRequestClick = { selectedRequestForSheet = it },
                                                    onIssueClick = { selectedIssueForSheet = it },
                                                    onRequestActivityItem = { selectedActivityItem = it },
                                                    onRequestStreamSession = { selectedTracearrStreamSession = it },
                                                    onRequestPlaybackStreamSession = { session ->
                                                        if (session.instanceType == InstanceType.Tracearr) {
                                                            val tracearrSession = currentState.activeStreams.firstOrNull { it.id == session.sessionId }
                                                            if (tracearrSession != null) {
                                                                selectedTracearrStreamSession = tracearrSession
                                                            } else {
                                                                selectedPlaybackStreamSession = session
                                                            }
                                                        } else {
                                                            selectedPlaybackStreamSession = session
                                                        }
                                                    },
                                                    onHealthClick = { showHealthNoticesSheet = true },
                                                    onSeerrRequestsStatClick = {
                                                        showSeerrRequestsSheet = true
                                                    },
                                                    onSeerrIssuesStatClick = {
                                                        showSeerrIssuesSheet = true
                                                    },
                                                    onNavigateToTracearrHistory = onNavigateToTracearrHistory,
                                                    onNavigateToTracearrUsers = onNavigateToTracearrUsers,
                                                    onNavigateToTracearrViolations = onNavigateToTracearrViolations,
                                                    onNavigateToTracearrActivity = onNavigateToTracearrActivity,
                                                    onShuffleQuickPick = { viewModel.shuffleQuickPick() },
                                                    onMediaRequestClick = { if (!isEditing) selectedMediaForRequest = it },
                                                    onLoadMoreDiscoverFeed = { category ->
                                                        viewModel.loadNextDiscoverPage(category)
                                                    },
                                                    onSendWol = { device -> viewModel.sendWol(device) },
                                                    onNavigateToMediaServerDetails = onNavigateToMediaServerDetails,
                                                    onPlayMediaServerItem = { item ->
                                                        val playLinks = viewModel.getPlayLinks(item)
                                                        if (playLinks != null) {
                                                            handleWatchClick(
                                                                url = playLinks.first,
                                                                provider = item.serverType.toMediaProvider(),
                                                                context = context,
                                                                moko = moko,
                                                                webFallbackUrl = playLinks.second,
                                                            )
                                                        }
                                                    },
                                                )
                                            }

                                            val isCardLoading = currentState.cardLoadingStates[dashboardCard] == true
                                            AnimatedVisibility(
                                                visible = isCardLoading && !isEditing,
                                                enter = fadeIn(),
                                                exit = fadeOut(),
                                                modifier = Modifier.matchParentSize(),
                                            ) {
                                                Surface(
                                                    modifier = Modifier.padding(innerPadding).fillMaxSize(),
                                                    shape = MaterialTheme.shapes.large,
                                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                                                ) {
                                                    Box(
                                                        contentAlignment = Alignment.Center,
                                                        modifier = Modifier.fillMaxSize(),
                                                    ) {
                                                        LoadingIndicator()
                                                    }
                                                }
                                            }

                                            if (isEditing) {
                                                Row(
                                                    modifier =
                                                    Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(top = 16.dp, end = 16.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    IconButton(
                                                        onClick = {
                                                            if (index > 0) {
                                                                val newOrder =
                                                                    cards.toMutableList().apply {
                                                                        val item = removeAt(index)
                                                                        add(index - 1, item)
                                                                    }
                                                                viewModel.saveCardOrder(newOrder)
                                                                hapticFeedback.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                                                            }
                                                        },
                                                        enabled = index > 0,
                                                        colors =
                                                        IconButtonDefaults.filledTonalIconButtonColors(
                                                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                                        ),
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.ArrowUpward,
                                                            contentDescription = "Move Card Up",
                                                            modifier = Modifier.size(18.dp),
                                                        )
                                                    }

                                                    IconButton(
                                                        onClick = {
                                                            if (index < cards.lastIndex) {
                                                                val newOrder =
                                                                    cards.toMutableList().apply {
                                                                        val item = removeAt(index)
                                                                        add(index + 1, item)
                                                                    }
                                                                viewModel.saveCardOrder(newOrder)
                                                                hapticFeedback.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                                                            }
                                                        },
                                                        enabled = index < cards.lastIndex,
                                                        colors =
                                                        IconButtonDefaults.filledTonalIconButtonColors(
                                                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                                        ),
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.ArrowDownward,
                                                            contentDescription = "Move Card Down",
                                                            modifier = Modifier.size(18.dp),
                                                        )
                                                    }

                                                    IconButton(
                                                        onClick = {
                                                            viewModel.removeCard(dashboardCard)
                                                        },
                                                        colors =
                                                        IconButtonDefaults.iconButtonColors(
                                                            containerColor = MaterialTheme.colorScheme.error,
                                                            contentColor = MaterialTheme.colorScheme.onError,
                                                        ),
                                                    ) {
                                                        Icon(
                                                            Icons.Default.Close,
                                                            contentDescription = mokoString(MR.strings.remove),
                                                            modifier = Modifier.size(18.dp),
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (showAddCardSheet) {
                    AddDashboardCardSheet(
                        availableCards = availableCards,
                        onAddCard = { card -> viewModel.addCard(card) },
                        onDismissRequest = { showAddCardSheet = false },
                        sheetState = sheetState,
                        isCompact = isCompact,
                        onNavigateToArrDashboard = onNavigateToArrDashboard,
                        onNavigateToMediaDetails = onNavigateToMediaDetails,
                        onNavigateToSeerrMediaDetails = onNavigateToSeerrMediaDetails,
                        onNavigateToDiscoverTab = onNavigateToDiscoverTab,
                    )
                }

                selectedRequestForSheet?.let { pkg ->
                    pkg.details?.let { details ->
                        SeerrViewRequestSheet(
                            details = details,
                            serviceDetails = pkg.serviceDetails,
                            requestInProgress = false,
                            requestOverride = pkg.request,
                            canManage = (state as? CombinedDashboardState.Success)?.canManageRequests == true,
                            onDismissRequest = { selectedRequestForSheet = null },
                            onApproveRequest = { id, profileId, rootFolder, lang, seasons ->
                                viewModel.approveRequest(id, profileId, rootFolder, lang, seasons)
                                selectedRequestForSheet = null
                            },
                            onDeclineRequest = { id ->
                                viewModel.declineRequest(id)
                                selectedRequestForSheet = null
                            },
                            onViewMedia = { tmdbId, type ->
                                selectedRequestForSheet = null
                                onNavigateToSeerrMediaDetails(tmdbId, type)
                            },
                        )
                    }
                }

                selectedIssueForSheet?.let { issuePackage ->
                    IssueDetailsSheet(
                        ip = issuePackage,
                        onDismiss = { selectedIssueForSheet = null },
                        onIssueClosed = {
                            selectedIssueForSheet = null
                            viewModel.refresh()
                        },
                    )
                }

                selectedActivityItem?.let { item ->
                    QueueItemInfoSheet(
                        item = item,
                        onDismiss = { selectedActivityItem = null },
                        onRemove = { showConfirmRemoveActivity = true },
                    )
                }

                selectedTracearrStreamSession?.let { session ->
                    TracearrStreamDetailsSheet(
                        session = session,
                        onDismissRequest = { selectedTracearrStreamSession = null },
                        onNavigateToDetails = { type, tmdbId ->
                            selectedTracearrStreamSession = null
                            if (tmdbId != null) {
                                type?.requestType?.let { reqType ->
                                    onNavigateToSeerrMediaDetails(tmdbId, reqType)
                                }
                            }
                        },
                        onNavigateToUser = {
                            selectedTracearrStreamSession = null
                            onNavigateToTracearrUsers()
                        },
                    )
                }

                selectedPlaybackStreamSession?.let { session ->
                    PlaybackStreamDetailsSheet(
                        session = session,
                        onDismissRequest = { selectedPlaybackStreamSession = null },
                        onTerminateStream = { message ->
                            viewModel.terminatePlaybackStream(session, message)
                            selectedPlaybackStreamSession = null
                        },
                        onNavigateToDetails = { type, tmdbId ->
                            selectedPlaybackStreamSession = null
                            if (tmdbId != null) {
                                type?.requestType?.let { reqType ->
                                    onNavigateToSeerrMediaDetails(tmdbId, reqType)
                                }
                            }
                        },
                        onNavigateToUser = {
                            selectedPlaybackStreamSession = null
                            onNavigateToTracearrUsers()
                        },
                    )
                }

                if (showConfirmRemoveActivity && selectedActivityItem != null) {
                    ConfirmDeleteItemSheet(
                        onDismiss = { showConfirmRemoveActivity = false },
                        deleteInProgress = removeItemStatus is OperationStatus.InProgress,
                        onDelete = { clientRemove, blocklist, skipRedownload ->
                            viewModel.removeQueueItem(selectedActivityItem!!, clientRemove, blocklist, skipRedownload)
                        },
                    )
                }

                if (showHealthNoticesSheet && state is CombinedDashboardState.Success) {
                    HealthNoticesSheet(
                        instances = (state as CombinedDashboardState.Success).instances,
                        onDismiss = { showHealthNoticesSheet = false },
                    )
                }

                if (showSeerrRequestsSheet) {
                    ModalBottomSheet(
                        onDismissRequest = { showSeerrRequestsSheet = false },
                        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            Text(
                                text = mokoString(MR.strings.requests),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                            )
                            RequestsList(
                                items = requestsState.items,
                                hasMore = requestsState.hasMore,
                                isLoadingMore = requestsState.isLoadingMore,
                                userState = userState,
                                operationsState = operationsState,
                                onApprove = { requestsViewModel.approveRequest(it) },
                                onDecline = { requestsViewModel.declineRequest(it) },
                                onEdit = {},
                                onDelete = { requestsViewModel.cancelRequest(it) },
                                onRemoveFromService = { requestsViewModel.deleteMediaFile(it) },
                                onNavigateToDetails = { tmdbId, type ->
                                    showSeerrRequestsSheet = false
                                    onNavigateToSeerrMediaDetails(tmdbId, type)
                                },
                                onLoadMore = { requestsViewModel.loadNextRequestsPage() },
                                onViewRequest = { pkg ->
                                    selectedRequestForSheet = pkg
                                },
                            )
                        }
                    }
                }

                if (showSeerrIssuesSheet) {
                    ModalBottomSheet(
                        onDismissRequest = { showSeerrIssuesSheet = false },
                        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            Text(
                                text = mokoString(MR.strings.issues),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                            )
                            IssuesList(
                                items = issuesState.items,
                                hasMore = issuesState.hasMore,
                                isLoadingMore = issuesState.isLoadingMore,
                                onLoadMore = { requestsViewModel.loadNextIssuesPage() },
                                onSelectIssue = { issuePkg ->
                                    selectedIssueForSheet = issuePkg
                                },
                            )
                        }
                    }
                }

                selectedMediaForRequest?.let { item ->
                    MediaRequestOrAddSheet(
                        item = item,
                        onDismiss = { selectedMediaForRequest = null },
                    )
                }
            }
        }
    }
}
