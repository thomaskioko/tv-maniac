import Components
import DesignSystem
import SnapshotTestingLib
import SwiftUI
import XCTest

class PosterEpisodeCardTest: SnapshotTestCase {
    func test_PosterEpisodeCard() {
        PosterEpisodeCard(
            showName: "The Walking Dead: Daryl Dixon",
            episodeNumber: "S02E01",
            imageUrl: nil,
            runtime: "45 min",
            longPressLabel: "More",
            onClick: {},
            onLongClick: {}
        )
        .padding()
        .appPreview()
        .assertSnapshot(testName: "PosterEpisodeCard")
    }
}
