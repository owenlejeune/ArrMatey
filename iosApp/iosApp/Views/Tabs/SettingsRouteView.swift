//
// Created by Owen LeJeune on 2025-11-20.
//

import Foundation
import SwiftUI
import Shared

struct SettingsRouteView: View {
    let route: SettingsRoute
    @EnvironmentObject private var navigationManager: NavigationManager

    var body: some View {
        switch route {
        case .services:
            ServicesSettingsView()
        case .networkSecurity:
            NetworkSecuritySettingsView()
        case .userInterface:
            UiSettingsView()
        case .integrations:
            IntegrationsSettingsView()
        case .backupRestore:
            BackupRestoreSettingsView()
        case .newInstance(let initialType):
            NewInstanceView(initialType: initialType) {
                navigationManager.completeSetupAndDismiss()
            }
        case .dev:
            DevSettingsScreen()
        case .editInstance(let id):
            EditInstanceScreen(id: id, onSaveSuccess: {
                navigationManager.completeSetupAndDismiss()
            }, onDelete: {
                navigationManager.popToSettings()
            })
        case .navigationConfig:
            TabConfigurationScreen()
        case .arrDashboard(let id):
            ArrInstanceDashboard(id: id)
        case .downloadClientDashboard(let id):
            DownloadClientDashboard(id: id)
        case .newDownloadClient:
            AddEditDownloadClientScreen()
        case .editDownloadClient(let id):
            AddEditDownloadClientScreen(id: id)
        case .newCustomWebpage:
            AddEditCustomWebpageScreen()
        case .editCustomWebpage(let id):
            AddEditCustomWebpageScreen(id: id)
        case .newWolDevice:
            AddEditWolDeviceScreen()
        case .editWolDevice(let id):
            AddEditWolDeviceScreen(id: id)
        }
    }
}
