import Components
import DesignSystem
import SnapshotTestingLib
import SwiftUI
import XCTest

@MainActor
class ProgressEpisodeRowTest: SnapshotTestCase {
    func test_ProgressEpisodeRow_States() {
        VStack(spacing: TvManiacSpacingScheme.default.small) {
            row()
            row(newSeasonLabel: "New Season")
            row(watchedCount: 0, showProgressBar: false)
            row(remainingEpisodes: 0, runtime: nil, episodeTitle: nil, watchedCount: 10, timeLeft: nil)
            row(remainingEpisodes: 0, watchedCount: 0, totalCount: 0, timeLeft: nil)
        }
        .appPreview()
        .assertSnapshot(testName: "ProgressEpisodeRow_States")
    }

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

    func test_ProgressEpisodeRow_GermanSmallPhone() {
        row(remainingEpisodes: 270, watchedCount: 186, totalCount: 456, timeLeft: "Noch 117h 38m", newSeasonLabel: "Neue Staffel")
            .frame(width: 320)
            .appPreview()
            .assertSnapshot(testName: "ProgressEpisodeRow_GermanSmallPhone")
    }

    func test_shouldShowThePosterOfTheShow() throws {
        let poster = try flatImageUrl(.testImage, size: CGSize(width: 120, height: 180))
        let hosted = HostedView(row(imageUrl: poster).frame(maxHeight: .infinity, alignment: .top), size: CGSize(width: 400, height: 200))
        hosted.settle()

        XCTAssertTrue(hosted.pixel(x: 50, y: 60).isClose(to: .testImage), "\(hosted.pixel(x: 50, y: 60))")
    }

    func test_shouldGiveVoiceOverTheWholeRowAndTheCheckButton() throws {
        try withNodes(of: row(menuItems: [EpisodeRowMenuItem(id: "OpenShow", label: "Open show")])) { nodes in
            let labels = nodes.compactMap(\.accessibilityLabel).filter { !$0.isEmpty }
            XCTAssertEqual(labels, ["The Lion King, S06E01", "Mark watched"])
            let check = try XCTUnwrap(nodes.first { $0.accessibilityLabel == "Mark watched" })
            XCTAssertEqual(check.accessibilityCustomActions?.map(\.name), ["Custom watch date"])
        }
    }

    private func rows() -> some View {
        VStack(spacing: TvManiacSpacingScheme.default.small) {
            row(watchedLabel: "Watched S06E01 · Circle of Life")
            row(newSeasonLabel: "New Season")
        }
    }

    private func row(
        remainingEpisodes: Int64 = 7,
        runtime: String? = "1h 16m",
        episodeTitle: String? = "Circle of Life",
        imageUrl: String? = nil,
        watchedCount: Int64 = 3,
        totalCount: Int64 = 10,
        showProgressBar: Bool = true,
        timeLeft: String? = "5h 15m left",
        newSeasonLabel: String? = nil,
        watchedLabel: String? = nil,
        menuItems: [EpisodeRowMenuItem] = []
    ) -> some View {
        ProgressEpisodeRow(
            showName: "The Lion King",
            episodeNumber: "S06E01",
            remainingEpisodes: remainingEpisodes,
            runtime: runtime,
            episodeTitle: episodeTitle,
            imageUrl: imageUrl,
            watchedCount: watchedCount,
            totalCount: totalCount,
            showProgressBar: showProgressBar,
            timeLeft: timeLeft,
            newSeasonLabel: newSeasonLabel,
            contentDescription: "The Lion King, S06E01",
            markWatchedLabel: "Mark watched",
            markWatchedLongPressLabel: "Custom watch date",
            watchedLabel: watchedLabel,
            menuItems: menuItems,
            onClick: {},
            onShowTitleClick: {},
            onMarkWatched: {},
            onMarkWatchedLongPress: {}
        )
    }
}
