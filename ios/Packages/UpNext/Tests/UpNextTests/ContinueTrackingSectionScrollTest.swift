import Models
import SwiftUI
import UpNext
import XCTest

@MainActor
final class ContinueTrackingSectionScrollTest: XCTestCase {
    private let cardStep: CGFloat = 308
    private let margin: CGFloat = 16

    func test_shouldShowTheEdgeOfThePreviousCardGivenTheNextEpisodeIsAtTheMargin() async throws {
        let row = RowModel(episodes: season(1), scrollIndex: 2)
        let window = show(row)
        let scrollView = try XCTUnwrap(window.firstScrollView)

        try await assertCardAtMargin(2, in: scrollView)

        window.isHidden = true
    }

    func test_shouldScrollToTheFirstCardGivenANewSeasonStarts() async throws {
        let row = RowModel(episodes: season(1), scrollIndex: 3)
        let window = show(row)
        let scrollView = try XCTUnwrap(window.firstScrollView)
        try await assertCardAtMargin(3, in: scrollView)

        row.update(episodes: season(2), scrollIndex: 0)

        try await assertCardAtMargin(0, in: scrollView)
        window.isHidden = true
    }

    func test_shouldScrollToTheNextEpisodeGivenANewSeasonHasTheSameIndex() async throws {
        let row = RowModel(episodes: season(1), scrollIndex: 1)
        let window = show(row)
        let scrollView = try XCTUnwrap(window.firstScrollView)
        try await assertCardAtMargin(1, in: scrollView)
        scrollView.contentOffset.x += 2 * cardStep
        try await assertCardAtMargin(3, in: scrollView)

        row.update(episodes: season(2), scrollIndex: 1)

        try await assertCardAtMargin(1, in: scrollView)
        window.isHidden = true
    }

    func test_shouldShowTheNextEpisodeAtTheMarginGivenTheFirstFrameThatShowsTheRow() async {
        let row = RowModel(episodes: [], scrollIndex: 0)
        let window = show(row)

        row.update(episodes: season(1), scrollIndex: 2)

        let leftEdgeInFirstFrame = await leftEdgeInFirstFrame(ofCard: 2, in: window)
        XCTAssertEqual(leftEdgeInFirstFrame, margin)
        window.isHidden = true
    }

    func test_shouldStopWithACardAtTheMarginGivenTheRowIsSwiped() async throws {
        let row = RowModel(episodes: season(1), scrollIndex: 0)
        let window = show(row)
        let scrollView = try XCTUnwrap(window.firstScrollView)
        try await assertCardAtMargin(0, in: scrollView)

        try swipe(scrollView, toRestAt: scrollView.contentOffset.x + 1.6 * cardStep)

        XCTAssertEqual(leftEdge(ofCard: 2, in: scrollView), margin)
        window.isHidden = true
    }

    func test_shouldReachTheLastCardGivenTheRowIsSwipedToItsEnd() async throws {
        let row = RowModel(episodes: season(1), scrollIndex: 0)
        let window = show(row)
        let scrollView = try XCTUnwrap(window.firstScrollView)
        try await assertCardAtMargin(0, in: scrollView)
        let end = scrollView.contentSize.width + scrollView.adjustedContentInset.right - scrollView.bounds.width

        try swipe(scrollView, toRestAt: end)

        XCTAssertEqual(scrollView.contentOffset.x, end, accuracy: 0.5)
        window.isHidden = true
    }

    private func swipe(_ scrollView: UIScrollView, toRestAt proposedOffset: CGFloat) throws {
        let delegate = try XCTUnwrap(scrollView.delegate)
        var target = CGPoint(x: proposedOffset, y: scrollView.contentOffset.y)
        delegate.scrollViewWillBeginDragging?(scrollView)
        delegate.scrollViewWillEndDragging?(scrollView, withVelocity: CGPoint(x: 1, y: 0), targetContentOffset: &target)
        scrollView.contentOffset = target
    }

    private func leftEdgeInFirstFrame(ofCard index: Int, in window: UIWindow) async -> CGFloat? {
        let shown = expectation(description: "The row is on screen")
        var edge: CGFloat?
        let observer = CFRunLoopObserverCreateWithHandler(nil, CFRunLoopActivity.beforeWaiting.rawValue, true, .max) { observer, _ in
            MainActor.assumeIsolated {
                guard let scrollView = window.firstScrollView else { return }
                CFRunLoopObserverInvalidate(observer)
                edge = self.leftEdge(ofCard: index, in: scrollView)
                shown.fulfill()
            }
        }
        CFRunLoopAddObserver(CFRunLoopGetMain(), observer, .commonModes)
        await fulfillment(of: [shown], timeout: 3)
        return edge
    }

    private func leftEdge(ofCard index: Int, in scrollView: UIScrollView) -> CGFloat {
        (CGFloat(index) * cardStep - scrollView.contentOffset.x).rounded()
    }

    private func show(_ row: RowModel) -> UIWindow {
        let window = UIWindow(frame: CGRect(x: 0, y: 0, width: 400, height: 800))
        window.rootViewController = UIHostingController(rootView: RowHost(row: row))
        window.makeKeyAndVisible()
        window.layoutIfNeeded()
        return window
    }

    private func assertCardAtMargin(_ index: Int, in scrollView: UIScrollView, line: UInt = #line) async throws {
        let deadline = Date().addingTimeInterval(3)
        while leftEdge(ofCard: index, in: scrollView) != margin, Date() < deadline {
            try await Task.sleep(for: .milliseconds(50))
        }
        XCTAssertEqual(leftEdge(ofCard: index, in: scrollView), margin, line: line)
    }

    private func season(_ number: Int64) -> [SwiftContinueTrackingEpisode] {
        (1 ... 6).map { episode in
            SwiftContinueTrackingEpisode(
                episodeId: number * 100 + episode,
                seasonId: number,
                showId: 1,
                episodeNumber: episode,
                seasonNumber: number,
                episodeNumberFormatted: "S0\(number) | E0\(episode)",
                episodeTitle: "Circle of Life",
                imageUrl: nil,
                isWatched: false,
                daysUntilAir: nil,
                hasAired: true
            )
        }
    }
}

private extension UIView {
    var firstScrollView: UIScrollView? {
        self as? UIScrollView ?? subviews.lazy.compactMap(\.firstScrollView).first
    }
}

@MainActor
private final class RowModel: ObservableObject {
    @Published private(set) var row: (episodes: [SwiftContinueTrackingEpisode], scrollIndex: Int)

    init(episodes: [SwiftContinueTrackingEpisode], scrollIndex: Int) {
        row = (episodes, scrollIndex)
    }

    func update(episodes: [SwiftContinueTrackingEpisode], scrollIndex: Int) {
        row = (episodes, scrollIndex)
    }
}

private struct RowHost: View {
    @ObservedObject var row: RowModel

    var body: some View {
        ContinueTrackingSection(
            title: "Continue tracking",
            episodes: row.row.episodes,
            scrollIndex: row.row.scrollIndex,
            dayLabelFormat: { _ in "days" },
            tbdLabel: "TBD",
            onMarkWatched: { _ in }
        )
        .environment(\._accessibilityReduceMotion, true)
    }
}
