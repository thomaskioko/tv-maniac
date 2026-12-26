import PersonSheetUI
import TvManiac

extension PersonSheetState {
    func toSwift() -> PersonSheet.State {
        PersonSheet.State(
            name: name,
            profileUrl: profileUrl,
            roleInShow: roleInShow,
            episodesInShow: episodesInShow,
            bornLine: bornLine,
            biography: biography,
            otherShows: Array(otherShows).map { $0.toSwift() },
            otherShowsTitle: otherShowsTitle,
            closeLabel: closeLabel,
            showMoreLabel: showMoreLabel,
            showLessLabel: showLessLabel,
            isLoading: isLoading
        )
    }
}

extension PersonShowModel {
    func toSwift() -> PersonSheet.Show {
        PersonSheet.Show(id: id, title: title, posterUrl: posterUrl, role: role)
    }
}
