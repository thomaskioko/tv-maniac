import Components
import DesignSystem
import Models
import ShowDetailsUI
import SnapshotTestingLib
import SwiftUI
import XCTest

class ShowDetailsScreenTest: SnapshotTestCase {
    private let sampleState = ShowDetailsScreen<EmptyView>.State(
        title: "The Last of Us",
        overview: "Twenty years after modern civilization has been destroyed, Joel is hired to smuggle Ellie out of an oppressive quarantine zone.",
        backdropImageUrl: nil,
        status: "Returning Series",
        year: "2023",
        language: "en",
        communityRating: 8.8,
        communityVotes: 15000,
        userRating: 9,
        numberOfSeasons: 2
    )

    func test_ShowDetailsScreen_Default() {
        let view = ShowDetailsScreen(
            state: sampleState,
            toast: .constant(nil),
            seasonCountFormat: { "\($0) Seasons" },
            votesCountFormat: { "\($0) votes" },
            showMoreLabel: "Show more",
            showLessLabel: "Show less",
            isRefreshing: false,
            refreshLabel: "Refresh",
            refreshingLabel: "Refreshing",
            onBack: {},
            onRefresh: {}
        ) {
            EmptyView()
        }
        .appPreview()
        view.assertSnapshot(layout: .defaultDevice, testName: "ShowDetailsScreen_Default")
    }

    func test_ShowDetailsScreen_DynamicTypeXXXLarge() {
        let view = ShowDetailsScreen(
            state: sampleState,
            toast: .constant(nil),
            seasonCountFormat: { "\($0) Seasons" },
            votesCountFormat: { "\($0) votes" },
            showMoreLabel: "Show more",
            showLessLabel: "Show less",
            isRefreshing: false,
            refreshLabel: "Refresh",
            refreshingLabel: "Refreshing",
            onBack: {},
            onRefresh: {}
        ) {
            EmptyView()
        }
        .appPreview()
        .environment(\.dynamicTypeSize, .xxxLarge)
        view.assertSnapshot(
            layout: .defaultDevice,
            styles: .dark,
            testName: "ShowDetailsScreen_DynamicTypeXXXLarge"
        )
    }

    func test_ShowDetailsScreen_DynamicTypeAX3() {
        let view = ShowDetailsScreen(
            state: sampleState,
            toast: .constant(nil),
            seasonCountFormat: { "\($0) Seasons" },
            votesCountFormat: { "\($0) votes" },
            showMoreLabel: "Show more",
            showLessLabel: "Show less",
            isRefreshing: false,
            refreshLabel: "Refresh",
            refreshingLabel: "Refreshing",
            onBack: {},
            onRefresh: {}
        ) {
            EmptyView()
        }
        .appPreview()
        .environment(\.dynamicTypeSize, .accessibility3)
        view.assertSnapshot(
            layout: .defaultDevice,
            styles: .dark,
            testName: "ShowDetailsScreen_DynamicTypeAX3"
        )
    }
}
