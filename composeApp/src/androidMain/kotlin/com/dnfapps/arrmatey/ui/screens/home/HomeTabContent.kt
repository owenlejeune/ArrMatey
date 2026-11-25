package com.dnfapps.arrmatey.ui.screens.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.window.core.layout.WindowSizeClass
import com.dnfapps.arrmatey.compose.TabItem
import com.dnfapps.arrmatey.instances.model.InstanceType
import com.dnfapps.arrmatey.ui.screens.CustomWebpageViewerScreen
import com.dnfapps.arrmatey.ui.tabs.ActivityTab
import com.dnfapps.arrmatey.ui.tabs.ArrTab
import com.dnfapps.arrmatey.ui.tabs.BazarrTab
import com.dnfapps.arrmatey.ui.tabs.CalendarTab
import com.dnfapps.arrmatey.ui.tabs.DashboardTab
import com.dnfapps.arrmatey.ui.tabs.DiscoverTab
import com.dnfapps.arrmatey.ui.tabs.DownloadsTab
import com.dnfapps.arrmatey.ui.tabs.MediaLibraryTab
import com.dnfapps.arrmatey.ui.tabs.MonitoringTab
import com.dnfapps.arrmatey.ui.tabs.ProwlarrTabHost
import com.dnfapps.arrmatey.ui.tabs.SeerrTab
import com.dnfapps.arrmatey.ui.tabs.SettingsTabNavHost
import com.dnfapps.arrmatey.ui.tabs.UnifiedLibraryTab

@Composable
fun TabItemContent(
    tab: TabItem,
    windowSizeClass: WindowSizeClass,
    wideRailIsVisible: Boolean,
) {
    when (tab) {
        is TabItem.Standard -> {
            StandardTabContent(tab, windowSizeClass, wideRailIsVisible)
        }

        is TabItem.CustomWebpage -> {
            key(tab.id) {
                CustomWebpageViewerScreen(webpageId = tab.id, wideRailIsVisible = wideRailIsVisible)
            }
        }

        is TabItem.Settings -> SettingsTabNavHost(windowSizeClass)
    }
}

@Composable
fun StandardTabContent(
    tab: TabItem.Standard,
    windowSizeClass: WindowSizeClass,
    wideRailIsVisible: Boolean,
) {
    when (tab) {
        TabItem.Standard.LIBRARY -> UnifiedLibraryTab(windowSizeClass, wideRailIsVisible)
        TabItem.Standard.SHOWS -> ArrTab(tab.associatedType ?: InstanceType.Sonarr, windowSizeClass, wideRailIsVisible, tab.associatedTypes)
        TabItem.Standard.MOVIES -> ArrTab(tab.associatedType ?: InstanceType.Radarr, windowSizeClass, wideRailIsVisible, tab.associatedTypes)
        TabItem.Standard.MUSIC -> ArrTab(tab.associatedType ?: InstanceType.Lidarr, windowSizeClass, wideRailIsVisible, tab.associatedTypes)
        TabItem.Standard.BOOKS -> ArrTab(tab.associatedType ?: InstanceType.Bookshelf, windowSizeClass, wideRailIsVisible, tab.associatedTypes)
        TabItem.Standard.AUDIOBOOKS -> ArrTab(tab.associatedType ?: InstanceType.Listenarr, windowSizeClass, wideRailIsVisible, tab.associatedTypes)
        TabItem.Standard.COMICS -> ArrTab(tab.associatedType ?: InstanceType.Kapowarr, windowSizeClass, wideRailIsVisible, tab.associatedTypes)
        TabItem.Standard.ACTIVITY -> ActivityTab(wideRailIsVisible)
        TabItem.Standard.DOWNLOADS -> DownloadsTab(wideRailIsVisible = wideRailIsVisible, windowSizeClass = windowSizeClass)
        TabItem.Standard.CALENDAR -> CalendarTab(windowSizeClass, wideRailIsVisible)
        TabItem.Standard.REQUESTS -> SeerrTab(windowSizeClass, wideRailIsVisible)
        TabItem.Standard.PROWLARR -> ProwlarrTabHost(windowSizeClass, wideRailIsVisible)
        TabItem.Standard.DASHBOARD -> DashboardTab(windowSizeClass, wideRailIsVisible)
        TabItem.Standard.BAZARR -> BazarrTab(windowSizeClass, wideRailIsVisible)
        TabItem.Standard.DISCOVER -> DiscoverTab(windowSizeClass, wideRailIsVisible)
        TabItem.Standard.MONITORING -> MonitoringTab(windowSizeClass, wideRailIsVisible)
        TabItem.Standard.MEDIA_LIBRARY -> MediaLibraryTab(windowSizeClass, wideRailIsVisible)
    }
}
