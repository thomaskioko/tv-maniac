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
        XCTAssertEqual(spinners(givenASaveOf: 1), 0)
        XCTAssertEqual(spinners(givenASaveOf: 2), 1)
    }

    @MainActor
    private func spinners(givenASaveOf episodeId: Int64) -> Int {
        let window = UIWindow(frame: CGRect(x: 0, y: 0, width: 700, height: 400))
        window.rootViewController = UIHostingController(
            rootView: ContinueTrackingSection(
                title: "Continue tracking",
                episodes: [
                    episode(number: 1, isMarked: true, watchedLabel: nil),
                    episode(number: 2, isMarked: false),
                ],
                scrollIndex: 0,
                cardStyle: .compact,
                dayLabelFormat: { _ in "days" },
                tbdLabel: "TBD",
                onMarkWatched: { _ in },
                updatingEpisodeIds: [episodeId]
            )
            .appPreview()
        )
        window.makeKeyAndVisible()
        defer { window.isHidden = true }
        window.layoutIfNeeded()
        RunLoop.main.run(until: Date(timeIntervalSinceNow: 0.5))

        return spinners(in: window)
    }

    func test_ContinueTrackingSection_PosterRow() {
        row(
            episodes: [
                posterEpisode(number: 5, isWatched: true),
                posterEpisode(number: 6, isWatched: false),
                posterEpisode(number: 7, isWatched: false, daysUntilAir: 7),
            ],
            cardStyle: .poster,
            cardStyleLabel: "Change card style"
        )
        .appPreview()
        .assertSnapshot(layout: .fixed(width: 940, height: 240), testName: "ContinueTrackingSection_PosterRow")
    }

    @MainActor
    func test_ContinueTrackingSection_DetailedRowLargeText() {
        row(
            episodes: [
                detailedEpisode(number: 1, airDate: "Nov 19, 2026", badge: "Up Next"),
                detailedEpisode(number: 2, airDate: nil, badge: nil),
            ],
            cardStyle: .detailed,
            cardStyleLabel: "Change card style"
        )
        .appPreview()
        .environment(\.dynamicTypeSize, .accessibility3)
        .assertSnapshot(layout: .fixed(width: 640, height: 720), testName: "ContinueTrackingSection_DetailedRowLargeText")
    }

    @MainActor
    func test_shouldShowTheCardOfTheChosenStyle() throws {
        let detailed = try cardSize(of: .detailed)
        let compact = try cardSize(of: .compact)
        let poster = try cardSize(of: .poster)

        XCTAssertEqual(detailed.width, 300)
        XCTAssertGreaterThanOrEqual(detailed.height, 340)
        XCTAssertEqual(compact, CGSize(width: 300, height: 120))
        XCTAssertEqual(poster, CGSize(width: 300, height: 160))
    }

    @MainActor
    private func cardSize(of style: SwiftEpisodeCardStyle) throws -> CGSize {
        let window = UIWindow(frame: CGRect(x: 0, y: 0, width: 400, height: 800))
        window.rootViewController = UIHostingController(rootView: row(cardStyle: style).appPreview())
        window.makeKeyAndVisible()
        defer { window.isHidden = true }
        window.layoutIfNeeded()
        RunLoop.main.run(until: Date(timeIntervalSinceNow: 0.5))
        return try XCTUnwrap(scrollView(in: window)).contentSize
    }

    private func scrollView(in view: UIView) -> UIScrollView? {
        (view as? UIScrollView) ?? view.subviews.lazy.compactMap(scrollView).first
    }

    @MainActor
    func test_shouldAskForTheNextStyleGivenATapOnTheTitleRowIcon() throws {
        var taps = 0

        let size = try withNodes(of: row(cardStyleLabel: "Change card style", onCardStyleClick: { taps += 1 }).appPreview()) { nodes in
            let icon = try XCTUnwrap(nodes.first { identifier(of: $0) == "style" }, "The title row has no icon.")
            XCTAssertEqual(icon.accessibilityLabel, "Change card style")
            _ = icon.accessibilityActivate()
            return icon.accessibilityFrame.size
        }

        XCTAssertEqual(taps, 1)
        XCTAssertGreaterThanOrEqual(size.width, 44)
        XCTAssertGreaterThanOrEqual(size.height, 44)
    }

    @MainActor
    func test_shouldHaveNoSectionTagGivenTheRowIsEmpty() throws {
        let shown = try withNodes(of: row(cardStyle: .detailed).appPreview()) { nodes in
            nodes.contains { identifier(of: $0) == "section" }
        }
        let empty = try withNodes(of: row(episodes: [], cardStyle: .detailed).appPreview()) { nodes in
            nodes.contains { identifier(of: $0) == "section" }
        }

        XCTAssertTrue(shown)
        XCTAssertFalse(empty)
    }

    private func row(
        episodes: [SwiftContinueTrackingEpisode]? = nil,
        cardStyle: SwiftEpisodeCardStyle = .detailed,
        cardStyleLabel: String = "",
        onCardStyleClick: @escaping () -> Void = {}
    ) -> ContinueTrackingSection {
        let episodes = episodes ?? [episode(number: 1, isMarked: false)]
        return ContinueTrackingSection(
            title: "Continue tracking",
            episodes: episodes,
            scrollIndex: 0,
            cardStyle: cardStyle,
            cardStyleLabel: cardStyleLabel,
            dayLabelFormat: { _ in "days" },
            tbdLabel: "TBD",
            markWatchedLabel: "Mark watched",
            markUnwatchedLabel: "Mark unwatched",
            markWatchedLongPressLabel: "Custom watch date",
            moreLabel: "More",
            watchedMarkLabel: "Watched",
            onCardStyleClick: onCardStyleClick,
            onMarkWatched: { _ in },
            sectionTag: "section",
            cardStyleButtonTag: "style"
        )
    }

    private func posterEpisode(number: Int64, isWatched: Bool, daysUntilAir: Int64? = nil) -> SwiftContinueTrackingEpisode {
        SwiftContinueTrackingEpisode(
            episodeId: number,
            seasonId: 1,
            showId: 1,
            episodeNumber: number,
            seasonNumber: 1,
            episodeNumberFormatted: "S01 | E0\(number)",
            episodeTitle: "Circle of Life",
            imageUrl: nil,
            isWatched: isWatched,
            daysUntilAir: daysUntilAir,
            hasAired: daysUntilAir == nil,
            runtime: "54m"
        )
    }

    private func detailedEpisode(number: Int64, airDate: String?, badge: String?) -> SwiftContinueTrackingEpisode {
        SwiftContinueTrackingEpisode(
            episodeId: number,
            seasonId: 1,
            showId: 1,
            episodeNumber: number,
            seasonNumber: 1,
            episodeNumberFormatted: "S01 | E0\(number)",
            episodeTitle: "Circle of Life",
            imageUrl: nil,
            isWatched: false,
            daysUntilAir: nil,
            hasAired: true,
            badge: badge.map { SwiftEpisodeCardBadge(type: .upNext, label: $0) },
            airDate: airDate,
            runtime: "54m",
            rating: 7.5
        )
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
            cardStyle: .compact,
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
