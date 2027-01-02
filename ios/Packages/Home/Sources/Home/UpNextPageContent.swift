import Components
import DesignSystem
import Models
import SwiftUI
import TvManiacKit

struct UpNextPageContent: View {
    @Environment(\.appTheme) private var theme

    private let presenter: UpNextPresenter
    private let uiState: UpNextState
    private var episodesSwift: [SwiftNextEpisode] {
        uiState.episodes.map { $0.toSwift() }
    }

    private var startWatchingSwift: [SwiftNextEpisode] {
        uiState.startWatching.map { $0.toSwift() }
    }

    init(presenter: UpNextPresenter, uiState: UpNextState) {
        self.presenter = presenter
        self.uiState = uiState
    }

    var body: some View {
        contentView
            .refreshable {
                try? await presenter.refresh()
            }
    }

    @ViewBuilder
    private var contentView: some View {
        if uiState.showLoading {
            CenteredFullScreenView {
                LoadingIndicatorView()
                    .testTag(UpNextTestTags.shared.PROGRESS_INDICATOR)
            }
        } else if uiState.isEmpty {
            emptyView
        } else {
            listContent
        }
    }

    private var listContent: some View {
        ScrollViewReader { proxy in
            ScrollView(showsIndicators: false) {
                LazyVStack(spacing: theme.spacing.small, pinnedViews: [.sectionHeaders]) {
                    Section {
                        ForEach(episodesSwift, id: \.showId) { row($0, showProgressBar: true) }

                        if !startWatchingSwift.isEmpty {
                            ChevronTitle(title: String(.label_start_watching))
                                .accessibilityAddTraits(.isHeader)
                                .testTag(UpNextTestTags.shared.START_WATCHING_TITLE)
                                .id(UpNextTestTags.shared.START_WATCHING_TITLE)

                            ForEach(startWatchingSwift, id: \.startWatchingId) { row($0, showProgressBar: false) }
                        }
                    } header: {
                        sortChipsRow
                            .background(theme.colors.background)
                    }
                }
                .screenTag(UpNextTestTags.shared.PAGE_LIST_TEST_TAG)
            }
            .onChange(of: uiState.sortOption) { _, _ in
                withAnimation {
                    if let firstId = episodesSwift.first?.showId {
                        proxy.scrollTo(firstId, anchor: .top)
                    } else {
                        proxy.scrollTo(UpNextTestTags.shared.START_WATCHING_TITLE, anchor: .top)
                    }
                }
            }
        }
    }

    private func row(_ episode: SwiftNextEpisode, showProgressBar: Bool) -> some View {
        ProgressEpisodeRow(
            showName: episode.showName,
            episodeNumber: episode.episodeNumber,
            remainingEpisodes: Int64(episode.remainingEpisodes),
            runtime: episode.runtime,
            episodeTitle: episode.episodeTitle.isEmpty ? nil : episode.episodeTitle,
            imageUrl: episode.imageUrl,
            watchedCount: episode.watchedCount,
            totalCount: episode.totalCount,
            showProgressBar: showProgressBar,
            timeLeft: episode.timeLeft,
            newSeasonLabel: episode.isNewSeason ? String(.label_new_season) : nil,
            contentDescription: episode.contentDescription,
            markWatchedLabel: String(.label_episode_action_mark_watched),
            markWatchedLongPressLabel: String(.label_settings_custom_watch_date),
            watchedLabel: episode.watchedLabel,
            menuItems: menuItems(for: episode.episodeId),
            testTag: UpNextTestTags.shared.episodeRow(showId: episode.showId),
            markWatchedTestTag: UpNextTestTags.shared.watchedButton(showId: episode.showId),
            watchedRowTag: EpisodeActionsTestTags.shared.watchedRow(episodeId: episode.episodeId),
            onClick: {
                presenter.dispatch(action: UpNextEpisodeClicked(episodeId: episode.episodeId))
            },
            onShowTitleClick: {
                presenter.dispatch(action: OpenShow(showId: episode.showId))
            },
            onMarkWatched: {
                presenter.dispatch(action: MarkWatched(
                    showId: episode.showId,
                    episodeId: episode.episodeId,
                    seasonNumber: episode.seasonNumber,
                    episodeNumber: episode.episodeNumberValue
                ))
            },
            onMarkWatchedLongPress: {
                presenter.dispatch(action: MarkWatchedLongPressed(
                    showId: episode.showId,
                    episodeId: episode.episodeId,
                    seasonNumber: episode.seasonNumber,
                    episodeNumber: episode.episodeNumberValue
                ))
            },
            isUpdating: uiState.updatingEpisodeIds.contains(KotlinLong(value: episode.episodeId))
        )
    }

    private func menuItems(for episodeId: Int64) -> [EpisodeRowMenuItem] {
        let episode = (Array(uiState.episodes) + Array(uiState.startWatching)).first { $0.episodeId?.int64Value == episodeId }
        return (episode?.menuItems ?? []).toRowMenuItems { item in
            presenter.dispatch(action: UpNextActionEpisodeMenuItemClicked(episodeId: episodeId, item: item))
        }
    }

    private var sortChipsRow: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: theme.spacing.small) {
                FilterChip(
                    label: String(.label_upnext_sort_last_watched),
                    isSelected: uiState.sortOption == .lastWatched,
                    onTap: { presenter.dispatch(action: UpNextChangeSortOption(sortOption: .lastWatched)) }
                )
                FilterChip(
                    label: String(.label_upnext_sort_air_date),
                    isSelected: uiState.sortOption == .airDate,
                    onTap: { presenter.dispatch(action: UpNextChangeSortOption(sortOption: .airDate)) }
                )
            }
            .padding(.horizontal)
            .padding(.vertical, theme.spacing.xSmall)
        }
    }

    private var emptyView: some View {
        ScrollView {
            EmptyStateView(
                title: String(.label_upnext_empty)
            )
            .containerRelativeFrame(.vertical)
        }
        .screenTag(UpNextTestTags.shared.EMPTY_STATE_TEST_TAG)
    }
}

private extension SwiftNextEpisode {
    var startWatchingId: String {
        "start-watching-\(showId)"
    }
}
