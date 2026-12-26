import Components
import DesignSystem
import Models
import SnapshotTestingLib
import SwiftUI
import XCTest

class NotificationRationaleSheetTest: SnapshotTestCase {
    func test_NotificationRationaleSheet() {
        sheet
            .padding()
            .appPreview()
            .assertSnapshot(layout: .defaultDevice, testName: "NotificationRationaleSheet")
    }

    func test_NotificationRationaleSheet_LargestText() {
        sheet
            .appPreview()
            .environment(\.dynamicTypeSize, .accessibility5)
            .assertSnapshot(layout: .defaultDevice, testName: "NotificationRationaleSheet_LargestText")
    }

    private var sheet: some View {
        NotificationRationaleSheet(
            title: "Never miss new episodes",
            message: "Get notified when episodes from your followed shows are about to air so you never miss a premiere.",
            enableButtonText: "Enable Notifications",
            dismissButtonText: "Not Now",
            onEnable: {},
            onDismiss: {}
        )
    }
}
