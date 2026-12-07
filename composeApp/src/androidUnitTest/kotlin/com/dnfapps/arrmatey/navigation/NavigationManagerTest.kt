package com.dnfapps.arrmatey.navigation

import androidx.compose.runtime.mutableStateListOf
import androidx.navigation3.runtime.NavKey
import com.dnfapps.arrmatey.arr.api.model.ArrMedia
import com.dnfapps.arrmatey.bazarr.api.model.BazarrMediaType
import com.dnfapps.arrmatey.compose.TabItem
import com.dnfapps.arrmatey.compose.TabManager
import com.dnfapps.arrmatey.database.InstanceRepository
import com.dnfapps.arrmatey.instances.model.InstanceType
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Test
import kotlin.test.assertEquals

class NavigationManagerTest {
    private val appState =
        mockk<AppState> {
            every { drawerExpanded } returns MutableStateFlow(false)
            every { drawerGesturesEnabled } returns MutableStateFlow(true)
            every { selectedTab } returns MutableStateFlow(null)
            every { overlayTab } returns MutableStateFlow(null)
            every { addInstanceSheetType } returns MutableStateFlow(null)
        }
    private val tabManager = mockk<TabManager>()
    private val instanceRepository = mockk<InstanceRepository>()

    private val navigationManager =
        NavigationManager(
            tabNavigators = emptyMap(),
            settings = mockk(),
            requests = mockk(),
            discover = mockk(),
            calendar = mockk(),
            dashboard = mockk(),
            bazarr = mockk(),
            tracearr = mockk(),
            appState = appState,
            tabManager = tabManager,
            instanceRepository = instanceRepository,
            activity = mockk(),
        )

    @Test
    fun testTabForInstanceType() {
        assertEquals(TabItem.Standard.SHOWS, navigationManager.tabFor(InstanceType.Sonarr))
        assertEquals(TabItem.Standard.MOVIES, navigationManager.tabFor(InstanceType.Radarr))
        assertEquals(TabItem.Standard.MUSIC, navigationManager.tabFor(InstanceType.Lidarr))
        assertEquals(TabItem.Standard.BOOKS, navigationManager.tabFor(InstanceType.Bookshelf))
        assertEquals(TabItem.Standard.AUDIOBOOKS, navigationManager.tabFor(InstanceType.Listenarr))
    }

    @Test
    fun testIsCurrentScreenRoot() {
        val rootNavigator =
            mockk<Navigator<*>> {
                every { backStack } returns mutableStateListOf<NavKey>(mockk())
            }
        val subscreenNavigator =
            mockk<Navigator<*>> {
                every { backStack } returns mutableStateListOf<NavKey>(mockk(), mockk())
            }
        val navManager =
            NavigationManager(
                tabNavigators =
                mapOf(
                    TabItem.Standard.SHOWS to rootNavigator,
                    TabItem.Standard.MOVIES to subscreenNavigator,
                ),
                settings = mockk(),
                requests = mockk(),
                discover = mockk(),
                calendar = mockk(),
                dashboard = mockk(),
                bazarr = mockk(),
                tracearr = mockk(),
                appState = appState,
                tabManager = tabManager,
                instanceRepository = instanceRepository,
                activity = mockk(),
            )

        kotlin.test.assertTrue(navManager.isCurrentScreenRoot(TabItem.Standard.SHOWS))
        kotlin.test.assertFalse(navManager.isCurrentScreenRoot(TabItem.Standard.MOVIES))
        kotlin.test.assertTrue(navManager.isCurrentScreenRoot(null))
    }

    @Test
    fun testToMediaDetailsClearsBackStackWhenRequested() {
        val navigator = SeriesTabNavigator()
        val showA = mockk<ArrMedia>(relaxed = true) { every { id } returns 1L }
        val showB = mockk<ArrMedia>(relaxed = true) { every { id } returns 2L }

        navigator.toMediaDetails(showA, InstanceType.Sonarr, instanceId = 10L, clearBackStack = true)
        navigator.toPersonDetails(99L)
        assertEquals(3, navigator.backStack.size)

        navigator.toMediaDetails(showB, InstanceType.Sonarr, instanceId = 10L, clearBackStack = true)
        assertEquals(2, navigator.backStack.size)
        assertEquals(ArrScreen.Library, navigator.backStack[0])
        assertEquals(2L, (navigator.backStack[1] as MediaScreen.Details).id)

        navigator.popBackStack()
        assertEquals(listOf<NavKey>(ArrScreen.Library), navigator.backStack.toList())
    }

    @Test
    fun testBazarrOpenDetailsClearsBackStackWhenRequested() {
        val navigator = BazarrTabNavigator()

        navigator.openDetails(1L, BazarrMediaType.Series, clearBackStack = true)
        navigator.openDetails(2L, BazarrMediaType.Series, clearBackStack = true)

        assertEquals(
            listOf(BazarrScreen.Library, BazarrScreen.Details(2L, BazarrMediaType.Series)),
            navigator.backStack.toList(),
        )

        navigator.popBackStack()
        assertEquals(listOf<BazarrScreen>(BazarrScreen.Library), navigator.backStack.toList())
    }
}
