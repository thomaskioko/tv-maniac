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
    private let subtitle: String
    private let items: [SwiftProviders]

    public init(title: String, subtitle: String, items: [SwiftProviders]) {
        self.title = title
        self.subtitle = subtitle
        self.items = items
    }

    public var body: some View {
        if !items.isEmpty {
            ChevronTitle(
                title: title,
                subtitle: subtitle
            )

            ScrollView(.horizontal, showsIndicators: false) {
                HStack {
                    ForEach(items, id: \.providerId) { item in
                        ProviderItemView(logoUrl: item.logoUrl)
                    }
                }
                .padding([.trailing, .leading], theme.spacing.medium)
                .padding(.bottom, theme.spacing.xxSmall)
            }
        }
    }
}

#Preview {
    ProviderListView(
        title: "Where To Watch",
        subtitle: "Provided by JustWatch",
        items: [
            .init(
                providerId: 123,
                logoUrl: "https://image.tmdb.org/t/p/w780/https://image.tmdb.org/t/p/w780/4KAy34EHvRM25Ih8wb82AuGU7zJ.png"
            ),
            .init(
                providerId: 1233,
                logoUrl: "https://image.tmdb.org/t/p/w780/https://image.tmdb.org/t/p/w780/alqLicR1ZMHMaZGP3xRQxn9sq7p.png"
            ),
            .init(
                providerId: 23,
                logoUrl: "https://image.tmdb.org/t/p/w780/https://image.tmdb.org/t/p/w780/wwemzKWzjKYJFfCeiB57q3r4Bcm.png"
            ),
        ]
    )
}
