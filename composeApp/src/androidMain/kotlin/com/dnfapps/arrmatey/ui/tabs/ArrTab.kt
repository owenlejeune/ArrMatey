package com.dnfapps.arrmatey.ui.tabs

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.window.core.layout.WindowSizeClass
import com.dnfapps.arrmatey.instances.model.InstanceType
import com.dnfapps.arrmatey.navigation.ArrScreen
import com.dnfapps.arrmatey.navigation.NavigationManager
import com.dnfapps.arrmatey.navigation.Navigator
import com.dnfapps.arrmatey.navigation.toManualImport
import com.dnfapps.arrmatey.navigation.toMediaDetails
import com.dnfapps.arrmatey.navigation.toSearch
import com.dnfapps.arrmatey.ui.components.navigation.TwoPaneMasterDetailNavDisplay
import com.dnfapps.arrmatey.ui.components.navigation.mediaNavEntries
import com.dnfapps.arrmatey.ui.helpers.isExpandedWidth
import com.dnfapps.arrmatey.ui.screens.ArrLibraryScreen
import org.koin.compose.koinInject

@Composable
fun ArrTab(
    type: InstanceType,
    windowSizeClass: WindowSizeClass,
    wideRailIsVisible: Boolean,
    types: List<InstanceType> = listOf(type),
    navigationManager: NavigationManager = koinInject(),
    navigation: Navigator<NavKey> = navigationManager.arr(type),
) {
    val isExpanded = windowSizeClass.isExpandedWidth

    TwoPaneMasterDetailNavDisplay(
        navigation = navigation,
        isExpanded = isExpanded,
        wideRailIsVisible = wideRailIsVisible,
        entryProvider = arrEntryProvider(type, types, isExpanded, wideRailIsVisible, navigation),
    )
}

private fun arrEntryProvider(
    type: InstanceType,
    types: List<InstanceType>,
    isExpanded: Boolean,
    wideRailIsVisible: Boolean,
    navigation: Navigator<*>,
) = entryProvider {
    entry<ArrScreen.Library> {
        ArrLibraryScreen(
            type = type,
            types = types,
            isExpanded = isExpanded,
            wideRailIsVisible = wideRailIsVisible,
            onNavigateToSearch = { query, resolvedType, instanceId -> navigation.toSearch(query, resolvedType, instanceId) },
            onNavigateToDetails = { media, instanceId ->
                navigation.toMediaDetails(media, type, instanceId, clearBackStack = true)
            },
            onNavigateToManualImport = { instanceId ->
                navigation.toManualImport(instanceId)
            },
        )
    }
    mediaNavEntries(
        navigation = navigation,
        isExpanded = isExpanded,
        wideRailIsVisible = wideRailIsVisible,
        defaultInstanceType = type,
    )
}
