import Components
import DesignSystem
import Models
import SeasonDetailsUI
import SnapshotTestingLib
import SwiftUI
import XCTest

class SeasonDetailsScreenTest: SnapshotTestCase {
    private let sampleEpisodes: [SwiftEpisode] = [
        SwiftEpisode(
            episodeId: 1,
            title: "Winter Is Coming",
            overview: "Ned Stark is asked to become the Hand of the King.",
            imageUrl: nil,
            seasonNumber: 1,
            episodeNumber: 1,
            isWatched: true,
            isEpisodeUpdating: false,
            daysUntilAir: nil,
            hasPreviousUnwatched: false,
            hasAired: true
        ),
        SwiftEpisode(
            episodeId: 2,
            title: "The Kingsroad",
            overview: "The Lannisters plot to ensure Bran's silence.",
            imageUrl: nil,
            seasonNumber: 1,
            episodeNumber: 2,
            isWatched: false,
            isEpisodeUpdating: false,
            daysUntilAir: nil,
            hasPreviousUnwatched: false,
            hasAired: true
        ),
        SwiftEpisode(
            episodeId: 3,
            title: "Lord Snow",
            overview: "Jon Snow attempts to find his place at the Wall.",
            imageUrl: nil,
            seasonNumber: 1,
            episodeNumber: 3,
            isWatched: false,
            isEpisodeUpdating: false,
            daysUntilAir: nil,
            hasPreviousUnwatched: true,
            hasAired: true
        ),
    ]

    private let sampleCasts: [SwiftCast] = [
        SwiftCast(castId: 1, name: "Sean Bean", characterName: "Ned Stark", profileUrl: nil, episodeCount: "10 Episodes"),
        SwiftCast(castId: 2, name: "Emilia Clarke", characterName: "Daenerys Targaryen", profileUrl: nil, episodeCount: "8 Episodes"),
    ]

    func test_SeasonDetailsScreen_Default() {
        let view = SeasonDetailsScreen(
            state: SeasonDetailsScreen.State(
                seasonName: "Season 1",
                imageUrl: nil,
                seasonOverview: "Ned Stark, Lord of Winterfell, is asked by his old friend King Robert to serve as Hand of the King.",
                episodeCount: 10,
                watchProgress: 0.3,
                expandEpisodeItems: true,
                isSeasonWatched: false,
                showError: false,
                seasonImageCount: 0,
                episodes: sampleEpisodes,
                casts: sampleCasts,
                userRating: 8,
                errorTitle: "Something went wrong",
                errorRetryText: "Retry",
                overviewTitle: "Season Overview",
                showMoreLabel: "Show more",
                showLessLabel: "Show less",
                episodesTitle: "Episodes",
                castTitle: "Cast",
                tbdLabel: "TBD",
                rateLabel: "Rate"
            ),
            seasonImagesCountFormat: { "\($0) Images" },
            dayLabelFormat: { "\($0) days" },
            toast: .constant(nil),
            onBack: {},
            onRetry: {},
            onGalleryTap: {},
            onEpisodeHeaderClicked: {},
            onWatchedStateClicked: {},
            onEpisodeWatchToggle: { _ in }
        )
        tinted(view, imageUrl: nil)
            .appPreview()
            .assertSnapshot(layout: .defaultDevice, testName: "SeasonDetailsScreen_Default")
    }

    func test_SeasonDetailsScreen_Tinted() throws {
        let imageUrl = try flatImageUrl(.testImage, size: CGSize(width: 780, height: 1170))
        let view = SeasonDetailsScreen(
            state: SeasonDetailsScreen.State(
                seasonName: "Season 1",
                imageUrl: imageUrl,
                seasonOverview: "Ned Stark, Lord of Winterfell, is asked by his old friend King Robert to serve as Hand of the King.",
                episodeCount: 10,
                watchProgress: 0.3,
                expandEpisodeItems: true,
                isSeasonWatched: false,
                showError: false,
                seasonImageCount: 0,
                episodes: sampleEpisodes,
                casts: sampleCasts,
                userRating: 8,
                errorTitle: "Something went wrong",
                errorRetryText: "Retry",
                overviewTitle: "Season Overview",
                showMoreLabel: "Show more",
                showLessLabel: "Show less",
                episodesTitle: "Episodes",
                castTitle: "Cast",
                tbdLabel: "TBD",
                rateLabel: "Rate"
            ),
            seasonImagesCountFormat: { "\($0) Images" },
            dayLabelFormat: { "\($0) days" },
            toast: .constant(nil),
            onBack: {},
            onRetry: {},
            onGalleryTap: {},
            onEpisodeHeaderClicked: {},
            onWatchedStateClicked: {},
            onEpisodeWatchToggle: { _ in }
        )
        tinted(view, imageUrl: imageUrl)
            .appPreview()
            .assertSnapshot(layout: .defaultDevice, settleSystemSearch: true, testName: "SeasonDetailsScreen_Tinted")
    }

    func test_SeasonDetailsScreen_Error() {
        let view = SeasonDetailsScreen(
            state: SeasonDetailsScreen.State(
                seasonName: "Season 1",
                imageUrl: nil,
                seasonOverview: "",
                episodeCount: 0,
                watchProgress: 0,
                expandEpisodeItems: false,
                isSeasonWatched: false,
                showError: true,
                seasonImageCount: 0,
                episodes: [],
                casts: [],
                userRating: nil,
                errorTitle: "Something went wrong",
                errorRetryText: "Retry",
                overviewTitle: "Season Overview",
                showMoreLabel: "Show more",
                showLessLabel: "Show less",
                episodesTitle: "Episodes",
                castTitle: "Cast",
                tbdLabel: "TBD",
                rateLabel: "Rate"
            ),
            seasonImagesCountFormat: { "\($0) Images" },
            dayLabelFormat: { "\($0) days" },
            toast: .constant(nil),
            onBack: {},
            onRetry: {},
            onGalleryTap: {},
            onEpisodeHeaderClicked: {},
            onWatchedStateClicked: {},
            onEpisodeWatchToggle: { _ in }
        )
        .appPreview()
        view.assertSnapshot(layout: .defaultDevice, testName: "SeasonDetailsScreen_Error")
    }

    func test_SeasonDetailsScreen_Unaired() {
        let view = SeasonDetailsScreen(
            state: SeasonDetailsScreen.State(
                seasonName: "Season 4",
                imageUrl: nil,
                seasonOverview: "",
                episodeCount: 0,
                watchProgress: 0,
                expandEpisodeItems: false,
                isSeasonWatched: false,
                showError: false,
                showUnaired: true,
                seasonImageCount: 0,
                episodes: [],
                casts: [],
                userRating: nil,
                errorTitle: "Something went wrong",
                errorRetryText: "Retry",
                overviewTitle: "Season Overview",
                showMoreLabel: "Show more",
                showLessLabel: "Show less",
                episodesTitle: "Episodes",
                castTitle: "Cast",
                tbdLabel: "TBD",
                rateLabel: "Rate",
                unairedMessage: "This season hasn't aired yet. Episodes will appear here once they're announced."
            ),
            seasonImagesCountFormat: { "\($0) Images" },
            dayLabelFormat: { "\($0) days" },
            toast: .constant(nil),
            onBack: {},
            onRetry: {},
            onGalleryTap: {},
            onEpisodeHeaderClicked: {},
            onWatchedStateClicked: {},
            onEpisodeWatchToggle: { _ in }
        )
        .appPreview()
        view.assertSnapshot(layout: .defaultDevice, testName: "SeasonDetailsScreen_Unaired")
    }

    func test_SeasonDetailsScreen_UnairedWithOverview() {
        let view = SeasonDetailsScreen(
            state: SeasonDetailsScreen.State(
                seasonName: "Season 4",
                imageUrl: nil,
                seasonOverview: "Winter is over, and the North starts again.",
                episodeCount: 0,
                watchProgress: 0,
                expandEpisodeItems: false,
                isSeasonWatched: false,
                showError: false,
                showUnaired: true,
                seasonImageCount: 0,
                episodes: [],
                casts: [],
                userRating: nil,
                errorTitle: "Something went wrong",
                errorRetryText: "Retry",
                overviewTitle: "Season Overview",
                showMoreLabel: "Show more",
                showLessLabel: "Show less",
                episodesTitle: "Episodes",
                castTitle: "Cast",
                tbdLabel: "TBD",
                rateLabel: "Rate",
                unairedMessage: "This season hasn't aired yet. Episodes will appear here once they're announced."
            ),
            seasonImagesCountFormat: { "\($0) Images" },
            dayLabelFormat: { "\($0) days" },
            toast: .constant(nil),
            onBack: {},
            onRetry: {},
            onGalleryTap: {},
            onEpisodeHeaderClicked: {},
            onWatchedStateClicked: {},
            onEpisodeWatchToggle: { _ in }
        )
        .appPreview()
        view.assertSnapshot(layout: .defaultDevice, testName: "SeasonDetailsScreen_UnairedWithOverview")
    }

    func test_SeasonDetailsScreen_EpisodesError() {
        let view = SeasonDetailsScreen(
            state: SeasonDetailsScreen.State(
                seasonName: "Season 1",
                imageUrl: nil,
                seasonOverview: "Ned Stark, Lord of Winterfell, is asked by his old friend King Robert to serve as Hand of the King.",
                episodeCount: 10,
                watchProgress: 0,
                expandEpisodeItems: false,
                isSeasonWatched: false,
                showError: false,
                showEpisodesError: true,
                seasonImageCount: 0,
                episodes: [],
                casts: sampleCasts,
                userRating: nil,
                errorTitle: "Couldn't load the season. You're offline.",
                errorRetryText: "Retry",
                overviewTitle: "Season Overview",
                showMoreLabel: "Show more",
                showLessLabel: "Show less",
                episodesTitle: "Episodes",
                castTitle: "Cast",
                tbdLabel: "TBD",
                rateLabel: "Rate"
            ),
            seasonImagesCountFormat: { "\($0) Images" },
            dayLabelFormat: { "\($0) days" },
            toast: .constant(nil),
            onBack: {},
            onRetry: {},
            onGalleryTap: {},
            onEpisodeHeaderClicked: {},
            onWatchedStateClicked: {},
            onEpisodeWatchToggle: { _ in }
        )
        .appPreview()
        view.assertSnapshot(layout: .defaultDevice, testName: "SeasonDetailsScreen_EpisodesError")
    }

    func test_SeasonDetailsScreen_FullyWatched() {
        let watchedEpisodes = sampleEpisodes.map { ep in
            SwiftEpisode(
                episodeId: ep.episodeId,
                title: ep.title,
                overview: ep.overview,
                imageUrl: ep.imageUrl,
                seasonNumber: ep.seasonNumber,
                episodeNumber: ep.episodeNumber,
                isWatched: true,
                isEpisodeUpdating: false,
                daysUntilAir: nil,
                hasPreviousUnwatched: false,
                hasAired: true
            )
        }

        let view = SeasonDetailsScreen(
            state: SeasonDetailsScreen.State(
                seasonName: "Season 1",
                imageUrl: nil,
                seasonOverview: "All episodes watched.",
                episodeCount: 3,
                watchProgress: 1.0,
                expandEpisodeItems: true,
                isSeasonWatched: true,
                showError: false,
                seasonImageCount: 0,
                episodes: watchedEpisodes,
                casts: sampleCasts,
                userRating: 8,
                errorTitle: "Something went wrong",
                errorRetryText: "Retry",
                overviewTitle: "Season Overview",
                showMoreLabel: "Show more",
                showLessLabel: "Show less",
                episodesTitle: "Episodes",
                castTitle: "Cast",
                tbdLabel: "TBD",
                rateLabel: "Rate"
            ),
            seasonImagesCountFormat: { "\($0) Images" },
            dayLabelFormat: { "\($0) days" },
            toast: .constant(nil),
            onBack: {},
            onRetry: {},
            onGalleryTap: {},
            onEpisodeHeaderClicked: {},
            onWatchedStateClicked: {},
            onEpisodeWatchToggle: { _ in }
        )
        .appPreview()
        view.assertSnapshot(layout: .defaultDevice, testName: "SeasonDetailsScreen_FullyWatched")
    }

    @MainActor
    func test_shouldKeepTheImageAndTheButtonsAtTheBottomOfTheHeaderGivenThePageIsPulledDown() throws {
        let page = try hostedPage()
        let fadeAtRest = try XCTUnwrap(fadeStart(page))
        XCTAssertEqual(try XCTUnwrap(buttonsBottom(page)), 318, accuracy: 1)

        try scroll(page, by: -100)

        XCTAssertTrue(page.pixel(x: 300, y: 2).isClose(to: .testImage), "\(page.pixel(x: 300, y: 2))")
        XCTAssertEqual(try XCTUnwrap(fadeStart(page)), fadeAtRest * 450 / 350, accuracy: 3)
        XCTAssertEqual(try XCTUnwrap(buttonsBottom(page)), 418, accuracy: 1)
    }

    @MainActor
    func test_shouldMoveTheImageAndTheButtonsWithThePageGivenItIsPartlyCollapsed() throws {
        let page = try hostedPage()
        let fadeAtRest = try XCTUnwrap(fadeStart(page))

        try scroll(page, by: 80)

        XCTAssertTrue(page.pixel(x: 300, y: 2).isClose(to: .testImage), "\(page.pixel(x: 300, y: 2))")
        XCTAssertEqual(try XCTUnwrap(fadeStart(page)), fadeAtRest - 80, accuracy: 2)
        XCTAssertEqual(try XCTUnwrap(buttonsBottom(page)), 238, accuracy: 1)
    }

    @MainActor
    private func hostedPage() throws -> HostedView<some View> {
        let imageUrl = try flatImageUrl(.testImage, size: CGSize(width: 780, height: 1170))
        let screen = SeasonDetailsScreen(
            state: SeasonDetailsScreen.State(
                seasonName: "Season 1",
                imageUrl: imageUrl,
                seasonOverview: "",
                episodeCount: 0,
                watchProgress: 0,
                expandEpisodeItems: false,
                isSeasonWatched: false,
                showError: false,
                seasonImageCount: 0,
                episodes: [],
                casts: [],
                errorTitle: "Something went wrong",
                errorRetryText: "Retry",
                overviewTitle: "Season Overview",
                showMoreLabel: "Show more",
                showLessLabel: "Show less",
                episodesTitle: "Episodes",
                castTitle: "Cast",
                tbdLabel: "TBD"
            ),
            seasonImagesCountFormat: { "\($0) Images" },
            dayLabelFormat: { "\($0) days" },
            toast: .constant(nil),
            onBack: {},
            onRetry: {},
            onGalleryTap: {},
            onEpisodeHeaderClicked: {},
            onWatchedStateClicked: {},
            onEpisodeWatchToggle: { _ in }
        )
        let page = HostedView(
            NavigationStack { screen }.appPreview(LightTheme()),
            size: CGSize(width: 390, height: 844),
            keepsSafeArea: true
        )
        page.settle(1.5)
        return page
    }

    @MainActor
    private func scroll(_ page: HostedView<some View>, by offset: CGFloat) throws {
        let scrollView = try page.scrollView()
        scrollView.contentOffset.y = offset - scrollView.adjustedContentInset.top
        page.settle(0)
    }

    @MainActor
    private func fadeStart(_ page: HostedView<some View>) -> CGFloat? {
        stride(from: CGFloat(2), to: 500, by: 1).first { !page.pixel(x: 300, y: $0).isClose(to: .testImage, tolerance: 10) }
    }

    @MainActor
    private func buttonsBottom(_ page: HostedView<some View>) -> CGFloat? {
        stride(from: CGFloat(500), to: 100, by: -1).first { page.pixel(x: 54, y: $0).red < 200 }
    }

    private func tinted(_ page: some View, imageUrl: String?) -> some View {
        let dark = PageColors(background: color(0x280B0B), surface: color(0x351A1A), surfaceVariant: color(0x3E2323))
        let light = PageColors(background: color(0xF5D6D6), surface: color(0xFAEBEB), surfaceVariant: color(0xE6C9C9))
        return page.tintedPage(imageUrl: imageUrl) { _, isDark in isDark ? dark : light }
    }

    private func color(_ rgb: UInt32) -> Color {
        Color(argb: Int32(bitPattern: 0xFF00_0000 | rgb))
    }
}
