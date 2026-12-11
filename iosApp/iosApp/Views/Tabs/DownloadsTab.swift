import SwiftUI
import Shared

struct DownloadsTab: View {

    @StateObject private var viewModel = DownloadQueueViewModelS()
    @StateObject private var clientsViewModel = DownloadClientsViewModelS()
    @EnvironmentObject private var navigation: NavigationManager
    @Environment(\.horizontalSizeClass) private var horizontalSizeClass

    @State private var deleteTarget: DownloadItem? = nil
    @State private var deleteId: String? = nil
    @State private var showDeleteConfirm: Bool = false
    @State private var showAddDownloadSheet: Bool = false
    @State private var detailsItem: DownloadItem? = nil
    @State private var searchQuery: String = ""
    @State private var toastMessage: String? = nil

    private var deleteConfirmationMessage: String {
        if viewModel.isInSelectionMode {
            return MR.strings().remove_downloads_count.formatted(args: [Int(viewModel.selectionCount)])
        } else if let name = deleteTarget?.name, !name.isEmpty {
            return MR.strings().remove_download_named.formatted(args: [name])
        } else {
            return MR.strings().remove_download_generic.localized()
        }
    }

    private var searchPrompt: String {
        let count = viewModel.downloadQueueState.queueItems.count
        return MR.plurals().search_downloads.localized(count)
    }

    var body: some View {
        ZStack(alignment: .bottom) {
            Group {
                if clientsViewModel.downloadClientsState.downloadClients.isEmpty {
                    NoDownloadClientsView()
                } else if !viewModel.hasLoaded {
                    ProgressView()
                        .scaleEffect(2)
                } else if horizontalSizeClass == .regular {
                    HStack(spacing: 0) {
                        queueContent
                            .frame(maxWidth: detailsItem != nil ? 440 : .infinity)
                        if let selected = detailsItem {
                            Divider()
                            DownloadDetailsView(
                                item: selected,
                                speedHistory: viewModel.speedHistory[selected.id] ?? [],
                                onClose: { detailsItem = nil },
                                onPause: { viewModel.pauseDownload(selected.id) },
                                onResume: { viewModel.resumeDownload(selected.id) },
                                onForceStart: { viewModel.forceStartDownload(selected.id) },
                                onRecheck: { viewModel.recheckDownload(selected.id) },
                                onReannounce: { viewModel.reannounceDownload(selected.id) },
                                onQueuePriority: { action in viewModel.setQueuePriority(selected.id, action: action) },
                                onDelete: {
                                    detailsItem = nil
                                    deleteTarget = selected
                                    deleteId = selected.id
                                    showDeleteConfirm = true
                                }
                            )
                            .frame(maxWidth: .infinity, maxHeight: .infinity)
                        }
                    }
                } else {
                    queueContent
                }
            }

            if viewModel.isInSelectionMode {
                selectionBottomBar
                    .transition(.move(edge: .bottom).combined(with: .opacity))
                    .zIndex(1)
            }
        }
        .navigationTitle(MR.strings().downloads.localized())
        .toolbar {
            toolbarContent
        }
        .onChange(of: viewModel.isCommandSuccess) { _, isSuccess in
            if isSuccess {
                deleteTarget = nil
                showAddDownloadSheet = false
                viewModel.resetCommandState()
            }
        }
        .onChange(of: viewModel.isCommandError) { _, isError in
            if isError {
                let error = viewModel.commandState as? DownloadClientCommandStateError
                toastMessage = error?.messageResource?.localized() ?? error?.message ?? MR.strings().error.localized()
                deleteTarget = nil
                deleteId = nil
                viewModel.resetCommandState()
            }
        }
        .overlay(alignment: .bottom) {
            if let message = toastMessage {
                ToastView(message: message)
                    .transition(.move(edge: .bottom).combined(with: .opacity))
                    .onAppear {
                        DispatchQueue.main.asyncAfter(deadline: .now() + 2.5) {
                            withAnimation { toastMessage = nil }
                        }
                    }
            }
        }
        .animation(.easeInOut(duration: 0.3), value: toastMessage != nil)
        .confirmationDialog(
            MR.strings().delete_files.localized(),
            isPresented: $showDeleteConfirm,
            titleVisibility: .visible
        ) {
            if let id = deleteId {
                Button(MR.strings().yes.localized(), role: .destructive) {
                    viewModel.deleteDownload(id, deleteFiles: true)
                }
                Button(MR.strings().no.localized()) {
                    viewModel.deleteDownload(id, deleteFiles: false)
                }
            } else if viewModel.isInSelectionMode {
                Button(MR.strings().yes.localized(), role: .destructive) {
                    viewModel.deleteSelected(deleteFiles: true)
                }
                Button(MR.strings().no.localized()) {
                    viewModel.deleteSelected(deleteFiles: false)
                }
            }
            Button(MR.strings().cancel.localized(), role: .cancel) {
                deleteTarget = nil
                deleteId = nil
            }
        } message: {
            Text(deleteConfirmationMessage)
        }
        .navigationDestination(item: Binding(
            get: { horizontalSizeClass == .regular ? nil : detailsItem },
            set: { detailsItem = $0 }
        )) { item in
            DownloadDetailsView(
                item: item,
                speedHistory: viewModel.speedHistory[item.id] ?? [],
                onClose: nil,
                onPause: { viewModel.pauseDownload(item.id) },
                onResume: { viewModel.resumeDownload(item.id) },
                onForceStart: { viewModel.forceStartDownload(item.id) },
                onRecheck: { viewModel.recheckDownload(item.id) },
                onReannounce: { viewModel.reannounceDownload(item.id) },
                onQueuePriority: { action in viewModel.setQueuePriority(item.id, action: action) },
                onDelete: {
                    detailsItem = nil
                    deleteTarget = item
                    deleteId = item.id
                    showDeleteConfirm = true
                }
            )
        }
        .sheet(isPresented: $showAddDownloadSheet) {
            AddDownloadSheet(
                clients: clientsViewModel.downloadClientsState.downloadClients,
                isSubmitting: viewModel.isCommandLoading,
                onDismiss: { showAddDownloadSheet = false },
                onConfirm: { clientId, urlOrMagnet, fileData, fileName, category, savePath, paused in
                    viewModel.addDownload(
                        clientId: clientId,
                        urlOrMagnet: urlOrMagnet,
                        fileData: fileData,
                        fileName: fileName,
                        category: category,
                        savePath: savePath,
                        paused: paused
                    )
                }
            )
        }
    }

    @ToolbarContentBuilder
    private var toolbarContent: some ToolbarContent {
        if viewModel.isInSelectionMode {
            ToolbarItem(placement: .topBarLeading) {
                Button(MR.strings().close.localized()) {
                    viewModel.exitSelectionMode()
                }
            }

            ToolbarItem(placement: .principal) {
                Text(MR.plurals().selected_count.localized(viewModel.selectionCount))
                    .font(.headline)
            }

            ToolbarItem(placement: .topBarTrailing) {
                Button(action: {
                    if viewModel.areAllItemsSelected() {
                        viewModel.clearSelection()
                    } else {
                        viewModel.selectAllItems()
                    }
                }) {
                    Image(systemName: viewModel.areAllItemsSelected() ? "checkmark.circle.fill" : "circle")
                }
            }
        } else {
            if navigation.shouldShowDrawerButton(for: TabItemStandard.downloads.key) {
                ToolbarItem(placement: .topBarLeading) {
                    Button {
                        navigation.showLauncher = true
                    } label: {
                        Image(systemName: "line.3.horizontal")
                    }
                }
            }

            if !clientsViewModel.downloadClientsState.downloadClients.isEmpty {
                ToolbarItem(placement: .primaryAction) {
                    Button {
                        showAddDownloadSheet = true
                    } label: {
                        Image(systemName: "plus")
                    }
                    .accessibilityLabel(MR.strings().add_download.localized())
                }
            }

            ToolbarItem(placement: .primaryAction) {
                DownloadQueueFilterMenu(
                    filterState: viewModel.filterState,
                    sortBy: Binding(
                        get: { viewModel.sortState.sortBy },
                        set: { viewModel.updateSortBy($0) }
                    ),
                    sortOrder: Binding(
                        get: { viewModel.sortState.sortOrder },
                        set: { viewModel.updateSortOrder($0) }
                    ),
                    layoutMode: Binding(
                        get: { viewModel.layoutMode },
                        set: { viewModel.setLayoutMode($0) }
                    ),
                    groupByMode: Binding(
                        get: { viewModel.groupByMode },
                        set: { viewModel.setGroupByMode($0) }
                    ),
                    availableTags: viewModel.downloadQueueState.queueItems.flatMap { $0.tags }.unique().sorted(),
                    onToggleStatus: { viewModel.toggleStatusFilter(status: $0) },
                    onToggleTag: { viewModel.toggleTagFilter(tag: $0) },
                    onUpdateActiveOnly: { viewModel.updateActiveOnly(activeOnly: $0) },
                    onUpdateCompletedOnly: { viewModel.updateCompletedOnly(completedOnly: $0) },
                    onUpdateExcludeStatuses: { viewModel.updateExcludeStatuses(exclude: $0) },
                    onUpdateExcludeTags: { viewModel.updateExcludeTags(exclude: $0) },
                    onClearFilters: { viewModel.clearFilters() }
                )
            }
        }
    }

    private var selectionBottomBar: some View {
        HStack {
            Button(action: { viewModel.pauseSelected() }) {
                Label(MR.strings().pause.localized(), systemImage: "pause.fill")
            }

            Spacer()

            Button(action: { viewModel.resumeSelected() }) {
                Label(MR.strings().resume.localized(), systemImage: "play.fill")
            }

            if viewModel.canForceStartSelected {
                Spacer()

                Button(action: { viewModel.forceStartSelected() }) {
                    Label(MR.strings().force_start.localized(), systemImage: "bolt.fill")
                }
            }

            if viewModel.canRecheckSelected {
                Spacer()

                Button(action: { viewModel.recheckSelected() }) {
                    Label(MR.strings().recheck.localized(), systemImage: "arrow.triangle.2.circlepath")
                }
            }

            Spacer()

            Button(role: .destructive, action: {
                showDeleteConfirm = true
            }) {
                Label(MR.strings().delete.localized(), systemImage: "trash")
            }
            .foregroundStyle(.red)
        }
        .padding(.horizontal, 20)
        .padding(.vertical, 12)
        .floatingCapsuleBackground(material: .regularMaterial)
        .padding(.horizontal, 16)
        .padding(.bottom, 20)
    }

    @ViewBuilder
    private var queueContent: some View {
        VStack(spacing: 0) {
            ClientFilterRow(
                clients: clientsViewModel.downloadClientsState.downloadClients,
                transferInfos: viewModel.downloadQueueState.transferInfo,
                selectedIds: viewModel.filterState.clientIds as? [Int64] ?? [],
                onToggle: {
                    if clientsViewModel.downloadClientsState.downloadClients.count > 1 {
                        viewModel.toggleClientIdFilter(id: $0)
                    }
                }
            )
            .padding(.top, 8)
            .padding(.bottom, 4)

            if viewModel.downloadQueueState.queueItems.isEmpty {
                emptyView
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
            } else if horizontalSizeClass == .regular && viewModel.layoutMode == .table {
                ScrollView([.horizontal, .vertical]) {
                    VStack(spacing: 0) {
                        HStack(spacing: 12) {
                            Text(MR.strings().name.localized()).bold().frame(minWidth: 200, alignment: .leading)
                            Text(MR.strings().status.localized()).bold().frame(width: 90, alignment: .leading)
                            Text(MR.strings().progress.localized()).bold().frame(width: 140, alignment: .leading)
                            Text(MR.strings().speeds.localized()).bold().frame(width: 130, alignment: .leading)
                            Text(MR.strings().eta_ratio.localized()).bold().frame(width: 100, alignment: .leading)
                            if clientsViewModel.downloadClientsState.downloadClients.count > 1 {
                                Text(MR.strings().client.localized()).bold().frame(width: 90, alignment: .leading)
                            }
                        }
                        .font(.caption)
                        .foregroundColor(.secondary)
                        .padding(.horizontal, 16)
                        .padding(.vertical, 10)
                        .background(Color(uiColor: .secondarySystemGroupedBackground))

                        Divider()

                        ForEach(viewModel.downloadQueueState.queueItems, id: \.id) { item in
                            HStack(spacing: 12) {
                                VStack(alignment: .leading, spacing: 2) {
                                    Text(item.name).font(.subheadline.bold()).lineLimit(1)
                                    if !item.category.isEmpty {
                                        Text(item.category).font(.caption2).foregroundColor(.secondary)
                                    }
                                }
                                .frame(minWidth: 200, alignment: .leading)

                                Text(item.status.resource.localized())
                                    .font(.caption2.bold())
                                    .padding(.horizontal, 6)
                                    .padding(.vertical, 2)
                                    .background(Color.accentColor.opacity(0.15))
                                    .foregroundColor(.accentColor)
                                    .clipShape(RoundedRectangle(cornerRadius: 4))
                                    .frame(width: 90, alignment: .leading)

                                VStack(alignment: .leading, spacing: 2) {
                                    ProgressView(value: item.progress)
                                    Text("\(Int(item.progress * 100))% • \(item.size.bytesAsFileSizeString())")
                                        .font(.caption2)
                                        .foregroundColor(.secondary)
                                }
                                .frame(width: 140, alignment: .leading)

                                VStack(alignment: .leading, spacing: 2) {
                                    Text("↓ \(item.downloadSpeed.bytesAsFileSizeString())/s").font(.caption2.bold()).foregroundColor(.primary)
                                    Text("↑ \(item.uploadSpeed.bytesAsFileSizeString())/s").font(.caption2).foregroundColor(.secondary)
                                }
                                .frame(width: 130, alignment: .leading)

                                VStack(alignment: .leading, spacing: 2) {
                                    Text(item.eta > 0 ? (item.etaString.isEmpty ? "\(item.eta)s" : item.etaString) : "—").font(.caption2).foregroundColor(.secondary)
                                    if let r = item.ratio?.doubleValue, r > 0 {
                                        Text("\(MR.strings().ratio.localized()): \(String(format: "%.2f", r))").font(.caption2).foregroundColor(.secondary)
                                    }
                                }
                                .frame(width: 100, alignment: .leading)

                                if clientsViewModel.downloadClientsState.downloadClients.count > 1 {
                                    Text(item.client.label).font(.caption2).foregroundColor(.secondary).frame(width: 90, alignment: .leading)
                                }
                            }
                            .padding(.horizontal, 16)
                            .padding(.vertical, 10)
                            .background(detailsItem?.id == item.id ? Color.accentColor.opacity(0.1) : Color.clear)
                            .contentShape(Rectangle())
                            .onTapGesture {
                                detailsItem = item
                            }

                            Divider()
                        }
                    }
                }
            } else {
                List {
                    if viewModel.groupByMode != .none {
                        ForEach(viewModel.groupedQueueItems, id: \.key) { group in
                            Section {
                                ForEach(group.items, id: \.id) { item in
                                    downloadListRow(item)
                                }
                            } header: {
                                HStack {
                                    Text(group.labelResource?.localized() ?? group.label ?? "")
                                        .font(.subheadline.bold())
                                        .foregroundColor(.secondary)
                                    Spacer()
                                    Text("\(group.items.count)")
                                        .font(.caption.bold())
                                        .foregroundColor(.secondary)
                                        .padding(.horizontal, 8)
                                        .padding(.vertical, 2)
                                        .background(Color(uiColor: .secondarySystemGroupedBackground))
                                        .clipShape(Capsule())
                                }
                            }
                        }
                    } else {
                        ForEach(viewModel.downloadQueueState.queueItems, id: \.id) { item in
                            downloadListRow(item)
                        }
                    }
                }
                .listStyle(.plain)
                .padding(.bottom, viewModel.isInSelectionMode ? 100 : 0)
                .refreshable {
                    viewModel.refresh()
                }
            }
        }
        .searchable(
            text: $searchQuery,
            prompt: searchPrompt
        )
        .onChange(of: searchQuery) { _, query in
            viewModel.updateSearchQuery(query)
        }
    }

    @ViewBuilder
    private func downloadListRow(_ item: DownloadItem) -> some View {
        let isSelected = viewModel.selectedItems.contains(item.id)
        HStack {
            if viewModel.isInSelectionMode {
                Image(systemName: isSelected ? "checkmark.circle.fill" : "circle")
                    .foregroundColor(isSelected ? .blue : .secondary)
                    .onTapGesture {
                        viewModel.toggleItemSelection(item.id)
                    }
            }

            if viewModel.layoutMode == .compact {
                VStack(alignment: .leading, spacing: 4) {
                    HStack {
                        Text(item.name)
                            .font(.subheadline.bold())
                            .lineLimit(1)
                        Spacer()
                        Text("\(Int(item.progress * 100))%")
                            .font(.caption.bold())
                            .foregroundColor(.accentColor)
                    }
                    ProgressView(value: item.progress)
                    HStack {
                        Text("\(item.size.bytesAsFileSizeString()) | \(item.downloadSpeed.bytesAsFileSizeString())/s")
                            .font(.caption2)
                            .foregroundColor(.secondary)
                        Spacer()
                        if let sessionUp = item.uploadedSession?.int64Value, sessionUp > 0 {
                            Text("↑ \(sessionUp.bytesAsFileSizeString())")
                                .font(.caption2)
                                .foregroundColor(.orange)
                        }
                    }
                }
                .padding(.vertical, 4)
                .contentShape(Rectangle())
                .onTapGesture {
                    if viewModel.isInSelectionMode {
                        viewModel.toggleItemSelection(item.id)
                    } else {
                        detailsItem = item
                    }
                }
                .onLongPressGesture {
                    viewModel.toggleItemSelection(item.id)
                    viewModel.enterSelectionMode()
                }
            } else {
                DownloadQueueItemView(
                    item: item,
                    showClientInfo: clientsViewModel.downloadClientsState.downloadClients.count > 1
                )
                .onTapGesture {
                    if viewModel.isInSelectionMode {
                        viewModel.toggleItemSelection(item.id)
                    } else {
                        detailsItem = item
                    }
                }
                .onLongPressGesture {
                    viewModel.toggleItemSelection(item.id)
                    viewModel.enterSelectionMode()
                }
            }
        }
        .listRowInsets(EdgeInsets(top: 6, leading: 16, bottom: 6, trailing: 16))
        .listRowSeparator(.hidden)
        .listRowBackground(Color.clear)
        .swipeActions(edge: .leading, allowsFullSwipe: false) {
            if !viewModel.isInSelectionMode {
                Button {
                    if item.status.isPaused {
                        viewModel.resumeDownload(item.id)
                    } else {
                        viewModel.pauseDownload(item.id)
                    }
                } label: {
                    Label(item.status.isPaused ? MR.strings().resume.localized() : MR.strings().pause.localized(), systemImage: item.status.isPaused ? "play.fill" : "pause.fill")
                }
                .tint(.blue)

                if item.client.type.supportsForceStart && !item.status.isForced {
                    Button {
                        viewModel.forceStartDownload(item.id)
                    } label: {
                        Label(MR.strings().force_start.localized(), systemImage: "bolt.fill")
                    }
                    .tint(.orange)
                }
            }
        }
        .swipeActions(edge: .trailing, allowsFullSwipe: false) {
            if !viewModel.isInSelectionMode {
                Button(role: .destructive) {
                    deleteTarget = item
                    deleteId = item.id
                    showDeleteConfirm = true
                } label: {
                    Label(MR.strings().delete.localized(), systemImage: "trash.fill")
                }
            }
        }
    }

    @ViewBuilder
    private var emptyView: some View {
        if let error = viewModel.errorMessage {
            ContentUnavailableView {
                Label(MR.strings().error.localized(), systemImage: "exclamationmark.triangle")
                    .foregroundStyle(.red)
            } description: {
                Text(error)
            }
        } else if viewModel.isRefreshing {
            ProgressView()
                .scaleEffect(1.5)
        } else {
            ContentUnavailableView(
                MR.strings().no_activity.localized(),
                systemImage: "arrow.down.circle"
            )
        }
    }
}

extension Array where Element: Hashable {
    func unique() -> [Element] {
        var seen = Set<Element>()
        return filter { seen.insert($0).inserted }
    }
}

struct NoDownloadClientsView: View {
    @EnvironmentObject private var navigation: NavigationManager

    var body: some View {
        ContentUnavailableView {
            Label(
                MR.strings().no_download_clients.localized(),
                systemImage: "cloud.rainbow.half"
            )
        } actions: {
            Button {
                navigation.go(to: .newDownloadClient)
            } label: {
                Label(MR.strings().add_instance.localized(), systemImage: "plus.circle.fill")
            }
            .buttonStyle(.borderedProminent)
            .padding(.top, 4)
        }
    }
}

struct ClientFilterRow: View {
    let clients: [DownloadClient]
    let transferInfos: [DownloadTransferInfo]
    let selectedIds: [Int64]
    let onToggle: (Int64) -> Void

    var body: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 8) {
                ForEach(clients, id: \.id) { client in
                    ClientFilterChip(
                        client: client,
                        info: transferInfos.first(where: { $0.client.id == client.id }),
                        isSelected: clients.count > 1 && selectedIds.contains(client.id),
                        onClick: {
                            if clients.count > 1 {
                                onToggle(client.id)
                            }
                        }
                    )
                }
            }
            .padding(.horizontal, 16)
        }
    }
}

struct ClientFilterChip: View {
    let client: DownloadClient
    let info: DownloadTransferInfo?
    let isSelected: Bool
    let onClick: () -> Void

    var body: some View {
        Button(action: onClick) {
            HStack(spacing: 6) {
                client.type.icon.toImage(renderingMode: .original)
                    .resizable()
                    .aspectRatio(contentMode: .fit)
                    .frame(width: 16, height: 16)

                VStack(alignment: .leading, spacing: 2) {
                    if client.type.supportsUpload {
                        Text("↓ \((info?.downloadSpeed ?? 0).bytesAsFileSizeString())/s ↑ \((info?.uploadSpeed ?? 0).bytesAsFileSizeString())/s")
                            .font(.subheadline)
                    } else {
                        Text("↓ \((info?.downloadSpeed ?? 0).bytesAsFileSizeString())/s")
                            .font(.subheadline)
                    }

                    if client.type.supportsExternalIp && client.showExternalIpAddress, let externalIp = info?.externalIp, !externalIp.isEmpty {
                        Text(externalIp)
                            .font(.caption)
                            .foregroundColor(isSelected ? .white.opacity(0.8) : .secondary)
                    }
                }
            }
            .padding(.horizontal, 12)
            .padding(.vertical, 6)
            .background(isSelected ? Color.accentColor : Color(.secondarySystemBackground))
            .foregroundColor(isSelected ? .white : .primary)
            .clipShape(Capsule())
            .overlay(
                Capsule()
                    .stroke(Color.primary.opacity(0.1), lineWidth: isSelected ? 0 : 1)
            )
        }
        .buttonStyle(.plain)
    }
}

extension DownloadItem: @retroactive Identifiable {}
