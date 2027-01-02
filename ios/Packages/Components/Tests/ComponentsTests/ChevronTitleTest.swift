import Components
import DesignSystem
import Models
import SnapshotTestingLib
import SwiftUI
import XCTest

class ChevronTitleTest: SnapshotTestCase {
    func test_ChevronTitle() {
        ChevronTitle(title: "Coming Soon")
            .padding()
            .appPreview()
            .assertSnapshot(testName: "ChevronTitle")
    }

    func test_ChevronTitleWithChevronTitle() {
        ChevronTitle(title: "Coming Soon", chevronStyle: .withTitle("See All"))
            .padding()
            .appPreview()
            .assertSnapshot(testName: "ChevronTitleWithChevronTitle")
    }

    func test_ChevronTitleWithSubTitle() {
        ChevronTitle(title: "Coming Soon", subtitle: "From Watchlist")
            .padding()
            .appPreview()
            .assertSnapshot(testName: "ChevronTitleWithSubTitle")
    }

    func test_ChevronTitleWithSubTitleAndChevronTitle() {
        ChevronTitle(title: "Coming Soon", subtitle: "From Watchlist", chevronStyle: .withTitle("See All"))
            .padding()
            .appPreview()
            .assertSnapshot(testName: "ChevronTitleWithSubTitleAndChevronTitle")
    }
}
