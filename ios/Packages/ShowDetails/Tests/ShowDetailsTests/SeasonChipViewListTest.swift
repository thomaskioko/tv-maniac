import Components
import DesignSystem
import Models
import ShowDetailsUI
import SnapshotTestingLib
import SwiftUI
import XCTest

class SeasonChipViewListTest: SnapshotTestCase {
    func test_SeasonChipViewList() {
        SeasonChipViewList(
            title: "Alle Staffeln",
            items: [
                .init(tvShowId: 23, seasonId: 23, seasonNumber: 1, name: "Season 1"),
                .init(tvShowId: 123, seasonId: 123, seasonNumber: 2, name: "Season 2"),
            ],
            onClick: { _ in }
        )
        .padding()
        .appPreview()
        .assertSnapshot(testName: "SeasonChipViewList")
    }
}
