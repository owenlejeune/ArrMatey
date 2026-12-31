//
//  SeerrCreditsSection.swift
//  iosApp
//
//  Created by Owen LeJeune on 2026-03-01.
//

import SwiftUI
import Shared

struct CastMemberView: View {
    let member: CastMember
    var isClickable: Bool = true
    let onPersonClick: (Int64) -> Void

    var body: some View {
        Group {
            if isClickable {
                Button {
                    onPersonClick(member.id)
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
            if let profilePath = member.fullProfilePath,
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

            Text(member.name)
                .font(.caption)
                .lineLimit(2, reservesSpace: true)

            Text(member.character)
                .font(.caption2)
                .foregroundColor(.secondary)
                .lineLimit(2, reservesSpace: true)
        }
        .frame(width: 80)
    }
}

struct CrewMemberView: View {
    let member: CrewMember
    var isClickable: Bool = true
    let onPersonClick: (Int64) -> Void

    var body: some View {
        Group {
            if isClickable {
                Button {
                    onPersonClick(member.id)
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
            if let profilePath = member.fullProfilePath,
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

            Text(member.name)
                .font(.caption)
                .lineLimit(2, reservesSpace: true)

            Text(member.job)
                .font(.caption2)
                .foregroundColor(.secondary)
                .lineLimit(2, reservesSpace: true)
        }
        .frame(width: 80)
    }
}
