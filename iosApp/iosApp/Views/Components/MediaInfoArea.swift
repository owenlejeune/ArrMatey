//
//  MediaInfoArea.swift
//  iosApp
//
//  Created by Owen LeJeune on 2025-12-15.
//

import SwiftUI
import Shared

struct MediaInfoArea: View {
    let arrItems: [InfoItem]
    let seerrItems: [InfoItem]
    let watchProviders: [TmdbWatchProviderItem]
    let keywords: [Keyword]
    let arrInstance: Instance?
    let seerrInstance: Instance?
    let showTmdbFooter: Bool

    init(
        arrItems: [InfoItem] = [],
        seerrItems: [InfoItem] = [],
        watchProviders: [TmdbWatchProviderItem] = [],
        keywords: [Keyword] = [],
        arrInstance: Instance? = nil,
        seerrInstance: Instance? = nil,
        showTmdbFooter: Bool = false
    ) {
        self.arrItems = arrItems
        self.seerrItems = seerrItems
        self.watchProviders = watchProviders
        self.keywords = keywords
        self.arrInstance = arrInstance
        self.seerrInstance = seerrInstance
        self.showTmdbFooter = showTmdbFooter
    }

    init(infoItems: [InfoItem]) {
        self.arrItems = infoItems
        self.seerrItems = []
        self.watchProviders = []
        self.keywords = []
        self.arrInstance = nil
        self.seerrInstance = nil
        self.showTmdbFooter = false
    }

    private var showFooters: Bool {
        !arrItems.isEmpty && (!seerrItems.isEmpty || !watchProviders.isEmpty || !keywords.isEmpty)
    }

    var body: some View {
        if !arrItems.isEmpty || !seerrItems.isEmpty || !watchProviders.isEmpty || !keywords.isEmpty {
            VStack(alignment: .leading, spacing: 12) {
                Text(MR.strings().information.localized())
                    .font(.title3.bold())

                if !arrItems.isEmpty {
                    infoCard(items: arrItems, watchProviders: [], keywords: [], instance: showFooters ? arrInstance : nil, isTmdbFooter: false)
                }

                if !seerrItems.isEmpty || !watchProviders.isEmpty || !keywords.isEmpty {
                    infoCard(
                        items: seerrItems,
                        watchProviders: watchProviders,
                        keywords: keywords,
                        instance: showFooters ? seerrInstance : nil,
                        isTmdbFooter: showFooters && seerrInstance == nil && showTmdbFooter
                    )
                }
            }
        }
    }

    @ViewBuilder
    private func infoCard(items: [InfoItem], watchProviders: [TmdbWatchProviderItem], keywords: [Keyword], instance: Instance?, isTmdbFooter: Bool) -> some View {
        VStack(alignment: .leading, spacing: 0) {
            ForEach(items) { info in
                Button(action: {
                    info.onClick?()
                }) {
                    HStack(alignment: .center) {
                        Text(info.label)
                            .font(.system(size: 14))
                            .foregroundColor(.primary)
                        Spacer(minLength: 2.0)
                        Text(info.value)
                            .font(.system(size: 14))
                            .foregroundColor(.themePrimary)
                            .lineLimit(2)
                            .truncationMode(.tail)
                            .multilineTextAlignment(.trailing)
                            .frame(maxWidth: .infinity, alignment: .trailing)
                    }
                    .padding(.vertical, 12)
                    .contentShape(Rectangle())
                }
                .disabled(info.onClick == nil)

                if info != items.last || !watchProviders.isEmpty || !keywords.isEmpty || instance != nil || isTmdbFooter {
                    Divider()
                }
            }

            if !watchProviders.isEmpty {
                VStack(alignment: .leading, spacing: 8) {
                    Text(MR.strings().where_to_watch.localized())
                        .font(.system(size: 14))
                        .foregroundColor(.primary)

                    FlowLayout(spacing: 10) {
                        ForEach(watchProviders.prefix(8), id: \.providerId) { provider in
                            if let url = URL(string: provider.fullLogoPath) {
                                CachedAsyncImage(url: url) { phase in
                                    if case .success(let image) = phase {
                                        image
                                            .resizable()
                                            .aspectRatio(contentMode: .fill)
                                    } else {
                                        Color.secondary.opacity(0.2)
                                    }
                                }
                                .frame(width: 36, height: 36)
                                .clipShape(RoundedRectangle(cornerRadius: 8))
                            }
                        }
                    }
                }
                .padding(.vertical, 12)

                if !keywords.isEmpty || instance != nil || isTmdbFooter {
                    Divider()
                }
            }

            if !keywords.isEmpty {
                VStack(alignment: .leading, spacing: 8) {
                    Text(MR.strings().tags.localized())
                        .font(.system(size: 14))
                        .foregroundColor(.primary)

                    FlowLayout(spacing: 6) {
                        ForEach(keywords, id: \.id) { keyword in
                            Text(keyword.name)
                                .font(.system(size: 12, weight: .semibold))
                                .foregroundColor(.primary)
                                .padding(.horizontal, 10)
                                .padding(.vertical, 5)
                                .background(Color.accentColor.opacity(0.18))
                                .cornerRadius(8)
                        }
                    }
                }
                .padding(.vertical, 12)

                if instance != nil || isTmdbFooter {
                    Divider()
                }
            }

            if let instance = instance {
                HStack(spacing: 12) {
                    instance.type.icon.toImage(renderingMode: .original)
                        .frame(width: 8, height: 8)
                    Text(instance.label)
                        .font(.system(size: 12, weight: .medium))
                        .foregroundColor(.secondary)
                    Spacer()
                }
                .padding(.top, 12)
                .padding(.bottom, 12)
            } else if isTmdbFooter {
                HStack(spacing: 12) {
                    MR.images().tmdb_primary_short.toImage(renderingMode: .original)
                        .resizable()
                        .aspectRatio(contentMode: .fit)
                        .frame(height: 12)
                    Text("TMDB")
                        .font(.system(size: 12, weight: .medium))
                        .foregroundColor(.secondary)
                    Spacer()
                }
                .padding(.top, 12)
                .padding(.bottom, 12)
            }
        }
        .padding(.horizontal, 18)
        .background(Color(.secondarySystemBackground))
        .cornerRadius(12)
    }
}
