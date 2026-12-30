import DesignSystem
import Models
import SnapshotTestingLib
import SwiftUI
import UpNext
import XCTest

class ContinueTrackingSectionTest: SnapshotTestCase {
    func test_ContinueTrackingSection_MarkedCard() {
        section()
            .appPreview()
            .assertSnapshot(testName: "ContinueTrackingSection_MarkedCard")
    }

    func test_ContinueTrackingSection_MarkedCardLargeText() {
        section()
            .appPreview()
            .environment(\.dynamicTypeSize, .accessibility3)
            .assertSnapshot(testName: "ContinueTrackingSection_MarkedCardLargeText")
    }

    private func section() -> some View {
        ContinueTrackingSection(
            title: "Continue tracking",
            episodes: [
                episode(number: 1, isMarked: true),
                episode(number: 2, isMarked: false),
            ],
            scrollIndex: 0,
            dayLabelFormat: { _ in "days" },
            tbdLabel: "TBD",
            onMarkWatched: { _ in },
            updatingEpisodeIds: [1]
        )
    }

    private func episode(number: Int64, isMarked: Bool) -> SwiftContinueTrackingEpisode {
        SwiftContinueTrackingEpisode(
            episodeId: number,
            seasonId: 1,
            showId: 1,
            episodeNumber: number,
            seasonNumber: 6,
            episodeNumberFormatted: "S06 | E0\(number)",
            episodeTitle: "Circle of Life",
            imageUrl: nil,
            isWatched: isMarked,
            daysUntilAir: nil,
            hasAired: true,
            isMarkPending: isMarked,
            watchedLabel: isMarked ? "Watched S06E0\(number) · Circle of Life" : nil
        )
    }
}
