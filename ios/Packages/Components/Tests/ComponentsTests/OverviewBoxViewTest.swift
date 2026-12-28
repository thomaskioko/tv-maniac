import Components
import DesignSystem
import Models
import SnapshotTestingLib
import SwiftUI
import XCTest

class OverviewBoxViewTest: SnapshotTestCase {
    func test_overviewBoxView_collapsed() {
        OverviewBoxView(
            overview: "Set in the utopian region of Piltover and the oppressed underground of Zaun, the story follows the origins of two iconic League champions-and the power that will tear them apart. Set in the utopian region of Piltover and the oppressed underground.",
            showMoreLabel: "Mehr anzeigen",
            showLessLabel: "Weniger anzeigen"
        )
        .padding()
        .appPreview()
        .assertSnapshot(layout: .defaultDevice, testName: "OverviewBoxView_Collapsed")
    }

    func test_overviewBoxView_expanded() {
        OverviewBoxView(
            overview: "Set in the utopian region of Piltover and the oppressed underground of Zaun, the story follows the origins of two iconic League champions-and the power that will tear them apart. Set in the utopian region of Piltover and the oppressed underground.",
            showMoreLabel: "Mehr anzeigen",
            showLessLabel: "Weniger anzeigen",
            showFullText: true,
            isTruncated: false
        )
        .padding()
        .appPreview()
        .assertSnapshot(layout: .defaultDevice, testName: "OverviewBoxView_Expanded")
    }
}
