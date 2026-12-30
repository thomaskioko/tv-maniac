import DesignSystem
import DiscoverUI
import Models
import SwiftUI
import TvManiacKit

struct DiscoverUpNextSection: View {
    private let presenter: DiscoverUpNextPresenter
    @StateValue private var state: DiscoverUpNextState

    init(presenter: DiscoverUpNextPresenter) {
        self.presenter = presenter
        _state = .init(presenter.stateValue)
    }

    var body: some View {
        DiscoverUpNextContent(
            title: String(.label_discover_up_next),
            episodes: state.nextEpisodesSwift,
            moreTag: DiscoverTestTags.shared.moreButton(rowKey: DiscoverTestTags.shared.ROW_KEY_UP_NEXT),
            onEpisodeClicked: { episode in
                presenter.dispatch(action: DiscoverEpisodeClicked(episodeId: episode.episodeId))
            },
            onMoreClicked: {
                presenter.dispatch(action: UpNextMoreClicked())
            },
            longPressLabel: String(.label_action_more),
            onEpisodeLongPressed: { episode in
                presenter.dispatch(action: DiscoverEpisodeLongPressed(episodeId: episode.episodeId))
            }
        )
    }
}
