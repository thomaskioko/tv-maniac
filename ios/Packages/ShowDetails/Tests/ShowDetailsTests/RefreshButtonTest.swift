import DesignSystem
import ShowDetailsUI
import SnapshotTestingLib
import SwiftUI
import XCTest

class RefreshButtonTest: SnapshotTestCase {
    func test_RefreshButton_Idle() {
        button(isRefreshing: false).assertSnapshot(layout: .fixed(width: 80, height: 80), testName: "RefreshButton_Idle")
    }

    func test_RefreshButton_Refreshing() {
        button(isRefreshing: true).assertSnapshot(layout: .fixed(width: 80, height: 80), testName: "RefreshButton_Refreshing")
    }

    private func button(isRefreshing: Bool) -> some View {
        RefreshButton(
            isRefreshing: isRefreshing,
            refreshLabel: "Refresh",
            refreshingLabel: "Refreshing",
            onRefresh: {}
        )
        .tint(AppColorStyle.appOnSurface)
        .padding()
        .appPreview()
    }
}
