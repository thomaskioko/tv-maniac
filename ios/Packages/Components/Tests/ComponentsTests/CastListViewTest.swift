import Components
import DesignSystem
import Models
import SnapshotTestingLib
import SwiftUI
import XCTest

class CastListViewTest: SnapshotTestCase {
    func test_CastListView() {
        CastListView(
            title: "Besetzung",
            casts: [
                .init(
                    castId: 123,
                    name: "Rosario Dawson",
                    characterName: "Claire Temple",
                    profileUrl: "",
                    episodeCount: nil
                ),
                .init(
                    castId: 1234,
                    name: "Hailee Steinfeld",
                    characterName: "Kate Bishop of the Young Avengers",
                    profileUrl: "",
                    episodeCount: "6 Episodes"
                ),
                .init(
                    castId: 1235,
                    name: "内田夕夜",
                    characterName: "Yuuya Uchida",
                    profileUrl: "",
                    episodeCount: "1 Episode"
                ),
            ]
        )
        .appPreview()
        .assertSnapshot(testName: "CastListView")
    }
}
