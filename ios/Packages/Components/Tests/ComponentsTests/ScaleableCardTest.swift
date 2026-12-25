import DesignSystem
import SnapshotTestingLib
import SwiftUI
import XCTest

class ScaleableCardTest: SnapshotTestCase {
    func test_ScaleableCard_CustomShapeAndShadow() {
        ScaleableCard(
            shape: Capsule(),
            shadow: TvManiacShadowToken(color: .red, radius: 8, y: 4)
        ) {
            Color.blue
                .frame(width: 160, height: 80)
        }
        .padding()
        .assertSnapshot(layout: .sizeThatFits, testName: "ScaleableCard_CustomShapeAndShadow")
    }
}
