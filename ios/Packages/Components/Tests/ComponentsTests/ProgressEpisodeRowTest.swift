import Components
import DesignSystem
import SnapshotTestingLib
import SwiftUI
import XCTest

class ProgressEpisodeRowTest: SnapshotTestCase {
    func test_ProgressEpisodeRow_WatchedRow() {
        rows()
            .appPreview()
            .assertSnapshot(testName: "ProgressEpisodeRow_WatchedRow")
    }

    func test_ProgressEpisodeRow_WatchedRowLargeText() {
        rows()
            .appPreview()
            .environment(\.dynamicTypeSize, .accessibility3)
            .assertSnapshot(testName: "ProgressEpisodeRow_WatchedRowLargeText")
    }

    private func rows() -> some View {
        VStack(spacing: TvManiacSpacingScheme.default.small) {
            row(showName: "The Lion King", watchedLabel: "Watched S06E01 · Circle of Life")
            row(showName: "Severance", watchedLabel: nil)
        }
    }

    private func row(showName: String, watchedLabel: String?) -> some View {
        ProgressEpisodeRow(
            showName: showName,
            episodeNumber: "S06 | E01",
            remainingEpisodes: 7,
            runtime: "45 min",
            episodeTitle: "Circle of Life",
            imageUrl: nil,
            watchedCount: 3,
            totalCount: 10,
            watchedLabel: watchedLabel,
            onClick: {},
            onShowTitleClick: {},
            onMarkWatched: {}
        )
    }
}
