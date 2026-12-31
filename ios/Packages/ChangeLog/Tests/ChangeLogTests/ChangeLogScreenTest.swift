import ChangeLogUI
import DesignSystem
import SnapshotTestingLib
import SwiftUI
import XCTest

class ChangeLogScreenTest: SnapshotTestCase {
    func test_ChangeLogScreen_OneVersion() {
        screen(ChangeLogFixtures.oneVersion)
            .assertSnapshot(testName: "ChangeLogScreen_OneVersion")
    }

    func test_ChangeLogScreen_ThreeVersions() {
        screen(ChangeLogFixtures.threeVersions)
            .assertSnapshot(testName: "ChangeLogScreen_ThreeVersions")
    }

    func test_ChangeLogScreen_RightToLeft() {
        screen(ChangeLogFixtures.threeVersions)
            .environment(\.layoutDirection, .rightToLeft)
            .assertSnapshot(testName: "ChangeLogScreen_RightToLeft")
    }

    func test_ChangeLogScreen_German() {
        screen(ChangeLogFixtures.german)
            .assertSnapshot(testName: "ChangeLogScreen_German")
    }

    func test_ChangeLogScreen_GermanAccessibilitySize() {
        screen(ChangeLogFixtures.german)
            .environment(\.dynamicTypeSize, .accessibility5)
            .assertSnapshot(layout: .fixed(width: 375, height: 2600), testName: "ChangeLogScreen_GermanAccessibilitySize")
    }

    func test_ChangeLogScreen_FrenchAccessibilitySize() {
        screen(ChangeLogFixtures.french)
            .environment(\.dynamicTypeSize, .accessibility5)
            .assertSnapshot(layout: .fixed(width: 375, height: 960), testName: "ChangeLogScreen_FrenchAccessibilitySize")
    }

    private func screen(_ state: ChangeLogScreen.State) -> some View {
        NavigationStack {
            ChangeLogScreen(state: state)
        }
        .appPreview()
    }
}
