package com.dnfapps.arrmatey

import coil3.ImageLoader
import com.dnfapps.arrmatey.compose.TabItem
import com.dnfapps.arrmatey.datastore.AndroidPreferencesStore
import com.dnfapps.arrmatey.navigation.ActivityTabNavigator
import com.dnfapps.arrmatey.navigation.AppState
import com.dnfapps.arrmatey.navigation.AudiobooksTabNavigator
import com.dnfapps.arrmatey.navigation.BazarrTabNavigator
import com.dnfapps.arrmatey.navigation.BooksTabNavigator
import com.dnfapps.arrmatey.navigation.CalendarTabNavigator
import com.dnfapps.arrmatey.navigation.ComicsTabNavigator
import com.dnfapps.arrmatey.navigation.DashboardTabNavigator
import com.dnfapps.arrmatey.navigation.DiscoverTabNavigator
import com.dnfapps.arrmatey.navigation.DownloadsTabNavigator
import com.dnfapps.arrmatey.navigation.LibraryTabNavigator
import com.dnfapps.arrmatey.navigation.MediaServerLibraryTabNavigator
import com.dnfapps.arrmatey.navigation.MoviesTabNavigator
import com.dnfapps.arrmatey.navigation.MusicTabNavigator
import com.dnfapps.arrmatey.navigation.NavigationManager
import com.dnfapps.arrmatey.navigation.Navigator
import com.dnfapps.arrmatey.navigation.ProwlarrTabNavigator
import com.dnfapps.arrmatey.navigation.RequestsTabNavigator
import com.dnfapps.arrmatey.navigation.SeriesTabNavigator
import com.dnfapps.arrmatey.navigation.SettingsTabNavigator
import com.dnfapps.arrmatey.navigation.TracearrTabNavigator
import com.dnfapps.arrmatey.shortcuts.AppShortcutManager
import com.dnfapps.arrmatey.ui.helpers.ArrImageLoader
import com.dnfapps.arrmatey.utils.AndroidCrashManager
import com.dnfapps.arrmatey.utils.CrashManager
import org.koin.dsl.module

val androidModule =
    module {
        single { AppState() }

        single { AndroidPreferencesStore(get()) }

        // Shortcuts
        single { AppShortcutManager(get(), get(), get(), get(), get()) }

        // Navigators
        single { SettingsTabNavigator() }
        single { LibraryTabNavigator() }
        single { SeriesTabNavigator() }
        single { MoviesTabNavigator() }
        single { MusicTabNavigator() }
        single { RequestsTabNavigator() }
        single { DiscoverTabNavigator() }
        single { CalendarTabNavigator() }
        single { BooksTabNavigator() }
        single { AudiobooksTabNavigator() }
        single { DashboardTabNavigator() }
        single { BazarrTabNavigator() }
        single { ProwlarrTabNavigator() }
        single { TracearrTabNavigator() }
        single { ComicsTabNavigator() }
        single { ActivityTabNavigator() }
        single { MediaServerLibraryTabNavigator() }
        single { DownloadsTabNavigator() }

        // Navigation Manager
        single {
            val registry: Map<TabItem, Navigator<*>> =
                mapOf(
                    TabItem.Standard.LIBRARY to get<LibraryTabNavigator>(),
                    TabItem.Standard.SHOWS to get<SeriesTabNavigator>(),
                    TabItem.Standard.MOVIES to get<MoviesTabNavigator>(),
                    TabItem.Standard.MUSIC to get<MusicTabNavigator>(),
                    TabItem.Standard.REQUESTS to get<RequestsTabNavigator>(),
                    TabItem.Standard.DISCOVER to get<DiscoverTabNavigator>(),
                    TabItem.Standard.CALENDAR to get<CalendarTabNavigator>(),
                    TabItem.Standard.ACTIVITY to get<ActivityTabNavigator>(),
                    TabItem.Standard.BOOKS to get<BooksTabNavigator>(),
                    TabItem.Standard.AUDIOBOOKS to get<AudiobooksTabNavigator>(),
                    TabItem.Standard.COMICS to get<ComicsTabNavigator>(),
                    TabItem.Standard.DASHBOARD to get<DashboardTabNavigator>(),
                    TabItem.Standard.BAZARR to get<BazarrTabNavigator>(),
                    TabItem.Standard.PROWLARR to get<ProwlarrTabNavigator>(),
                    TabItem.Standard.MONITORING to get<TracearrTabNavigator>(),
                    TabItem.Standard.MEDIA_LIBRARY to get<MediaServerLibraryTabNavigator>(),
                    TabItem.Standard.DOWNLOADS to get<DownloadsTabNavigator>(),
                    TabItem.Settings to get<SettingsTabNavigator>(),
                )
            NavigationManager(
                tabNavigators = registry,
                settings = get(),
                requests = get(),
                discover = get(),
                calendar = get(),
                activity = get(),
                dashboard = get(),
                bazarr = get(),
                tracearr = get(),
                downloads = get(),
                appState = get(),
                tabManager = get(),
                instanceRepository = get(),
                shortcutManager = get(),
                context = get(),
            )
        }

        // Others
        single<ImageLoader> {
            ArrImageLoader(get(), get(), get(), get(), get())
                .imageLoader
        }

        single<CrashManager> {
            AndroidCrashManager()
        }
    }
