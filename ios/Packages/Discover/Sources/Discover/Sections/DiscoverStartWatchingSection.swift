import Components
import DesignSystem
import DiscoverUI
import Models
import SwiftUI
import TvManiacKit

struct DiscoverStartWatchingSection: View {
    private let presenter: DiscoverStartWatchingPresenter
    @StateValue private var state: DiscoverStartWatchingState

    init(presenter: DiscoverStartWatchingPresenter) {
        self.presenter = presenter
        _state = .init(presenter.stateValue)
    }

    var body: some View {
        DiscoverStartWatchingContent(
            title: state.startWatchingTitle,
            seeAllLabel: String(.btn_see_all),
            captionLabels: .init(
                scoreFormat: { String(.cd_show_score, parameter: $0) },
                inLibrary: String(.cd_in_library)
            ),
            shows: state.startWatchingShowsSwift,
            moreTag: DiscoverTestTags.shared.moreButton(rowKey: DiscoverTestTags.shared.ROW_KEY_START_WATCHING),
            onShowClicked: { id in
                presenter.dispatch(action: StartWatchingItemClicked(showId: id))
            },
            onMoreClicked: {
                presenter.dispatch(action: StartWatchingMoreClicked())
            }
        )
    }
}
