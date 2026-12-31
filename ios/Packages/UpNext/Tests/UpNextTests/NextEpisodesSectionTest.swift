import Components
import DesignSystem
import Models
import SnapshotTestingLib
import SwiftUI
import UpNext
import XCTest

class NextEpisodesSectionTest: SnapshotTestCase {
    func test_NextEpisodesSectionEmpty() {
        NextEpisodesSection(
            title: "Up Next",
            episodes: [],
            onEpisodeClick: { _ in },
            cardStyle: .poster
        )
        .padding()
        .appPreview()
        .assertSnapshot(testName: "NextEpisodesSectionEmpty")
    }

    func test_NextEpisodesSectionSingleEpisode() {
        NextEpisodesSection(
            title: "Up Next",
            episodes: [
                SwiftNextEpisode(
                    showId: 123,
                    showName: "The Walking Dead: Daryl Dixon",
                    imageUrl: "/still1.jpg",
                    episodeId: 456,
                    episodeTitle: "L'âme Perdue",
                    episodeNumber: "S02E01",
                    runtime: "45m",
                    overview: "Daryl washes ashore in France and struggles to piece together how he got there and why."
                ),
            ],
            onEpisodeClick: { _ in },
            cardStyle: .poster
        )
        .padding()
        .appPreview()
        .assertSnapshot(testName: "NextEpisodesSectionSingleEpisode")
    }

    func test_NextEpisodesSectionMultipleEpisodes() {
        NextEpisodesSection(
            title: "Up Next",
            episodes: [
                SwiftNextEpisode(
                    showId: 123,
                    showName: "The Walking Dead: Daryl Dixon",
                    imageUrl: "/still1.jpg",
                    episodeId: 456,
                    episodeTitle: "L'âme Perdue",
                    episodeNumber: "S02E01",
                    runtime: "45m",
                    overview: "Daryl washes ashore in France and struggles to piece together how he got there and why."
                ),
                SwiftNextEpisode(
                    showId: 124,
                    showName: "Wednesday",
                    imageUrl: "/still2.jpg",
                    episodeId: 789,
                    episodeTitle: "Wednesday's Child Is Full of Woe",
                    episodeNumber: "S02E02",
                    runtime: "50m",
                    overview: "Wednesday arrives at Nevermore Academy and immediately gets off on the wrong foot."
                ),
                SwiftNextEpisode(
                    showId: 125,
                    showName: "House of the Dragon",
                    imageUrl: "/still3.jpg",
                    episodeId: 790,
                    episodeTitle: "The Heirs of the Dragon",
                    episodeNumber: "S03E01",
                    runtime: "66m",
                    overview: "King Viserys hosts a tournament to celebrate the birth of his second child."
                ),
            ],
            onEpisodeClick: { _ in },
            cardStyle: .poster
        )
        .padding()
        .appPreview()
        .assertSnapshot(testName: "NextEpisodesSectionMultipleEpisodes")
    }

    func test_NextEpisodesSectionWithChevronOnly() {
        NextEpisodesSection(
            title: "Continue Watching",
            episodes: [
                SwiftNextEpisode(
                    showId: 123,
                    showName: "The Walking Dead: Daryl Dixon",
                    imageUrl: "/still1.jpg",
                    episodeId: 456,
                    episodeTitle: "L'âme Perdue",
                    episodeNumber: "S02E01",
                    runtime: "45m",
                    overview: "Daryl washes ashore in France and struggles to piece together how he got there and why."
                ),
                SwiftNextEpisode(
                    showId: 124,
                    showName: "Wednesday",
                    imageUrl: "/still2.jpg",
                    episodeId: 789,
                    episodeTitle: "Wednesday's Child Is Full of Woe",
                    episodeNumber: "S02E02",
                    runtime: "50m",
                    overview: "Wednesday arrives at Nevermore Academy and immediately gets off on the wrong foot."
                ),
            ],
            chevronStyle: .chevronOnly,
            onEpisodeClick: { _ in },
            cardStyle: .poster
        )
        .padding()
        .appPreview()
        .assertSnapshot(testName: "NextEpisodesSectionWithChevronOnly")
    }

    func test_NextEpisodesSectionWithChevronTitle() {
        NextEpisodesSection(
            title: "Continue Watching",
            episodes: [
                SwiftNextEpisode(
                    showId: 123,
                    showName: "The Walking Dead: Daryl Dixon",
                    imageUrl: nil,
                    episodeId: 456,
                    episodeTitle: "L'âme Perdue",
                    episodeNumber: "S02E01",
                    runtime: "45m",
                    overview: "Daryl washes ashore in France and struggles to piece together how he got there and why."
                ),
            ],
            chevronStyle: .withTitle("See All"),
            onEpisodeClick: { _ in },
            cardStyle: .poster
        )
        .padding()
        .appPreview()
        .assertSnapshot(testName: "NextEpisodesSectionWithChevronTitle")
    }

    func test_NextEpisodesSectionStyles() {
        for (style, name) in styles {
            section(cardStyle: style)
                .appPreview()
                .assertSnapshot(testName: "NextEpisodesSection\(name)")
        }
    }

    func test_NextEpisodesSectionWatchedCardInEachStyle() {
        for (style, name) in styles {
            section(episodes: [episode(number: 1, watchedLabel: "Watched S1E1 · Pilot"), episode(number: 2)], cardStyle: style)
                .appPreview()
                .assertSnapshot(testName: "NextEpisodesSection\(name)Watched")
        }
    }

    func test_NextEpisodesSectionLargeText() {
        section(episodes: [episode(number: 1, showName: "Loki"), episode(number: 2, showName: "The Walking Dead: Daryl Dixon")])
            .environment(\.dynamicTypeSize, .accessibility3)
            .frame(width: 660)
            .appPreview()
            .assertSnapshot(layout: .sizeThatFits, testName: "NextEpisodesSectionLargeText")
    }

    @MainActor
    func test_shouldShowTheCardOfTheChosenStyle() throws {
        let heights = try styles.map { style, _ in
            try withRow(section(cardStyle: style)) { row, _ in row.contentSize.height }
        }

        XCTAssertGreaterThanOrEqual(heights[0], 340)
        XCTAssertEqual(heights[1], 120)
        XCTAssertEqual(heights[2], 160)
    }

    @MainActor
    func test_shouldShowASpinnerGivenTheEpisodeOfACardIsSaving() throws {
        for style in [SwiftEpisodeCardStyle.detailed, .compact] {
            let saving = try withRow(section(cardStyle: style, updatingEpisodeIds: [1])) { _, window in spinners(in: window) }

            XCTAssertEqual(saving, 1, "\(style)")
        }
    }

    @MainActor
    func test_shouldKeepTheRowInPlaceGivenTheNextEpisodeReplacesACard() throws {
        for (style, _) in styles {
            let row = RowEpisodes(episodes: (1 ... 3).map { episode(number: $0) })

            try withRow(RowHost(row: row, cardStyle: style)) { scroll, window in
                scroll.setContentOffset(CGPoint(x: 280, y: 0), animated: false)
                settle(window)

                row.episodes[1] = episode(number: 4, showId: 2)
                settle(window)

                XCTAssertEqual(scroll.contentOffset.x, 280, "\(style)")
            }
        }
    }

    @MainActor
    func test_shouldAskForTheNextStyleGivenATapOnTheTitleRowIcon() throws {
        var taps = 0

        let size = try withNodes(of: section(onCardStyleClick: { taps += 1 }).appPreview()) { nodes in
            let icon = try XCTUnwrap(nodes.first { identifier(of: $0) == "style" }, "The title row has no icon.")
            XCTAssertEqual(icon.accessibilityLabel, "Change card style")
            _ = icon.accessibilityActivate()
            return icon.accessibilityFrame.size
        }

        XCTAssertEqual(taps, 1)
        XCTAssertGreaterThan(size.width, 43.9)
        XCTAssertGreaterThan(size.height, 43.9)
    }

    private var styles: [(SwiftEpisodeCardStyle, String)] {
        [(.detailed, "Detailed"), (.compact, "Compact"), (.poster, "Poster")]
    }

    private func section(
        episodes: [SwiftNextEpisode]? = nil,
        cardStyle: SwiftEpisodeCardStyle = .detailed,
        updatingEpisodeIds: Set<Int64> = [],
        onCardStyleClick: @escaping () -> Void = {}
    ) -> NextEpisodesSection {
        NextEpisodesSection(
            title: "Up Next",
            episodes: episodes ?? [episode(number: 1), episode(number: 2)],
            chevronStyle: .chevronOnly,
            onEpisodeClick: { _ in },
            cardStyle: cardStyle,
            cardStyleLabel: "Change card style",
            updatingEpisodeIds: updatingEpisodeIds,
            onCardStyleClick: onCardStyleClick,
            cardStyleButtonTag: "style"
        )
    }

    private func episode(
        number: Int64,
        showId: Int64? = nil,
        showName: String = "Breaking Bad",
        watchedLabel: String? = nil
    ) -> SwiftNextEpisode {
        SwiftNextEpisode(
            showId: showId ?? number,
            showName: showName,
            imageUrl: nil,
            episodeId: number,
            episodeTitle: "Pilot",
            episodeNumber: "S1E\(number)",
            runtime: "54m",
            overview: "A high school chemistry teacher turns to manufacturing methamphetamine.",
            rating: 7.5,
            watchedLabel: watchedLabel,
            airDate: "Nov 19, 2026"
        )
    }

    @MainActor
    private func withRow<Result>(_ view: some View, read: (UIScrollView, UIWindow) throws -> Result) throws -> Result {
        let window = UIWindow(frame: CGRect(x: 0, y: 0, width: 400, height: 800))
        window.rootViewController = UIHostingController(rootView: view.appPreview())
        window.makeKeyAndVisible()
        defer { window.isHidden = true }
        settle(window)
        return try read(XCTUnwrap(scrollView(in: window)), window)
    }

    @MainActor
    private func settle(_ window: UIWindow) {
        window.layoutIfNeeded()
        RunLoop.main.run(until: Date(timeIntervalSinceNow: 0.5))
    }

    private func scrollView(in view: UIView) -> UIScrollView? {
        (view as? UIScrollView) ?? view.subviews.lazy.compactMap(scrollView).first
    }

    private func spinners(in view: UIView) -> Int {
        (view is UIActivityIndicatorView ? 1 : 0) + view.subviews.reduce(0) { $0 + spinners(in: $1) }
    }
}

private final class RowEpisodes: ObservableObject {
    @Published var episodes: [SwiftNextEpisode]

    init(episodes: [SwiftNextEpisode]) {
        self.episodes = episodes
    }
}

private struct RowHost: View {
    @ObservedObject var row: RowEpisodes
    let cardStyle: SwiftEpisodeCardStyle

    var body: some View {
        NextEpisodesSection(title: "Up Next", episodes: row.episodes, onEpisodeClick: { _ in }, cardStyle: cardStyle)
    }
}
