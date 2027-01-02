import Components
import DesignSystem
import Models
import SwiftUI

public struct DiscoverStartWatchingContent: View {
    private let title: String
    private let seeAllLabel: String
    private let shows: [SwiftShow]
    private let moreTag: String?
    private let onShowClicked: (Int64) -> Void
    private let onMoreClicked: () -> Void

    public init(
        title: String,
        seeAllLabel: String,
        shows: [SwiftShow],
        moreTag: String? = nil,
        onShowClicked: @escaping (Int64) -> Void,
        onMoreClicked: @escaping () -> Void
    ) {
        self.title = title
        self.seeAllLabel = seeAllLabel
        self.shows = shows
        self.moreTag = moreTag
        self.onShowClicked = onShowClicked
        self.onMoreClicked = onMoreClicked
    }

    public var body: some View {
        HorizontalShowContentView(
            title: title,
            chevronStyle: .withTitle(seeAllLabel),
            cardStyle: .poster,
            libraryImageOverlay: "clock.fill",
            items: shows,
            onClick: onShowClicked,
            onMoreClicked: onMoreClicked,
            moreTag: moreTag
        )
    }
}

#Preview("Start Watching - Empty") {
    DiscoverStartWatchingContent(
        title: "Start Watching",
        seeAllLabel: "See All",
        shows: [],
        onShowClicked: { _ in },
        onMoreClicked: {}
    )
    .appPreview()
}

#Preview("Start Watching - Content") {
    DiscoverStartWatchingContent(
        title: "Start Watching",
        seeAllLabel: "See All",
        shows: [
            SwiftShow(showId: 1, title: "Breaking Bad", posterUrl: nil, inLibrary: true),
            SwiftShow(showId: 2, title: "Game of Thrones", posterUrl: nil, inLibrary: true),
            SwiftShow(showId: 3, title: "The Wire", posterUrl: nil, inLibrary: true),
        ],
        onShowClicked: { _ in },
        onMoreClicked: {}
    )
    .appPreview()
}
