@testable import EpisodeDetailUI
import SnapshotTestingLib
import SwiftUI
import XCTest

class EpisodeDetailsScreenSnapshotTest: SnapshotTestCase {
    func test_EpisodeDetails_Loading() {
        assert(.preview(isLoading: true, showName: "", episodes: [], episode: nil), height: 844, testName: "EpisodeDetails_Loading")
    }

    func test_EpisodeDetails_Refreshing() {
        assert(.preview(isRefreshing: true), height: 844, testName: "EpisodeDetails_Refreshing")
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
                episode: .preview(isWatched: true, toggleLabel: "Mark unwatched", userRating: 8),
                watchHistory: .preview,
                canWatchAgain: true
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
                episode: .preview(isWatched: true, toggleLabel: "Mark unwatched", userRating: 8),
                watchHistory: .preview,
                canWatchAgain: true,
                adjacentSeason: "Next season"
            )
        )
        .environment(\.dynamicTypeSize, .accessibility2)
        .appPreview()
        .assertSnapshot(layout: .fixed(width: 390, height: 2800), testName: "EpisodeDetails_LargeText")
    }

    func test_EpisodeDetails_NextEpisodeLoading() {
        assert(
            .preview(episodes: Self.pagesWithInfo, episode: nil, cast: [], crew: []),
            height: 844,
            testName: "EpisodeDetails_NextEpisodeLoading"
        )
    }

    func test_EpisodeDetails_NextEpisodeRefreshing() {
        assert(
            .preview(isRefreshing: true, episodes: Self.pagesWithInfo, episode: nil, cast: [], crew: []),
            height: 844,
            testName: "EpisodeDetails_NextEpisodeRefreshing"
        )
    }

    func test_EpisodeDetails_SwipeMiddle() {
        screen(
            .preview(episodes: Self.pagesWithInfo, episode: .preview(overview: "Jinx lies low."), cast: [], crew: [])
        )
        .background(RowDrag(pages: 0.5))
        .appPreview()
        .assertSnapshot(layout: .fixed(width: 390, height: 844), settleSystemSearch: true, testName: "EpisodeDetails_SwipeMiddle")
    }

    private static let pagesWithInfo = [
        EpisodePage(id: 1, imageUrl: nil, info: .preview(code: "S02E01", title: "Heavy Is the Crown")),
        EpisodePage(id: 2, imageUrl: nil, info: .preview()),
        EpisodePage(
            id: 3,
            imageUrl: nil,
            info: .preview(
                code: "S02E03",
                title: "Finally Got the Name Right",
                overview: String(repeating: "Caitlyn doubles down on her hunt for Jinx. ", count: 8)
            )
        ),
    ]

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

private struct RowDrag: UIViewRepresentable {
    let pages: CGFloat

    func makeUIView(context _: Context) -> RowDragView {
        RowDragView(pages: pages)
    }

    func updateUIView(_: RowDragView, context _: Context) {}
}

private final class RowDragView: UIView {
    private let pages: CGFloat
    private var isScheduled = false

    init(pages: CGFloat) {
        self.pages = pages
        super.init(frame: .zero)
    }

    @available(*, unavailable)
    required init?(coder _: NSCoder) {
        fatalError("init(coder:) has not been implemented")
    }

    override func didMoveToWindow() {
        super.didMoveToWindow()
        guard window != nil, !isScheduled else { return }
        isScheduled = true
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.5) { [weak self] in self?.drag() }
    }

    private func drag() {
        guard let window else { return }
        let rows = scrollViews(window).filter { $0.contentSize.width > $0.bounds.width }
        guard let row = rows.min(by: { $0.convert($0.bounds, to: nil).minY < $1.convert($1.bounds, to: nil).minY }) else {
            return
        }
        let step = row.bounds.width - row.adjustedContentInset.left - row.adjustedContentInset.right + 8
        row.contentOffset.x += pages * step
    }

    private func scrollViews(_ view: UIView) -> [UIScrollView] {
        [view as? UIScrollView].compactMap(\.self) + view.subviews.flatMap(scrollViews)
    }
}
