//
//  AddInstanceViewModelS.swift
//  iosApp
//
//  Created by Owen LeJeune on 2026-01-19.
//

import Shared
import SwiftUI

@MainActor
class AddInstanceViewModelS: ObservableObject {
    private let viewModel: AddInstanceViewModel

    @Published private(set) var uiState: AddInstanceUiState
    @Published var showError: Bool = false
    @Published var createWasSuccessful: Bool = false

    init() {
        self.viewModel = KoinBridge.shared.getAddInstanceViewModel()
        self.uiState = AddInstanceUiState()
        startObserving()
    }

    private func startObserving() {
        viewModel.uiState.observeAsync(on: self) { owner, state in
            owner.uiState = state
            owner.showError = state.createResult is InsertResultError
            owner.createWasSuccessful = state.createResult is InsertResultSuccess
        }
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
        viewModel.setCustomTimeout(value: customTimeout?.asKotlinLong)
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
        viewModel.setLocalNetworkSsid(ssids: ssids)
    }

    func toggleNotificationsEnabled() {
        viewModel.toggleNotificationsEnabled()
    }

    func reset() {
        viewModel.reset()
    }

    func dismissInfoCard(_ type: InstanceType) {
        viewModel.dismissInfoCard(instanceType: type)
    }

    func testConnection(_ type: InstanceType) {
        viewModel.testConnection(type: type)
    }

    func testLocalConnection(_ type: InstanceType) {
        viewModel.testLocalConnection(type: type)
    }

    func createInstance(_ type: InstanceType) {
        viewModel.createInstance(type: type)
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
