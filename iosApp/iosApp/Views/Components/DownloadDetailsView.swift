import Shared
import SwiftUI

struct DownloadDetailsView: View {
    let item: DownloadItem
    let speedHistory: [Pair<KotlinLong, KotlinLong>]
    let onClose: (() -> Void)?

    @StateObject private var viewModel: DownloadDetailsViewModelS
    @State private var selectedTab: DownloadDetailsTab = .overview

    init(
        item: DownloadItem,
        speedHistory: [Pair<KotlinLong, KotlinLong>] = [],
        onClose: (() -> Void)? = nil
    ) {
        self.item = item
        self.speedHistory = speedHistory
        self.onClose = onClose
        _viewModel = StateObject(wrappedValue: DownloadDetailsViewModelS(item: item))
    }

    private var successState: DownloadDetailsUiStateSuccess? {
        viewModel.uiState as? DownloadDetailsUiStateSuccess
    }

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

            Picker(MR.strings().tab.localized(), selection: $selectedTab) {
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
        let details = successState?.details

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

                infoRow(title: MR.strings().size.localized(), value: item.size.bytesAsFileSizeString())
                Divider()
                infoRow(title: MR.strings().status.localized(), value: item.status.resource.localized())

                if let details = details {
                    if let savePath = details.savePath, !savePath.isEmpty {
                        Divider()
                        infoRow(title: MR.strings().save_path.localized(), value: savePath)
                    }
                    if let pieces = details.pieces, !pieces.isEmpty {
                        Divider()
                        infoRow(title: MR.strings().pieces.localized(), value: pieces)
                    }
                    if let createdBy = details.createdBy, !createdBy.isEmpty {
                        Divider()
                        infoRow(title: MR.strings().created_by.localized(), value: createdBy)
                    }
                }

                if let sessionUp = item.uploadedSession?.int64Value {
                    Divider()
                    infoRow(title: MR.strings().session_uploaded.localized(), value: sessionUp.bytesAsFileSizeString())
                }

                if let sessionDl = item.downloadedSession?.int64Value {
                    Divider()
                    infoRow(title: MR.strings().session_downloaded.localized(), value: sessionDl.bytesAsFileSizeString())
                }
            }
            .padding(16)
            .background(Color(uiColor: .secondarySystemGroupedBackground))
            .clipShape(RoundedRectangle(cornerRadius: 12))
        }
    }

    @ViewBuilder
    private func infoRow(title: String, value: String) -> some View {
        HStack {
            Text(title)
                .foregroundColor(.secondary)
            Spacer()
            Text(value)
                .bold()
                .multilineTextAlignment(.trailing)
        }
    }

    @ViewBuilder
    private var filesContent: some View {
        let files = successState?.files ?? []

        VStack(alignment: .leading, spacing: 12) {
            Text(MR.strings().files.localized())
                .font(.headline)

            if files.isEmpty {
                Text(MR.strings().no_files.localized())
                    .foregroundColor(.secondary)
                    .font(.subheadline)
                    .padding(.vertical, 8)
            } else {
                ForEach(files, id: \.id) { file in
                    VStack(alignment: .leading, spacing: 6) {
                        HStack {
                            Image(systemName: "doc.fill")
                                .foregroundColor(.secondary)
                            Text(file.name)
                                .font(.subheadline.bold())
                                .lineLimit(1)
                            Spacer()
                            Text("\(Int(file.progress * 100))%")
                                .font(.caption)
                                .foregroundColor(.secondary)
                        }
                        ProgressView(value: file.progress)
                        HStack {
                            Text("\(file.downloaded.bytesAsFileSizeString()) / \(file.size.bytesAsFileSizeString())")
                                .font(.caption)
                                .foregroundColor(.secondary)
                            Spacer()
                        }
                    }
                    .padding(12)
                    .background(Color(uiColor: .secondarySystemGroupedBackground))
                    .clipShape(RoundedRectangle(cornerRadius: 8))
                }
            }
        }
    }

    @ViewBuilder
    private var trackersContent: some View {
        let trackers = successState?.trackers ?? []

        VStack(alignment: .leading, spacing: 12) {
            Text(MR.strings().trackers.localized())
                .font(.headline)

            if trackers.isEmpty {
                Text(MR.strings().no_trackers.localized())
                    .foregroundColor(.secondary)
                    .font(.subheadline)
                    .padding(.vertical, 8)
            } else {
                ForEach(trackers, id: \.url) { tracker in
                    VStack(alignment: .leading, spacing: 8) {
                        Text(tracker.url)
                            .font(.subheadline.bold())
                            .lineLimit(1)
                        Divider()
                        HStack {
                            VStack {
                                Text("\(tracker.peers)").font(.subheadline.bold())
                                Text(MR.strings().peers.localized()).font(.caption2).foregroundColor(.secondary)
                            }
                            Spacer()
                            VStack {
                                Text("\(tracker.seeds)").font(.subheadline.bold())
                                Text(MR.strings().seeds.localized()).font(.caption2).foregroundColor(.secondary)
                            }
                            Spacer()
                            VStack {
                                Text("\(tracker.leeches)").font(.subheadline.bold())
                                Text(MR.strings().leeches.localized()).font(.caption2).foregroundColor(.secondary)
                            }
                            Spacer()
                            VStack {
                                Text("\(tracker.downloaded)").font(.subheadline.bold())
                                Text(MR.strings().downloaded.localized()).font(.caption2).foregroundColor(.secondary)
                            }
                        }
                    }
                    .padding(12)
                    .background(Color(uiColor: .secondarySystemGroupedBackground))
                    .clipShape(RoundedRectangle(cornerRadius: 8))
                }
            }
        }
    }

    @ViewBuilder
    private var peersContent: some View {
        let peers = successState?.peers ?? []

        VStack(alignment: .leading, spacing: 12) {
            Text(MR.strings().peers.localized())
                .font(.headline)

            if peers.isEmpty {
                Text(MR.strings().no_active_peers.localized())
                    .foregroundColor(.secondary)
                    .font(.subheadline)
                    .padding(.vertical, 8)
            } else {
                ForEach(peers, id: \.ip) { peer in
                    VStack(alignment: .leading, spacing: 6) {
                        HStack {
                            Text("\(peer.ip):\(peer.port)")
                                .font(.subheadline.bold())
                            Spacer()
                            Text(peer.client.isEmpty ? peer.country : peer.client)
                                .font(.caption)
                                .foregroundColor(.secondary)
                        }
                        Text("↓ \(peer.downloadSpeed.bytesAsFileSizeString())/s  ↑ \(peer.uploadSpeed.bytesAsFileSizeString())/s  •  \(Int(peer.progress * 100))%")
                            .font(.caption)
                            .foregroundColor(.accentColor)
                    }
                    .padding(12)
                    .background(Color(uiColor: .secondarySystemGroupedBackground))
                    .clipShape(RoundedRectangle(cornerRadius: 8))
                }
            }
        }
    }
}
