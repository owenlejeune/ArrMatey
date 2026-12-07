//
//  CustomWebpageViewerViewModelS.swift
//  iosApp
//
//  Created by Owen LeJeune on 2026-03-23.
//

import Shared
import SwiftUI

@MainActor
class CustomWebpageViewerViewModelS: ObservableObject {
    private let viewModel: CustomWebpageViewerViewModel
    private let preferencesStore: PreferencesStore = KoinBridge.shared.getPreferencesStore()

    @Published private(set) var webpage: CustomWebpage? = nil
    @Published private(set) var trustUserCertificates: Bool = false

    init(webpageId: Int64) {
        self.viewModel = KoinBridge.shared.getCustomWebpageViewerViewModel(webpageId: webpageId)
        startObserving()
    }

    private func startObserving() {
        viewModel.webpage.observeAsync(on: self, to: \.webpage)
        preferencesStore.trustUserCertificates.observeAsync(on: self) { owner, trust in
            owner.trustUserCertificates = trust.boolValue
        }
    }

    func updateUrl(newUrl: String) {
        viewModel.updateUrl(newUrl: newUrl)
    }
}
