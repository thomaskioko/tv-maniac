//
//  CastListView.swift
//  tv-maniac
//
//  Created by Thomas Kioko on 20.12.23.
//  Copyright © 2023 orgName. All rights reserved.
//

import DesignSystem
import Models
import SwiftUI

public struct CastListView: View {
    @Environment(\.appTheme) private var theme

    private let title: String?
    private let casts: [SwiftCast]
    private let itemPadding: KeyPath<TvManiacSpacingScheme, CGFloat>
    private let onCastClicked: (Int64) -> Void

    public init(
        title: String? = nil,
        casts: [SwiftCast],
        itemPadding: KeyPath<TvManiacSpacingScheme, CGFloat> = \.xSmall,
        onCastClicked: @escaping (Int64) -> Void = { _ in }
    ) {
        self.title = title
        self.casts = casts
        self.itemPadding = itemPadding
        self.onCastClicked = onCastClicked
    }

    public var body: some View {
        VStack(alignment: .leading) {
            if !casts.isEmpty {
                if let title {
                    ChevronTitle(title: title)
                }

                ScrollView(.horizontal, showsIndicators: false) {
                    LazyHStack(alignment: .top) {
                        ForEach(casts, id: \.castId) { cast in
                            CastCardView(
                                profileUrl: cast.profileUrl,
                                name: cast.name,
                                characterName: cast.characterName,
                                episodeCount: cast.episodeCount,
                                action: { onCastClicked(cast.castId) }
                            )
                            .padding([.leading, .trailing], theme.spacing[keyPath: itemPadding])
                            .padding(.leading, cast.id == casts.first?.id ? theme.spacing.medium - theme.spacing[keyPath: itemPadding] : 0)
                        }
                    }
                    .padding([.bottom, .trailing], theme.spacing.medium)
                }
            }
        }
    }
}

#Preview {
    VStack {
        CastListView(
            title: "Cast",
            casts: [
                .init(
                    castId: 123,
                    name: "Rosario Dawson",
                    characterName: "Claire Temple",
                    profileUrl: "https://image.tmdb.org/t/p/w780/1mm7JGHIUX3GRRGXEV9QCzsI0ao.jpg",
                    episodeCount: "30 Episodes"
                ),
                .init(
                    castId: 1234,
                    name: "Hailee Steinfeld",
                    characterName: "Hailee Steinfeld",
                    profileUrl: "https://image.tmdb.org/t/p/w780/6aBclBl8GMcxbxr6XcwSGg3IBea.jpg",
                    episodeCount: nil
                ),
                .init(
                    castId: 1235,
                    name: "内田夕夜",
                    characterName: "Yuuya Uchida",
                    profileUrl: "https://image.tmdb.org/t/p/w780/4xLLQGEDWtmLWUapo0UnfvCdsXp.jpg",
                    episodeCount: "1 Episode"
                ),
            ]
        )
    }
}
