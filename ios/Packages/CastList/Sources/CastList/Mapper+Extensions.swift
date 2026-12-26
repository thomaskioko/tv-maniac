import CastListUI
import Models
import TvManiac

extension CastListState {
    func toSwift() -> CastListSheet.State {
        CastListSheet.State(
            title: title,
            showTitle: showTitle,
            closeLabel: closeLabel,
            searchHint: searchHint,
            clearLabel: clearLabel,
            castLabel: castLabel,
            crewLabel: crewLabel,
            query: query,
            selectedTab: selectedTab.toSwift(),
            isShowingTabs: isShowingTabs,
            casts: Array(cast).map { $0.toSwift() },
            crew: Array(crew).map { $0.toSwift() },
            emptyLabel: emptyLabel
        )
    }
}

extension CastListCastModel {
    func toSwift() -> SwiftCast {
        SwiftCast(
            castId: id,
            name: name,
            characterName: characterName,
            profileUrl: profileUrl,
            episodeCount: episodeCount
        )
    }
}

extension CastListDepartmentModel {
    func toSwift() -> SwiftCrewDepartment {
        SwiftCrewDepartment(
            title: title,
            members: Array(members).map { SwiftCrewMember(id: $0.id, name: $0.name, profileUrl: $0.profileUrl, job: $0.job) }
        )
    }
}

extension CastListTab {
    func toSwift() -> SwiftCastTab {
        self == .crew ? .crew : .cast
    }
}

extension SwiftCastTab {
    func toKotlin() -> CastListTab {
        switch self {
        case .cast: .cast
        case .crew: .crew
        }
    }
}
