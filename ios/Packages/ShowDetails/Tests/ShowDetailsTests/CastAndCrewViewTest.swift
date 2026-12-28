import DesignSystem
import Models
import ShowDetailsUI
import SnapshotTestingLib
import SwiftUI
import XCTest

class CastAndCrewViewTest: SnapshotTestCase {
    private let casts: [SwiftCast] = [
        .init(castId: 1, name: "Tom Hiddleston", characterName: "Loki", profileUrl: nil, episodeCount: "12 Episodes"),
        .init(castId: 2, name: "Sophia Di Martino", characterName: "Sylvie", profileUrl: nil, episodeCount: nil),
        .init(castId: 3, name: "Owen Wilson", characterName: "", profileUrl: nil, episodeCount: nil),
    ]

    private let crew: [SwiftCrewDepartment] = [
        .init(title: "Directing", members: [
            .init(id: 4, name: "Kate Herron", profileUrl: nil, job: "Director"),
        ]),
        .init(title: "Writing", members: [
            .init(id: 5, name: "Michael Waldron", profileUrl: nil, job: "Writer"),
            .init(id: 6, name: "Eric Martin", profileUrl: nil, job: "Story Editor"),
        ]),
        .init(title: "Production", members: [
            .init(id: 7, name: "Kevin Feige", profileUrl: nil, job: "Executive Producer"),
        ]),
    ]

    func test_CastAndCrewView_Cards() {
        section(casts: casts, crew: crew)
            .assertSnapshot(testName: "CastAndCrewView_Cards")
    }

    func test_CastAndCrewView_List() {
        section(casts: casts, crew: crew, isListStyle: true)
            .assertSnapshot(testName: "CastAndCrewView_List")
    }

    func test_CastAndCrewView_Crew() {
        section(casts: casts, crew: crew, selectedTab: .crew)
            .assertSnapshot(testName: "CastAndCrewView_Crew")
    }

    func test_CastAndCrewView_NoCrew() {
        section(casts: casts, crew: [], selectedTab: .crew)
            .assertSnapshot(testName: "CastAndCrewView_NoCrew")
    }

    func test_CastAndCrewView_NoCast() {
        section(casts: [], crew: crew)
            .assertSnapshot(testName: "CastAndCrewView_NoCast")
    }

    func test_CastAndCrewView_NoCastAndNoCrew() {
        section(casts: [], crew: [])
            .assertSnapshot(testName: "CastAndCrewView_NoCastAndNoCrew")
    }

    func test_CastAndCrewView_GermanAccessibilitySize() {
        section(
            casts: casts,
            crew: crew,
            isListStyle: true,
            title: "Besetzung & Crew",
            castLabel: "Besetzung",
            listStyleLabel: "Listenstil umschalten",
            seeAllLabel: "Alle anzeigen"
        )
        .environment(\.dynamicTypeSize, .accessibility5)
        .assertSnapshot(testName: "CastAndCrewView_GermanAccessibilitySize")
    }

    private func section(
        casts: [SwiftCast],
        crew: [SwiftCrewDepartment],
        selectedTab: SwiftCastTab = .cast,
        isListStyle: Bool = false,
        title: String = "Cast & crew",
        castLabel: String = "Cast",
        listStyleLabel: String = "Toggle list style",
        seeAllLabel: String = "See all"
    ) -> some View {
        CastAndCrewView(
            title: title,
            castLabel: castLabel,
            crewLabel: "Crew",
            listStyleLabel: listStyleLabel,
            seeAllLabel: seeAllLabel,
            casts: casts,
            crew: crew,
            selectedTab: selectedTab,
            isListStyle: isListStyle
        )
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
        .appPreview()
    }
}
