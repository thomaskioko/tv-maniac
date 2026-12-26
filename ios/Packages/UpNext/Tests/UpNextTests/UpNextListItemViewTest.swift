import DesignSystem
import Models
import SnapshotTestingLib
import SwiftUI
import UpNext
import XCTest

class UpNextListItemViewTest: SnapshotTestCase {
    func test_UpNextListItemView_WatchedRow() {
        rows()
            .appPreview()
            .assertSnapshot(testName: "UpNextListItemView_WatchedRow")
    }

    func test_UpNextListItemView_WatchedRowLargeText() {
        rows()
            .appPreview()
            .environment(\.dynamicTypeSize, .accessibility3)
            .assertSnapshot(testName: "UpNextListItemView_WatchedRowLargeText")
    }

    private func rows() -> some View {
        VStack(spacing: TvManiacSpacingScheme.default.small) {
            row(showId: 1, showName: "The Lion King", watchedLabel: "Watched S06E01 · Circle of Life")
            row(showId: 2, showName: "Severance", watchedLabel: nil)
        }
    }

    private func row(showId: Int64, showName: String, watchedLabel: String?) -> some View {
        UpNextListItemView(
            episode: SwiftNextEpisode(
                showId: showId,
                showName: showName,
                imageUrl: nil,
                episodeId: showId,
                episodeTitle: "Circle of Life",
                episodeNumber: "S06 | E01",
                runtime: "45 min",
                overview: "",
                remainingEpisodes: 7,
                watchedCount: 3,
                totalCount: 10,
                watchedLabel: watchedLabel
            ),
            onItemClicked: { _, _ in },
            onShowTitleClicked: { _ in },
            onMarkWatched: {}
        )
    }
}
