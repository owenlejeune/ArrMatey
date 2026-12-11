import Shared
import SwiftUI
import UniformTypeIdentifiers

struct AddDownloadSheet: View {
    let clients: [DownloadClient]
    let isSubmitting: Bool
    let onDismiss: () -> Void
    let onConfirm: (
        _ clientId: Int64,
        _ urlOrMagnet: String?,
        _ fileData: Data?,
        _ fileName: String?,
        _ category: String?,
        _ savePath: String?,
        _ paused: Bool
    ) -> Void

    @State private var selectedClientId: Int64
    @State private var urlOrMagnet: String = ""
    @State private var selectedFileData: Data? = nil
    @State private var selectedFileName: String? = nil
    @State private var category: String = ""
    @State private var savePath: String = ""
    @State private var startPaused: Bool = false
    @State private var showFileImporter: Bool = false

    init(
        clients: [DownloadClient],
        isSubmitting: Bool,
        onDismiss: @escaping () -> Void,
        onConfirm: @escaping (Int64, String?, Data?, String?, String?, String?, Bool) -> Void
    ) {
        self.clients = clients
        self.isSubmitting = isSubmitting
        self.onDismiss = onDismiss
        self.onConfirm = onConfirm
        _selectedClientId = State(initialValue: clients.first?.id ?? 0)
    }

    private var selectedClient: DownloadClient? {
        clients.first(where: { $0.id == selectedClientId }) ?? clients.first
    }

    private var canSubmit: Bool {
        selectedClient != nil && (!urlOrMagnet.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty || selectedFileData != nil) && !isSubmitting
    }

    var body: some View {
        NavigationStack {
            Form {
                if clients.count > 1 {
                    Picker(MR.strings().client.localized(), selection: $selectedClientId) {
                        ForEach(clients, id: \.id) { client in
                            Text(client.label).tag(client.id)
                        }
                    }
                }

                Section {
                    TextField(MR.strings().magnet_or_url.localized(), text: $urlOrMagnet, axis: .vertical)
                        .lineLimit(1...4)
                        .autocorrectionDisabled()
                        .textInputAutocapitalization(.never)

                    HStack {
                        Button {
                            showFileImporter = true
                        } label: {
                            Label(MR.strings().select_file.localized(), systemImage: "doc.badge.plus")
                        }

                        if let fileName = selectedFileName {
                            Spacer()
                            HStack(spacing: 4) {
                                Text(fileName)
                                    .font(.caption)
                                    .foregroundStyle(.secondary)
                                    .lineLimit(1)
                                Button {
                                    selectedFileData = nil
                                    selectedFileName = nil
                                } label: {
                                    Image(systemName: "xmark.circle.fill")
                                        .foregroundStyle(.secondary)
                                }
                                .buttonStyle(.plain)
                            }
                        }
                    }
                }

                Section {
                    TextField(MR.strings().category_optional.localized(), text: $category)
                        .autocorrectionDisabled()
                        .textInputAutocapitalization(.never)

                    if selectedClient?.type.isTorrent != false {
                        TextField(MR.strings().save_path_optional.localized(), text: $savePath)
                            .autocorrectionDisabled()
                            .textInputAutocapitalization(.never)
                    }

                    Toggle(MR.strings().start_paused.localized(), isOn: $startPaused)
                }
            }
            .navigationTitle(MR.strings().add_download.localized())
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(MR.strings().cancel.localized(), action: onDismiss)
                        .disabled(isSubmitting)
                }
                ToolbarItem(placement: .confirmationAction) {
                    if isSubmitting {
                        ProgressView()
                    } else {
                        Button(MR.strings().add_download.localized()) {
                            guard let client = selectedClient else { return }
                            let trimmedUrl = urlOrMagnet.trimmingCharacters(in: .whitespacesAndNewlines)
                            onConfirm(
                                client.id,
                                trimmedUrl.isEmpty ? nil : trimmedUrl,
                                selectedFileData,
                                selectedFileName,
                                category.isEmpty ? nil : category,
                                savePath.isEmpty ? nil : savePath,
                                startPaused
                            )
                        }
                        .disabled(!canSubmit)
                    }
                }
            }
            .fileImporter(
                isPresented: $showFileImporter,
                allowedContentTypes: [.data],
                allowsMultipleSelection: false
            ) { result in
                if case .success(let urls) = result, let url = urls.first {
                    let accessed = url.startAccessingSecurityScopedResource()
                    defer { if accessed { url.stopAccessingSecurityScopedResource() } }
                    if let data = try? Data(contentsOf: url) {
                        selectedFileData = data
                        selectedFileName = url.lastPathComponent
                    }
                }
            }
        }
    }
}
