import Shared
import SwiftUI

@MainActor
class DownloadDetailsViewModelS: ObservableObject {
    private let viewModel: DownloadDetailsViewModel

    @Published private(set) var uiState: DownloadDetailsUiState

    init(item: DownloadItem) {
        let vm = KoinBridge.shared.getDownloadDetailsViewModel(item: item)
        self.viewModel = vm
        self.uiState = vm.uiState.value
        startObserving()
    }

    private func startObserving() {
        viewModel.uiState.observeAsync(on: self, to: \.uiState)
    }

    func selectTab(_ tab: DownloadDetailsTab) {
        viewModel.selectTab(tab: tab)
    }

    func loadDetails() {
        viewModel.loadDetails()
    }
}
