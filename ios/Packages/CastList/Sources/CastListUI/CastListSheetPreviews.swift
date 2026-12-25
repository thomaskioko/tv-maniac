import DesignSystem
import Models
import SwiftUI

private let previewCasts: [SwiftCast] = [
    .init(castId: 1, name: "Tom Hiddleston", characterName: "Loki", profileUrl: nil, episodeCount: "12 Episodes"),
    .init(castId: 2, name: "Sophia Di Martino", characterName: "Sylvie", profileUrl: nil, episodeCount: "8 Episodes"),
    .init(castId: 3, name: "Owen Wilson", characterName: "Mobius", profileUrl: nil, episodeCount: nil),
]

private let previewCrew: [SwiftCrewDepartment] = [
    .init(title: "Directing", members: [.init(id: 4, name: "Kate Herron", profileUrl: nil, job: "Director")]),
    .init(title: "Writing", members: [.init(id: 5, name: "Michael Waldron", profileUrl: nil, job: "Writer")]),
]

private func previewSheet(
    query: String = "",
    selectedTab: SwiftCastTab = .cast,
    casts: [SwiftCast] = previewCasts,
    crew: [SwiftCrewDepartment] = previewCrew,
    emptyLabel: String? = nil
) -> some View {
    CastListSheet(
        state: CastListSheet.State(
            title: "Cast & crew",
            showTitle: "Loki",
            closeLabel: "Dismiss",
            searchHint: "Actor or character",
            clearLabel: "Clear Text",
            castLabel: "Cast",
            crewLabel: "Crew",
            query: query,
            selectedTab: selectedTab,
            isShowingTabs: true,
            casts: casts,
            crew: crew,
            emptyLabel: emptyLabel
        )
    )
    .appPreview()
}

#Preview("Cast") {
    previewSheet()
}

#Preview("Crew") {
    previewSheet(selectedTab: .crew)
}

#Preview("Query Results") {
    previewSheet(query: "Sylvie", casts: [previewCasts[1]], crew: [])
}

#Preview("No Results") {
    previewSheet(query: "Thanos", casts: [], crew: [], emptyLabel: "No results found. Try another search.")
}
