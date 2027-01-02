package com.dnfapps.arrmatey.ui.tabs

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CalendarViewDay
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.window.core.layout.WindowSizeClass
import com.dnfapps.arrmatey.arr.api.model.ArrAlbum
import com.dnfapps.arrmatey.arr.api.model.ArrMovie
import com.dnfapps.arrmatey.arr.api.model.Audiobook
import com.dnfapps.arrmatey.arr.api.model.Book
import com.dnfapps.arrmatey.arr.api.model.CalendarItem
import com.dnfapps.arrmatey.arr.api.model.Episode
import com.dnfapps.arrmatey.arr.api.model.EpisodeGroup
import com.dnfapps.arrmatey.arr.state.CalendarViewMode
import com.dnfapps.arrmatey.arr.viewmodel.CalendarViewModel
import com.dnfapps.arrmatey.datastore.PreferencesStore
import com.dnfapps.arrmatey.navigation.CalendarScreen
import com.dnfapps.arrmatey.navigation.NavigationManager
import com.dnfapps.arrmatey.navigation.Navigator
import com.dnfapps.arrmatey.navigation.toBookDetails
import com.dnfapps.arrmatey.navigation.toDetails
import com.dnfapps.arrmatey.navigation.toEpisodeDetails
import com.dnfapps.arrmatey.shared.*
import com.dnfapps.arrmatey.shared.MR
import com.dnfapps.arrmatey.ui.calendar.CalendarListView
import com.dnfapps.arrmatey.ui.calendar.CalendarMonthView
import com.dnfapps.arrmatey.ui.components.ArrPullToRefreshBox
import com.dnfapps.arrmatey.ui.components.navigation.BackButton
import com.dnfapps.arrmatey.ui.components.navigation.NavigationDrawerButton
import com.dnfapps.arrmatey.ui.components.navigation.TwoPaneMasterDetailNavDisplay
import com.dnfapps.arrmatey.ui.components.navigation.mediaNavEntries
import com.dnfapps.arrmatey.ui.helpers.LocalIsInTwoPane
import com.dnfapps.arrmatey.ui.helpers.isExpandedWidth
import com.dnfapps.arrmatey.ui.helpers.topSafeDrawing
import com.dnfapps.arrmatey.ui.menu.CalendarFilterMenu
import com.dnfapps.arrmatey.ui.sheets.CalendarCardCustomizationSheet
import com.dnfapps.arrmatey.utils.mokoString
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarTab(
    windowSizeClass: WindowSizeClass,
    wideRailIsVisible: Boolean,
    viewModel: CalendarViewModel = koinViewModel(),
    navigationManager: NavigationManager = koinInject(),
    navigation: Navigator<NavKey> = navigationManager.calendar,
) {
    val isExpanded = windowSizeClass.isExpandedWidth

    TwoPaneMasterDetailNavDisplay(
        navigation = navigation,
        isExpanded = isExpanded,
        wideRailIsVisible = wideRailIsVisible,
        isMasterScreen = { it is CalendarScreen.Home },
        entryProvider =
        entryProvider {
            entry<CalendarScreen.Home> {
                CalendarHomeScreen(
                    viewModel = viewModel,
                    wideRailIsVisible = wideRailIsVisible,
                    isExpanded = isExpanded,
                    onItemClick = { item, instanceId ->
                        when (item) {
                            is ArrMovie ->
                                navigation.toDetails(
                                    id = item.id,
                                    tmdbId = item.tmdbId,
                                    type = item.associatedType,
                                    instanceId = instanceId,
                                )

                            is EpisodeGroup ->
                                navigation.toDetails(
                                    id = item.first.seriesId,
                                    type = item.associatedType,
                                    instanceId = instanceId,
                                )

                            is Episode -> {
                                item.series?.let { series ->
                                    navigation.toDetails(
                                        id = series.id,
                                        tmdbId = series.tmdbId,
                                        type = item.associatedType,
                                        instanceId = instanceId,
                                    )
                                    navigation.toEpisodeDetails(series, item)
                                }
                            }

                            is ArrAlbum ->
                                navigation.toDetails(
                                    id = item.id,
                                    type = item.associatedType,
                                    instanceId = instanceId,
                                )

                            is Book -> {
                                item.author?.let { author ->
                                    navigation.toDetails(
                                        id = author.id,
                                        type = item.associatedType,
                                        instanceId = instanceId,
                                    )
                                    navigation.toBookDetails(author, item)
                                }
                            }

                            is Audiobook ->
                                navigation.toDetails(
                                    id = item.id,
                                    type = item.associatedType,
                                    instanceId = instanceId,
                                )
                        }
                    },
                )
            }
            mediaNavEntries(
                navigation = navigation,
                isExpanded = isExpanded,
                wideRailIsVisible = wideRailIsVisible,
            )
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CalendarHomeScreen(
    wideRailIsVisible: Boolean,
    isExpanded: Boolean,
    onItemClick: (CalendarItem, Long?) -> Unit,
    onBack: (() -> Unit)? = null,
    viewModel: CalendarViewModel = koinViewModel(),
    preferencesStore: PreferencesStore = koinInject(),
) {
    val isInTwoPane = LocalIsInTwoPane.current
    val useDualPane = isExpanded && !isInTwoPane
    val calendarState by viewModel.calendarState.collectAsStateWithLifecycle()
    val instances by viewModel.instances.collectAsStateWithLifecycle()
    val useColoredCalendarCards by preferencesStore.useColoredCalendarCards.collectAsStateWithLifecycle(false)
    var showCalendarCustomizationSheet by remember { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(mokoString(MR.strings.schedule)) },
                navigationIcon = {
                    if (onBack != null) {
                        BackButton(onClick = onBack)
                    } else if (!wideRailIsVisible) {
                        NavigationDrawerButton()
                    }
                },
                actions = {
                    if (!useDualPane) {
                        IconButton(onClick = {
                            viewModel.toggleViewMode()
                        }) {
                            Icon(
                                imageVector =
                                when (calendarState.filterState.viewMode) {
                                    CalendarViewMode.List -> Icons.Default.CalendarMonth
                                    CalendarViewMode.Month -> Icons.Default.CalendarViewDay
                                },
                                contentDescription =
                                mokoString(
                                    when (calendarState.filterState.viewMode) {
                                        CalendarViewMode.List -> MR.strings.switch_to_month_view
                                        CalendarViewMode.Month -> MR.strings.switch_to_list_view
                                    },
                                ),
                            )
                        }
                    }

                    CalendarFilterMenu(
                        filterState = calendarState.filterState,
                        instances = instances,
                        onContentFilterChanged = { viewModel.setContentFilter(it) },
                        onToggleFilterMonitored = { viewModel.toggleShowMonitoredOnly() },
                        onToggleFilterPremiersOnly = { viewModel.toggleShowPremiersOnly() },
                        onToggleFilterFinalesOnly = { viewModel.toggleShowFinalesOnly() },
                        onOpenViewCustomization = { showCalendarCustomizationSheet = true },
                    )
                },
                windowInsets = WindowInsets.topSafeDrawing,
            )
        },
        contentWindowInsets = WindowInsets.topSafeDrawing,
    ) { paddingValues ->
        Box(
            modifier =
            Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentAlignment = Alignment.Center,
        ) {
            if (!calendarState.hasLoaded && calendarState.isLoading && calendarState.items.isEmpty()) {
                LoadingIndicator()
            } else {
                ArrPullToRefreshBox(
                    modifier = Modifier.fillMaxSize(),
                    isRefreshing = calendarState.isLoading,
                    onRefresh = { viewModel.load() },
                ) {
                    if (calendarState.hasLoaded || calendarState.items.isNotEmpty()) {
                        if (useDualPane) {
                            Row(modifier = Modifier.fillMaxSize()) {
                                Box(modifier = Modifier.weight(1f)) {
                                    CalendarMonthView(
                                        state = calendarState,
                                        instances = instances,
                                        onItemClick = onItemClick,
                                        onLoadMore = { viewModel.loadMore() },
                                    )
                                }
                                VerticalDivider(modifier = Modifier.padding(horizontal = 8.dp))
                                Box(modifier = Modifier.weight(if (wideRailIsVisible) 1.25f else 1f)) {
                                    CalendarListView(
                                        state = calendarState,
                                        instances = instances,
                                        onItemClick = onItemClick,
                                        onLoadMore = { viewModel.loadMore() },
                                    )
                                }
                            }
                        } else {
                            when (calendarState.filterState.viewMode) {
                                CalendarViewMode.List -> {
                                    CalendarListView(
                                        state = calendarState,
                                        instances = instances,
                                        onItemClick = onItemClick,
                                        onLoadMore = { viewModel.loadMore() },
                                    )
                                }

                                CalendarViewMode.Month -> {
                                    CalendarMonthView(
                                        state = calendarState,
                                        instances = instances,
                                        onItemClick = onItemClick,
                                        onLoadMore = { viewModel.loadMore() },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCalendarCustomizationSheet) {
        CalendarCardCustomizationSheet(
            useColoredCalendarCards = useColoredCalendarCards,
            onToggleUseColoredCalendarCards = { preferencesStore.toggleUseColoredCalendarCards() },
            onDismissRequest = { showCalendarCustomizationSheet = false },
        )
    }
}
