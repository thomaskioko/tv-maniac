import Components
import DesignSystem
import Models
import ShowDetailsUI
import SwiftUI
import TvManiacKit

struct ShowDetailsCastSection: View {
    private let presenter: ShowDetailsCastPresenter
    @StateValue private var state: ShowDetailsCastState

    init(presenter: ShowDetailsCastPresenter) {
        self.presenter = presenter
        _state = .init(presenter.stateValue)
    }

    var body: some View {
        CastAndCrewView(
            title: state.title,
            castLabel: state.castLabel,
            crewLabel: state.crewLabel,
            listStyleLabel: state.listStyleLabel,
            seeAllLabel: state.seeAllLabel,
            casts: Array(state.castsList).map { $0.toSwift() },
            crew: Array(state.crew).map { $0.toSwift() },
            selectedTab: state.selectedTab.toSwift(),
            isListStyle: state.isListStyle,
            sectionTag: ShowDetailsTestTags.shared.CAST_LIST_TEST_TAG,
            listStyleButtonTag: ShowDetailsTestTags.shared.CAST_LIST_STYLE_BUTTON_TEST_TAG,
            seeAllButtonTag: ShowDetailsTestTags.shared.CAST_SEE_ALL_BUTTON_TEST_TAG,
            tabTag: {
                switch $0 {
                case .cast: ShowDetailsTestTags.shared.CAST_TAB_CHIP_TEST_TAG
                case .crew: ShowDetailsTestTags.shared.CREW_TAB_CHIP_TEST_TAG
                }
            },
            onTabSelected: { presenter.dispatch(action: ShowDetailsCastTabSelected(tab: $0.toKotlin())) },
            onListStyleToggled: { presenter.dispatch(action: ShowDetailsCastListStyleToggled()) },
            onSeeAllClicked: { presenter.dispatch(action: ShowDetailsCastSeeAllClicked()) },
            onPersonClicked: { presenter.dispatch(action: ShowDetailsCastPersonClicked(personId: $0)) }
        )
    }
}
