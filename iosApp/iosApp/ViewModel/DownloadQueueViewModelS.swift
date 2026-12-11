import Shared
import SwiftUI

@MainActor
class DownloadQueueViewModelS: ObservableObject {
    private let viewModel: DownloadQueueViewModel

    @Published private(set) var filterState: DownloadQueueFilterState = DownloadQueueFilterState()
    @Published private(set) var sortState: DownloadQueueSortState = DownloadQueueSortState()
    @Published private(set) var downloadQueueState: DownloadQueueBundle = DownloadQueueBundle()
    @Published private(set) var commandState: DownloadClientCommandState = DownloadClientCommandStateInitial()
    @Published private(set) var isCommandLoading: Bool = false
    @Published private(set) var isCommandSuccess: Bool = false
    @Published private(set) var isCommandError: Bool = false
    @Published private(set) var isRefreshing: Bool = true
    @Published private(set) var hasLoaded: Bool = false
    @Published private(set) var errorMessage: String? = nil

    @Published private(set) var isInSelectionMode: Bool = false
    @Published private(set) var selectionCount: Int32 = 0
    @Published private(set) var selectedItems: Set<String> = []
    @Published private(set) var canForceStartSelected: Bool = false
    @Published private(set) var canRecheckSelected: Bool = false
    @Published private(set) var canReannounceSelected: Bool = false
    @Published private(set) var selectedItem: DownloadItem? = nil
    @Published private(set) var layoutMode: DownloadLayoutMode = .standard
    @Published private(set) var groupByMode: DownloadGroupByMode = .none
    @Published private(set) var groupedQueueItems: [DownloadItemGroup] = []
    @Published private(set) var speedHistory: [String: [KotlinPair<KotlinLong, KotlinLong>]] = [:]

    init() {
        self.viewModel = KoinBridge.shared.getDownloadQueueViewModel()
        startObserving()
    }

    private func startObserving() {
        viewModel.filterState.observeAsync(on: self, to: \.filterState)
        viewModel.sortState.observeAsync(on: self, to: \.sortState)
        viewModel.downloadQueueState.observeAsync(on: self, to: \.downloadQueueState)
        viewModel.commandState.observeAsync(on: self) { owner, state in
            owner.commandState = state
            owner.isCommandLoading = state is DownloadClientCommandStateLoading
            owner.isCommandSuccess = state is DownloadClientCommandStateSuccess
            owner.isCommandError = state is DownloadClientCommandStateError
        }
        viewModel.isRefreshing.observeAsync(on: self) { owner, isRefreshing in
            owner.isRefreshing = isRefreshing.boolValue
        }
        viewModel.hasLoaded.observeAsync(on: self) { owner, hasLoaded in
            owner.hasLoaded = hasLoaded.boolValue
        }
        viewModel.errorMessage.observeAsync(on: self, to: \.errorMessage)

        viewModel.selectionState.isInSelectionMode.observeAsync(on: self) { owner, isInSelectionMode in
            owner.isInSelectionMode = isInSelectionMode.boolValue
        }
        viewModel.selectionState.selectionCount.observeAsync(on: self) { owner, count in
            owner.selectionCount = count.int32Value
        }
        viewModel.selectionState.selectedItems.observeAsync(on: self) { owner, items in
            owner.selectedItems = Set(items.compactMap { $0 as? String })
        }
        viewModel.canForceStartSelected.observeAsync(on: self) { owner, canForce in
            owner.canForceStartSelected = canForce.boolValue
        }
        viewModel.canRecheckSelected.observeAsync(on: self) { owner, canRecheck in
            owner.canRecheckSelected = canRecheck.boolValue
        }
        viewModel.canReannounceSelected.observeAsync(on: self) { owner, canReannounce in
            owner.canReannounceSelected = canReannounce.boolValue
        }
        viewModel.selectedItem.observeAsync(on: self, to: \.selectedItem)
        viewModel.layoutMode.observeAsync(on: self, to: \.layoutMode)
        viewModel.groupByMode.observeAsync(on: self, to: \.groupByMode)
        viewModel.groupedQueueItems.observeAsync(on: self) { owner, groups in
            owner.groupedQueueItems = groups
        }
        viewModel.speedHistory.observeAsync(on: self) { owner, map in
            owner.speedHistory = map as? [String: [KotlinPair<KotlinLong, KotlinLong>]] ?? [:]
        }
    }

    func setLayoutMode(_ mode: DownloadLayoutMode) {
        viewModel.setLayoutMode(mode: mode)
    }

    func setGroupByMode(_ mode: DownloadGroupByMode) {
        viewModel.setGroupByMode(mode: mode)
    }
    
    func refresh() {
        viewModel.refresh()
    }

    func pauseDownload(_ id: String) {
        viewModel.pauseDownload(id: id)
    }

    func resumeDownload(_ id: String) {
        viewModel.resumeDownload(id: id)
    }

    func forceStartDownload(_ id: String) {
        viewModel.forceStartDownload(id: id)
    }

    func recheckDownload(_ id: String) {
        viewModel.recheckDownload(id: id)
    }

    func reannounceDownload(_ id: String) {
        viewModel.reannounceDownload(id: id)
    }

    func setQueuePriority(_ id: String, action: DownloadQueueAction) {
        viewModel.setQueuePriority(id: id, action: action)
    }

    func addDownload(
        clientId: Int64,
        urlOrMagnet: String?,
        fileData: Data?,
        fileName: String?,
        category: String?,
        savePath: String?,
        paused: Bool
    ) {
        let kotlinBytes: KotlinByteArray? = fileData.map { data in
            let array = KotlinByteArray(size: Int32(data.count))
            for (index, byte) in data.enumerated() {
                array.set(index: Int32(index), value: Int8(bitPattern: byte))
            }
            return array
        }
        viewModel.addDownload(
            clientId: clientId,
            urlOrMagnet: urlOrMagnet,
            fileBytes: kotlinBytes,
            fileName: fileName,
            category: category,
            savePath: savePath,
            paused: paused
        )
    }

    func deleteDownload(_ id: String, deleteFiles: Bool) {
        viewModel.deleteDownload(id: id, deleteFiles: deleteFiles)
    }

    func resetCommandState() {
        viewModel.resetCommandState()
    }

    func toggleItemSelection(_ id: String) {
        viewModel.toggleItemSelection(id: id)
    }

    func selectAllItems() {
        viewModel.selectAllItems()
    }

    func clearSelection() {
        viewModel.clearSelection()
    }

    func enterSelectionMode() {
        viewModel.enterSelectionMode()
    }

    func exitSelectionMode() {
        viewModel.exitSelectionMode()
    }

    func areAllItemsSelected() -> Bool {
        return viewModel.areAllItemsSelected()
    }

    func pauseSelected() {
        viewModel.pauseSelected()
    }

    func resumeSelected() {
        viewModel.resumeSelected()
    }

    func forceStartSelected() {
        viewModel.forceStartSelected()
    }

    func recheckSelected() {
        viewModel.recheckSelected()
    }

    func reannounceSelected() {
        viewModel.reannounceSelected()
    }

    func setSelectedQueuePriority(action: DownloadQueueAction) {
        viewModel.setSelectedQueuePriority(action: action)
    }

    func deleteSelected(deleteFiles: Bool) {
        viewModel.deleteSelected(deleteFiles: deleteFiles)
    }
    
    func updateSearchQuery(_ query: String) {
        viewModel.updateSearchQuery(query: query)
    }
    
    func toggleClientIdFilter(id: Int64) {
        viewModel.toggleClientIdFilter(id: id)
    }

    func toggleStatusFilter(status: DownloadItemStatus) {
        viewModel.toggleStatusFilter(status: status)
    }

    func toggleTagFilter(tag: String) {
        viewModel.toggleTagFilter(tag: tag)
    }

    func updateActiveOnly(activeOnly: Bool) {
        viewModel.updateActiveOnly(activeOnly: activeOnly)
    }

    func updateCompletedOnly(completedOnly: Bool) {
        viewModel.updateCompletedOnly(completedOnly: completedOnly)
    }

    func updateExcludeTags(exclude: Bool) {
        viewModel.updateExcludeTags(exclude: exclude)
    }

    func updateExcludeStatuses(exclude: Bool) {
        viewModel.updateExcludeStatuses(exclude: exclude)
    }

    func clearFilters() {
        viewModel.clearFilters()
    }
    
    func updateSortBy(_ by: SortBy) {
        viewModel.updateSortBy(sortBy: by)
    }
    
    func updateSortOrder(_ order: Shared.SortOrder) {
        viewModel.updateSortOrder(sortOrder: order)
    }
}
