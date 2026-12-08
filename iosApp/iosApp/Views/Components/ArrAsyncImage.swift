//
//  ArrAsyncImage.swift
//  iosApp
//

import Shared
import SwiftUI

// AsyncImage can't send headers; Arr image routes need the instance API key (mirrors Android's ArrImageLoader).
struct ArrAsyncImage<Content: View>: View {
    private let url: URL?
    private let content: (AsyncImagePhase) -> Content

    init(url: URL?, @ViewBuilder content: @escaping (AsyncImagePhase) -> Content) {
        self.url = url
        self.content = content
    }

    init<I: View, P: View>(
        url: URL?,
        @ViewBuilder content: @escaping (Image) -> I,
        @ViewBuilder placeholder: @escaping () -> P
    ) where Content == _ConditionalContent<I, P> {
        self.init(url: url) { phase in
            if let image = phase.image {
                content(image)
            } else {
                placeholder()
            }
        }
    }

    var body: some View {
        CachedAsyncImage(url: url, authenticated: true, content: content)
    }
}

func arrImageRequest(for url: URL) -> URLRequest {
    var request = URLRequest(url: url)
    request.setValue("image/*", forHTTPHeaderField: "Accept")

    let urlStr = url.absoluteString
    let currentSsid = NetworkUtilsKt.getNetworkUtils().getCurrentWifiSsid()

    // 1. Check Arr Instances (longest base URL match wins)
    let arrRepositories = KoinBridge.shared.getInstanceManager().getAllRepositories()
    var bestInstanceMatch: (instance: Instance, base: String, isLocal: Bool, effectiveBase: String)?
    for repo in arrRepositories {
        let instance = repo.instance
        let isLocal = instance.isUsingLocalNetworkForSsid(currentSsid: currentSsid)
        let effectiveBase = normalizedBaseUrl(instance.getEffectiveBaseUrlForNetwork(isLocalNetwork: isLocal))
        let candidateBases = buildCandidateBases(
            effectiveBase: effectiveBase,
            rawUrl: instance.url,
            localEndpoint: instance.localNetworkEndpoint
        )

        for base in candidateBases where matchesBaseUrl(urlStr, base: base) {
            if bestInstanceMatch == nil || base.count > bestInstanceMatch!.base.count {
                bestInstanceMatch = (instance, base, isLocal, effectiveBase)
            }
        }
    }

    if let match = bestInstanceMatch {
        let instance = match.instance
        var finalUrlStr = urlStr

        if match.base.lowercased() != match.effectiveBase.lowercased(),
           let newUrl = rewriteBaseUrl(urlStr, from: match.base, to: match.effectiveBase) {
            finalUrlStr = newUrl
        }

        // Add custom HTTP headers respecting restrictionType (Always, RemoteOnly, SpecificSsids)
        let activeHeaders = instance.getActiveHeadersForNetwork(isLocalNetwork: match.isLocal, currentSsid: currentSsid)
        for header in activeHeaders {
            let key = header.key.trimmingCharacters(in: .whitespacesAndNewlines)
            let value = header.value.trimmingCharacters(in: .whitespacesAndNewlines)
            if !key.isEmpty && !value.isEmpty {
                request.setValue(value, forHTTPHeaderField: key)
            }
        }

        finalUrlStr = extractBasicAuth(from: finalUrlStr, into: &request)
        if let cleanURL = URL(string: finalUrlStr) {
            request.url = cleanURL
        }

        // Add auth params/headers
        let apiKey = "\(instance.apiKey)"
        if instance.type == .seerr && instance.seerrAuthType != .apiKey {
            let sessionToken = "\(instance.sessionToken)"
            if !sessionToken.isEmpty {
                let existingCookie = request.value(forHTTPHeaderField: "Cookie")
                let cookieVal = "connect.sid=\(sessionToken)"
                request.setValue(
                    existingCookie.map { "\($0); \(cookieVal)" } ?? cookieVal,
                    forHTTPHeaderField: "Cookie"
                )
            }
        } else if !instance.noApiKeyRequired && !apiKey.isEmpty {
            if instance.type == .tracearr {
                request.setValue("Bearer \(apiKey)", forHTTPHeaderField: "Authorization")
            } else if instance.type == .kapowarr || instance.type == .tautulli {
                let param = instance.type == .tautulli ? "apikey" : "api_key"
                let altParam = instance.type == .tautulli ? "api_key" : "apikey"
                if let authenticatedUrl = URL(string: appendQueryParamIfMissing(finalUrlStr, name: param, value: apiKey, altName: altParam)) {
                    request.url = authenticatedUrl
                }
            } else {
                request.setValue(apiKey, forHTTPHeaderField: "X-Api-Key")
                if let authenticatedUrl = URL(string: appendQueryParamIfMissing(finalUrlStr, name: "apikey", value: apiKey)) {
                    request.url = authenticatedUrl
                }
            }
        }
        return request
    }

    // 2. Check Media Server Integrations (Jellyfin, Emby, Plex)
    let mediaServerIntegrations = KoinBridge.shared.getMediaServerManager().getAllIntegrations()
    var bestMediaMatch: (integration: MediaServerIntegration, base: String, isLocal: Bool, effectiveBase: String)?
    for integration in mediaServerIntegrations {
        let isLocal = integration.isUsingLocalNetworkForSsid(currentSsid: currentSsid)
        let effectiveBase = normalizedBaseUrl(integration.getEffectiveBaseUrlForNetwork(isLocalNetwork: isLocal))
        let candidateBases = buildCandidateBases(
            effectiveBase: effectiveBase,
            rawUrl: integration.url,
            localEndpoint: integration.localNetworkEndpoint
        )

        for base in candidateBases where matchesBaseUrl(urlStr, base: base) {
            if bestMediaMatch == nil || base.count > bestMediaMatch!.base.count {
                bestMediaMatch = (integration, base, isLocal, effectiveBase)
            }
        }
    }

    if let match = bestMediaMatch {
        let integration = match.integration
        var finalUrlStr = urlStr

        if match.base.lowercased() != match.effectiveBase.lowercased(),
           let newUrl = rewriteBaseUrl(urlStr, from: match.base, to: match.effectiveBase) {
            finalUrlStr = newUrl
        }

        let activeHeaders = integration.getActiveHeadersForNetwork(isLocalNetwork: match.isLocal, currentSsid: currentSsid)
        for header in activeHeaders {
            let key = header.key.trimmingCharacters(in: .whitespacesAndNewlines)
            let value = header.value.trimmingCharacters(in: .whitespacesAndNewlines)
            if !key.isEmpty && !value.isEmpty {
                request.setValue(value, forHTTPHeaderField: key)
            }
        }

        finalUrlStr = extractBasicAuth(from: finalUrlStr, into: &request)
        if let cleanURL = URL(string: finalUrlStr) {
            request.url = cleanURL
        }

        let token = "\(integration.token)"
        if integration.serverType == .jellyfin || integration.serverType == .emby {
            if !token.isEmpty {
                request.setValue(token, forHTTPHeaderField: "X-Emby-Token")
                request.setValue(token, forHTTPHeaderField: "X-MediaBrowser-Token")
                if let authenticatedUrl = URL(string: appendQueryParamIfMissing(finalUrlStr, name: "api_key", value: token, altName: "apikey")) {
                    request.url = authenticatedUrl
                }
            }
        } else if integration.serverType == .plex {
            if !token.isEmpty {
                request.setValue(token, forHTTPHeaderField: "X-Plex-Token")
                if let authenticatedUrl = URL(string: appendQueryParamIfMissing(finalUrlStr, name: "X-Plex-Token", value: token)) {
                    request.url = authenticatedUrl
                }
            }
        }
        return request
    }

    return request
}

private func normalizedBaseUrl(_ raw: String) -> String {
    raw.trimmingCharacters(in: .whitespacesAndNewlines)
        .trimmingCharacters(in: CharacterSet(charactersIn: "/"))
}

private func buildCandidateBases(effectiveBase: String, rawUrl: String, localEndpoint: String?) -> [String] {
    var bases: [String] = []
    let rawBase = normalizedBaseUrl(rawUrl)
    if !effectiveBase.isEmpty { bases.append(effectiveBase) }
    if !rawBase.isEmpty && !bases.contains(rawBase) { bases.append(rawBase) }
    if let local = localEndpoint.map(normalizedBaseUrl), !local.isEmpty && !bases.contains(local) {
        bases.append(local)
    }
    return bases
}

private func matchesBaseUrl(_ urlStr: String, base: String) -> Bool {
    guard !base.isEmpty, urlStr.lowercased().hasPrefix(base.lowercased()) else { return false }
    let remainingIndex = base.count
    if remainingIndex == urlStr.count { return true }
    let index = urlStr.index(urlStr.startIndex, offsetBy: remainingIndex)
    let char = urlStr[index]
    return char == "/" || char == "?"
}

private func rewriteBaseUrl(_ urlStr: String, from base: String, to targetBase: String) -> String? {
    guard matchesBaseUrl(urlStr, base: base) else { return nil }
    let suffix = String(urlStr.dropFirst(base.count))
    return targetBase + suffix
}

private func extractBasicAuth(from urlStr: String, into request: inout URLRequest) -> String {
    guard var components = URLComponents(string: urlStr),
          let user = components.user, !user.isEmpty,
          let password = components.password, !password.isEmpty else {
        return urlStr
    }
    if let data = "\(user):\(password)".data(using: .utf8) {
        request.setValue("Basic \(data.base64EncodedString())", forHTTPHeaderField: "Authorization")
    }
    components.user = nil
    components.password = nil
    return components.string ?? urlStr
}

private func appendQueryParamIfMissing(_ urlStr: String, name: String, value: String, altName: String? = nil) -> String {
    let lower = urlStr.lowercased()
    if lower.contains("\(name.lowercased())=") { return urlStr }
    if let altName, lower.contains("\(altName.lowercased())=") { return urlStr }
    let separator = urlStr.contains("?") ? "&" : "?"
    return "\(urlStr)\(separator)\(name)=\(value)"
}
