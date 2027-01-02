import Components
import DesignSystem
import Models
import MoreShowsUI
import SnapshotTestingLib
import SwiftUI
import XCTest

class MoreShowsScreenTest: SnapshotTestCase {
    private let sampleItems: [ShowPosterImage] = [
        .init(showId: 1, title: "Arcane", posterUrl: nil, year: "2021"),
        .init(showId: 2, title: "Loki", posterUrl: nil, year: "2021"),
        .init(showId: 3, title: "The Bear", posterUrl: nil, year: "2022"),
        .init(showId: 4, title: "Severance", posterUrl: nil, year: "2022"),
        .init(showId: 5, title: "Shogun", posterUrl: nil, year: "2024"),
        .init(showId: 6, title: "Fallout", posterUrl: nil),
    ]

    func test_MoreShowsScreen() {
        let view = MoreShowsScreen(
            state: MoreShowsScreen.State(
                title: "Popular",
                items: sampleItems,
                isLoadingMore: false,
                hasNextPage: false,
                loadError: nil,
                retryLabel: "Retry",
                inLibraryLabel: "In your library",
                backLabel: "Back"
            ),
            toast: .constant(nil),
            onItemAppear: { _ in },
            onLoadMore: {},
            onAction: { _ in },
            onBack: {},
            onRetry: {}
        )
        .appPreview()
        view.assertSnapshot(layout: .defaultDevice, testName: "MoreShowsScreen")
    }

    func test_MoreShowsScreen_TrackedShow() {
        let view = MoreShowsScreen(
            state: MoreShowsScreen.State(
                title: "Popular",
                items: [
                    .init(showId: 1, title: "Arcane", posterUrl: nil, inLibrary: true, year: "2021"),
                    .init(showId: 2, title: "Loki", posterUrl: nil, year: "2021"),
                ],
                isLoadingMore: false,
                hasNextPage: false,
                loadError: nil,
                retryLabel: "Retry",
                inLibraryLabel: "In your library",
                backLabel: "Back"
            ),
            toast: .constant(nil),
            onItemAppear: { _ in },
            onLoadMore: {},
            onAction: { _ in },
            onBack: {},
            onRetry: {}
        )
        .appPreview()
        view.assertSnapshot(layout: .defaultDevice, testName: "MoreShowsScreen_TrackedShow")
    }

    func test_MoreShowsScreen_Month() {
        let view = MoreShowsScreen(
            state: MoreShowsScreen.State(
                title: "January 2027",
                items: [
                    .init(showId: 1, title: "Lanterns", posterUrl: nil, inLibrary: true, date: "Jan 15"),
                    .init(showId: 2, title: "The Night Manager", posterUrl: nil, date: "Jan 18"),
                ],
                isLoadingMore: false,
                hasNextPage: false,
                loadError: nil,
                retryLabel: "Retry",
                inLibraryLabel: "In your library",
                backLabel: "Back"
            ),
            toast: .constant(nil),
            onItemAppear: { _ in },
            onLoadMore: {},
            onAction: { _ in },
            onBack: {},
            onRetry: {}
        )
        .appPreview()
        view.assertSnapshot(layout: .defaultDevice, testName: "MoreShowsScreen_Month")
    }

    func test_MoreShowsScreen_LoadingMore() {
        let view = MoreShowsScreen(
            state: MoreShowsScreen.State(
                title: "Trending",
                items: sampleItems,
                isLoadingMore: true,
                hasNextPage: true,
                loadError: nil,
                retryLabel: "Retry",
                inLibraryLabel: "In your library",
                backLabel: "Back"
            ),
            toast: .constant(nil),
            onItemAppear: { _ in },
            onLoadMore: {},
            onAction: { _ in },
            onBack: {},
            onRetry: {}
        )
        .appPreview()
        view.assertSnapshot(layout: .defaultDevice, testName: "MoreShowsScreen_LoadingMore")
    }

    func test_MoreShowsScreen_Error() {
        let view = MoreShowsScreen(
            state: MoreShowsScreen.State(
                title: "Top Rated",
                items: sampleItems,
                isLoadingMore: false,
                hasNextPage: false,
                loadError: "Failed to load more shows. Please try again.",
                retryLabel: "Retry",
                inLibraryLabel: "In your library",
                backLabel: "Back"
            ),
            toast: .constant(nil),
            onItemAppear: { _ in },
            onLoadMore: {},
            onAction: { _ in },
            onBack: {},
            onRetry: {}
        )
        .appPreview()
        view.assertSnapshot(layout: .defaultDevice, testName: "MoreShowsScreen_Error")
    }

    func test_MoreShowsScreen_Empty() {
        let view = MoreShowsScreen(
            state: MoreShowsScreen.State(
                title: "Upcoming",
                items: [],
                isLoadingMore: false,
                hasNextPage: false,
                loadError: nil,
                retryLabel: "Retry",
                inLibraryLabel: "In your library",
                backLabel: "Back"
            ),
            toast: .constant(nil),
            onItemAppear: { _ in },
            onLoadMore: {},
            onAction: { _ in },
            onBack: {},
            onRetry: {}
        )
        .appPreview()
        view.assertSnapshot(layout: .defaultDevice, testName: "MoreShowsScreen_Empty")
    }

    func test_MoreShowsScreen_LargeTitle() {
        longList.assertSnapshot(layout: .defaultDevice, testName: "MoreShowsScreen_LargeTitle")
    }

    func test_MoreShowsScreen_SmallTitle() {
        longList
            .defaultScrollAnchor(.bottom)
            .assertSnapshot(layout: .defaultDevice, testName: "MoreShowsScreen_SmallTitle")
    }

    private var longList: some View {
        NavigationStack {
            MoreShowsScreen(
                state: MoreShowsScreen.State(
                    title: "Trending Today",
                    items: (1 ... 30).map { .init(showId: $0, title: "Show \($0)", posterUrl: nil, year: "2024") },
                    isLoadingMore: false,
                    hasNextPage: false,
                    loadError: nil,
                    retryLabel: "Retry",
                    inLibraryLabel: "In your library",
                    backLabel: "Back"
                ),
                toast: .constant(nil),
                onItemAppear: { _ in },
                onLoadMore: {},
                onAction: { _ in },
                onBack: {},
                onRetry: {}
            )
        }
        .appPreview()
    }
}
