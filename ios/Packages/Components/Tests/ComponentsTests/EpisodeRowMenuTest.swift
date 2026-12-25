@testable import Components
import XCTest

class EpisodeRowMenuTest: XCTestCase {
    func test_EpisodeRowMenu_StartsASectionAtEachItemThatStartsAGroup() {
        let items = [
            EpisodeRowMenuItem(id: "MarkWatched", label: "Mark watched"),
            EpisodeRowMenuItem(id: "MarkSeason", label: "Mark season watched"),
            EpisodeRowMenuItem(id: "OpenShow", label: "Open show", startsGroup: true),
            EpisodeRowMenuItem(id: "StopTracking", label: "Stop Tracking", startsGroup: true),
        ]

        XCTAssertEqual(items.groups.map { $0.map(\.id) }, [["MarkWatched", "MarkSeason"], ["OpenShow"], ["StopTracking"]])
    }

    func test_EpisodeRowMenu_HasNoSectionWithoutItems() {
        XCTAssertTrue([EpisodeRowMenuItem]().groups.isEmpty)
    }
}
