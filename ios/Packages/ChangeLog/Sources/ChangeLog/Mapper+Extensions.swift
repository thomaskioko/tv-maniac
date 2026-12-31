import ChangeLogUI
import TvManiac

public extension ChangeLogState {
    func toSwift() -> ChangeLogScreen.State {
        ChangeLogScreen.State(
            title: title,
            backLabel: backLabel,
            releases: Array(releases).enumerated().map { index, release in
                ChangeLogScreen.Release(
                    id: index,
                    version: release.version,
                    date: release.date,
                    latestLabel: release.latestLabel,
                    changes: Array(release.changes).enumerated().map { changeIndex, change in
                        ChangeLogScreen.Change(
                            id: changeIndex,
                            kind: change.kind.toSwift(),
                            kindLabel: change.kindLabel,
                            title: change.title,
                            subtitle: change.subtitle
                        )
                    }
                )
            }
        )
    }
}

extension ChangeLogKind {
    func toSwift() -> ChangeLogScreen.Kind {
        switch self {
        case .theNew: .new
        case .improved: .improved
        default: .fixed
        }
    }
}
