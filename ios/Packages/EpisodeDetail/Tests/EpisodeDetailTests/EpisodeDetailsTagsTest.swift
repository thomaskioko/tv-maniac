@testable import EpisodeDetailUI
import SwiftUI
import XCTest

final class EpisodeDetailsTagsTest: AccessibilityHostTestCase {
    func test_shouldTagTheLoadingIndicatorGivenNothingIsSaved() {
        showScreen(.preview(isLoading: true, showName: "", episodes: [], episode: nil))

        assertTagged(["backButton", "loading"])
        XCTAssertFalse(identifiers().contains("refreshing"))
    }

    func test_shouldTagTheRetryButtonGivenTheLoadFailed() {
        showScreen(.preview(loadError: "Failed", episodes: [], episode: nil))
        assertTagged(["retryButton"])

        showList(.preview(loadError: "Failed"))
        assertTagged(["retryButton"])
    }

    func test_shouldTagTheIndicatorAndShowTitleGivenAnUnwatchedEpisodeRefreshes() {
        showScreen(.preview(isRefreshing: true))

        assertTagged(["refreshing", "showTitle"])
    }

    func test_shouldTagTheImageRowSummaryWatchAgainAndSeasonLinksGivenAWatchedEpisode() {
        showList(
            .preview(
                episode: .preview(isWatched: true),
                watchHistory: .preview,
                canWatchAgain: true,
                adjacentSeason: "Next season"
            )
        )

        assertTagged([
            "imageRow", "title", "score", "pill", "checkButton", "rateButton", "watchAgain", "seasonLink", "adjacentSeason",
        ])
    }

    func test_shouldTagThePickerGivenItsEpisodesAreShown() {
        showPicker(.preview())

        assertTagged(["picker", "pickerClose", "pickerSeasonButton", "pickerStyleSwitch", "pickerNumbers", "pickerImages"])

        host(
            EpisodePickerCells(
                episodes: .preview(),
                style: .images,
                columns: 3,
                tags: .named,
                selectedEpisodeId: 4,
                isSelectedWatched: false,
                onSelected: { _ in }
            )
        )
        assertTagged(["pickerGrid", "pickerEpisode4"])
    }

    func test_shouldTagThePickerGivenItLoadsFailsOrListsTheSeasons() {
        showPicker(.preview(episodes: [], isLoading: true))
        assertTagged(["pickerLoading"])

        host(EpisodePickerStatus(error: "Failed", labels: .preview, tags: .named, onRetry: {}))
        assertTagged(["pickerRetry"])

        showPicker(.preview(isChoosingSeason: true))
        assertTagged(["pickerBack"])

        host(EpisodePickerSeasonRows(seasons: .preview, tags: .named, onAction: { _ in }))
        assertTagged(["pickerSeason1"])
    }

    private func identifiers() -> Set<String> {
        let identifier = #selector(getter: UIAccessibilityIdentification.accessibilityIdentifier)
        return Set(nodes().filter { $0.responds(to: identifier) }.compactMap { $0.perform(identifier)?.takeUnretainedValue() as? String })
    }

    private func assertTagged(_ expected: Set<String>, file: StaticString = #filePath, line: UInt = #line) {
        XCTAssertEqual(expected.subtracting(identifiers()), [], "These tags are missing.", file: file, line: line)
    }

    private func showScreen(_ state: EpisodeDetailsScreen.State) {
        host(EpisodeDetailsScreen(state: state, tags: .named, toast: .constant(nil), onAction: { _ in }))
    }

    private func showList(_ state: EpisodeDetailsScreen.State) {
        host(EpisodeDetailsList(state: state, tags: .named, onAction: { _ in }))
    }

    private func showPicker(_ picker: EpisodePicker) {
        host(
            EpisodePickerSheet(
                picker: picker,
                labels: .preview,
                tags: .named,
                selectedEpisodeId: 4,
                isSelectedWatched: false,
                isWide: false,
                onAction: { _ in }
            )
        )
    }
}

private extension EpisodeDetailsTags {
    static let named = EpisodeDetailsTags(
        backButton: "backButton",
        refreshing: "refreshing",
        showTitle: "showTitle",
        imageRow: "imageRow",
        title: "title",
        checkButton: "checkButton",
        watchMenuButton: { "watchMenu\($0)" },
        pill: "pill",
        pickerClose: "pickerClose",
        pickerSeasonButton: "pickerSeasonButton",
        pickerSeason: { "pickerSeason\($0)" },
        pickerEpisode: { "pickerEpisode\($0)" },
        loading: "loading",
        retryButton: "retryButton",
        score: "score",
        rateButton: "rateButton",
        changeDate: "changeDate",
        removeWatch: "removeWatch",
        watchAgain: "watchAgain",
        seasonLink: "seasonLink",
        adjacentSeason: "adjacentSeason",
        picker: "picker",
        pickerBack: "pickerBack",
        pickerStyleSwitch: "pickerStyleSwitch",
        pickerNumbers: "pickerNumbers",
        pickerImages: "pickerImages",
        pickerGrid: "pickerGrid",
        pickerLoading: "pickerLoading",
        pickerRetry: "pickerRetry",
        castCard: { "castCard\($0)" }
    )
}
