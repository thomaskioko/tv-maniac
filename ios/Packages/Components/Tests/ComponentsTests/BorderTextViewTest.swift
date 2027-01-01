import Components
import DesignSystem
import Models
import SnapshotTestingLib
import SwiftUI
import XCTest

class BorderTextViewTest: SnapshotTestCase {
    func test_BorderTextView() {
        BorderTextView(text: "2024")
            .padding()
            .appPreview()
            .assertSnapshot(testName: "BorderTextView")
    }

    func test_BorderTextView_PageTint() {
        status
            .pageTinted()
            .appPreview()
            .assertSnapshot(testName: "BorderTextView_PageTint")
    }

    func test_BorderTextView_PageTintAmber() {
        status
            .pageTinted()
            .appPreview(AmberTheme())
            .assertSnapshot(styles: .dark, testName: "BorderTextView_PageTintAmber")
    }

    func test_BorderTextView_Tinted() {
        BorderTextView(
            text: "Continuing",
            colorOpacity: 0.12,
            borderOpacity: 0.12,
            weight: .bold
        )
        .padding()
        .appPreview()
        .assertSnapshot(testName: "BorderTextView_Tinted")
    }

    private var status: some View {
        BorderTextView(
            text: "Continuing",
            colorOpacity: 0.12,
            borderOpacity: 0.12,
            weight: .bold
        )
        .padding()
    }
}
