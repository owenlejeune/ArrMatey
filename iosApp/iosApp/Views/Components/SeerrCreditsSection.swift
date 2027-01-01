//
//  SeerrCreditsSection.swift
//  iosApp
//
//  Created by Owen LeJeune on 2026-03-01.
//

import SwiftUI
import Shared

struct SeerrCreditsSection: View {
    let credits: Credits
    var isPersonDetailsAvailable: Bool = true
    let onPersonClick: (Int64) -> Void

    var body: some View {
        let cast = credits.groupedCast
        let crew = credits.groupedCrew

        VStack(alignment: .leading, spacing: 12) {
            if !cast.isEmpty {
                creditsRow(title: MR.strings().cast.localized()) {
                    ForEach(cast, id: \.name) { member in
                        CastMemberView(
                            member: member,
                            isClickable: isPersonDetailsAvailable && member.id > 0,
                            onPersonClick: onPersonClick
                        )
                    }
                }
            }

            if !crew.isEmpty {
                creditsRow(title: MR.strings().crew.localized()) {
                    ForEach(crew, id: \.name) { member in
                        CrewMemberView(
                            member: member,
                            isClickable: isPersonDetailsAvailable && member.id > 0,
                            onPersonClick: onPersonClick
                        )
                    }
                }
            }
        }
    }

    @ViewBuilder
    private func creditsRow<Content: View>(
        title: String,
        @ViewBuilder content: () -> Content
    ) -> some View {
        Text(title)
            .font(.title3.bold())

        ScrollView(.horizontal, showsIndicators: false) {
            LazyHStack(spacing: 12) {
                content()
            }
            .padding(.horizontal, 20)
        }
        .padding(.horizontal, -20)
    }
}

struct CastMemberView: View {
    let member: CastMember
    var isClickable: Bool = true
    let onPersonClick: (Int64) -> Void

    var body: some View {
        CreditMemberView(
            id: member.id,
            profilePath: member.fullProfilePath,
            name: member.name,
            role: member.character,
            isClickable: isClickable,
            onPersonClick: onPersonClick
        )
    }
}

struct CrewMemberView: View {
    let member: CrewMember
    var isClickable: Bool = true
    let onPersonClick: (Int64) -> Void

    var body: some View {
        CreditMemberView(
            id: member.id,
            profilePath: member.fullProfilePath,
            name: member.name,
            role: member.job,
            isClickable: isClickable,
            onPersonClick: onPersonClick
        )
    }
}

private struct CreditMemberView: View {
    let id: Int64
    let profilePath: String?
    let name: String
    let role: String
    let isClickable: Bool
    let onPersonClick: (Int64) -> Void

    var body: some View {
        Group {
            if isClickable {
                Button {
                    onPersonClick(id)
                } label: {
                    content
                }
                .buttonStyle(.plain)
            } else {
                content
            }
        }
    }

    private var content: some View {
        VStack(spacing: 4) {
            if let profilePath = profilePath,
               let url = URL(string: profilePath) {
                CachedAsyncImage(url: url) { image in
                    image
                        .resizable()
                        .aspectRatio(contentMode: .fill)
                } placeholder: {
                    Color(.systemGray4)
                }
                .frame(width: 80, height: 80)
                .clipShape(Circle())
            } else {
                Circle()
                    .fill(Color(.systemGray4))
                    .frame(width: 80, height: 80)
                    .overlay {
                        Image(systemName: "person.fill")
                            .foregroundColor(.gray)
                    }
            }

            Text(name)
                .font(.caption)
                .lineLimit(2, reservesSpace: true)

            Text(role)
                .font(.caption2)
                .foregroundColor(.secondary)
                .lineLimit(2, reservesSpace: true)
        }
        .frame(width: 80)
    }
}
