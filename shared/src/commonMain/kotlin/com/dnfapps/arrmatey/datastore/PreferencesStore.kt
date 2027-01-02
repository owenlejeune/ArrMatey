package com.dnfapps.arrmatey.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.dnfapps.arrmatey.arr.api.client.logging.LoggerLevel
import com.dnfapps.arrmatey.arr.state.CalendarFilterState
import com.dnfapps.arrmatey.arr.state.CalendarViewMode
import com.dnfapps.arrmatey.arr.state.ContentFilter
import com.dnfapps.arrmatey.compose.DashboardCards
import com.dnfapps.arrmatey.compose.utils.SortBy
import com.dnfapps.arrmatey.compose.utils.SortOrder
import com.dnfapps.arrmatey.discover.model.DiscoverFilterState
import com.dnfapps.arrmatey.downloadclient.model.DownloadGroupByMode
import com.dnfapps.arrmatey.downloadclient.model.DownloadLayoutMode
import com.dnfapps.arrmatey.downloadclient.state.DownloadQueueSortState
import com.dnfapps.arrmatey.features.ReleaseNotes
import com.dnfapps.arrmatey.instances.model.InstanceType
import com.dnfapps.arrmatey.model.AppColor
import com.dnfapps.arrmatey.model.AppTheme
import com.dnfapps.arrmatey.model.SmartAddSeerrAction
import com.dnfapps.arrmatey.utils.getSystemLanguageTag
import com.dnfapps.arrmatey.utils.getSystemRegionCode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

interface PreferencesStore {
    val defaultAppColor: AppColor

    val tabPreferences: Flow<TabPreferences>
    val discoverSectionPreferences: Flow<DiscoverSectionPreferences>
    val showInfoCards: Flow<Map<InstanceType, Boolean>>

    val httpLogLevel: Flow<LoggerLevel>

    val appTheme: Flow<AppTheme>
    val appColor: Flow<AppColor>

    val unifiedLibrarySearchAllInstances: Flow<Boolean>
    val searchShowBanners: Flow<Boolean>
    val dualPanelSupport: Flow<Boolean>

    val smartAddSeerrAction: Flow<SmartAddSeerrAction>
    val combineSeerrArrMedia: Flow<Boolean>
    val bazarrDetailsIntegration: Flow<Boolean>
    val tracearrDetailsIntegration: Flow<Boolean>
    val tmdbApiKey: Flow<String?>
    val tmdbRegion: Flow<String>
    val tmdbLanguage: Flow<String>

    val isFirstLaunch: Flow<Boolean>
    val shouldShowReleaseNotes: Flow<Boolean>

    val useServiceNavLogos: Flow<Boolean>
    val hideInstanceSwitcher: Flow<Boolean>
    val useFloatingNavigationBar: Flow<Boolean>
    val hideFloatingNavigationBarLabels: Flow<Boolean>
    val overlayTabBackOpensDrawer: Flow<Boolean>

    val dashboardCardsOrder: Flow<List<DashboardCards>>
    val dashboardFirstLaunch: Flow<Boolean>

    val credentialsMigrated: Flow<Boolean>
    val localNetworkNoticeSeen: Flow<Boolean>
    val localNetworkPermissionInfoDismissed: Flow<Boolean>
    val trustUserCertificates: Flow<Boolean>

    val useColoredActivityCards: Flow<Boolean>
    val useColoredCalendarCards: Flow<Boolean>
    val startOfWeekMonday: Flow<Boolean>
    val calendarFocusYesterday: Flow<Boolean>

    val queueRemovalPreferences: Flow<QueueRemovalPreferences>
    val downloadDeleteFiles: Flow<Boolean>
    val swipeSensitivity: Flow<Float>

    fun observeCalendarFilterState(): Flow<CalendarFilterState>

    suspend fun saveCalendarFilterState(state: CalendarFilterState)

    fun dismissInfoCard(type: InstanceType)

    fun setInfoCardVisibility(
        type: InstanceType,
        value: Boolean,
    )

    fun setLogLevel(level: LoggerLevel)

    fun setAppTheme(theme: AppTheme)

    fun setAppColor(color: AppColor)

    fun toggleUnifiedLibrarySearchAllInstances()

    fun setUnifiedLibrarySearchAllInstances(value: Boolean)

    fun toggleSearchShowBanners()

    fun setSearchShowBanners(value: Boolean)

    fun toggleDualPanelSupport()

    fun setDualPanelSupport(value: Boolean)

    fun setSmartAddSeerrAction(action: SmartAddSeerrAction)

    fun toggleCombineSeerrArrMedia()

    fun setCombineSeerrArrMedia(value: Boolean)

    fun toggleBazarrDetailsIntegration()

    fun setBazarrDetailsIntegration(value: Boolean)

    fun toggleTracearrDetailsIntegration()

    fun setTracearrDetailsIntegration(value: Boolean)

    fun setTmdbApiKey(apiKey: String?)

    fun setTmdbRegion(regionCode: String)

    fun setTmdbLanguage(languageCode: String)

    fun resetTabPreferences()

    fun saveTabPreferences(tabPreferences: TabPreferences)

    fun updateTabPreferences(tabPreferences: TabPreferences)

    fun saveDiscoverSectionPreferences(prefs: DiscoverSectionPreferences)

    fun resetDiscoverSectionPreferences()

    /** Each See More screen's saved filter and sort, by [SeeMoreFilterSerializer] key. */
    val seeMoreFilters: Flow<Map<String, DiscoverFilterState>>

    /** Saves [filter] for the See More screen [key], or forgets it when null. */
    fun saveSeeMoreFilter(
        key: String,
        filter: DiscoverFilterState?,
    )

    fun markReleaseNotesAsSeen()

    fun markFirstLaunchComplete()

    fun toggleUseServiceNavLogos()

    fun setUseServiceNavLogos(value: Boolean)

    fun toggleInstanceSwitcher()

    fun setHideInstanceSwitcher(value: Boolean)

    fun toggleUseFloatingNavigationBar()

    fun setUseFloatingNavigationBar(value: Boolean)

    fun toggleHideFloatingNavigationBarLabels()

    fun setHideFloatingNavigationBarLabels(value: Boolean)

    fun toggleOverlayTabBackOpensDrawer()

    fun setOverlayTabBackOpensDrawer(value: Boolean)

    fun observeDownloadClientUiState(): Flow<DownloadQueueSortState>

    suspend fun saveDownloadClientUiState(state: DownloadQueueSortState)

    suspend fun updateDashboardCardsOrder(cards: List<DashboardCards>)

    fun markDashboardAsSeen()

    fun markCredentialsMigrated()

    fun markLocalNetworkNoticeAsSeen()

    fun dismissLocalNetworkPermissionInfo()

    fun toggleUseColoredActivityCards()

    fun setUseColoredActivityCards(value: Boolean)

    fun toggleUseColoredCalendarCards()

    fun setUseColoredCalendarCards(value: Boolean)

    fun toggleStartOfWeekMonday()

    fun setStartOfWeekMonday(value: Boolean)

    fun toggleCalendarFocusYesterday()

    fun setCalendarFocusYesterday(value: Boolean)

    fun saveQueueRemovalPreferences(preferences: QueueRemovalPreferences)

    fun setDownloadDeleteFiles(value: Boolean)

    fun setSwipeSensitivity(value: Float)

    fun toggleTrustUserCertificates()

    fun setTrustUserCertificates(value: Boolean)

    companion object {
        operator fun invoke(
            dataStoreFactory: DataStoreFactory,
            scope: CoroutineScope = defaultPreferencesScope(),
        ): PreferencesStore = DefaultPreferencesStore(dataStoreFactory, scope)
    }
}

// SupervisorJob so one failed write can't cancel the scope and silently drop every later write.
internal fun defaultPreferencesScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

class DefaultPreferencesStore(
    private val dataStoreFactory: DataStoreFactory,
    private val scope: CoroutineScope = defaultPreferencesScope(),
) : PreferencesStore {
    override val defaultAppColor: AppColor = dataStoreFactory.defaultAppColor

    private val dataStore: DataStore<Preferences> = dataStoreFactory.provideDataStore()

    override val tabPreferences: Flow<TabPreferences> =
        dataStore.data.map { preferences ->
            TabPreferencesSerializer.deserialize(preferences[PreferenceKeys.TAB_PREFERENCES])
        }

    override val discoverSectionPreferences: Flow<DiscoverSectionPreferences> =
        dataStore.data.map { preferences ->
            DiscoverSectionPreferencesSerializer.deserialize(preferences[PreferenceKeys.DISCOVER_SECTION_PREFERENCES])
        }

    override val showInfoCards: Flow<Map<InstanceType, Boolean>> =
        dataStore.data.map { preferences ->
            InstanceType.entries.associateWith { type ->
                preferences[PreferenceKeys.infoCardKey(type)] ?: PreferenceDefaults.SHOW_INFO_CARD
            }
        }

    override val httpLogLevel: Flow<LoggerLevel> =
        dataStore.data.map { preferences ->
            preferences[PreferenceKeys.HTTP_LOG_LEVEL]?.let { logLevel ->
                runCatching { LoggerLevel.valueOf(logLevel) }.getOrNull()
            } ?: PreferenceDefaults.HTTP_LOG_LEVEL
        }

    override val appTheme: Flow<AppTheme> =
        dataStore.data.map { preferences ->
            preferences[PreferenceKeys.APP_THEME]?.let {
                runCatching { AppTheme.valueOf(it) }.getOrNull()
            } ?: PreferenceDefaults.APP_THEME
        }

    override val appColor: Flow<AppColor> =
        dataStore.data.map { preferences ->
            preferences[PreferenceKeys.APP_COLOR]?.let {
                runCatching { AppColor.valueOf(it) }.getOrNull()
            } ?: dataStoreFactory.defaultAppColor
        }

    override val unifiedLibrarySearchAllInstances: Flow<Boolean> =
        dataStore.data.map { preferences ->
            preferences[PreferenceKeys.UNIFIED_LIBRARY_SEARCH_ALL_INSTANCES]
                ?: PreferenceDefaults.UNIFIED_LIBRARY_SEARCH_ALL_INSTANCES
        }

    override val searchShowBanners: Flow<Boolean> =
        dataStore.data.map { preferences ->
            preferences[PreferenceKeys.SEARCH_SHOW_BANNERS] ?: PreferenceDefaults.SEARCH_SHOW_BANNERS
        }

    override val dualPanelSupport: Flow<Boolean> =
        dataStore.data.map { preferences ->
            preferences[PreferenceKeys.DUAL_PANEL_SUPPORT] ?: PreferenceDefaults.DUAL_PANEL_SUPPORT
        }

    override val smartAddSeerrAction: Flow<SmartAddSeerrAction> =
        dataStore.data.map { preferences ->
            preferences[PreferenceKeys.SMART_ADD_SEERR_ACTION]?.let {
                runCatching { SmartAddSeerrAction.valueOf(it) }.getOrNull()
            } ?: PreferenceDefaults.SMART_ADD_SEERR_ACTION
        }

    override val combineSeerrArrMedia: Flow<Boolean> =
        dataStore.data.map { preferences ->
            preferences[PreferenceKeys.COMBINE_SEERR_ARR_MEDIA] ?: PreferenceDefaults.COMBINE_SEERR_ARR_MEDIA
        }

    override val bazarrDetailsIntegration: Flow<Boolean> =
        dataStore.data.map { preferences ->
            preferences[PreferenceKeys.BAZARR_DETAILS_INTEGRATION] ?: PreferenceDefaults.BAZARR_DETAILS_INTEGRATION
        }

    override val tracearrDetailsIntegration: Flow<Boolean> =
        dataStore.data.map { preferences ->
            preferences[PreferenceKeys.TRACEARR_DETAILS_INTEGRATION] ?: PreferenceDefaults.TRACEARR_DETAILS_INTEGRATION
        }

    override val tmdbApiKey: Flow<String?> =
        dataStore.data.map { preferences ->
            preferences[PreferenceKeys.TMDB_API_KEY]
        }

    override val tmdbRegion: Flow<String> =
        dataStore.data.map { preferences ->
            preferences[PreferenceKeys.TMDB_REGION] ?: getSystemRegionCode()
        }

    override val tmdbLanguage: Flow<String> =
        dataStore.data.map { preferences ->
            preferences[PreferenceKeys.TMDB_LANGUAGE] ?: getSystemLanguageTag()
        }

    private val calendarViewMode: Flow<CalendarViewMode> =
        dataStore.data.map { preferences ->
            preferences[PreferenceKeys.CALENDAR_VIEW_TYPE]?.let { type ->
                runCatching { CalendarViewMode.valueOf(type) }.getOrNull()
            } ?: PreferenceDefaults.CALENDAR_VIEW_MODE
        }

    private val calendarContentFilter: Flow<ContentFilter> =
        dataStore.data.map { preferences ->
            preferences[PreferenceKeys.CALENDAR_CONTENT_FILTER]?.let { cf ->
                runCatching { ContentFilter.valueOf(cf) }.getOrNull()
            } ?: PreferenceDefaults.CALENDAR_CONTENT_FILTER
        }

    private val calendarShowMonitorOnly: Flow<Boolean> =
        dataStore.data.map { preferences ->
            preferences[PreferenceKeys.CALENDAR_MONITOR_ONLY] ?: PreferenceDefaults.CALENDAR_MONITOR_ONLY
        }

    private val calendarShowPremiersOnly: Flow<Boolean> =
        dataStore.data.map { preferences ->
            preferences[PreferenceKeys.CALENDAR_PREMIERS_ONLY] ?: PreferenceDefaults.CALENDAR_PREMIERS_ONLY
        }

    private val calendarShowFinalesOnly: Flow<Boolean> =
        dataStore.data.map { preferences ->
            preferences[PreferenceKeys.CALENDAR_FINALES_ONLY] ?: PreferenceDefaults.CALENDAR_FINALES_ONLY
        }

    private val downloadClientSortBy: Flow<SortBy> =
        dataStore.data.map { preferences ->
            preferences[PreferenceKeys.DOWNLOAD_CLIENT_SORT_BY]?.let {
                runCatching { SortBy.valueOf(it) }.getOrNull()
            } ?: PreferenceDefaults.DOWNLOAD_CLIENT_SORT_BY
        }

    private val downloadClientSortOrder: Flow<SortOrder> =
        dataStore.data.map { preferences ->
            preferences[PreferenceKeys.DOWNLOAD_CLIENT_SORT_ORDER]?.let {
                runCatching { SortOrder.valueOf(it) }.getOrNull()
            } ?: PreferenceDefaults.DOWNLOAD_CLIENT_SORT_ORDER
        }

    private val downloadClientLayoutMode: Flow<DownloadLayoutMode> =
        dataStore.data.map { preferences ->
            preferences[PreferenceKeys.DOWNLOAD_CLIENT_LAYOUT_MODE]?.let {
                runCatching { DownloadLayoutMode.valueOf(it) }.getOrNull()
            } ?: PreferenceDefaults.DOWNLOAD_CLIENT_LAYOUT_MODE
        }

    private val downloadClientGroupByMode: Flow<DownloadGroupByMode> =
        dataStore.data.map { preferences ->
            preferences[PreferenceKeys.DOWNLOAD_CLIENT_GROUP_BY_MODE]?.let {
                runCatching { DownloadGroupByMode.valueOf(it) }.getOrNull()
            } ?: PreferenceDefaults.DOWNLOAD_CLIENT_GROUP_BY_MODE
        }

    override fun observeCalendarFilterState(): Flow<CalendarFilterState> = combine(
        combine(
            calendarViewMode,
            calendarContentFilter,
            calendarShowMonitorOnly,
        ) { viewMode, contentFilter, monitorOnly ->
            Triple(viewMode, contentFilter, monitorOnly)
        },
        calendarShowPremiersOnly,
        calendarShowFinalesOnly,
    ) { (viewMode, contentFilter, monitorOnly), premiersOnly, finalesOnly ->
        CalendarFilterState(viewMode, contentFilter, monitorOnly, premiersOnly, finalesOnly)
    }

    override suspend fun saveCalendarFilterState(state: CalendarFilterState) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.CALENDAR_VIEW_TYPE] = state.viewMode.name
            preferences[PreferenceKeys.CALENDAR_CONTENT_FILTER] = state.contentFilter.name
            preferences[PreferenceKeys.CALENDAR_MONITOR_ONLY] = state.showMonitoredOnly
            preferences[PreferenceKeys.CALENDAR_PREMIERS_ONLY] = state.showPremiersOnly
            preferences[PreferenceKeys.CALENDAR_FINALES_ONLY] = state.showFinalesOnly
        }
    }

    override fun dismissInfoCard(type: InstanceType) {
        setInfoCardVisibility(type, false)
    }

    override fun setInfoCardVisibility(
        type: InstanceType,
        value: Boolean,
    ) {
        scope.launch {
            dataStore.edit { preferences ->
                preferences[PreferenceKeys.infoCardKey(type)] = value
            }
        }
    }

    override fun setLogLevel(level: LoggerLevel) {
        scope.launch {
            dataStore.edit { preferences ->
                preferences[PreferenceKeys.HTTP_LOG_LEVEL] = level.name
            }
        }
    }

    override fun setAppTheme(theme: AppTheme) {
        scope.launch {
            dataStore.edit { preferences ->
                preferences[PreferenceKeys.APP_THEME] = theme.name
            }
        }
    }

    override fun setAppColor(color: AppColor) {
        scope.launch {
            dataStore.edit { preferences ->
                preferences[PreferenceKeys.APP_COLOR] = color.name
            }
        }
    }

    override fun toggleUnifiedLibrarySearchAllInstances() {
        scope.launch {
            dataStore.edit { preferences ->
                val current =
                    preferences[PreferenceKeys.UNIFIED_LIBRARY_SEARCH_ALL_INSTANCES]
                        ?: PreferenceDefaults.UNIFIED_LIBRARY_SEARCH_ALL_INSTANCES
                preferences[PreferenceKeys.UNIFIED_LIBRARY_SEARCH_ALL_INSTANCES] = !current
            }
        }
    }

    override fun setUnifiedLibrarySearchAllInstances(value: Boolean) {
        scope.launch {
            dataStore.edit { it[PreferenceKeys.UNIFIED_LIBRARY_SEARCH_ALL_INSTANCES] = value }
        }
    }

    override fun toggleSearchShowBanners() {
        scope.launch {
            dataStore.edit { preferences ->
                val current = preferences[PreferenceKeys.SEARCH_SHOW_BANNERS] ?: PreferenceDefaults.SEARCH_SHOW_BANNERS
                preferences[PreferenceKeys.SEARCH_SHOW_BANNERS] = !current
            }
        }
    }

    override fun setSearchShowBanners(value: Boolean) {
        scope.launch {
            dataStore.edit { it[PreferenceKeys.SEARCH_SHOW_BANNERS] = value }
        }
    }

    override fun toggleDualPanelSupport() {
        scope.launch {
            dataStore.edit { preferences ->
                val current = preferences[PreferenceKeys.DUAL_PANEL_SUPPORT] ?: PreferenceDefaults.DUAL_PANEL_SUPPORT
                preferences[PreferenceKeys.DUAL_PANEL_SUPPORT] = !current
            }
        }
    }

    override fun setDualPanelSupport(value: Boolean) {
        scope.launch {
            dataStore.edit { it[PreferenceKeys.DUAL_PANEL_SUPPORT] = value }
        }
    }

    override fun setSmartAddSeerrAction(action: SmartAddSeerrAction) {
        scope.launch {
            dataStore.edit { it[PreferenceKeys.SMART_ADD_SEERR_ACTION] = action.name }
        }
    }

    override fun toggleCombineSeerrArrMedia() {
        scope.launch {
            dataStore.edit { preferences ->
                val current = preferences[PreferenceKeys.COMBINE_SEERR_ARR_MEDIA] ?: PreferenceDefaults.COMBINE_SEERR_ARR_MEDIA
                preferences[PreferenceKeys.COMBINE_SEERR_ARR_MEDIA] = !current
            }
        }
    }

    override fun setCombineSeerrArrMedia(value: Boolean) {
        scope.launch {
            dataStore.edit { it[PreferenceKeys.COMBINE_SEERR_ARR_MEDIA] = value }
        }
    }

    override fun toggleBazarrDetailsIntegration() {
        scope.launch {
            dataStore.edit { preferences ->
                val current = preferences[PreferenceKeys.BAZARR_DETAILS_INTEGRATION] ?: PreferenceDefaults.BAZARR_DETAILS_INTEGRATION
                preferences[PreferenceKeys.BAZARR_DETAILS_INTEGRATION] = !current
            }
        }
    }

    override fun setBazarrDetailsIntegration(value: Boolean) {
        scope.launch {
            dataStore.edit { it[PreferenceKeys.BAZARR_DETAILS_INTEGRATION] = value }
        }
    }

    override fun toggleTracearrDetailsIntegration() {
        scope.launch {
            dataStore.edit { preferences ->
                val current = preferences[PreferenceKeys.TRACEARR_DETAILS_INTEGRATION] ?: PreferenceDefaults.TRACEARR_DETAILS_INTEGRATION
                preferences[PreferenceKeys.TRACEARR_DETAILS_INTEGRATION] = !current
            }
        }
    }

    override fun setTracearrDetailsIntegration(value: Boolean) {
        scope.launch {
            dataStore.edit { it[PreferenceKeys.TRACEARR_DETAILS_INTEGRATION] = value }
        }
    }

    override fun setTmdbApiKey(apiKey: String?) {
        scope.launch {
            dataStore.edit { preferences ->
                if (apiKey.isNullOrBlank()) {
                    preferences.remove(PreferenceKeys.TMDB_API_KEY)
                } else {
                    preferences[PreferenceKeys.TMDB_API_KEY] = apiKey.trim()
                }
            }
        }
    }

    override fun setTmdbRegion(regionCode: String) {
        scope.launch {
            dataStore.edit { preferences ->
                if (regionCode.isBlank()) {
                    preferences.remove(PreferenceKeys.TMDB_REGION)
                } else {
                    preferences[PreferenceKeys.TMDB_REGION] = regionCode.uppercase().trim()
                }
            }
        }
    }

    override fun setTmdbLanguage(languageCode: String) {
        scope.launch {
            dataStore.edit { preferences ->
                if (languageCode.isBlank()) {
                    preferences.remove(PreferenceKeys.TMDB_LANGUAGE)
                } else {
                    preferences[PreferenceKeys.TMDB_LANGUAGE] = languageCode.trim()
                }
            }
        }
    }

    override fun resetTabPreferences() {
        scope.launch {
            dataStore.edit { preferences ->
                preferences.remove(PreferenceKeys.TAB_PREFERENCES)
            }
        }
    }

    override fun saveTabPreferences(tabPreferences: TabPreferences) {
        scope.launch {
            dataStore.edit { preferences ->
                preferences[PreferenceKeys.TAB_PREFERENCES] = TabPreferencesSerializer.serialize(tabPreferences)
            }
        }
    }

    override fun updateTabPreferences(tabPreferences: TabPreferences) {
        scope.launch {
            saveTabPreferences(tabPreferences)
        }
    }

    override fun saveDiscoverSectionPreferences(prefs: DiscoverSectionPreferences) {
        scope.launch {
            dataStore.edit { preferences ->
                preferences[PreferenceKeys.DISCOVER_SECTION_PREFERENCES] =
                    DiscoverSectionPreferencesSerializer.serialize(prefs)
            }
        }
    }

    override val seeMoreFilters: Flow<Map<String, DiscoverFilterState>> =
        dataStore.data.map { preferences ->
            SeeMoreFilterSerializer.deserialize(preferences[PreferenceKeys.SEE_MORE_FILTERS])
        }

    override fun saveSeeMoreFilter(
        key: String,
        filter: DiscoverFilterState?,
    ) {
        scope.launch {
            dataStore.edit { preferences ->
                val current = SeeMoreFilterSerializer.deserialize(preferences[PreferenceKeys.SEE_MORE_FILTERS])
                val updated = if (filter == null) current - key else current + (key to filter)
                preferences[PreferenceKeys.SEE_MORE_FILTERS] = SeeMoreFilterSerializer.serialize(updated)
            }
        }
    }

    override fun resetDiscoverSectionPreferences() {
        scope.launch {
            dataStore.edit { preferences ->
                preferences.remove(PreferenceKeys.DISCOVER_SECTION_PREFERENCES)
            }
        }
    }

    override val isFirstLaunch: Flow<Boolean> =
        dataStore.data.map { preferences ->
            preferences[PreferenceKeys.IS_FIRST_LAUNCH] ?: PreferenceDefaults.IS_FIRST_LAUNCH
        }

    override val shouldShowReleaseNotes: Flow<Boolean> =
        dataStore.data.map { preferences ->
            val isFirst = preferences[PreferenceKeys.IS_FIRST_LAUNCH] ?: PreferenceDefaults.IS_FIRST_LAUNCH
            if (isFirst) {
                false
            } else {
                val lastCode = preferences[PreferenceKeys.LAST_RELEASE_NOTES] ?: -1
                lastCode < ReleaseNotes.latestUpdate.buildCode
            }
        }

    override fun markReleaseNotesAsSeen() {
        scope.launch {
            dataStore.edit { preferences ->
                preferences[PreferenceKeys.LAST_RELEASE_NOTES] = ReleaseNotes.latestUpdate.buildCode
            }
        }
    }

    override fun markFirstLaunchComplete() {
        scope.launch {
            dataStore.edit { preferences ->
                val current = preferences[PreferenceKeys.IS_FIRST_LAUNCH] ?: PreferenceDefaults.IS_FIRST_LAUNCH
                if (current) {
                    preferences[PreferenceKeys.LAST_RELEASE_NOTES] = ReleaseNotes.latestUpdate.buildCode
                }
                preferences[PreferenceKeys.IS_FIRST_LAUNCH] = false
            }
        }
    }

    override val useServiceNavLogos: Flow<Boolean> =
        dataStore.data.map { preferences ->
            preferences[PreferenceKeys.USE_SERVICE_NAV_LOGOS] ?: PreferenceDefaults.USE_SERVICE_NAV_LOGOS
        }

    override fun toggleUseServiceNavLogos() {
        scope.launch {
            dataStore.edit { preferences ->
                val current = preferences[PreferenceKeys.USE_SERVICE_NAV_LOGOS] ?: PreferenceDefaults.USE_SERVICE_NAV_LOGOS
                preferences[PreferenceKeys.USE_SERVICE_NAV_LOGOS] = !current
            }
        }
    }

    override fun setUseServiceNavLogos(value: Boolean) {
        scope.launch {
            dataStore.edit { it[PreferenceKeys.USE_SERVICE_NAV_LOGOS] = value }
        }
    }

    override val hideInstanceSwitcher: Flow<Boolean> =
        dataStore.data.map { preferences ->
            preferences[PreferenceKeys.HIDE_INSTANCE_SWITCHER] ?: PreferenceDefaults.HIDE_INSTANCE_SWITCHER
        }

    override fun toggleInstanceSwitcher() {
        scope.launch {
            dataStore.edit { preferences ->
                val current = preferences[PreferenceKeys.HIDE_INSTANCE_SWITCHER] ?: PreferenceDefaults.HIDE_INSTANCE_SWITCHER
                preferences[PreferenceKeys.HIDE_INSTANCE_SWITCHER] = !current
            }
        }
    }

    override fun setHideInstanceSwitcher(value: Boolean) {
        scope.launch {
            dataStore.edit { it[PreferenceKeys.HIDE_INSTANCE_SWITCHER] = value }
        }
    }

    override val useFloatingNavigationBar: Flow<Boolean> =
        dataStore.data.map { preferences ->
            preferences[PreferenceKeys.USE_FLOATING_NAVIGATION_BAR] ?: PreferenceDefaults.USE_FLOATING_NAVIGATION_BAR
        }

    override fun toggleUseFloatingNavigationBar() {
        scope.launch {
            dataStore.edit { preferences ->
                val current =
                    preferences[PreferenceKeys.USE_FLOATING_NAVIGATION_BAR]
                        ?: PreferenceDefaults.USE_FLOATING_NAVIGATION_BAR
                preferences[PreferenceKeys.USE_FLOATING_NAVIGATION_BAR] = !current
            }
        }
    }

    override fun setUseFloatingNavigationBar(value: Boolean) {
        scope.launch {
            dataStore.edit { it[PreferenceKeys.USE_FLOATING_NAVIGATION_BAR] = value }
        }
    }

    override val hideFloatingNavigationBarLabels: Flow<Boolean> =
        dataStore.data.map { preferences ->
            preferences[PreferenceKeys.HIDE_FLOATING_NAVIGATION_BAR_LABELS] ?: PreferenceDefaults.HIDE_FLOATING_NAVIGATION_BAR_LABELS
        }

    override fun toggleHideFloatingNavigationBarLabels() {
        scope.launch {
            dataStore.edit { preferences ->
                val current =
                    preferences[PreferenceKeys.HIDE_FLOATING_NAVIGATION_BAR_LABELS]
                        ?: PreferenceDefaults.HIDE_FLOATING_NAVIGATION_BAR_LABELS
                preferences[PreferenceKeys.HIDE_FLOATING_NAVIGATION_BAR_LABELS] = !current
            }
        }
    }

    override fun setHideFloatingNavigationBarLabels(value: Boolean) {
        scope.launch {
            dataStore.edit { it[PreferenceKeys.HIDE_FLOATING_NAVIGATION_BAR_LABELS] = value }
        }
    }

    override val overlayTabBackOpensDrawer: Flow<Boolean> =
        dataStore.data.map { preferences ->
            preferences[PreferenceKeys.OVERLAY_TAB_BACK_OPENS_DRAWER] ?: PreferenceDefaults.OVERLAY_TAB_BACK_OPENS_DRAWER
        }

    override fun toggleOverlayTabBackOpensDrawer() {
        scope.launch {
            dataStore.edit { preferences ->
                val current =
                    preferences[PreferenceKeys.OVERLAY_TAB_BACK_OPENS_DRAWER]
                        ?: PreferenceDefaults.OVERLAY_TAB_BACK_OPENS_DRAWER
                preferences[PreferenceKeys.OVERLAY_TAB_BACK_OPENS_DRAWER] = !current
            }
        }
    }

    override fun setOverlayTabBackOpensDrawer(value: Boolean) {
        scope.launch {
            dataStore.edit { it[PreferenceKeys.OVERLAY_TAB_BACK_OPENS_DRAWER] = value }
        }
    }

    override fun observeDownloadClientUiState(): Flow<DownloadQueueSortState> = combine(
        downloadClientSortBy,
        downloadClientSortOrder,
        downloadClientLayoutMode,
        downloadClientGroupByMode,
    ) { sortBy, sortOrder, layoutMode, groupByMode ->
        DownloadQueueSortState(sortBy, sortOrder, layoutMode, groupByMode)
    }

    override suspend fun saveDownloadClientUiState(state: DownloadQueueSortState) {
        dataStore.edit {
            it[PreferenceKeys.DOWNLOAD_CLIENT_SORT_BY] = state.sortBy.name
            it[PreferenceKeys.DOWNLOAD_CLIENT_SORT_ORDER] = state.sortOrder.name
            it[PreferenceKeys.DOWNLOAD_CLIENT_LAYOUT_MODE] = state.layoutMode.name
            it[PreferenceKeys.DOWNLOAD_CLIENT_GROUP_BY_MODE] = state.groupByMode.name
        }
    }

    override val dashboardCardsOrder: Flow<List<DashboardCards>> =
        dataStore.data.map { preferences ->
            val cardOrderPrefs = preferences[PreferenceKeys.DASHBOARD_CARDS_ORDER]
            cardOrderPrefs?.let { raw ->
                raw
                    .takeUnless { it.isEmpty() }
                    ?.split("~")
                    ?.mapNotNull { DashboardCards.fromStoredName(it) }
                    ?: emptyList()
            } ?: PreferenceDefaults.DASHBOARD_CARDS_ORDER
        }

    override suspend fun updateDashboardCardsOrder(cards: List<DashboardCards>) {
        dataStore.edit {
            it[PreferenceKeys.DASHBOARD_CARDS_ORDER] = cards.joinToString("~")
        }
    }

    override val dashboardFirstLaunch: Flow<Boolean> =
        dataStore.data.map { preferences ->
            preferences[PreferenceKeys.DASHBOARD_FIRST_LAUNCH] ?: PreferenceDefaults.DASHBOARD_FIRST_LAUNCH
        }

    override fun markDashboardAsSeen() {
        scope.launch {
            dataStore.edit {
                it[PreferenceKeys.DASHBOARD_FIRST_LAUNCH] = false
            }
        }
    }

    override val credentialsMigrated: Flow<Boolean> =
        dataStore.data.map {
            it[PreferenceKeys.CREDENTIALS_MIGRATED] ?: PreferenceDefaults.CREDENTIALS_MIGRATED
        }

    override fun markCredentialsMigrated() {
        scope.launch {
            dataStore.edit {
                it[PreferenceKeys.CREDENTIALS_MIGRATED] = true
            }
        }
    }

    override val localNetworkNoticeSeen: Flow<Boolean> =
        dataStore.data.map {
            it[PreferenceKeys.LOCAL_NETWORK_NOTICE_SEEN] ?: PreferenceDefaults.LOCAL_NETWORK_NOTICE_SEEN
        }

    override fun markLocalNetworkNoticeAsSeen() {
        scope.launch {
            dataStore.edit {
                it[PreferenceKeys.LOCAL_NETWORK_NOTICE_SEEN] = true
            }
        }
    }

    override val localNetworkPermissionInfoDismissed: Flow<Boolean> =
        dataStore.data.map {
            it[PreferenceKeys.LOCAL_NETWORK_PERMISSION_INFO_DISMISSED]
                ?: PreferenceDefaults.LOCAL_NETWORK_PERMISSION_INFO_DISMISSED
        }

    override fun dismissLocalNetworkPermissionInfo() {
        scope.launch {
            dataStore.edit {
                it[PreferenceKeys.LOCAL_NETWORK_PERMISSION_INFO_DISMISSED] = true
            }
        }
    }

    override val useColoredActivityCards: Flow<Boolean> =
        dataStore.data.map {
            it[PreferenceKeys.USE_COLORED_ACTIVITY_CARDS] ?: PreferenceDefaults.USE_COLORED_ACTIVITY_CARDS
        }

    override fun toggleUseColoredActivityCards() {
        scope.launch {
            dataStore.edit {
                val current = it[PreferenceKeys.USE_COLORED_ACTIVITY_CARDS] ?: PreferenceDefaults.USE_COLORED_ACTIVITY_CARDS
                it[PreferenceKeys.USE_COLORED_ACTIVITY_CARDS] = !current
            }
        }
    }

    override fun setUseColoredActivityCards(value: Boolean) {
        scope.launch {
            dataStore.edit {
                it[PreferenceKeys.USE_COLORED_ACTIVITY_CARDS] = value
            }
        }
    }

    override val useColoredCalendarCards: Flow<Boolean> =
        dataStore.data.map {
            it[PreferenceKeys.USE_COLORED_CALENDAR_CARDS] ?: PreferenceDefaults.USE_COLORED_CALENDAR_CARDS
        }

    override fun toggleUseColoredCalendarCards() {
        scope.launch {
            dataStore.edit {
                val current = it[PreferenceKeys.USE_COLORED_CALENDAR_CARDS] ?: PreferenceDefaults.USE_COLORED_CALENDAR_CARDS
                it[PreferenceKeys.USE_COLORED_CALENDAR_CARDS] = !current
            }
        }
    }

    override fun setUseColoredCalendarCards(value: Boolean) {
        scope.launch {
            dataStore.edit {
                it[PreferenceKeys.USE_COLORED_CALENDAR_CARDS] = value
            }
        }
    }

    override val startOfWeekMonday: Flow<Boolean> =
        dataStore.data.map {
            it[PreferenceKeys.START_OF_WEEK_MONDAY] ?: PreferenceDefaults.START_OF_WEEK_MONDAY
        }

    override fun toggleStartOfWeekMonday() {
        scope.launch {
            dataStore.edit {
                val current = it[PreferenceKeys.START_OF_WEEK_MONDAY] ?: PreferenceDefaults.START_OF_WEEK_MONDAY
                it[PreferenceKeys.START_OF_WEEK_MONDAY] = !current
            }
        }
    }

    override fun setStartOfWeekMonday(value: Boolean) {
        scope.launch {
            dataStore.edit {
                it[PreferenceKeys.START_OF_WEEK_MONDAY] = value
            }
        }
    }

    override val calendarFocusYesterday: Flow<Boolean> =
        dataStore.data.map {
            it[PreferenceKeys.CALENDAR_FOCUS_YESTERDAY] ?: PreferenceDefaults.CALENDAR_FOCUS_YESTERDAY
        }

    override fun toggleCalendarFocusYesterday() {
        scope.launch {
            dataStore.edit {
                val current = it[PreferenceKeys.CALENDAR_FOCUS_YESTERDAY] ?: PreferenceDefaults.CALENDAR_FOCUS_YESTERDAY
                it[PreferenceKeys.CALENDAR_FOCUS_YESTERDAY] = !current
            }
        }
    }

    override fun setCalendarFocusYesterday(value: Boolean) {
        scope.launch {
            dataStore.edit {
                it[PreferenceKeys.CALENDAR_FOCUS_YESTERDAY] = value
            }
        }
    }

    override val queueRemovalPreferences: Flow<QueueRemovalPreferences> =
        dataStore.data.map {
            QueueRemovalPreferences(
                removeFromClient = it[PreferenceKeys.QUEUE_REMOVE_FROM_CLIENT] ?: PreferenceDefaults.QUEUE_REMOVE_FROM_CLIENT,
                addToBlocklist = it[PreferenceKeys.QUEUE_ADD_TO_BLOCKLIST] ?: PreferenceDefaults.QUEUE_ADD_TO_BLOCKLIST,
                skipRedownload = it[PreferenceKeys.QUEUE_SKIP_REDOWNLOAD] ?: PreferenceDefaults.QUEUE_SKIP_REDOWNLOAD,
            )
        }

    override fun saveQueueRemovalPreferences(preferences: QueueRemovalPreferences) {
        scope.launch {
            dataStore.edit {
                it[PreferenceKeys.QUEUE_REMOVE_FROM_CLIENT] = preferences.removeFromClient
                it[PreferenceKeys.QUEUE_ADD_TO_BLOCKLIST] = preferences.addToBlocklist
                it[PreferenceKeys.QUEUE_SKIP_REDOWNLOAD] = preferences.skipRedownload
            }
        }
    }

    override val downloadDeleteFiles: Flow<Boolean> =
        dataStore.data.map {
            it[PreferenceKeys.DOWNLOAD_DELETE_FILES] ?: PreferenceDefaults.DOWNLOAD_DELETE_FILES
        }

    override fun setDownloadDeleteFiles(value: Boolean) {
        scope.launch {
            dataStore.edit {
                it[PreferenceKeys.DOWNLOAD_DELETE_FILES] = value
            }
        }
    }

    override val swipeSensitivity: Flow<Float> =
        dataStore.data.map {
            it[PreferenceKeys.SWIPE_SENSITIVITY] ?: PreferenceDefaults.SWIPE_SENSITIVITY
        }

    override fun setSwipeSensitivity(value: Float) {
        scope.launch {
            dataStore.edit {
                it[PreferenceKeys.SWIPE_SENSITIVITY] = value
            }
        }
    }

    override val trustUserCertificates: Flow<Boolean> =
        dataStore.data.map {
            it[PreferenceKeys.TRUST_USER_CERTIFICATES] ?: PreferenceDefaults.TRUST_USER_CERTIFICATES
        }

    override fun toggleTrustUserCertificates() {
        scope.launch {
            dataStore.edit {
                val current = it[PreferenceKeys.TRUST_USER_CERTIFICATES] ?: PreferenceDefaults.TRUST_USER_CERTIFICATES
                it[PreferenceKeys.TRUST_USER_CERTIFICATES] = !current
            }
        }
    }

    override fun setTrustUserCertificates(value: Boolean) {
        scope.launch {
            dataStore.edit {
                it[PreferenceKeys.TRUST_USER_CERTIFICATES] = value
            }
        }
    }
}
