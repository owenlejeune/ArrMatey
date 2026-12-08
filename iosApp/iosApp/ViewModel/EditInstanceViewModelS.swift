//
//  EditInstanceViewModelS.swift
//  iosApp
//
//  Created by Owen LeJeune on 2026-01-20.
//

import Shared
import SwiftUI

@MainActor
class EditInstanceViewModelS: ObservableObject {
    private let viewModel: EditInstanceViewModel

    @Published private(set) var uiState: AddInstanceUiState
    @Published private(set) var instance: Instance? = nil
    @Published var showError: Bool = false

    init(_ id: Int64) {
        self.viewModel = KoinBridge.shared.getEditInstanceViewModel(instanceId: id)
        self.uiState = AddInstanceUiState()
        startObserving()
    }

    private func startObserving() {
        viewModel.uiState.observeAsync(on: self) { owner, state in
            owner.uiState = state
            owner.showError = state.createResult is InsertResultSuccess
        }
        viewModel.instance.observeAsync(on: self, to: \.instance)
    }

    func setApiEndpoint(_ endpoint: String) {
        viewModel.setApiEndpoint(endpoint: endpoint)
    }

    func setApiKey(_ key: String) {
        viewModel.setApiKey(value: key)
    }

    func setNoApiKeyRequired(_ enabled: Bool) {
        viewModel.setNoApiKeyRequired(enabled: enabled)
    }

    func setIsSlowInstance(_ isSlowInstance: Bool) {
        viewModel.setIsSlowInstance(value: isSlowInstance)
    }

    func setCustomTimeout(_ customTimeout: Int64?) {
        viewModel.setCustomTimeout(
            value: customTimeout.map(KotlinLong.init(value:))
        )
    }

    func setInstanceLabel(_ instanceLabel: String) {
        viewModel.setInstanceLabel(value: instanceLabel)
    }

    func updateHeaders(_ headers: [InstanceHeader]) {
        viewModel.updateHeaders(headers: headers)
    }

    func setLocalNetworkEnabled(_ enabled: Bool) {
        viewModel.setLocalNetworkEnabled(enabled: enabled)
    }

    func setLocalNetworkUrl(_ url: String) {
        viewModel.setLocalNetworkUrl(url: url)
    }

    func setLocalNetworkSsids(_ ssids: [String]) {
        viewModel.setLocalNetworkSsids(ssids: ssids)
    }

    func toggleNotificationsEnabled() {
        viewModel.toggleNotificationsEnabled()
    }

    func reset() {
        viewModel.reset()
    }

    func testConnection() {
        viewModel.testConnection()
    }

    func testLocalConnection() {
        viewModel.testLocalConnection()
    }

    func updateInstance() {
        viewModel.updateInstance()
    }

    func delete(_ instance: Instance) {
        viewModel.deleteInstance(instance: instance)
    }

    func setSeerrAuthType(_ type: SeerrAuthType) {
        viewModel.setSeerrAuthType(type: type)
    }

    func loginLocal(email: String, pass: String) {
        viewModel.loginLocal(email: email, pass: pass)
    }

    func loginPlex(token: String) {
        viewModel.loginPlex(token: token)
    }

    func loginJellyfin(username: String, pass: String) {
        viewModel.loginJellyfin(username: username, pass: pass)
    }

    func startJellyfinQuickConnect() {
        viewModel.startJellyfinQuickConnect()
    }

    func cancelJellyfinQuickConnect() {
        viewModel.cancelJellyfinQuickConnect()
    }

    func setPlexToken(token: String) {
        viewModel.setPlexToken(token: token)
    }

    func startPlexSignIn(onOpenUrl: ((String) -> Void)? = nil) {
        viewModel.startPlexSignIn(onOpenUrl: onOpenUrl)
    }

    func cancelPlexSignIn() {
        viewModel.cancelPlexSignIn()
    }

    func clearAuthSession() {
        viewModel.clearAuthSession()
    }

    func setTlsTrustMode(_ mode: TlsTrustMode) {
        viewModel.setTlsTrustMode(mode: mode)
    }

    func setCustomCaCertificate(_ pem: String?) {
        viewModel.setCustomCaCertificate(pem: pem)
    }
}
