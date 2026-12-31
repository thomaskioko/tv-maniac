import Components
import DesignSystem
import Models
import ShowDetailsUI
import SwiftUI
import TvManiacKit
import UpNext

struct ShowDetailsSeasonEpisodesSection: View {
    private let presenter: ShowDetailsSeasonsEpisodesPresenter
    private let showStatus: String?
    @StateValue private var state: ShowDetailsSeasonsEpisodesState

    init(presenter: ShowDetailsSeasonsEpisodesPresenter, showStatus: String?) {
        self.presenter = presenter
        self.showStatus = showStatus
        _state = .init(presenter.stateValue)
    }

    var body: some View {
        let showHeader = state.continueTrackingEpisodes.count == 0
        ContinueTrackingSection(
            title: String(.title_continue_tracking),
            episodes: Array(state.continueTrackingEpisodes).map { $0.toSwift() },
            scrollIndex: Int(state.continueTrackingScrollIndex),
            cardStyle: state.cardStyle.toSwift(),
            cardStyleLabel: state.cardStyleLabel,
            dayLabelFormat: { count in String(.day_label, quantity: count) },
            tbdLabel: String(.label_tbd),
            markWatchedLabel: String(.label_episode_action_mark_watched),
            markUnwatchedLabel: String(.label_episode_action_mark_unwatched),
            markWatchedLongPressLabel: String(.label_settings_custom_watch_date),
            moreLabel: String(.label_action_more),
            watchedMarkLabel: String(.label_watched),
            openHint: String(.title_go_to_episode),
            onCardStyleClick: { presenter.dispatch(action: ShowDetailsCardStyleToggled()) },
            onOpen: { episode in
                presenter.dispatch(action: ContinueTrackingEpisodeClicked(episodeId: episode.episodeId))
            },
            onMarkWatched: { episode in
                if episode.isWatched {
                    presenter.dispatch(action: ShowDetailsMarkEpisodeUnwatched(
                        showId: episode.showId,
                        episodeId: episode.episodeId
                    ))
                } else {
                    presenter.dispatch(action: ShowDetailsMarkEpisodeWatched(
                        showId: episode.showId,
                        episodeId: episode.episodeId,
                        seasonNumber: episode.seasonNumber,
                        episodeNumber: episode.episodeNumber
                    ))
                }
            },
            onMarkWatchedLongPress: { episode in
                presenter.dispatch(action: ShowDetailsEpisodeWatchedLongPressed(
                    showId: episode.showId,
                    episodeId: episode.episodeId,
                    seasonNumber: episode.seasonNumber,
                    episodeNumber: episode.episodeNumber
                ))
            },
            updatingEpisodeIds: Set(Array(state.updatingEpisodeIds).map(\.int64Value)),
            episodeMenuItems: menuItems,
            watchedButtonTag: { ShowDetailsTestTags.shared.continueTrackingMarkWatchedButton(episodeId: $0) },
            watchedRowTag: { EpisodeActionsTestTags.shared.watchedRow(episodeId: $0) },
            sectionTag: ShowDetailsTestTags.shared.CONTINUE_TRACKING_SECTION_TEST_TAG,
            listTag: ShowDetailsTestTags.shared.CONTINUE_TRACKING_LIST_TEST_TAG,
            cardTag: { ShowDetailsTestTags.shared.continueTrackingCard(episodeId: $0) },
            menuButtonTag: { ShowDetailsTestTags.shared.continueTrackingMenuButton(episodeId: $0) },
            cardStyleButtonTag: ShowDetailsTestTags.shared.CONTINUE_TRACKING_CARD_STYLE_BUTTON_TEST_TAG
        )
        SeasonProgressSection(
            title: String(.title_season_details),
            showHeader: showHeader,
            status: showStatus,
            watchedEpisodesCount: Int32(state.watchedEpisodesCount),
            totalEpisodesCount: Int32(state.totalEpisodesCount),
            seasonsList: Array(state.seasonsList).map { $0.toSwift() },
            selectedSeasonIndex: Int(state.selectedSeasonIndex),
            seasonCountFormat: { count in String(.season_count, quantity: Int(count)) },
            episodesWatchedFormat: { watched, total in
                String(.episodes_watched, quantity: Int(total), Int(watched), Int(total))
            },
            episodesLeftFormat: { count in
                String(.episodes_left, quantity: Int(count), Int(count))
            },
            upToDateLabel: String(.label_up_to_date),
            seasonTag: { ShowDetailsTestTags.shared.seasonChip(seasonNumber: $0.seasonNumber) },
            onSeasonClicked: { index, season in
                let params = ShowSeasonDetailsParam(
                    showId: season.tvShowId,
                    seasonId: season.seasonId,
                    seasonNumber: season.seasonNumber,
                    selectedSeasonIndex: Int32(index)
                )
                presenter.dispatch(action: ShowDetailsSeasonClicked(params: params))
            }
        )
    }

    private func menuItems(for episodeId: Int64) -> [EpisodeRowMenuItem] {
        let episode = Array(state.continueTrackingEpisodes).first { $0.episodeId == episodeId }
        return (episode?.menuItems ?? []).toRowMenuItems { item in
            presenter.dispatch(action: ShowDetailsSeasonsEpisodesActionEpisodeMenuItemClicked(
                episodeId: episodeId,
                item: item
            ))
        }
    }
}
