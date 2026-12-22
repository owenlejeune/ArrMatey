package com.dnfapps.arrmatey.ui.tabs

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dnfapps.arrmatey.arr.viewmodel.ProwlarrIndexersViewModel
import com.dnfapps.arrmatey.arr.viewmodel.ProwlarrSearchViewModel
import com.dnfapps.arrmatey.shared.*
import com.dnfapps.arrmatey.shared.MR
import com.dnfapps.arrmatey.ui.components.appbar.FullScreenSearchAppBar
import com.dnfapps.arrmatey.ui.components.navigation.BackButton
import com.dnfapps.arrmatey.ui.components.navigation.NavigationDrawerButton
import com.dnfapps.arrmatey.ui.helpers.topSafeDrawing
import com.dnfapps.arrmatey.ui.menu.IndexersSortMenu
import com.dnfapps.arrmatey.ui.screens.ProwlarrIndexersContent
import com.dnfapps.arrmatey.ui.screens.ProwlarrSearchContent
import com.dnfapps.arrmatey.utils.mokoString
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProwlarrTab(
    wideRailIsVisible: Boolean,
    onBack: (() -> Unit)? = null,
    indexersViewModel: ProwlarrIndexersViewModel = koinViewModel(),
    searchViewModel: ProwlarrSearchViewModel = koinViewModel(),
) {
    val textFieldState = rememberTextFieldState()

    LaunchedEffect(textFieldState.text) {
        searchViewModel.performSearch(textFieldState.text.toString())
    }

    val sortingState by indexersViewModel.indexerSortState.collectAsStateWithLifecycle()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            FullScreenSearchAppBar(
                textFieldState = textFieldState,
                searchPlaceholder = mokoString(MR.strings.prowlarr_search_hint),
                navigationIcon = {
                    if (onBack != null) {
                        BackButton(onClick = onBack)
                    } else if (!wideRailIsVisible) {
                        NavigationDrawerButton()
                    }
                },
                actions = {
                    IndexersSortMenu(
                        sortBy = sortingState.sortBy,
                        onSortByChanged = { indexersViewModel.updateSortBy(it) },
                        sortOrder = sortingState.sortOrder,
                        onSortOrderChanged = { indexersViewModel.updateSortOrder(it) },
                    )
                },
            ) {
                ProwlarrSearchContent(
                    viewModel = searchViewModel,
                )
            }
        },
        contentWindowInsets = WindowInsets.topSafeDrawing,
    ) { paddingValues ->
        ProwlarrIndexersContent(
            viewModel = indexersViewModel,
            modifier =
            Modifier
                .padding(paddingValues)
                .fillMaxSize(),
        )
    }
}
