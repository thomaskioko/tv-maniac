import Components
import DesignSystem
import SnapshotTestingLib
import SwiftUI
import XCTest

class BadgeEpisodeRowTest: SnapshotTestCase {
    func test_BadgeEpisodeRow() {
        VStack(spacing: TvManiacSpacingScheme.default.small) {
            row(premiereLabel: "PREMIERE", newLabel: nil, watchedLabel: nil)
            row(premiereLabel: nil, newLabel: "NEW", watchedLabel: nil)
        }
        .appPreview()
        .assertSnapshot(testName: "BadgeEpisodeRow")
    }

    func test_BadgeEpisodeRow_WatchedCover() {
        row(premiereLabel: "PREMIERE", newLabel: nil, watchedLabel: "Watched S06E01 · Circle of Life")
            .appPreview()
            .assertSnapshot(testName: "BadgeEpisodeRow_WatchedCover")
    }

    private func row(premiereLabel: String?, newLabel: String?, watchedLabel: String?) -> some View {
        BadgeEpisodeRow(
            showName: "The Lion King",
            episodeNumber: "S06 | E01",
            remainingEpisodes: 7,
            episodeTitle: "Circle of Life",
            imageUrl: nil,
            premiereLabel: premiereLabel,
            newLabel: newLabel,
            watchedLabel: watchedLabel,
            onClick: {},
            onShowTitleClick: {},
            onMarkWatched: {}
        )
    }
}
