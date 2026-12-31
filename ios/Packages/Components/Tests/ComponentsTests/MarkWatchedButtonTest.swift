import Components
import DesignSystem
import SnapshotTestingLib
import SwiftUI
import XCTest

class MarkWatchedButtonTest: SnapshotTestCase {
    func test_MarkWatchedButton() {
        HStack(spacing: TvManiacSpacingScheme.default.medium) {
            MarkWatchedButton(size: 32, isWatched: false, isUpdating: false, onToggle: {})
            MarkWatchedButton(size: 32, isWatched: true, isUpdating: false, onToggle: {})
            MarkWatchedButton(size: 36, isWatched: false, isUpdating: false, onToggle: {})
        }
        .padding()
        .appPreview()
        .assertSnapshot(testName: "MarkWatchedButton")
    }
}
