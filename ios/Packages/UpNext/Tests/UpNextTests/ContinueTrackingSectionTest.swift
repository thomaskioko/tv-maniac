import DesignSystem
import Models
import SnapshotTestingLib
import SwiftUI
import UpNext
import XCTest

class ContinueTrackingSectionTest: SnapshotTestCase {
    func test_ContinueTrackingSection_WatchedRow() {
        section()
            .appPreview()
            .assertSnapshot(testName: "ContinueTrackingSection_WatchedRow")
    }

    func test_ContinueTrackingSection_WatchedRowLargeText() {
        section()
            .appPreview()
            .environment(\.dynamicTypeSize, .accessibility3)
            .assertSnapshot(testName: "ContinueTrackingSection_WatchedRowLargeText")
    }

    private func section() -> some View {
        ContinueTrackingSection(
            title: "Continue tracking",
            episodes: [
                episode(number: 1, watchedLabel: "Watched S06E01 · Circle of Life"),
                episode(number: 2, watchedLabel: nil),
            ],
            scrollIndex: 0,
            dayLabelFormat: { _ in "days" },
            tbdLabel: "TBD",
            onMarkWatched: { _ in }
        )
    }

    private func episode(number: Int64, watchedLabel: String?) -> SwiftContinueTrackingEpisode {
        SwiftContinueTrackingEpisode(
            episodeId: number,
            seasonId: 1,
            showId: 1,
            episodeNumber: number,
            seasonNumber: 6,
            episodeNumberFormatted: "S06 | E0\(number)",
            episodeTitle: "Circle of Life",
            imageUrl: nil,
            isWatched: false,
            daysUntilAir: nil,
            hasAired: true,
            watchedLabel: watchedLabel
        )
    }
}
