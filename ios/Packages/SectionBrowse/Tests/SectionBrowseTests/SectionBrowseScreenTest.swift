import Components
import DesignSystem
import Models
import SectionBrowseUI
import SnapshotTestingLib
import SwiftUI
import XCTest

class SectionBrowseScreenTest: SnapshotTestCase {
    private static let error = "Couldn't load shows."
    private static let shows: [SwiftShow] = [
        .init(showId: 1, title: "Loki", posterUrl: nil, inLibrary: false, score: 8.2),
        .init(showId: 2, title: "Star Wars: Maul - Shadow Lord", posterUrl: nil, inLibrary: true, score: 7.5),
        .init(showId: 3, title: "Andor", posterUrl: nil, inLibrary: false),
        .init(showId: 4, title: "Severance", posterUrl: nil, inLibrary: false, score: 8.7),
    ]
    private let all = row("all", "All")
    private let genres = [row("genre:action", "Action"), row("genre:comedy", "Comedy"), row("genre:drama", "Drama")]

    func test_SectionBrowseScreen_Content() {
        assertScreen(rows: [all] + genres, testName: "SectionBrowseScreen_Content")
    }

    func test_SectionBrowseScreen_GenresLoading() {
        assertScreen(
            rows: [.init(id: "all", title: "All", shows: [], isLoading: true)],
            isLoadingRows: true,
            testName: "SectionBrowseScreen_GenresLoading"
        )
    }

    func test_SectionBrowseScreen_RowsLoading() {
        let loading = genres.map { SectionBrowseScreen.Row(id: $0.id, title: $0.title, shows: [], isLoading: true) }
        assertScreen(rows: [all] + loading, testName: "SectionBrowseScreen_RowsLoading")
    }

    func test_SectionBrowseScreen_RowError() {
        let failed = SectionBrowseScreen.Row(id: "genre:action", title: "Action", shows: [], error: Self.error)
        assertScreen(rows: [all, failed] + genres.dropFirst(), testName: "SectionBrowseScreen_RowError")
    }

    func test_SectionBrowseScreen_GenresError() {
        assertScreen(rows: [all], loadError: Self.error, testName: "SectionBrowseScreen_GenresError")
    }

    func test_SectionBrowseScreen_PageError() {
        assertScreen(
            rows: [.init(id: "all", title: "All", shows: [], error: Self.error)],
            loadError: Self.error,
            testName: "SectionBrowseScreen_PageError"
        )
    }

    func test_SectionBrowseScreen_Empty() {
        assertScreen(rows: [], testName: "SectionBrowseScreen_Empty")
    }

    private static func row(_ id: String, _ title: String) -> SectionBrowseScreen.Row {
        .init(id: id, title: title, shows: shows)
    }

    private func assertScreen(
        rows: [SectionBrowseScreen.Row],
        isLoadingRows: Bool = false,
        loadError: String? = nil,
        testName: String
    ) {
        NavigationStack {
            SectionBrowseScreen(
                state: .init(
                    title: "Trending Today",
                    subtitle: "By genre",
                    systemImage: "theatermasks",
                    headerImageUrl: nil,
                    rows: rows,
                    isLoadingRows: isLoadingRows,
                    loadError: loadError,
                    seeAllLabel: "See All",
                    retryLabel: "Retry",
                    backLabel: "Back",
                    emptyText: "Nothing to show",
                    captionLabels: .init(scoreFormat: { "Score \($0)" }, inLibrary: "In your library")
                ),
                toast: .constant(nil),
                onAction: { _ in }
            )
        }
        .appPreview()
        .assertSnapshot(layout: .defaultDevice, testName: testName)
    }
}
