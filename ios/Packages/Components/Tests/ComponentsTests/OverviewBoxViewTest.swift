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

    @MainActor
    func test_shouldOfferToShowMoreGivenAShortOverviewBecomesALongOne() throws {
        try assertOffersToShowMore(ChangingOverview(before: ("Short.", 390), after: (longOverview, 390)))
    }

    @MainActor
    func test_shouldOfferToShowMoreGivenTheOverviewGetsNarrower() throws {
        try assertOffersToShowMore(ChangingOverview(before: (longOverview, 4000), after: (longOverview, 300)))
    }

    private let longOverview = String(repeating: "The story follows the origins of two iconic League champions. ", count: 5)

    @MainActor
    private func assertOffersToShowMore(_ view: some View, file: StaticString = #filePath, line: UInt = #line) throws {
        try withNodes(of: view) { nodes in
            XCTAssertTrue(
                nodes.contains { $0.accessibilityLabel?.lowercased() == "show more" },
                "No button to show more.",
                file: file,
                line: line
            )
        }
    }
}

private struct ChangingOverview: View {
    let before: (overview: String, width: CGFloat)
    let after: (overview: String, width: CGFloat)

    @State private var hasChanged = false

    var body: some View {
        let shown = hasChanged ? after : before

        OverviewBoxView(overview: shown.overview, showMoreLabel: "Show more", showLessLabel: "Show less")
            .frame(width: shown.width)
            .task {
                try? await Task.sleep(for: .milliseconds(200))
                hasChanged = true
            }
    }
}
