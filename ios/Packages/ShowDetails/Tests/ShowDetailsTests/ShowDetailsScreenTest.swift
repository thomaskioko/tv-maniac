import Components
import DesignSystem
import Models
import ShowDetailsUI
import SnapshotTestingLib
import SwiftUI
import XCTest

@MainActor
class ShowDetailsScreenTest: SnapshotTestCase {
    private typealias Screen = ShowDetailsScreen<ShowInfoView, Color>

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

    private func screen() throws -> Screen {
        try Screen(
            state: Screen.State(
                title: title,
                overview: overview,
                headerImageUrl: flatImageUrl(.testImage, size: CGSize(width: 780, height: 1170)),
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
                Color.clear
            }
        )
    }
}
