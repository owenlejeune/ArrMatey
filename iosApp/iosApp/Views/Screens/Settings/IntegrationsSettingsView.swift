//
//  IntegrationsSettingsView.swift
//  iosApp
//
//  Created by Owen LeJeune on 2026-09-01.
//

import SwiftUI
import Shared

struct IntegrationsSettingsView: View {
    @StateObject private var viewModel = MoreScreenViewModelS()
    @StateObject private var mediaServerViewModel = MediaServerSettingsViewModelS()
    @State private var serverSheetPresented: Bool = false

    var body: some View {
        Form {
            Section {
                mediaServerRow(for: .plex)
                mediaServerRow(for: .jellyfin)
                mediaServerRow(for: .emby)
            } header: {
                Text(MR.strings().media_servers.localized())
            }

            Section {
                Picker(selection: Binding(
                    get: { viewModel.smartAddSeerrAction },
                    set: { viewModel.setSmartAddSeerrAction(action: $0) }
                )) {
                    ForEach(SmartAddSeerrAction.allCases, id: \.self) { action in
                        Text(action.resource.localized()).tag(action)
                    }
                } label: {
                    Text(MR.strings().smart_add_seerr_action_title.localized())
                }
            } header: {
                Text(MR.strings().seerr.localized())
            } footer: {
                Text(MR.strings().smart_add_seerr_action_description.localized())
            }

            Section {
                Toggle(isOn: Binding(
                    get: { viewModel.combineSeerrArrMedia },
                    set: { _ in viewModel.toggleCombineSeerrArrMedia() }
                )) {
                    Text(MR.strings().combine_seerr_arr_media_title.localized())
                }
                .disabled(!viewModel.hasSeerrAndArr)

                Toggle(isOn: Binding(
                    get: { viewModel.bazarrDetailsIntegration },
                    set: { _ in viewModel.toggleBazarrDetailsIntegration() }
                )) {
                    Text(MR.strings().bazarr_details_integration_title.localized())
                }
                .disabled(!viewModel.hasBazarr)

                Toggle(isOn: Binding(
                    get: { viewModel.tracearrDetailsIntegration },
                    set: { _ in viewModel.toggleTracearrDetailsIntegration() }
                )) {
                    Text(MR.strings().tracearr_details_integration_title.localized())
                }
                .disabled(!viewModel.hasTracearr)
            } header: {
                Text(MR.strings().unified_media.localized())
            } footer: {
                Text(MR.strings().unified_media_description.localized())
            }

            Section {
                SecureField(MR.strings().tmdb_api_key.localized(), text: Binding(
                    get: { viewModel.tmdbApiKey ?? "" },
                    set: { viewModel.setTmdbApiKey($0.isEmpty ? nil : $0) }
                ))

                if let apiKey = viewModel.tmdbApiKey, !apiKey.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                    Button {
                        viewModel.testTmdbApiKey()
                    } label: {
                        HStack {
                            Text(MR.strings().test_connection.localized())
                            Spacer()
                            switch viewModel.tmdbTestStatus {
                            case is OperationStatusInProgress:
                                ProgressView()
                            case is OperationStatusSuccess:
                                Image(systemName: "checkmark.circle.fill")
                                    .foregroundColor(.green)
                            case is OperationStatusError:
                                Image(systemName: "xmark.circle.fill")
                                    .foregroundColor(.red)
                            default:
                                Image(systemName: "network")
                                    .foregroundColor(.secondary)
                            }
                        }
                    }
                    .disabled(viewModel.tmdbTestStatus is OperationStatusInProgress)
                }

                Link(destination: URL(string: "https://www.themoviedb.org/settings/api")!) {
                    HStack {
                        Text(MR.strings().get_tmdb_api_key.localized())
                        Spacer()
                        Image(systemName: "arrow.up.right.square")
                            .foregroundColor(.secondary)
                    }
                }

                Picker(selection: Binding(
                    get: { viewModel.tmdbRegion },
                    set: { viewModel.setTmdbRegion($0) }
                )) {
                    ForEach(TmdbRegions.shared.defaultList, id: \.code) { region in
                        Text("\(region.name) (\(region.code))").tag(region.code)
                    }
                } label: {
                    VStack(alignment: .leading, spacing: 2) {
                        Text(MR.strings().tmdb_watch_provider_region.localized())
                        Text(MR.strings().tmdb_watch_provider_region_description.localized())
                            .font(.caption)
                            .foregroundColor(.secondary)
                    }
                }

                Picker(selection: Binding(
                    get: { viewModel.tmdbLanguage },
                    set: { viewModel.setTmdbLanguage($0) }
                )) {
                    ForEach(TmdbLanguages.shared.defaultList, id: \.code) { language in
                        Text("\(language.name) (\(language.code))").tag(language.code)
                    }
                } label: {
                    VStack(alignment: .leading, spacing: 2) {
                        Text(MR.strings().tmdb_language.localized())
                        Text(MR.strings().tmdb_language_description.localized())
                            .font(.caption)
                            .foregroundColor(.secondary)
                    }
                }
            } header: {
                Text(MR.strings().tmdb_integration.localized())
            } footer: {
                VStack(alignment: .leading, spacing: 8) {
                    Text(MR.strings().tmdb_api_key_description.localized())
                    HStack(spacing: 10) {
                        MR.images().tmdb_alt.toImage(renderingMode: .original)
                            .resizable()
                            .aspectRatio(contentMode: .fit)
                            .frame(height: 14)
                        Text(MR.strings().tmdb_attribution.localized())
                            .font(.caption2)
                            .foregroundColor(.secondary)
                    }
                }
            }
        }
        .navigationTitle(MR.strings().integrations.localized())
        .sheet(isPresented: $serverSheetPresented) {
            MediaServerConfigurationSheet(viewModel: mediaServerViewModel)
        }
    }

    @ViewBuilder
    private func mediaServerRow(for serverType: MediaServerType) -> some View {
        let integration = mediaServerViewModel.configuredServers[serverType]

        Button {
            mediaServerViewModel.openConfiguration(for: serverType)
            serverSheetPresented = true
        } label: {
            HStack(spacing: 12) {
                serverType.icon.toImage(renderingMode: .template)
                    .resizable()
                    .aspectRatio(contentMode: .fit)
                    .frame(width: 24, height: 24)
                    .foregroundColor(serverType.brandColor.toSwiftUI())

                VStack(alignment: .leading, spacing: 2) {
                    Text(serverType.name)
                        .foregroundColor(.primary)
                        .font(.body)

                    if let config = integration {
                        let userPart = (config.username != nil && !config.username!.isEmpty) ? " • \(config.username!)" : ""
                        Text("\(MR.strings().connected.localized())\(userPart) • \(config.label)")
                            .font(.caption)
                            .foregroundColor(.secondary)
                    } else {
                        Text(MR.strings().not_configured.localized())
                            .font(.caption)
                            .foregroundColor(.secondary)
                    }
                }

                Spacer()

                if integration != nil {
                    Image(systemName: "checkmark.circle.fill")
                        .foregroundColor(Color(red: 0x50 / 255.0, green: 0xD2 / 255.0, blue: 0x7D / 255.0))
                } else {
                    Image(systemName: "chevron.right")
                        .foregroundColor(.secondary)
                        .font(.footnote)
                }
            }
        }
    }
}
