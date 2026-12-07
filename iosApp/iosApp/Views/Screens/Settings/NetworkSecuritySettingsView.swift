//
//  NetworkSecuritySettingsView.swift
//  iosApp
//

import SwiftUI
import Shared

struct NetworkSecuritySettingsView: View {
    @StateObject private var viewModel = MoreScreenViewModelS()

    var body: some View {
        Form {
            Section {
                Toggle(MR.strings().trust_user_certificates.localized(), isOn: Binding(
                    get: { viewModel.trustUserCertificates },
                    set: { viewModel.setTrustUserCertificates($0) }
                ))
            } header: {
                Text(MR.strings().security_tls_settings.localized())
            } footer: {
                Text(MR.strings().trust_user_certificates_description.localized())
            }
        }
        .navigationTitle(MR.strings().network_security.localized())
    }
}
