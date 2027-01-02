import Components
import DesignSystem
import Models
import SwiftUI

public struct DiscoverCatalogContent: View {
    private let trendingTitle: String
    private let upcomingTitle: String
    private let popularTitle: String
    private let topRatedTitle: String
    private let seeAllLabel: String
    private let captionLabels: PosterCaptionLabels
    private let trendingShows: [SwiftShow]
    private let upcomingShows: [SwiftShow]
    private let popularShows: [SwiftShow]
    private let topRatedShows: [SwiftShow]
    private let trendingVisible: Bool
    private let upcomingVisible: Bool
    private let popularVisible: Bool
    private let topRatedVisible: Bool
    private let trendingCardTag: ((Int64) -> String)?
    private let trendingMoreTag: String?
    private let upcomingCardTag: ((Int64) -> String)?
    private let upcomingMoreTag: String?
    private let popularCardTag: ((Int64) -> String)?
    private let popularMoreTag: String?
    private let topRatedCardTag: ((Int64) -> String)?
    private let topRatedMoreTag: String?
    private let onShowClicked: (Int64) -> Void
    private let onTrendingMoreClicked: () -> Void
    private let onUpcomingMoreClicked: () -> Void
    private let onPopularMoreClicked: () -> Void
    private let onTopRatedMoreClicked: () -> Void

    public init(
        trendingTitle: String,
        upcomingTitle: String,
        popularTitle: String,
        topRatedTitle: String,
        seeAllLabel: String,
        captionLabels: PosterCaptionLabels,
        trendingShows: [SwiftShow],
        upcomingShows: [SwiftShow],
        popularShows: [SwiftShow],
        topRatedShows: [SwiftShow],
        trendingVisible: Bool = true,
        upcomingVisible: Bool = true,
        popularVisible: Bool = true,
        topRatedVisible: Bool = true,
        trendingCardTag: ((Int64) -> String)? = nil,
        trendingMoreTag: String? = nil,
        upcomingCardTag: ((Int64) -> String)? = nil,
        upcomingMoreTag: String? = nil,
        popularCardTag: ((Int64) -> String)? = nil,
        popularMoreTag: String? = nil,
        topRatedCardTag: ((Int64) -> String)? = nil,
        topRatedMoreTag: String? = nil,
        onShowClicked: @escaping (Int64) -> Void,
        onTrendingMoreClicked: @escaping () -> Void,
        onUpcomingMoreClicked: @escaping () -> Void,
        onPopularMoreClicked: @escaping () -> Void,
        onTopRatedMoreClicked: @escaping () -> Void
    ) {
        self.trendingTitle = trendingTitle
        self.upcomingTitle = upcomingTitle
        self.popularTitle = popularTitle
        self.topRatedTitle = topRatedTitle
        self.seeAllLabel = seeAllLabel
        self.captionLabels = captionLabels
        self.trendingShows = trendingShows
        self.upcomingShows = upcomingShows
        self.popularShows = popularShows
        self.topRatedShows = topRatedShows
        self.trendingVisible = trendingVisible
        self.upcomingVisible = upcomingVisible
        self.popularVisible = popularVisible
        self.topRatedVisible = topRatedVisible
        self.trendingCardTag = trendingCardTag
        self.trendingMoreTag = trendingMoreTag
        self.upcomingCardTag = upcomingCardTag
        self.upcomingMoreTag = upcomingMoreTag
        self.popularCardTag = popularCardTag
        self.popularMoreTag = popularMoreTag
        self.topRatedCardTag = topRatedCardTag
        self.topRatedMoreTag = topRatedMoreTag
        self.onShowClicked = onShowClicked
        self.onTrendingMoreClicked = onTrendingMoreClicked
        self.onUpcomingMoreClicked = onUpcomingMoreClicked
        self.onPopularMoreClicked = onPopularMoreClicked
        self.onTopRatedMoreClicked = onTopRatedMoreClicked
    }

    public var body: some View {
        VStack {
            if trendingVisible {
                HorizontalShowContentView(
                    title: trendingTitle,
                    chevronStyle: .withTitle(seeAllLabel),
                    cardStyle: .poster,
                    items: trendingShows,
                    captionLabels: captionLabels,
                    onClick: onShowClicked,
                    onMoreClicked: onTrendingMoreClicked,
                    cardTag: trendingCardTag,
                    moreTag: trendingMoreTag
                )
            }

            if upcomingVisible {
                HorizontalShowContentView(
                    title: upcomingTitle,
                    chevronStyle: .withTitle(seeAllLabel),
                    cardStyle: .poster,
                    items: upcomingShows,
                    captionLabels: captionLabels,
                    onClick: onShowClicked,
                    onMoreClicked: onUpcomingMoreClicked,
                    cardTag: upcomingCardTag,
                    moreTag: upcomingMoreTag
                )
            }

            if popularVisible {
                HorizontalShowContentView(
                    title: popularTitle,
                    chevronStyle: .withTitle(seeAllLabel),
                    cardStyle: .poster,
                    items: popularShows,
                    captionLabels: captionLabels,
                    onClick: onShowClicked,
                    onMoreClicked: onPopularMoreClicked,
                    cardTag: popularCardTag,
                    moreTag: popularMoreTag
                )
            }

            if topRatedVisible {
                HorizontalShowContentView(
                    title: topRatedTitle,
                    chevronStyle: .withTitle(seeAllLabel),
                    cardStyle: .poster,
                    items: topRatedShows,
                    captionLabels: captionLabels,
                    onClick: onShowClicked,
                    onMoreClicked: onTopRatedMoreClicked,
                    cardTag: topRatedCardTag,
                    moreTag: topRatedMoreTag
                )
            }
        }
    }
}

#Preview("Catalog - Empty") {
    DiscoverCatalogContent(
        trendingTitle: "Trending Today",
        upcomingTitle: "Coming Soon",
        popularTitle: "Popular",
        topRatedTitle: "Top Rated",
        seeAllLabel: "See All",
        captionLabels: .init(scoreFormat: { "Score \($0)" }, inLibrary: "In your library"),
        trendingShows: [],
        upcomingShows: [],
        popularShows: [],
        topRatedShows: [],
        onShowClicked: { _ in },
        onTrendingMoreClicked: {},
        onUpcomingMoreClicked: {},
        onPopularMoreClicked: {},
        onTopRatedMoreClicked: {}
    )
    .appPreview()
}

#Preview("Catalog - Content") {
    let samplePosters: [SwiftShow] = [
        SwiftShow(showId: 1, title: "Breaking Bad", posterUrl: nil, inLibrary: false),
        SwiftShow(showId: 2, title: "Game of Thrones", posterUrl: nil, inLibrary: false),
        SwiftShow(showId: 3, title: "The Wire", posterUrl: nil, inLibrary: false),
    ]
    DiscoverCatalogContent(
        trendingTitle: "Trending Today",
        upcomingTitle: "Coming Soon",
        popularTitle: "Popular",
        topRatedTitle: "Top Rated",
        seeAllLabel: "See All",
        captionLabels: .init(scoreFormat: { "Score \($0)" }, inLibrary: "In your library"),
        trendingShows: samplePosters,
        upcomingShows: samplePosters,
        popularShows: samplePosters,
        topRatedShows: samplePosters,
        onShowClicked: { _ in },
        onTrendingMoreClicked: {},
        onUpcomingMoreClicked: {},
        onPopularMoreClicked: {},
        onTopRatedMoreClicked: {}
    )
    .appPreview()
}
