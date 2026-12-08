//
//  CertificateDetailsView.swift
//  iosApp
//

import Shared
import SwiftUI

struct CertificateDetailsView: View {
    let pem: String

    private var certificates: [CertificateInfo] {
        CertificateInfo.companion.parsePem(pem: pem)
    }

    var body: some View {
        let certs = certificates
        if certs.isEmpty {
            HStack(spacing: 8) {
                Image(systemName: "exclamationmark.triangle.fill")
                    .foregroundColor(.red)
                Text(MR.strings().cert_invalid_format.localized())
                    .font(.caption)
                    .foregroundColor(.red)
            }
            .padding(.top, 4)
        } else {
            VStack(alignment: .leading, spacing: 8) {
                HStack {
                    Image(systemName: "checkmark.shield.fill")
                        .foregroundColor(.accentColor)
                    Text(MR.strings().cert_details.localized())
                        .font(.subheadline)
                        .fontWeight(.semibold)
                    Spacer()
                    if certs.count > 1 {
                        Text(MR.strings().cert_chain_count.formatted(args: [Int32(certs.count)]))
                            .font(.caption2)
                            .foregroundStyle(.secondary)
                    }
                }

                ForEach(Array(certs.enumerated()), id: \.offset) { index, cert in
                    if index > 0 {
                        Divider()
                    }
                    VStack(alignment: .leading, spacing: 4) {
                        if let cn = cert.commonName, !cn.isEmpty {
                            HStack(spacing: 6) {
                                Text("\(MR.strings().cert_common_name.localized()): \(cn)")
                                    .font(.caption)
                                    .fontWeight(.medium)
                                if cert.isCa {
                                    Text(MR.strings().cert_ca_badge.localized())
                                        .font(.caption2)
                                        .fontWeight(.semibold)
                                        .padding(.horizontal, 5)
                                        .padding(.vertical, 1)
                                        .background(Color.secondary.opacity(0.2))
                                        .cornerRadius(4)
                                }
                            }
                        }

                        if !cert.subjectAlternativeNames.isEmpty {
                            Text("\(MR.strings().cert_domains_ips.localized()): \(cert.subjectAlternativeNames.joined(separator: ", "))")
                                .font(.system(.caption, design: .monospaced))
                                .foregroundColor(.accentColor)
                        }

                        if let issuer = cert.issuer, !issuer.isEmpty {
                            Text("\(MR.strings().cert_issuer.localized()): \(issuer)")
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        }

                        if let notAfter = cert.notAfter, !notAfter.isEmpty {
                            Text("\(MR.strings().cert_valid_until.localized()): \(notAfter)")
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        }
                    }
                }
            }
            .padding(10)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(Color(.secondarySystemBackground))
            .cornerRadius(8)
        }
    }
}
