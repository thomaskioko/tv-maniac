import Components
import DesignSystem
import Models
import ShowDetailsUI
import SnapshotTestingLib
import SwiftUI
import XCTest

@MainActor
class ShowDetailsScreenTest: SnapshotTestCase {
    private typealias Screen<Content: View> = ShowDetailsScreen<ShowInfoView, Content>

    private let title = "The Last of Us"
    private let overview = "Twenty years after modern civilization has been destroyed, Joel is hired to smuggle Ellie out of an oppressive quarantine zone."

    func test_ShowDetailsScreen_Default() throws {
        try screen()
            .appPreview()
            .assertSnapshot(layout: .defaultDevice, settleSystemSearch: true, testName: "ShowDetailsScreen_Default")
    }

    func test_ShowDetailsScreen_DynamicTypeXXXLarge() throws {
        try screen()
            .appPreview()
            .environment(\.dynamicTypeSize, .xxxLarge)
            .assertSnapshot(
                layout: .defaultDevice,
                styles: .dark,
                settleSystemSearch: true,
                testName: "ShowDetailsScreen_DynamicTypeXXXLarge"
            )
    }

    func test_ShowDetailsScreen_DynamicTypeAX3() throws {
        try screen()
            .appPreview()
            .environment(\.dynamicTypeSize, .accessibility3)
            .assertSnapshot(
                layout: .defaultDevice,
                styles: .dark,
                settleSystemSearch: true,
                testName: "ShowDetailsScreen_DynamicTypeAX3"
            )
    }

    func test_ShowDetailsScreen_Tinted() throws {
        let imageUrl = try headerImageUrl()

        try tinted(screen(headerImageUrl: imageUrl, content: cards), imageUrl: imageUrl)
            .appPreview()
            .assertSnapshot(layout: .defaultDevice, settleSystemSearch: true, testName: "ShowDetailsScreen_Tinted")
    }

    func test_ShowDetailsScreen_TintedAmber() throws {
        let imageUrl = try headerImageUrl()

        try tinted(screen(headerImageUrl: imageUrl, content: cards), imageUrl: imageUrl)
            .appPreview(AmberTheme())
            .assertSnapshot(layout: .defaultDevice, styles: .dark, settleSystemSearch: true, testName: "ShowDetailsScreen_TintedAmber")
    }

    func test_ShowDetailsScreen_TintedCrimson() throws {
        let imageUrl = try headerImageUrl()

        try tinted(screen(headerImageUrl: imageUrl, content: cards), imageUrl: imageUrl)
            .appPreview(CrimsonTheme())
            .assertSnapshot(layout: .defaultDevice, styles: .dark, settleSystemSearch: true, testName: "ShowDetailsScreen_TintedCrimson")
    }

    func test_SeasonProgressSection_Tinted() throws {
        let imageUrl = try headerImageUrl()

        try tinted(seasons.background(.appBackground), imageUrl: imageUrl)
            .appPreview()
            .assertSnapshot(settleSystemSearch: true, testName: "SeasonProgressSection_Tinted")
    }

    func test_shouldKeepTheBackgroundOfTheThemeGivenTheImageFailsToLoad() throws {
        let missing = FileManager.default.temporaryDirectory.appendingPathComponent("\(UUID().uuidString).png").absoluteString

        let loaded = try pageBackground(imageUrl: headerImageUrl())
        let failed = try pageBackground(imageUrl: missing)

        XCTAssertTrue(loaded.isClose(to: UIColor(color(0x280B0B)), tolerance: 3), "\(loaded)")
        XCTAssertTrue(failed.isClose(to: UIColor(DarkTheme().colors.background), tolerance: 3), "\(failed)")
    }

    func test_shouldShowTheTitleInTheBarGivenTheBottomOfTheLogoHasPassedUnderIt() throws {
        let size = CGSize(width: 390, height: 844)
        let content = try screen()
        let page = HostedView(NavigationStack { content.appPreview() }, size: size, keepsSafeArea: true)
        page.settle()

        let bar = try page.navigationBar()
        let scrollView = try page.scrollView()
        let inlineBarHeight: CGFloat = 54
        let barBottom = bar.convert(bar.bounds, to: nil).minY + inlineBarHeight
        let imageHeight = min(390 * 1.35, 844 * 2 / 3)
        let passed = imageHeight * 0.76 - barBottom
        let top = -scrollView.adjustedContentInset.top

        scrollView.contentOffset.y = top + passed - 5
        page.settle()
        XCTAssertNotEqual(bar.topItem?.title, title)

        scrollView.contentOffset.y = top + passed + 5
        page.settle()
        XCTAssertEqual(bar.topItem?.title, title)
    }

    private func pageBackground(imageUrl: String) throws -> RenderedPixel {
        let content = try tinted(screen(headerImageUrl: imageUrl), imageUrl: imageUrl)
        let page = HostedView(content.appPreview(DarkTheme()), size: CGSize(width: 390, height: 844))
        page.settle(1.5)
        return page.pixel(x: 4, y: 830)
    }

    private func tinted(_ page: some View, imageUrl: String) -> some View {
        let dark = PageColors(
            background: color(0x280B0B),
            surface: color(0x351A1A),
            surfaceVariant: color(0x3E2323),
            pill: color(0x671E1E),
            onPill: color(0xFFFFFF)
        )
        let light = PageColors(
            background: color(0xF5D6D6),
            surface: color(0xFAEBEB),
            surfaceVariant: color(0xE6C9C9),
            pill: color(0xE79D9D),
            onPill: color(0x000000)
        )
        return page.tintedPage(imageUrl: imageUrl) { _, isDark in isDark ? dark : light }
    }

    private func color(_ rgb: UInt32) -> Color {
        Color(argb: Int32(bitPattern: 0xFF00_0000 | rgb))
    }

    private func headerImageUrl() throws -> String {
        try flatImageUrl(.testImage, size: CGSize(width: 780, height: 1170))
    }

    private var providers: some View {
        ProviderListView(
            title: "Where to Watch",
            credit: "Streaming data powered by JustWatch",
            items: [
                .init(providerId: 8, logoUrl: nil, name: "Netflix", offerLabel: "Stream"),
                .init(providerId: 300, logoUrl: nil, name: "Pluto TV", offerLabel: "Free or With Ads"),
                .init(providerId: 582, logoUrl: nil, name: "Paramount+ Amazon Channel with Showtime", offerLabel: "Stream"),
            ]
        )
        .padding(.bottom, TvManiacSpacingScheme.default.medium)
    }

    private var cards: some View {
        VStack(alignment: .leading, spacing: 0) {
            providers
            CompactEpisodeCard(
                episodeNumber: "S01 | E08",
                episodeTitle: "When We Are in Need",
                imageUrl: nil,
                isWatched: false,
                hasAired: true,
                daysUntilAir: nil,
                watchedLabel: nil,
                dayLabelFormat: { "\($0) days" },
                tbdLabel: "TBD",
                onClick: {},
                onMarkWatched: {}
            )
            .padding(.horizontal, TvManiacSpacingScheme.default.medium)
            seasons
        }
    }

    private var seasons: some View {
        SeasonProgressSection(
            title: "Season Details",
            status: "Returning Series",
            watchedEpisodesCount: 7,
            totalEpisodesCount: 16,
            seasonsList: [
                .init(tvShowId: 1, seasonId: 1, seasonNumber: 1, name: "Season 1", watchedCount: 7, totalCount: 9, progressPercentage: 0.78),
                .init(tvShowId: 1, seasonId: 2, seasonNumber: 2, name: "Season 2", watchedCount: 0, totalCount: 7, progressPercentage: 0),
            ],
            seasonCountFormat: { "\($0) Seasons" },
            episodesWatchedFormat: { "\($0) of \($1) episodes watched" },
            episodesLeftFormat: { "\($0) episodes left to watch" },
            upToDateLabel: "You're up-to-date",
            onSeasonClicked: { _, _ in }
        )
    }

    private func screen<Content: View>(headerImageUrl imageUrl: String? = nil, content: Content = Color.clear) throws -> Screen<Content> {
        try Screen<Content>(
            state: Screen<Content>.State(
                title: title,
                overview: overview,
                headerImageUrl: imageUrl ?? headerImageUrl(),
                logoImageUrl: flatImageUrl(.testLogo, size: CGSize(width: 500, height: 200)),
                status: "Returning Series",
                year: "2023",
                language: "en",
                communityRating: 8.8,
                communityVotes: 15000,
                userRating: 9,
                numberOfSeasons: 2
            ),
            toast: .constant(nil),
            seasonCountFormat: { "\($0) Seasons" },
            votesCountFormat: { "\($0) votes" },
            showMoreLabel: "Show more",
            showLessLabel: "Show less",
            isRefreshing: false,
            refreshLabel: "Refresh",
            refreshingLabel: "Refreshing",
            onBack: {},
            onRefresh: {},
            headerContent: {
                ShowInfoView(
                    isFollowed: false,
                    isInList: false,
                    genres: [.init(name: "Drama"), .init(name: "Sci-Fi")],
                    trackLabel: "Track",
                    stopTrackingLabel: "Stop Tracking",
                    listActionLabel: "Add To List",
                    moreLabel: "More",
                    rateLabel: "Rate",
                    watchAgainLabel: "Watch again",
                    onAddToLibrary: {},
                    onAddToCustomList: {},
                    onRate: {}
                )
            },
            content: {
                content
            }
        )
    }
}
