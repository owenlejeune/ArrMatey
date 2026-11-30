import Shared
import SwiftUI

struct DownloadDetailsView: View {
    let item: DownloadItem
    let speedHistory: [Pair<KotlinLong, KotlinLong>]
    let onClose: (() -> Void)?

    @State private var selectedTab: DownloadDetailsTab = .overview

    var body: some View {
        VStack(spacing: 16) {
            HStack {
                if let onClose = onClose {
                    Button(action: onClose) {
                        Image(systemName: "xmark")
                            .font(.headline)
                            .foregroundColor(.secondary)
                    }
                }

                Text(item.name)
                    .font(.title3.bold())
                    .lineLimit(2)

                Spacer()
            }
            .padding(.horizontal, 16)
            .padding(.top, 16)

            Picker("Tab", selection: $selectedTab) {
                ForEach(DownloadDetailsTab.allCases, id: \.self) { tab in
                    Text(tab.resource.localized()).tag(tab)
                }
            }
            .pickerStyle(.segmented)
            .padding(.horizontal, 16)

            ScrollView {
                VStack(spacing: 16) {
                    switch selectedTab {
                    case .overview:
                        overviewContent
                    case .files:
                        filesContent
                    case .trackers:
                        trackersContent
                    case .peers:
                        peersContent
                    case .httpSources:
                        overviewContent
                    default:
                        overviewContent
                    }
                }
                .padding(16)
            }
        }
    }

    @ViewBuilder
    private var overviewContent: some View {
        VStack(alignment: .leading, spacing: 16) {
            VStack(alignment: .leading, spacing: 8) {
                if !item.category.isEmpty {
                    Text(item.category)
                        .font(.caption.bold())
                        .padding(.horizontal, 8)
                        .padding(.vertical, 4)
                        .background(Color.accentColor.opacity(0.15))
                        .foregroundColor(.accentColor)
                        .clipShape(RoundedRectangle(cornerRadius: 4))
                }

                Text("\(item.downloaded.bytesAsFileSizeString()) / \(item.size.bytesAsFileSizeString()) • \(Int(item.progress * 100))%")
                    .font(.subheadline)
                    .foregroundColor(.secondary)

                ProgressView(value: item.progress)

                Text(item.status.resource.localized())
                    .font(.subheadline.bold())
                    .foregroundColor(.accentColor)
            }
            .padding(16)
            .background(Color(uiColor: .secondarySystemGroupedBackground))
            .clipShape(RoundedRectangle(cornerRadius: 12))

            VStack(alignment: .leading, spacing: 12) {
                Text(MR.strings().information.localized())
                    .font(.headline)

                HStack {
                    Text(MR.strings().size.localized())
                    Spacer()
                    Text(item.size.bytesAsFileSizeString())
                }
                Divider()

                HStack {
                    Text(MR.strings().status.localized())
                    Spacer()
                    Text(item.status.resource.localized())
                }
                Divider()

                if let sessionUp = item.uploadedSession?.int64Value {
                    HStack {
                        Text(MR.strings().session_uploaded.localized())
                        Spacer()
                        Text(sessionUp.bytesAsFileSizeString())
                    }
                }
            }
            .padding(16)
            .background(Color(uiColor: .secondarySystemGroupedBackground))
            .clipShape(RoundedRectangle(cornerRadius: 12))
        }
    }

    @ViewBuilder
    private var filesContent: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text(MR.strings().files.localized())
                .font(.headline)
        }
    }

    @ViewBuilder
    private var trackersContent: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text(MR.strings().trackers.localized())
                .font(.headline)
        }
    }

    @ViewBuilder
    private var peersContent: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text(MR.strings().peers.localized())
                .font(.headline)
        }
    }
}
