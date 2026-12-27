@testable import EpisodeDetailUI
import SwiftUI
import XCTest

final class EpisodeImageRowTest: AccessibilityHostTestCase {
    func test_shouldSelectTheNextAndThePreviousEpisodeGivenAScreenReaderAdjustsTheRow() throws {
        var selected: [Int64] = []
        host(
            EpisodeImageRow(
                pages: EpisodeDetailsScreen.State.preview.episodes,
                selectedEpisodeId: 2,
                isSelectedWatched: false,
                label: "S02E02, Watch It All Burn",
                testTag: nil,
                onSelected: { selected.append($0) }
            )
        )

        let row = try node("S02E02, Watch It All Burn")
        XCTAssertTrue(row.accessibilityTraits.contains(.adjustable))
        row.accessibilityIncrement()
        row.accessibilityDecrement()

        XCTAssertEqual(selected, [3, 1])
    }
}
