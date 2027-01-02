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

    func test_SectionBrowseScreen_Months() {
        let shows: [SwiftShow] = [
            .init(showId: 1, title: "Lanterns", posterUrl: nil, inLibrary: false, date: "Jan 15"),
            .init(showId: 2, title: "The Night Manager", posterUrl: nil, inLibrary: true, date: "Jan 18"),
            .init(showId: 3, title: "Andor", posterUrl: nil, inLibrary: false, date: "Jan 20"),
        ]
        let months = ["December", "January 2027", "February 2027"]
        assertScreen(
            title: "Coming Soon",
            subtitle: "By month",
            systemImage: "calendar",
            rows: months.map { .init(id: $0, title: $0, shows: shows) },
            testName: "SectionBrowseScreen_Months"
        )
    }

    private static func row(_ id: String, _ title: String) -> SectionBrowseScreen.Row {
        .init(id: id, title: title, shows: shows)
    }

    private func assertScreen(
        title: String = "Trending Today",
        subtitle: String = "By genre",
        systemImage: String = "theatermasks",
        rows: [SectionBrowseScreen.Row],
        isLoadingRows: Bool = false,
        loadError: String? = nil,
        testName: String
    ) {
        NavigationStack {
            SectionBrowseScreen(
                state: .init(
                    title: title,
                    subtitle: subtitle,
                    systemImage: systemImage,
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
