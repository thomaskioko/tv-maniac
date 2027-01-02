@testable import Components
import DesignSystem
import SnapshotTestingLib
import SwiftUI
import XCTest

class CircularIndicatorTest: SnapshotTestCase {
    func test_CircularIndicator_EdgeDot() {
        CircularIndicator(totalItems: 15, currentIndex: 0, isDragging: false)
            .padding()
            .appPreview()
            .assertSnapshot(testName: "CircularIndicator_EdgeDot")
    }
}
