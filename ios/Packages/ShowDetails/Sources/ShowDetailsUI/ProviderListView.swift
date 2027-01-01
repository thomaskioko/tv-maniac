//
//  ProviderListView.swift
//  tv-maniac
//
//  Created by Thomas Kioko on 19.12.23.
//  Copyright © 2023 orgName. All rights reserved.
//

import Components
import DesignSystem
import Models
import SwiftUI

public struct ProviderListView: View {
    @Environment(\.appTheme) private var theme

    private let title: String
    private let credit: String
    private let items: [SwiftProviders]
    private let rowTag: String?

    @State private var maxCardWidth: CGFloat = .infinity

    public init(title: String, credit: String, items: [SwiftProviders], rowTag: String? = nil) {
        self.title = title
        self.credit = credit
        self.items = items
        self.rowTag = rowTag
    }

    public var body: some View {
        if !items.isEmpty {
            VStack(alignment: .leading, spacing: theme.spacing.small) {
                ChevronTitle(title: title)
                    .accessibilityAddTraits(.isHeader)

                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(alignment: .top, spacing: theme.spacing.small) {
                        ForEach(items) { item in
                            ProviderCardView(provider: item, maxWidth: maxCardWidth)
                        }
                    }
                    .padding(.horizontal, theme.spacing.medium)
                }
                .onGeometryChange(for: CGFloat.self) { proxy in
                    proxy.size.width
                } action: { width in
                    maxCardWidth = width - 2 * theme.spacing.medium
                }
                .screenTag(rowTag)

                Text(credit)
                    .textStyle(theme.typography.bodySmall)
                    .fontWeight(.regular)
                    .foregroundStyle(theme.colors.onSurface.opacity(ProviderCardView.secondaryTextOpacity))
                    .padding(.horizontal, theme.spacing.medium)
            }
        }
    }
}

#Preview {
    ProviderListView(
        title: "Where to Watch",
        credit: "Streaming data powered by JustWatch",
        items: [
            .init(providerId: 8, logoUrl: nil, name: "Netflix", offerLabel: "Stream"),
            .init(providerId: 300, logoUrl: nil, name: "Pluto TV", offerLabel: "Free or With Ads"),
            .init(providerId: 582, logoUrl: nil, name: "Paramount+ Amazon Channel with Showtime", offerLabel: "Stream"),
        ]
    )
    .appPreview(DarkTheme())
}
