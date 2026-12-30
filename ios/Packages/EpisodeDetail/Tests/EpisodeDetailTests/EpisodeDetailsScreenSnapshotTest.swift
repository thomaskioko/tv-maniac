@testable import EpisodeDetailUI
import SnapshotTestingLib
import SwiftUI
import XCTest

class EpisodeDetailsScreenSnapshotTest: SnapshotTestCase {
    func test_EpisodeDetails_Loading() {
        assert(.preview(isLoading: true, showName: "", episodes: [], episode: nil), height: 844, testName: "EpisodeDetails_Loading")
    }

    func test_EpisodeDetails_Error() {
        assert(
            .preview(loadError: Self.error, showName: "", episodes: [], episode: nil),
            height: 844,
            testName: "EpisodeDetails_Error"
        )
    }

    func test_EpisodeDetails_ErrorWithoutEpisode() {
        assert(
            .preview(loadError: Self.error, episode: nil, cast: [], crew: []),
            height: 844,
            testName: "EpisodeDetails_ErrorWithoutEpisode"
        )
    }

    func test_EpisodeDetails_ErrorWithoutImages() {
        assert(.preview(loadError: Self.error, episodes: [], seasonLink: ""), testName: "EpisodeDetails_ErrorWithoutImages")
    }

    func test_EpisodeDetails_Unwatched() {
        assert(.preview(), testName: "EpisodeDetails_Unwatched")
    }

    func test_EpisodeDetails_WatchedTwice() {
        assert(
            .preview(
                episode: .preview(isWatched: true, userRating: 8),
                watchHistory: .preview,
                canWatchAgain: true,
                labels: .preview(toggleWatched: "Mark unwatched")
            ),
            testName: "EpisodeDetails_WatchedTwice"
        )
    }

    func test_EpisodeDetails_NoCreditsNoImage() {
        assert(
            .preview(episode: .preview(rating: nil, overview: nil), cast: [], crew: []),
            height: 844,
            testName: "EpisodeDetails_NoCreditsNoImage"
        )
    }

    func test_EpisodeDetails_FirstEpisode() {
        assert(
            .preview(selectedEpisodeId: 1, episode: .preview(code: "S02E01", title: "Heavy Is the Crown")),
            height: 844,
            testName: "EpisodeDetails_FirstEpisode"
        )
    }

    func test_EpisodeDetails_LastEpisode() {
        assert(
            .preview(
                selectedEpisodeId: 3,
                episode: .preview(code: "S02E03", title: "Finally Got the Name Right"),
                adjacentSeason: "Next season"
            ),
            testName: "EpisodeDetails_LastEpisode"
        )
    }

    func test_EpisodeDetails_Saving() {
        assert(.preview(episode: .preview(isUpdating: true)), height: 844, testName: "EpisodeDetails_Saving")
    }

    func test_EpisodeDetails_LargeText() {
        screen(
            .preview(
                showName: "The Lord of the Rings: The Rings of Power",
                episode: .preview(isWatched: true, userRating: 8),
                watchHistory: .preview,
                canWatchAgain: true,
                adjacentSeason: "Next season",
                labels: .preview(toggleWatched: "Mark unwatched")
            )
        )
        .environment(\.dynamicTypeSize, .accessibility2)
        .appPreview()
        .assertSnapshot(layout: .fixed(width: 390, height: 2800), testName: "EpisodeDetails_LargeText")
    }

    private static let error = "Something went wrong. Please try again."

    private func screen(_ state: EpisodeDetailsScreen.State) -> EpisodeDetailsScreen {
        EpisodeDetailsScreen(state: state, toast: .constant(nil), onAction: { _ in })
    }

    private func assert(_ state: EpisodeDetailsScreen.State, height: CGFloat = 1400, testName: String) {
        screen(state)
            .appPreview()
            .assertSnapshot(layout: .fixed(width: 390, height: height), testName: testName)
    }
}
