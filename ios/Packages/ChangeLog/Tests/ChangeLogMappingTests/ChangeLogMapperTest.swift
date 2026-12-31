import ChangeLog
import ChangeLogUI
import TvManiac
import XCTest

final class ChangeLogMapperTest: XCTestCase {
    func test_should_keep_the_kind_of_each_change_given_all_three_kinds() {
        let state = ChangeLogState(
            title: "Change log",
            backLabel: "Back",
            releases: [
                ChangeLogRelease(
                    version: "0.2.0",
                    date: "Dec 30, 2026",
                    latestLabel: "Latest",
                    changes: [
                        ChangeLogEntry(kind: .theNew, kindLabel: "New", title: "Meet the cast", subtitle: ""),
                        ChangeLogEntry(kind: .improved, kindLabel: "Improved", title: "Faster lists", subtitle: ""),
                        ChangeLogEntry(kind: .fixed, kindLabel: "Fixed", title: "Account switch", subtitle: ""),
                    ]
                ),
            ]
        )

        let changes = state.toSwift().releases.flatMap(\.changes)

        XCTAssertEqual(changes.map(\.kind), [.new, .improved, .fixed])
    }
}
