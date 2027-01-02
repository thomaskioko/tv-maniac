import Components
import DesignSystem
@testable import DiscoverUI
import Models
import SnapshotTestingLib
import SwiftUI
import XCTest

class DiscoverScreenTest: SnapshotTestCase {
    private let sampleShows: [SwiftShow] = [
        SwiftShow(
            showId: 1,
            title: "Breaking Bad",
            posterUrl: nil,
            backdropUrl: nil,
            inLibrary: false,
            overview: "A chemistry teacher diagnosed with cancer turns to manufacturing methamphetamine."
        ),
        SwiftShow(
            showId: 2,
            title: "Game of Thrones",
            posterUrl: nil,
            backdropUrl: nil,
            inLibrary: true,
            overview: "Nine noble families fight for control of the lands of Westeros."
        ),
    ]

    private let samplePosters: [SwiftShow] = [
        SwiftShow(showId: 1, title: "Breaking Bad", posterUrl: nil, inLibrary: false, score: 8.9),
        SwiftShow(showId: 2, title: "Game of Thrones: The Complete First Season", posterUrl: nil, inLibrary: true, score: 8.4),
        SwiftShow(showId: 3, title: "The Wire", posterUrl: nil, inLibrary: false),
    ]

    private let sampleUpcomingPosters: [SwiftShow] = [
        SwiftShow(showId: 4, title: "Lanterns", posterUrl: nil, inLibrary: false, date: "Jan 15"),
        SwiftShow(showId: 5, title: "Star Wars: Maul - Shadow Lord", posterUrl: nil, inLibrary: true, date: "Feb 3"),
    ]

    private let sampleEpisodes: [SwiftNextEpisode] = [
        SwiftNextEpisode(
            showId: 1,
            showName: "Breaking Bad",
            imageUrl: nil,
            episodeId: 101,
            episodeTitle: "Pilot",
            episodeNumber: "S01E01",
            runtime: "58m",
            overview: "A high school chemistry teacher turns to manufacturing methamphetamine.",
            badge: .premiere,
            remainingEpisodes: 7,
            watchedCount: 1,
            totalCount: 8
        ),
        SwiftNextEpisode(
            showId: 2,
            showName: "Game of Thrones",
            imageUrl: nil,
            episodeId: 201,
            episodeTitle: "Winter Is Coming",
            episodeNumber: "S01E01",
            runtime: "62m",
            overview: "Eddard Stark is torn between his family and an old friend.",
            badge: .new,
            remainingEpisodes: 9,
            watchedCount: 0,
            totalCount: 10
        ),
    ]

    func test_DiscoverScreen_Loading() {
        let view = LoadingIndicatorView()
            .appScreen()
            .appPreview()
        view.assertSnapshot(layout: .defaultDevice, testName: "DiscoverScreen_Loading")
    }

    func test_DiscoverScreen_Empty() {
        let view = EmptyStateView(
            systemName: "list.bullet.below.rectangle",
            title: "No content available",
            message: "API key missing",
            buttonText: "Retry",
            action: {}
        )
        .appScreen()
        .appPreview()
        view.assertSnapshot(layout: .defaultDevice, testName: "DiscoverScreen_Empty")
    }

    func test_DiscoverScreen_Error() {
        let view = EmptyStateView(
            systemName: "exclamationmark.arrow.triangle.2.circlepath",
            title: "Something went wrong",
            buttonText: "Retry",
            action: {}
        )
        .appScreen()
        .appPreview()
        view.assertSnapshot(layout: .defaultDevice, testName: "DiscoverScreen_Error")
    }

    func test_DiscoverUpNextSection_Content() {
        let view = DiscoverUpNextContent(
            title: "Up Next",
            seeAllLabel: "See All",
            episodes: sampleEpisodes,
            onEpisodeClicked: { _ in },
            onMoreClicked: {},
            cardStyle: .poster
        )
        .appPreview()
        view.assertSnapshot(layout: .defaultDevice, testName: "DiscoverScreen_UpNext")
    }

    func test_DiscoverStartWatchingSection_Content() {
        let view = DiscoverStartWatchingContent(
            title: "Start Watching",
            seeAllLabel: "See All",
            captionLabels: .init(scoreFormat: { "Score \($0)" }, inLibrary: "In your library"),
            shows: samplePosters,
            onShowClicked: { _ in },
            onMoreClicked: {}
        )
        .appPreview()
        view.assertSnapshot(layout: .defaultDevice, testName: "DiscoverScreen_StartWatching")
    }

    func test_DiscoverCatalogSection_Content() {
        let view = DiscoverCatalogContent(
            trendingTitle: "Trending Today",
            upcomingTitle: "Coming Soon",
            popularTitle: "Popular",
            topRatedTitle: "Top Rated",
            seeAllLabel: "See All",
            captionLabels: .init(scoreFormat: { "Score \($0)" }, inLibrary: "In your library"),
            trendingShows: samplePosters,
            upcomingShows: sampleUpcomingPosters,
            popularShows: samplePosters,
            topRatedShows: samplePosters,
            onShowClicked: { _ in },
            onTrendingMoreClicked: {},
            onUpcomingMoreClicked: {},
            onPopularMoreClicked: {},
            onTopRatedMoreClicked: {}
        )
        .appPreview()
        view.assertSnapshot(layout: .defaultDevice, testName: "DiscoverScreen_Catalog")
    }

    func test_DiscoverCatalogSection_HiddenSection() {
        let view = DiscoverCatalogContent(
            trendingTitle: "Trending Today",
            upcomingTitle: "Coming Soon",
            popularTitle: "Popular",
            topRatedTitle: "Top Rated",
            seeAllLabel: "See All",
            captionLabels: .init(scoreFormat: { "Score \($0)" }, inLibrary: "In your library"),
            trendingShows: samplePosters,
            upcomingShows: sampleUpcomingPosters,
            popularShows: samplePosters,
            topRatedShows: samplePosters,
            upcomingVisible: false,
            onShowClicked: { _ in },
            onTrendingMoreClicked: {},
            onUpcomingMoreClicked: {},
            onPopularMoreClicked: {},
            onTopRatedMoreClicked: {}
        )
        .appPreview()
        view.assertSnapshot(layout: .defaultDevice, testName: "DiscoverScreen_Catalog_HiddenSection")
    }

    func test_DiscoverUpNextSection_DynamicTypeXXXLarge() {
        let view = DiscoverUpNextContent(
            title: "Up Next",
            seeAllLabel: "See All",
            episodes: sampleEpisodes,
            onEpisodeClicked: { _ in },
            onMoreClicked: {},
            cardStyle: .poster
        )
        .appPreview()
        .environment(\.dynamicTypeSize, .xxxLarge)
        view.assertSnapshot(
            layout: .defaultDevice,
            styles: .dark,
            testName: "DiscoverScreen_UpNext_DynamicTypeXXXLarge"
        )
    }

    func test_DiscoverUpNextSection_DynamicTypeAX3() {
        let view = DiscoverUpNextContent(
            title: "Up Next",
            seeAllLabel: "See All",
            episodes: sampleEpisodes,
            onEpisodeClicked: { _ in },
            onMoreClicked: {},
            cardStyle: .poster
        )
        .appPreview()
        .environment(\.dynamicTypeSize, .accessibility3)
        view.assertSnapshot(
            layout: .defaultDevice,
            styles: .dark,
            testName: "DiscoverScreen_UpNext_DynamicTypeAX3"
        )
    }

    func test_DiscoverFeaturedSection_Empty() {
        let view = DiscoverFeaturedContent(
            shows: [],
            currentIndex: .constant(0),
            onShowClicked: { _ in },
            onIndexChanged: { _ in }
        )
        .appPreview()
        view.assertSnapshot(layout: .defaultDevice, testName: "DiscoverScreen_Featured_Empty")
    }

    func test_DiscoverFeaturedSection_Content() {
        let view = DiscoverFeaturedContent(
            shows: sampleShows,
            currentIndex: .constant(0),
            onShowClicked: { _ in },
            onIndexChanged: { _ in }
        )
        .appPreview()
        view.assertSnapshot(layout: .defaultDevice, testName: "DiscoverScreen_Featured_Content")
    }

    func test_DiscoverFeaturedSection_Logo() throws {
        try assertHeroSnapshot(logoUrl: logoUrl(), testName: "DiscoverScreen_Featured_Logo")
    }

    func test_DiscoverFeaturedSection_Title() throws {
        try assertHeroSnapshot(testName: "DiscoverScreen_Featured_Title")
    }

    func test_DiscoverFeaturedSection_LongTitle() throws {
        try assertHeroSnapshot(
            title: "The Lord of the Rings: The Rings of Power",
            testName: "DiscoverScreen_Featured_LongTitle"
        )
    }

    func test_DiscoverFeaturedSection_NoImage() throws {
        try assertHeroSnapshot(headerImageUrl: nil, testName: "DiscoverScreen_Featured_NoImage")
    }

    func test_DiscoverFeaturedSection_NoOverview() throws {
        try assertHeroSnapshot(logoUrl: logoUrl(), overview: nil, testName: "DiscoverScreen_Featured_NoOverview")
    }

    func test_DiscoverFeaturedSection_DynamicTypeAX5() throws {
        try assertHeroSnapshot(
            dynamicTypeSize: .accessibility5,
            styles: .dark,
            testName: "DiscoverScreen_Featured_DynamicTypeAX5"
        )
    }

    private func logoUrl() throws -> String {
        try flatImageUrl(.testLogo, size: CGSize(width: 400, height: 100))
    }

    private func assertHeroSnapshot(
        title: String = "Loki",
        logoUrl: String? = nil,
        headerImageUrl: String? = "",
        overview: String? = "After stealing the Tesseract during the events of Avengers: Endgame, an alternate version of Loki is " +
            "brought to the mysterious Time Variance Authority, a bureaucratic organization that exists outside of time and space.",
        dynamicTypeSize: DynamicTypeSize = .large,
        styles: SnapshotStyles = .all,
        testName: String
    ) throws {
        let imageUrl = try headerImageUrl.map { _ in
            try flatImageUrl(.testImage, size: CGSize(width: 780, height: 1170))
        }
        let show = SwiftShow(
            showId: 1,
            title: title,
            posterUrl: nil,
            inLibrary: false,
            overview: overview,
            logoUrl: logoUrl,
            headerImageUrl: imageUrl
        )
        DiscoverFeaturedContent(
            shows: [show],
            currentIndex: .constant(0),
            onShowClicked: { _ in },
            onIndexChanged: { _ in }
        )
        .appPreview()
        .environment(\.dynamicTypeSize, dynamicTypeSize)
        .assertSnapshot(layout: .fixed(width: 390, height: 580), styles: styles, settleSystemSearch: true, testName: testName)
    }
}
