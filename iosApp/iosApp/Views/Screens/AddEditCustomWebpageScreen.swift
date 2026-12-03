//
//  AddEditCustomWebpageScreen.swift
//  iosApp
//
//  Created by Owen LeJeune on 2026-03-23.
//

import Shared
import SwiftUI
import UniformTypeIdentifiers

struct AddEditCustomWebpageScreen: View {

    @StateObject private var viewModel: CustomWebpageConfigurationViewModelS
    @Environment(\.dismiss) private var dismiss

    @State private var confirmDelete: Bool = false
    @State private var showFileImporter: Bool = false
    @StateObject private var preferencesViewModel = PreferencesViewModel()

    init(id: Int64? = nil) {
        _viewModel = StateObject(wrappedValue: CustomWebpageConfigurationViewModelS(webpageId: id))
    }

    var body: some View {
        Form {
            infoSection
            headersSection
            securityTlsSection
        }
        .toolbar { toolbarContent }
        .onChange(of: viewModel.mutationSuccess) { _, newSuccess in
            if newSuccess {
                dismiss()
            }
        }
        .alert(MR.strings().confirm.localized(), isPresented: $confirmDelete) {
            confirmDeleteButtons()
        } message: {
            Text(MR.strings().confirm_delete_custom_webpage.localized())
        }
    }

    @ViewBuilder
    private func confirmDeleteButtons() -> some View {
        Button(MR.strings().yes.localized(), role: .destructive) {
            viewModel.deleteWebpage()
            dismiss()
        }
        Button(MR.strings().no.localized(), role: .cancel) {
            confirmDelete = false
        }
    }

    private var infoSection: some View {
        Section {
            HStack(spacing: 24) {
                Text(MR.strings().name.localized()).layoutPriority(2)
                TextField(
                    text: Binding(
                        get: { viewModel.uiState.name },
                        set: { viewModel.setName($0) }
                    )
                ) {
                    EmptyView()
                }
                .multilineTextAlignment(.trailing)
                .textInputAutocapitalization(.never)
            }

            VStack(alignment: .leading, spacing: 4) {
                HStack(spacing: 24) {
                    Text(MR.strings().url.localized()).layoutPriority(2)
                    TextField(
                        text: Binding(
                            get: { viewModel.uiState.url },
                            set: { viewModel.setUrl($0) }
                        )
                    ) {
                        EmptyView()
                    }
                    .multilineTextAlignment(.trailing)
                    .textInputAutocapitalization(.never)
                }

                if viewModel.uiState.endpointError {
                    Text(MR.strings().invalid_host.localized())
                        .font(.caption)
                        .foregroundColor(.red)
                }
            }
        }
    }

    @ViewBuilder
    private var headersSection: some View {
        Section {
            ForEach(viewModel.uiState.headers.indices, id: \.self) { index in
                HeaderItemView(header: Binding(
                    get: { viewModel.uiState.headers[index] },
                    set: { newValue in
                        var headers = viewModel.uiState.headers
                        headers[index] = newValue
                        viewModel.setHeaders(headers)
                    }
                ))
                .swipeActions {
                    Button(MR.strings().delete.localized()) {
                        var headers = viewModel.uiState.headers
                        headers.remove(at: index)
                        viewModel.setHeaders(headers)
                    }
                    .tint(.red)
                }
            }

            Button(action: {
                var headers = viewModel.uiState.headers
                headers.append(InstanceHeader(key: "", value: ""))
                viewModel.setHeaders(headers)
            }) {
                Label(MR.strings().add_header.localized(), systemImage: "plus")
            }
        } header: {
            Text(MR.strings().custom_headers.localized())
        } footer: {
            Text(MR.strings().custom_headers_description.localized())
        }
    }

    private var effectiveTlsTrustMode: TlsTrustMode {
        if preferencesViewModel.trustUserCertificates && viewModel.uiState.tlsTrustMode != .customCaCertificate {
            return .trustUserCerts
        } else {
            return viewModel.uiState.tlsTrustMode
        }
    }

    @ViewBuilder
    private var securityTlsSection: some View {
        Section {
            Picker(selection: Binding(
                get: { effectiveTlsTrustMode },
                set: { newMode in
                    if preferencesViewModel.trustUserCertificates && newMode == .systemDefault {
                        viewModel.setTlsTrustMode(.trustUserCerts)
                    } else {
                        viewModel.setTlsTrustMode(newMode)
                    }
                }
            )) {
                ForEach(TlsTrustMode.allCases, id: \.self) { mode in
                    Text(mode.resource.localized())
                        .tag(mode)
                        .disabled(preferencesViewModel.trustUserCertificates && mode == .systemDefault)
                }
            } label: {
                EmptyView()
            }
            .pickerStyle(.segmented)

            if effectiveTlsTrustMode == .customCaCertificate {
                VStack(alignment: .leading, spacing: 8) {
                    Text(MR.strings().pem_certificate_content.localized())
                        .font(.caption)
                        .foregroundStyle(.secondary)
                    TextEditor(text: Binding(
                        get: { viewModel.uiState.customCaCertificate ?? "" },
                        set: { viewModel.setCustomCaCertificate($0.isEmpty ? nil : $0) }
                    ))
                    .frame(minHeight: 100)
                    .font(.system(.body, design: .monospaced))

                    Button(action: { showFileImporter = true }) {
                        Label(MR.strings().import_certificate_file.localized(), systemImage: "doc.badge.plus")
                    }

                    if let pem = viewModel.uiState.customCaCertificate, !pem.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                        CertificateDetailsView(pem: pem)
                    }
                }
            }
        } header: {
            Text(MR.strings().security_tls_settings.localized())
        } footer: {
            Text(MR.strings().tls_trust_mode_description.localized())
        }
        .fileImporter(isPresented: $showFileImporter, allowedContentTypes: [.x509Certificate, UTType(filenameExtension: "crt") ?? .data, UTType(filenameExtension: "pem") ?? .data]) { result in
            if case .success(let url) = result {
                if url.startAccessingSecurityScopedResource() {
                    defer { url.stopAccessingSecurityScopedResource() }
                    let ext = url.pathExtension.lowercased()
                    if ext == "crt" || ext == "pem" || ext == "cer" {
                        if let content = try? String(contentsOf: url, encoding: .utf8) {
                            viewModel.setCustomCaCertificate(content)
                        }
                    }
                }
            }
        }
    }

    @ToolbarContentBuilder
    private var toolbarContent: some ToolbarContent {
        if viewModel.uiState.isEditing {
            ToolbarItem(placement: .primaryAction) {
                Button(action: {
                    confirmDelete = true
                }) {
                    Image(systemName: "trash")
                        .imageScale(.medium)
                }
                .buttonStyle(BorderedProminentButtonStyle())
                .tint(.red)
            }
        }
        ToolbarItem(placement: .primaryAction) {
            Button(action: {
                viewModel.saveWebpage()
            }) {
                Text(MR.strings().save.localized())
            }
            .disabled(!viewModel.uiState.saveButtonEnabled)
        }
    }
}
