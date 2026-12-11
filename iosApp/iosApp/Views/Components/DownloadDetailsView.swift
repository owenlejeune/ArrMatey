import Shared
import SwiftUI

struct DownloadDetailsView: View {
    let item: DownloadItem
    let speedHistory: [KotlinPair<KotlinLong, KotlinLong>]
    let onClose: (() -> Void)?
    let onPause: (() -> Void)?
    let onResume: (() -> Void)?
    let onForceStart: (() -> Void)?
    let onRecheck: (() -> Void)?
    let onReannounce: (() -> Void)?
    let onQueuePriority: ((DownloadQueueAction) -> Void)?
    let onDelete: (() -> Void)?

    @StateObject private var viewModel: DownloadDetailsViewModelS
    @State private var selectedTab: DownloadDetailsTab = .overview

    init(
        item: DownloadItem,
        speedHistory: [KotlinPair<KotlinLong, KotlinLong>] = [],
        onClose: (() -> Void)? = nil,
        onPause: (() -> Void)? = nil,
        onResume: (() -> Void)? = nil,
        onForceStart: (() -> Void)? = nil,
        onRecheck: (() -> Void)? = nil,
        onReannounce: (() -> Void)? = nil,
        onQueuePriority: ((DownloadQueueAction) -> Void)? = nil,
        onDelete: (() -> Void)? = nil
    ) {
        self.item = item
        self.speedHistory = speedHistory
        self.onClose = onClose
        self.onPause = onPause
        self.onResume = onResume
        self.onForceStart = onForceStart
        self.onRecheck = onRecheck
        self.onReannounce = onReannounce
        self.onQueuePriority = onQueuePriority
        self.onDelete = onDelete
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

                if onPause != nil || onResume != nil || onForceStart != nil || onRecheck != nil || onReannounce != nil || onQueuePriority != nil || onDelete != nil {
                    Menu {
                        Section {
                            if item.status.isPaused, let onResume = onResume {
                                Button(action: onResume) {
                                    Label(MR.strings().resume.localized(), systemImage: "play.fill")
                                }
                            } else if !item.status.isPaused, let onPause = onPause {
                                Button(action: onPause) {
                                    Label(MR.strings().pause.localized(), systemImage: "pause.fill")
                                }
                            }

                            if item.client.type.supportsForceStart && !item.status.isForced, let onForceStart = onForceStart {
                                Button(action: onForceStart) {
                                    Label(MR.strings().force_start.localized(), systemImage: "bolt.fill")
                                }
                            }

                            if item.client.type.supportsRecheck, let onRecheck = onRecheck {
                                Button(action: onRecheck) {
                                    Label(MR.strings().recheck.localized(), systemImage: "arrow.triangle.2.circlepath")
                                }
                            }

                            if item.client.type.supportsReannounce, let onReannounce = onReannounce {
                                Button(action: onReannounce) {
                                    Label(MR.strings().reannounce.localized(), systemImage: "antenna.radiowaves.left.and.right")
                                }
                            }
                        }

                        if item.client.type.supportsQueuePriority, let onQueuePriority = onQueuePriority {
                            Menu {
                                ForEach(DownloadQueueAction.allCases, id: \.self) { action in
                                    Button {
                                        onQueuePriority(action)
                                    } label: {
                                        Text(action.resource.localized())
                                    }
                                }
                            } label: {
                                Label(MR.strings().queue_priority.localized(), systemImage: "list.number")
                            }
                        }

                        if let onDelete = onDelete {
                            Section {
                                Button(role: .destructive, action: onDelete) {
                                    Label(MR.strings().delete.localized(), systemImage: "trash")
                                }
                            }
                        }
                    } label: {
                        Image(systemName: "ellipsis.circle")
                            .font(.title3)
                    }
                    .accessibilityLabel(MR.strings().more_options.localized())
                }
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

                if speedHistory.count >= 2 {
                    SpeedSparklineView(
                        speedHistory: speedHistory,
                        supportsUpload: item.client.type.supportsUpload
                    )
                    .padding(.top, 4)

                    HStack(spacing: 12) {
                        Text("↓ \(item.downloadSpeed.bytesAsFileSizeString())/s")
                            .font(.caption)
                            .foregroundColor(.accentColor)
                        if item.client.type.supportsUpload {
                            Text("↑ \(item.uploadSpeed.bytesAsFileSizeString())/s")
                                .font(.caption)
                                .foregroundColor(.orange)
                        }
                    }
                }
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

private struct SpeedSparklineView: View {
    let speedHistory: [KotlinPair<KotlinLong, KotlinLong>]
    let supportsUpload: Bool

    var body: some View {
        Canvas { context, size in
            let dlValues = speedHistory.map { Double($0.first?.int64Value ?? 0) }
            let ulValues = speedHistory.map { Double($0.second?.int64Value ?? 0) }
            let maxVal = max(dlValues.max() ?? 0, supportsUpload ? (ulValues.max() ?? 0) : 0, 1.0)

            let buildPath: ([Double]) -> Path? = { values in
                guard values.count >= 2 else { return nil }
                var path = Path()
                let stepX = size.width / CGFloat(values.count - 1)
                for (index, value) in values.enumerated() {
                    let x = CGFloat(index) * stepX
                    let y = size.height - (CGFloat(value / maxVal) * (size.height - 4) + 2)
                    if index == 0 {
                        path.move(to: CGPoint(x: x, y: y))
                    } else {
                        path.addLine(to: CGPoint(x: x, y: y))
                    }
                }
                return path
            }

            if supportsUpload, let ulPath = buildPath(ulValues) {
                context.stroke(ulPath, with: .color(.orange), lineWidth: 2)
            }
            if let dlPath = buildPath(dlValues) {
                context.stroke(dlPath, with: .color(.accentColor), lineWidth: 2)
            }
        }
        .frame(height: 44)
    }
}
