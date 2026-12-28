import Components
import DesignSystem
import Models
import ShowDetailsUI
import SnapshotTestingLib
import SwiftUI
import XCTest

class ShowInfoViewTest: SnapshotTestCase {
    func test_ShowInfoView_Followed() {
        ShowInfoView(
            isFollowed: true,
            isInList: false,
            genres: [.init(name: "Sci-Fi"), .init(name: "Horror"), .init(name: "Action")],
            trackLabel: "Track",
            stopTrackingLabel: "Stop Tracking",
            listActionLabel: "Add To List",
            moreLabel: "More",
            rateLabel: "Rate",
            watchAgainLabel: "Watch again",
            onAddToLibrary: {},
            onAddToCustomList: {},
            onRate: {},
            onWatchAgain: {}
        )
        .padding()
        .appPreview()
        .assertSnapshot(testName: "ShowInfoView_Followed")
    }

    func test_ShowInfoView_NotFollowed() {
        ShowInfoView(
            isFollowed: false,
            isInList: false,
            genres: [.init(name: "Drama"), .init(name: "Fantasy"), .init(name: "Adventure")],
            trackLabel: "Track",
            stopTrackingLabel: "Stop Tracking",
            listActionLabel: "Add To List",
            moreLabel: "More",
            rateLabel: "Rate",
            watchAgainLabel: "Watch again",
            onAddToLibrary: {},
            onAddToCustomList: {},
            onRate: {},
            onWatchAgain: {}
        )
        .padding()
        .appPreview()
        .assertSnapshot(testName: "ShowInfoView_NotFollowed")
    }

    func test_ShowInfoView_InList() {
        ShowInfoView(
            isFollowed: true,
            isInList: true,
            genres: [.init(name: "Sci-Fi"), .init(name: "Horror"), .init(name: "Action")],
            trackLabel: "Track",
            stopTrackingLabel: "Stop Tracking",
            listActionLabel: "In List",
            moreLabel: "More",
            rateLabel: "Rate",
            watchAgainLabel: "Watch again",
            onAddToLibrary: {},
            onAddToCustomList: {},
            onRate: {},
            onWatchAgain: {}
        )
        .padding()
        .appPreview()
        .assertSnapshot(testName: "ShowInfoView_InList")
    }

    func test_ShowInfoView_AlreadyRated() {
        ShowInfoView(
            isFollowed: true,
            isInList: false,
            genres: [.init(name: "Sci-Fi"), .init(name: "Horror"), .init(name: "Action")],
            trackLabel: "Track",
            stopTrackingLabel: "Stop Tracking",
            listActionLabel: "Add To List",
            moreLabel: "More",
            rateLabel: "Rate",
            watchAgainLabel: "Watch again",
            userRating: 9,
            onAddToLibrary: {},
            onAddToCustomList: {},
            onRate: {},
            onWatchAgain: {}
        )
        .padding()
        .appPreview()
        .assertSnapshot(testName: "ShowInfoView_AlreadyRated")
    }
}
