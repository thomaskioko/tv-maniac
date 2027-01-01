import Components
import DesignSystem
import Models
import SnapshotTestingLib
import SwiftUI
import XCTest

@MainActor
class ChipViewTest: SnapshotTestCase {
    func test_ChipView() {
        ChipView(label: "Drama")
            .padding()
            .appPreview()
            .assertSnapshot(testName: "ChipView")
    }

    func test_ChipView_PageTint() {
        pills
            .pageTinted()
            .appPreview()
            .assertSnapshot(testName: "ChipView_PageTint")
    }

    func test_ChipView_PageTintAmber() {
        pills
            .pageTinted()
            .appPreview(AmberTheme())
            .assertSnapshot(styles: .dark, testName: "ChipView_PageTintAmber")
    }

    func test_ChipView_PageTintAccessibilitySize() {
        VStack {
            ChipView(label: "Action & Adventure Documentary")
            ChipView(label: "Season 1", isSelected: true, action: {})
        }
        .padding()
        .pageTinted()
        .appPreview()
        .environment(\.dynamicTypeSize, .accessibility5)
        .assertSnapshot(testName: "ChipView_PageTintAccessibilitySize")
    }

    func test_shouldReadASeasonPillAsASelectedButtonGivenItIsSelected() throws {
        let traits = try traits(of: ChipView(label: "Season 1", isSelected: true, action: {}), labelled: "Season 1")

        XCTAssertTrue(traits.contains(.button))
        XCTAssertTrue(traits.contains(.selected))
    }

    func test_shouldNotReadASeasonPillAsSelectedGivenItIsNotSelected() throws {
        let traits = try traits(of: ChipView(label: "Season 2", action: {}), labelled: "Season 2")

        XCTAssertTrue(traits.contains(.button))
        XCTAssertFalse(traits.contains(.selected))
    }

    func test_shouldNotReadAPillAsAButtonGivenItHasNoAction() throws {
        let traits = try traits(of: ChipView(label: "Drama"), labelled: "Drama")

        XCTAssertFalse(traits.contains(.button))
    }

    private var pills: some View {
        HStack {
            ChipView(label: "Season 1", isSelected: true, action: {})
            ChipView(label: "Season 2", action: {})
            ChipView(label: "Drama")
        }
        .padding()
    }

    private func traits(of view: some View, labelled label: String) throws -> UIAccessibilityTraits {
        try withNodes(of: view.appPreview()) { nodes in
            try XCTUnwrap(nodes.first { $0.accessibilityLabel == label }, "\(label) is not in the accessibility tree.").accessibilityTraits
        }
    }
}
