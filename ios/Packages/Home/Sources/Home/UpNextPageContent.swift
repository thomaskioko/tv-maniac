import Components
import DesignSystem
import Models
import SwiftUI
import TvManiacKit
import UpNext

struct UpNextPageContent: View {
    @Environment(\.appTheme) private var theme

    private let presenter: UpNextPresenter
    private let uiState: UpNextState
    private var episodesSwift: [SwiftNextEpisode] {
        uiState.episodes.map { $0.toSwift() }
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
                        ForEach(episodesSwift, id: \.showId) { episode in
                            UpNextListItemView(
                                episode: episode,
                                onItemClicked: { _, episodeId in
                                    presenter.dispatch(action: UpNextEpisodeClicked(episodeId: episodeId))
                                },
                                onShowTitleClicked: { showId in
                                    presenter.dispatch(action: OpenShow(showId: showId))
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
                                isUpdating: uiState.updatingEpisodeIds.contains(KotlinLong(value: episode.episodeId)),
                                menuItems: menuItems(for: episode.episodeId),
                                rowTag: UpNextTestTags.shared.episodeRow(showId: episode.showId),
                                watchedButtonTag: UpNextTestTags.shared.watchedButton(showId: episode.showId),
                                watchedRowTag: EpisodeActionsTestTags.shared.watchedRow(episodeId: episode.episodeId)
                            )
                        }
                    } header: {
                        sortChipsRow
                            .background(theme.colors.background)
                    }
                }
                .screenTag(UpNextTestTags.shared.PAGE_LIST_TEST_TAG)
            }
            .onChange(of: episodesSwift.first?.showId) { _, _ in
                withAnimation {
                    if let firstId = episodesSwift.first?.showId {
                        proxy.scrollTo(firstId, anchor: .top)
                    }
                }
            }
            .onChange(of: uiState.sortOption) { _, _ in
                withAnimation {
                    if let firstId = episodesSwift.first?.showId {
                        proxy.scrollTo(firstId, anchor: .top)
                    }
                }
            }
        }
    }

    private func menuItems(for episodeId: Int64) -> [EpisodeRowMenuItem] {
        let episode = Array(uiState.episodes).first { $0.episodeId?.int64Value == episodeId }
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
