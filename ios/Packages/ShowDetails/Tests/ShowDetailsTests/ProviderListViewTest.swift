import Components
import DesignSystem
import Models
import ShowDetailsUI
import SnapshotTestingLib
import SwiftUI
import XCTest

class ProviderListViewTest: SnapshotTestCase {
    func test_ProviderListView() {
        ProviderListView(
            title: "Wo zu sehen",
            subtitle: "Bereitgestellt von JustWatch",
            items: [
                .init(
                    providerId: 123,
                    logoUrl: ""
                ),
                .init(
                    providerId: 1233,
                    logoUrl: ""
                ),
                .init(
                    providerId: 23,
                    logoUrl: ""
                ),
            ]
        )
        .appPreview()
        .assertSnapshot(testName: "ProviderList")
    }
}
