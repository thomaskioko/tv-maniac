//
//  ImageGalleryContentView.swift
//  tv-maniac
//
//  Created by Thomas Kioko on 21.12.23.
//  Copyright © 2023 orgName. All rights reserved.
//

import Components
import DesignSystem
import Models
import SwiftUI

public struct ImageGalleryContentView: View {
    @Environment(\.appTheme) private var theme
    @Environment(\.dismissLabel) private var dismissLabel

    private let items: [ShowPosterImage]
    @Environment(\.presentationMode) private var presentationMode

    public init(items: [ShowPosterImage]) {
        self.items = items
    }

    public var body: some View {
        NavigationStack {
            VStack {
                GridView(items: items, onAction: { _ in })
            }
            .toolbar {
                ToolbarItem(placement: .primaryAction) {
                    closeButton
                }
            }
            .background(.appBackground)
        }
    }

    private var closeButton: some View {
        Button {
            presentationMode.wrappedValue.dismiss()
        } label: {
            Label(dismissLabel, systemImage: "xmark.circle.fill")
                .labelStyle(.iconOnly)
        }
        .pickerStyle(.navigationLink)
        .buttonBorderShape(.roundedRectangle(radius: theme.shapes.medium))
        .buttonStyle(.bordered)
    }
}

#Preview {
    ImageGalleryContentView(
        items: [
            .init(
                showId: 1234,
                title: "Arcane",
                posterUrl: "https://image.tmdb.org/t/p/w780/fqldf2t8ztc9aiwn3k6mlX3tvRT.jpg",
                inLibrary: false
            ),
            .init(
                showId: 123,
                title: "The Lord of the Rings: The Rings of Power",
                posterUrl: "https://image.tmdb.org/t/p/w780/NNC08YmJFFlLi1prBkK8quk3dp.jpg",
                inLibrary: false
            ),
            .init(
                showId: 12346,
                title: "Kaos",
                posterUrl: "https://image.tmdb.org/t/p/w780/9Piw6Zju39bn3enIDLZzPfjMTBR.jpg",
                inLibrary: false
            ),
            .init(
                showId: 124,
                title: "Terminator",
                posterUrl: "https://image.tmdb.org/t/p/w780/woH18JkZMYhMSWqtHkPA4F6Gd1z.jpg",
                inLibrary: false
            ),
            .init(
                showId: 123_346,
                title: "The Perfect Couple",
                posterUrl: "https://image.tmdb.org/t/p/w780//3buRSGVnutw8x4Lww0t70k5dG6R.jpg",
                inLibrary: false
            ),
            .init(
                showId: 2346,
                title: "One Piece",
                posterUrl: "https://image.tmdb.org/t/p/w780/2rmK7mnchw9Xr3XdiTFSxTTLXqv.jpg",
                inLibrary: false
            ),
        ]
    )
}

public struct SwiftSeasonImage: Identifiable {
    public let id: UUID = .init()
    public let imageId: Int64
    public let imageUrl: String?

    public init(imageId: Int64, imageUrl: String?) {
        self.imageId = imageId
        self.imageUrl = imageUrl
    }
}

private enum DimensionConstants {
    static let posterColumns = [GridItem(.adaptive(minimum: 100), spacing: 8)]
    static let posterWidth: CGFloat = 130
    static let posterHeight: CGFloat = 200
    static let spacing: CGFloat = 4
}
