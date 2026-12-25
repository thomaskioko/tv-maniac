@testable import CastList
import DesignSystem
import Models
import SnapshotTestingLib
import SwiftUI
import XCTest

class CastListSheetTest: SnapshotTestCase {
    private let casts: [SwiftCast] = [
        .init(castId: 1, name: "Tom Hiddleston", characterName: "Loki", profileUrl: nil, episodeCount: "12 Episodes"),
        .init(castId: 2, name: "Sophia Di Martino", characterName: "Sylvie", profileUrl: nil, episodeCount: "8 Episodes"),
        .init(castId: 3, name: "Owen Wilson", characterName: "Mobius", profileUrl: nil, episodeCount: nil),
    ]

    private let crew: [SwiftCrewDepartment] = [
        .init(title: "Directing", members: [
            .init(id: 4, name: "Kate Herron", profileUrl: nil, job: "Director"),
        ]),
        .init(title: "Writing", members: [
            .init(id: 5, name: "Michael Waldron", profileUrl: nil, job: "Writer"),
            .init(id: 4, name: "Kate Herron", profileUrl: nil, job: "Story Editor"),
        ]),
    ]

    func test_CastListSheet_Cast() {
        sheet(casts: casts, crew: crew)
            .assertSnapshot(testName: "CastListSheet_Cast")
    }

    func test_CastListSheet_Crew() {
        sheet(selectedTab: .crew, casts: casts, crew: crew)
            .assertSnapshot(testName: "CastListSheet_Crew")
    }

    func test_CastListSheet_QueryResults() {
        sheet(query: "Sylvie", casts: [casts[1]], crew: [])
            .assertSnapshot(testName: "CastListSheet_QueryResults")
    }

    func test_CastListSheet_NoResults() {
        sheet(query: "Thanos", casts: [], crew: [], emptyLabel: "No results found. Try another search.")
            .assertSnapshot(testName: "CastListSheet_NoResults")
    }

    func test_CastListSheet_CrewOnly() {
        sheet(showTitle: "", selectedTab: .crew, isShowingTabs: false, casts: [], crew: crew)
            .assertSnapshot(testName: "CastListSheet_CrewOnly")
    }

    func test_CastListSheet_CrewQueryResults() {
        sheet(query: "Director", selectedTab: .crew, casts: [], crew: [crew[0]])
            .assertSnapshot(testName: "CastListSheet_CrewQueryResults")
    }

    func test_CastListSheet_GermanAccessibilitySize() {
        sheet(
            title: "Besetzung & Crew",
            searchHint: "Schauspieler oder Rolle",
            castLabel: "Besetzung",
            query: "Loki",
            casts: [casts[0]],
            crew: crew
        )
        .environment(\.dynamicTypeSize, .accessibility5)
        .assertSnapshot(testName: "CastListSheet_GermanAccessibilitySize")
    }

    private func sheet(
        title: String = "Cast & crew",
        showTitle: String = "Loki",
        searchHint: String = "Actor or character",
        castLabel: String = "Cast",
        query: String = "",
        selectedTab: SwiftCastTab = .cast,
        isShowingTabs: Bool = true,
        casts: [SwiftCast],
        crew: [SwiftCrewDepartment],
        emptyLabel: String? = nil
    ) -> some View {
        CastListSheet(
            state: CastListSheet.State(
                title: title,
                showTitle: showTitle,
                closeLabel: "Dismiss",
                searchHint: searchHint,
                clearLabel: "Clear Text",
                castLabel: castLabel,
                crewLabel: "Crew",
                query: query,
                selectedTab: selectedTab,
                isShowingTabs: isShowingTabs,
                casts: casts,
                crew: crew,
                emptyLabel: emptyLabel
            )
        )
        .appPreview()
    }
}
