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
            },
            cardStyle: state.cardStyle.toSwift(),
            cardStyleLabel: state.cardStyleLabel,
            updatingEpisodeIds: Set(Array(state.updatingEpisodeIds).map(\.int64Value)),
            markWatchedLabel: String(.label_episode_action_mark_watched),
            markWatchedLongPressLabel: String(.label_settings_custom_watch_date),
            onCheckClicked: { episode in
                presenter.dispatch(action: DiscoverEpisodeCheckClicked(episodeId: episode.episodeId))
            },
            onCheckLongPressed: { episode in
                presenter.dispatch(action: DiscoverEpisodeCheckLongPressed(episodeId: episode.episodeId))
            },
            onCardStyleClicked: {
                presenter.dispatch(action: DiscoverCardStyleToggled())
            },
            cardTag: { DiscoverTestTags.shared.upNextCard(showId: $0) },
            checkButtonTag: { DiscoverTestTags.shared.upNextCheckButton(episodeId: $0) },
            menuButtonTag: { DiscoverTestTags.shared.upNextMenuButton(episodeId: $0) },
            watchedRowTag: { EpisodeActionsTestTags.shared.watchedRow(episodeId: $0) },
            cardStyleButtonTag: DiscoverTestTags.shared.UP_NEXT_CARD_STYLE_BUTTON_TEST_TAG
        )
    }
}
