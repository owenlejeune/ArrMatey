package com.dnfapps.arrmatey.ui.tabs

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.window.core.layout.WindowSizeClass
import com.dnfapps.arrmatey.navigation.NavigationManager
import com.dnfapps.arrmatey.navigation.Navigator
import com.dnfapps.arrmatey.navigation.SettingsScreen
import com.dnfapps.arrmatey.navigation.SettingsTabNavigator
import com.dnfapps.arrmatey.navigation.onInstanceTap
import com.dnfapps.arrmatey.navigation.toAddCustomWebpage
import com.dnfapps.arrmatey.navigation.toAddDownloadClient
import com.dnfapps.arrmatey.navigation.toAddInstance
import com.dnfapps.arrmatey.navigation.toAddWolDevice
import com.dnfapps.arrmatey.navigation.toBackupRestore
import com.dnfapps.arrmatey.navigation.toConfigureMediaServer
import com.dnfapps.arrmatey.navigation.toDev
import com.dnfapps.arrmatey.navigation.toDownloadClientDashboard
import com.dnfapps.arrmatey.navigation.toEditCustomWebpage
import com.dnfapps.arrmatey.navigation.toEditDownloadClient
import com.dnfapps.arrmatey.navigation.toEditInstance
import com.dnfapps.arrmatey.navigation.toEditWolDevice
import com.dnfapps.arrmatey.navigation.toIntegrations
import com.dnfapps.arrmatey.navigation.toNetworkSecurity
import com.dnfapps.arrmatey.navigation.toOnboarding
import com.dnfapps.arrmatey.navigation.toServices
import com.dnfapps.arrmatey.navigation.toSettingsManualImport
import com.dnfapps.arrmatey.navigation.toShortcutsPreferences
import com.dnfapps.arrmatey.navigation.toTabPreferences
import com.dnfapps.arrmatey.navigation.toTmdb
import com.dnfapps.arrmatey.navigation.toUserInterface
import com.dnfapps.arrmatey.ui.components.navigation.TwoPaneMasterDetailNavDisplay
import com.dnfapps.arrmatey.ui.helpers.isExpandedWidth
import com.dnfapps.arrmatey.ui.screens.AddEditCustomWebpageScreen
import com.dnfapps.arrmatey.ui.screens.AddEditDownloadClientScreen
import com.dnfapps.arrmatey.ui.screens.AddEditWolDeviceScreen
import com.dnfapps.arrmatey.ui.screens.AddInstanceScreen
import com.dnfapps.arrmatey.ui.screens.ArrInstanceDashboard
import com.dnfapps.arrmatey.ui.screens.DevSettingsScreen
import com.dnfapps.arrmatey.ui.screens.DownloadClientDashboard
import com.dnfapps.arrmatey.ui.screens.EditInstanceScreen
import com.dnfapps.arrmatey.ui.screens.SettingsScreen
import com.dnfapps.arrmatey.ui.screens.ShortcutsCustomizationScreen
import com.dnfapps.arrmatey.ui.screens.TabCustomizationScreen
import com.dnfapps.arrmatey.ui.screens.onboarding.OnboardingScreen
import com.dnfapps.arrmatey.ui.screens.settings.BackupRestoreSettingsScreen
import com.dnfapps.arrmatey.ui.screens.settings.IntegrationsSettingsScreen
import com.dnfapps.arrmatey.ui.screens.settings.NetworkSecuritySettingsScreen
import com.dnfapps.arrmatey.ui.screens.settings.ServicesSettingsScreen
import com.dnfapps.arrmatey.ui.screens.settings.TmdbSettingsScreen
import com.dnfapps.arrmatey.ui.screens.settings.UiSettingsScreen
import com.dnfapps.arrmatey.ui.sheets.ManualImportScreen
import com.dnfapps.arrmatey.ui.sheets.MediaServerConfigurationScreen
import org.koin.compose.koinInject

@Suppress("UNCHECKED_CAST")
@Composable
fun SettingsTabNavHost(
    windowSizeClass: WindowSizeClass,
    navigationManager: NavigationManager = koinInject(),
    navigation: SettingsTabNavigator = navigationManager.settings,
) {
    val isExpanded = windowSizeClass.isExpandedWidth

    TwoPaneMasterDetailNavDisplay(
        navigation = navigation as Navigator<NavKey>,
        isExpanded = isExpanded,
        wideRailIsVisible = false,
        isMasterScreen = { it is SettingsScreen.Landing },
        entryProvider =
        entryProvider {
            entry<SettingsScreen.Landing> {
                SettingsScreen(
                    onNavigateToServices = { navigation.toServices() },
                    onNavigateToNetworkSecurity = { navigation.toNetworkSecurity() },
                    onNavigateToUserInterface = { navigation.toUserInterface() },
                    onNavigateToIntegrations = { navigation.toIntegrations() },
                    onNavigateToBackupRestore = { navigation.toBackupRestore() },
                    onNavigateToDev = { navigation.toDev() },
                )
            }
            entry<SettingsScreen.Services> {
                ServicesSettingsScreen(
                    onNavigateToInstance = { id, type -> navigation.onInstanceTap(id, type) },
                    onNavigateToAddInstance = { navigation.toAddInstance() },
                    onNavigateToDownloadClient = { id -> navigation.toDownloadClientDashboard(id) },
                    onNavigateToAddDownloadClient = { navigation.toAddDownloadClient() },
                    onNavigateToEditCustomWebpage = { id -> navigation.toEditCustomWebpage(id) },
                    onNavigateToAddCustomWebpage = { navigation.toAddCustomWebpage() },
                    onNavigateToEditWolDevice = { id -> navigation.toEditWolDevice(id) },
                    onNavigateToAddWolDevice = { navigation.toAddWolDevice() },
                    onBack = { navigation.popBackStack() },
                )
            }
            entry<SettingsScreen.UserInterface> {
                UiSettingsScreen(
                    windowSizeClass = windowSizeClass,
                    onNavigateToTabPreferences = { navigation.toTabPreferences() },
                    onNavigateToShortcutsPreferences = { navigation.toShortcutsPreferences() },
                    onBack = { navigation.popBackStack() },
                )
            }
            entry<SettingsScreen.NetworkSecurity> {
                NetworkSecuritySettingsScreen(
                    onBack = { navigation.popBackStack() },
                )
            }
            entry<SettingsScreen.Integrations> {
                IntegrationsSettingsScreen(
                    onBack = { navigation.popBackStack() },
                    onConfigureMediaServer = { serverType -> navigation.toConfigureMediaServer(serverType) },
                    onNavigateToTmdb = { navigation.toTmdb() },
                )
            }
            entry<SettingsScreen.Tmdb> {
                TmdbSettingsScreen(
                    onBack = { navigation.popBackStack() },
                )
            }
            entry<SettingsScreen.BackupRestore> {
                BackupRestoreSettingsScreen(
                    onBack = { navigation.popBackStack() },
                    onNavigateToOnboarding = { navigation.toOnboarding() },
                )
            }
            entry<SettingsScreen.AddInstance> {
                AddInstanceScreen(
                    initialType = it.type,
                    onBack = { navigation.popBackStack() },
                )
            }
            entry<SettingsScreen.EditInstance> {
                EditInstanceScreen(
                    id = it.id,
                    onBack = { navigation.popBackStack() },
                    onDelete = { navigation.popToRoot() },
                )
            }
            entry<SettingsScreen.Dev> {
                DevSettingsScreen(
                    onNavigateToOnboarding = { navigation.toOnboarding() },
                    onBack = { navigation.popBackStack() },
                )
            }
            entry<SettingsScreen.Onboarding> {
                OnboardingScreen(
                    onComplete = { navigation.popBackStack() },
                )
            }
            entry<SettingsScreen.TabPreferences> {
                TabCustomizationScreen(
                    onBack = { navigation.popBackStack() },
                )
            }
            entry<SettingsScreen.ShortcutPreferences> {
                ShortcutsCustomizationScreen(
                    onBack = { navigation.popBackStack() },
                )
            }
            entry<SettingsScreen.ArrDashboard> {
                ArrInstanceDashboard(
                    id = it.id,
                    windowSizeClass = windowSizeClass,
                    onBack = { navigation.popBackStack() },
                    onNavigateToEditInstance = { instanceId -> navigation.toEditInstance(instanceId) },
                    onNavigateToManualImport = { instanceId -> navigation.toSettingsManualImport(instanceId) },
                )
            }
            entry<SettingsScreen.DownloadClientDashboard> {
                DownloadClientDashboard(
                    id = it.id,
                    windowSizeClass = windowSizeClass,
                    onBack = { navigation.popBackStack() },
                    onNavigateToEditDownloadClient = { clientId -> navigation.toEditDownloadClient(clientId) },
                )
            }
            entry<SettingsScreen.AddDownloadClient> {
                AddEditDownloadClientScreen(
                    onBack = { navigation.popBackStack() },
                )
            }
            entry<SettingsScreen.EditDownloadClient> {
                AddEditDownloadClientScreen(
                    clientId = it.id,
                    onBack = { navigation.popBackStack() },
                )
            }
            entry<SettingsScreen.AddCustomWebpage> {
                AddEditCustomWebpageScreen(
                    onBack = { navigation.popBackStack() },
                )
            }
            entry<SettingsScreen.EditCustomWebpage> {
                AddEditCustomWebpageScreen(
                    webpageId = it.id,
                    onBack = { navigation.popBackStack() },
                )
            }
            entry<SettingsScreen.AddWolDevice> {
                AddEditWolDeviceScreen(
                    onBack = { navigation.popBackStack() },
                )
            }
            entry<SettingsScreen.EditWolDevice> {
                AddEditWolDeviceScreen(
                    deviceId = it.id,
                    onBack = { navigation.popBackStack() },
                )
            }
            entry<SettingsScreen.ConfigureMediaServer> {
                MediaServerConfigurationScreen(
                    serverType = it.serverType,
                    onBack = { navigation.popBackStack() },
                )
            }
            entry<SettingsScreen.ManualImport> {
                ManualImportScreen(
                    initialInstanceId = it.initialInstanceId,
                    onBack = { navigation.popBackStack() },
                )
            }
        },
    )
}
