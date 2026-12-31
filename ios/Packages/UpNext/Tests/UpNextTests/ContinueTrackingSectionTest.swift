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

    @MainActor
    func test_shouldShowASpinnerOnlyGivenASaveWithNoPendingMark() {
        let window = UIWindow(frame: CGRect(x: 0, y: 0, width: 700, height: 400))
        window.rootViewController = UIHostingController(
            rootView: ContinueTrackingSection(
                title: "Continue tracking",
                episodes: [
                    episode(number: 1, isMarked: true, watchedLabel: nil),
                    episode(number: 2, isMarked: false),
                ],
                scrollIndex: 0,
                dayLabelFormat: { _ in "days" },
                tbdLabel: "TBD",
                onMarkWatched: { _ in },
                updatingEpisodeIds: [1, 2]
            )
            .appPreview()
        )
        window.makeKeyAndVisible()
        defer { window.isHidden = true }
        window.layoutIfNeeded()
        RunLoop.main.run(until: Date(timeIntervalSinceNow: 0.5))

        XCTAssertEqual(spinners(in: window), 1)
    }

    private func spinners(in view: UIView) -> Int {
        (view is UIActivityIndicatorView ? 1 : 0) + view.subviews.reduce(0) { $0 + spinners(in: $1) }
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
        episode(number: number, isMarked: isMarked, watchedLabel: isMarked ? "Watched S06E0\(number) · Circle of Life" : nil)
    }

    private func episode(number: Int64, isMarked: Bool, watchedLabel: String?) -> SwiftContinueTrackingEpisode {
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
            watchedLabel: watchedLabel
        )
    }
}
