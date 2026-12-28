import Components
import DesignSystem
import Models
import MyShowsUI
import SwiftUI
import TvManiacKit

public struct MyShowsTab: View {
    private let presenter: MyShowsPresenter
    private let continueWatchingPresenter: ContinueWatchingPresenter?
    private let startWatchingPresenter: StartWatchingPresenter?

    public init(presenter: MyShowsPresenter) {
        self.presenter = presenter
        continueWatchingPresenter = presenter.continueWatching as? ContinueWatchingPresenter
        startWatchingPresenter = presenter.startWatching as? StartWatchingPresenter
    }

    public var body: some View {
        if let continueWatchingPresenter, let startWatchingPresenter {
            MyShowsTabContent(
                presenter: presenter,
                continueWatchingPresenter: continueWatchingPresenter,
                startWatchingPresenter: startWatchingPresenter
            )
        }
    }
}

private struct MyShowsTabContent: View {
    private let presenter: MyShowsPresenter
    private let continueWatchingPresenter: ContinueWatchingPresenter
    private let startWatchingPresenter: StartWatchingPresenter

    @StateValue private var uiState: MyShowsState
    @StateValue private var continueWatchingState: ContinueWatchingState
    @StateValue private var startWatchingState: StartWatchingState

    @Environment(\.appTheme) private var appTheme
    @State private var watchNextEpisodesSwift: [SwiftNextEpisode] = []
    @State private var staleEpisodesSwift: [SwiftNextEpisode] = []
    @State private var toast: Toast?
    @State private var showSortOptions = false
    @State private var localQuery: String = ""

    init(
        presenter: MyShowsPresenter,
        continueWatchingPresenter: ContinueWatchingPresenter,
        startWatchingPresenter: StartWatchingPresenter
    ) {
        self.presenter = presenter
        self.continueWatchingPresenter = continueWatchingPresenter
        self.startWatchingPresenter = startWatchingPresenter
        _uiState = .init(presenter.stateValue)
        _continueWatchingState = .init(continueWatchingPresenter.stateValue)
        _startWatchingState = .init(startWatchingPresenter.stateValue)
    }

    private var oldestMessage: ViewUiMessage? {
        [continueWatchingState.message, startWatchingState.message]
            .compactMap { $0 }
            .min { $0.id < $1.id }
    }

    var body: some View {
        VStack(spacing: 0) {
            pagePicker

            TabView(selection: Binding(
                get: { Int(uiState.selectedPage) },
                set: { presenter.dispatch(action: MyShowsActionSelectPage(index: Int32($0))) }
            )) {
                continueWatchingPage
                    .tag(0)

                startWatchingPage
                    .tag(1)
            }
            .tabViewStyle(.page(indexDisplayMode: .never))
        }
        .appScreen()
        .navigationBarTitleDisplayMode(.inline)
        .animation(.spring(response: 0.3, dampingFraction: 0.8), value: uiState.isSearchActive)
        .navigationTitle(String(.label_tab_my_shows))
        .toolbar { toolbarContent }
        .searchable(text: $localQuery, isPresented: searchPresented, prompt: String(.label_search_placeholder))
        .searchToolbarBehavior(.minimize)
        .onChange(of: localQuery) { _, newValue in
            presenter.dispatch(action: MyShowsActionQueryChanged(query: newValue))
        }
        .sheet(isPresented: $showSortOptions) {
            MyShowsSortOptionsSheet(
                title: String(.label_library_sort_by),
                showLessLabel: String(.label_library_filter_show_less),
                showMoreLabel: String(.label_library_filter_show_more),
                options: MyShowsSortOption.entries.map { $0.toSwift() },
                selectedOption: uiState.sortOption.toSwift(),
                screenTag: MyShowsTestTags.shared.SORT_SHEET_TEST_TAG,
                onOptionSelected: { option in
                    if let sortOption = MyShowsSortOption.entries.first(where: { $0.name == option.id }) {
                        presenter.dispatch(action: MyShowsActionChangeSortOption(sortOption: sortOption))
                    }
                }
            )
            .presentationDetents([.medium, .large])
        }
        .toastView(toast: $toast)
        .showToast($toast, for: oldestMessage) { id in
            continueWatchingPresenter.dispatch(action: ContinueWatchingMessageShown(id: id))
            startWatchingPresenter.dispatch(action: StartWatchingMessageShown(id: id))
        }
        .onChange(of: continueWatchingState.watchNextEpisodes) { _, newValue in
            watchNextEpisodesSwift = newValue.map { $0.toSwift() }
        }
        .onChange(of: continueWatchingState.staleEpisodes) { _, newValue in
            staleEpisodesSwift = newValue.map { $0.toSwift() }
        }
        .onChange(of: uiState.query) { _, newValue in
            if newValue.isEmpty {
                localQuery = newValue
            }
        }
        .onAppear {
            localQuery = uiState.query
            watchNextEpisodesSwift = continueWatchingState.watchNextEpisodes.map { $0.toSwift() }
            staleEpisodesSwift = continueWatchingState.staleEpisodes.map { $0.toSwift() }
        }
        .onDisappear {
            watchNextEpisodesSwift.removeAll()
            staleEpisodesSwift.removeAll()
        }
        .screenTag(MyShowsTestTags.shared.SCREEN_TEST_TAG)
    }

    private var pagePicker: some View {
        Picker("", selection: Binding(
            get: { Int(uiState.selectedPage) },
            set: { presenter.dispatch(action: MyShowsActionSelectPage(index: Int32($0))) }
        )) {
            Text(uiState.continueWatchingTitle).tag(0)
                .testTag(MyShowsTestTags.shared.CONTINUE_WATCHING_TAB)
            Text(uiState.startWatchingTitle).tag(1)
                .testTag(MyShowsTestTags.shared.START_WATCHING_TAB)
        }
        .pickerStyle(.segmented)
        .padding(.horizontal)
        .padding(.vertical, appTheme.spacing.xSmall)
    }

    @ToolbarContentBuilder
    private var toolbarContent: some ToolbarContent {
        if uiState.selectedPage == 0 {
            ToolbarItem(placement: .topBarLeading) {
                layoutMenu
            }
        }
        if uiState.showRefreshIndicator {
            ToolbarItem(placement: .topBarTrailing) {
                ProgressView()
                    .tint(appTheme.colors.onSurface)
            }
        }
        ToolbarItem(placement: .topBarTrailing) {
            Button {
                showSortOptions = true
            } label: {
                Image(systemName: "line.3.horizontal.decrease")
            }
            .tint(appTheme.colors.onSurface)
            .testTag(MyShowsTestTags.shared.SORT_BUTTON_TEST_TAG)
        }
    }

    private var searchPresented: Binding<Bool> {
        Binding(
            get: { uiState.isSearchActive },
            set: { presented in
                guard presented != uiState.isSearchActive else { return }
                if !presented, !localQuery.isEmpty {
                    localQuery = ""
                    presenter.dispatch(action: MyShowsActionClearQuery())
                }
                presenter.dispatch(action: MyShowsActionToggleSearch())
            }
        )
    }

    private var layoutMenu: some View {
        Menu {
            layoutMenuRow(.grid)
            layoutMenuRow(.list)
            Divider()
            Text(String(.label_premium_badge))
            layoutMenuRow(.compact)
            layoutMenuRow(.detailed)
        } label: {
            Image(systemName: layoutIcon(uiState.listStyle))
        }
        .tint(appTheme.colors.onSurface)
        .testTag(MyShowsTestTags.shared.LAYOUT_MENU_BUTTON_TEST_TAG)
    }

    private func isPremiumLayout(_ layout: MyShowsListStyle) -> Bool {
        layout == MyShowsListStyle.compact || layout == MyShowsListStyle.detailed
    }

    @ViewBuilder
    private func layoutMenuRow(_ layout: MyShowsListStyle) -> some View {
        let label = layoutLabel(layout)
        if isPremiumLayout(layout), uiState.isListStyleLocked {
            Button {
                presenter.dispatch(action: MyShowsActionUpgradeClicked())
            } label: {
                Label(label, systemImage: "lock.fill")
            }
            .accessibilityLabel("\(label), \(String(.cd_locked))")
            .accessibilityHint("\(String(.label_layouts_locked_title)). \(String(.label_layouts_locked_message))")
            .accessibilityAction(named: Text(String(.label_upgrade_to_premium))) {
                presenter.dispatch(action: MyShowsActionUpgradeClicked())
            }
            .testTag(layoutOptionTestTag(layout))
        } else {
            Button(label, systemImage: layoutIcon(layout)) {
                withAnimation {
                    presenter.dispatch(action: MyShowsActionChangeListStyle(listStyle: layout))
                }
            }
            .accessibilityAddTraits(layout == uiState.listStyle ? .isSelected : [])
            .testTag(layoutOptionTestTag(layout))
        }
    }

    private func layoutLabel(_ layout: MyShowsListStyle) -> String {
        if layout == MyShowsListStyle.grid {
            return String(.label_layout_grid)
        }
        if layout == MyShowsListStyle.list {
            return String(.label_layout_list)
        }
        if layout == MyShowsListStyle.compact {
            return String(.label_layout_compact)
        }
        return String(.label_layout_detailed)
    }

    private func layoutIcon(_ layout: MyShowsListStyle) -> String {
        if layout == MyShowsListStyle.grid {
            return "rectangle.grid.2x2"
        }
        if layout == MyShowsListStyle.list {
            return "list.bullet"
        }
        if layout == MyShowsListStyle.compact {
            return "rectangle.compress.vertical"
        }
        return "rectangle.expand.vertical"
    }

    private func layoutOptionTestTag(_ layout: MyShowsListStyle) -> String {
        if layout == MyShowsListStyle.grid {
            return MyShowsTestTags.shared.LAYOUT_MENU_ITEM_GRID_TEST_TAG
        }
        if layout == MyShowsListStyle.list {
            return MyShowsTestTags.shared.LAYOUT_MENU_ITEM_LIST_TEST_TAG
        }
        if layout == MyShowsListStyle.compact {
            return MyShowsTestTags.shared.LAYOUT_MENU_ITEM_COMPACT_TEST_TAG
        }
        return MyShowsTestTags.shared.LAYOUT_MENU_ITEM_DETAILED_TEST_TAG
    }

    private func continueWatchingMenuItems(for episodeId: Int64) -> [EpisodeRowMenuItem] {
        let episodes = Array(continueWatchingState.watchNextEpisodes) + Array(continueWatchingState.staleEpisodes)
        let episode = episodes.first { $0.episodeId == episodeId }
        return (episode?.menuItems ?? []).toRowMenuItems { item in
            continueWatchingPresenter.dispatch(action: ContinueWatchingActionEpisodeMenuItemClicked(
                episodeId: episodeId,
                item: item
            ))
        }
    }

    private var continueWatchingPage: some View {
        MyShowsScreen(
            state: continueWatchingState.toState(
                watchNextEpisodes: watchNextEpisodesSwift,
                staleEpisodes: staleEpisodesSwift
            ),
            emptyStateTag: MyShowsTestTags.shared.EMPTY_STATE_TEST_TAG,
            onShowClicked: { id in
                continueWatchingPresenter.dispatch(action: ContinueWatchingShowClicked(showId: id))
            },
            onEpisodeClicked: { showId, episodeId in
                continueWatchingPresenter.dispatch(action: UpNextEpisodeClicked(
                    showId: showId,
                    episodeId: episodeId
                ))
            },
            onShowTitleClicked: { showId in
                continueWatchingPresenter.dispatch(action: ShowTitleClicked(showId: showId))
            },
            onMarkWatched: { episode in
                continueWatchingPresenter.dispatch(action: MarkUpNextEpisodeWatched(
                    showId: episode.showId,
                    episodeId: episode.episodeId,
                    seasonNumber: episode.seasonNumber,
                    episodeNumber: episode.episodeNumberValue
                ))
            },
            onMarkWatchedLongPress: { episode in
                continueWatchingPresenter.dispatch(action: MarkUpNextEpisodeWatchedLongPressed(
                    showId: episode.showId,
                    episodeId: episode.episodeId,
                    seasonNumber: episode.seasonNumber,
                    episodeNumber: episode.episodeNumberValue
                ))
            },
            onRefresh: { try? await continueWatchingPresenter.refresh() },
            episodeMenuItems: continueWatchingMenuItems,
            watchedRowTag: { EpisodeActionsTestTags.shared.watchedRow(episodeId: $0) }
        )
    }

    @ViewBuilder
    private var startWatchingPage: some View {
        if startWatchingState.showLoading {
            ProgressView()
                .scaleEffect(1.5)
                .frame(maxWidth: .infinity, maxHeight: .infinity)
        } else if startWatchingState.isEmpty {
            EmptyStateView(
                systemName: "play.rectangle.on.rectangle",
                title: String(.label_start_watching_empty)
            )
            .screenTag(StartWatchingTestTags.shared.EMPTY_STATE)
        } else {
            GridView(
                items: startWatchingState.items.map { $0.toSwift() },
                onAction: { showId in
                    startWatchingPresenter.dispatch(action: StartWatchingShowClicked(showId: showId))
                }
            )
            .refreshable {
                startWatchingPresenter.dispatch(action: RefreshStartWatching(forceRefresh: true))
            }
        }
    }
}

private extension ContinueWatchingState {
    func toState(
        watchNextEpisodes: [SwiftNextEpisode],
        staleEpisodes: [SwiftNextEpisode]
    ) -> MyShowsScreen.State {
        MyShowsScreen.State(
            emptyText: labels.emptyTitle,
            upToDateText: labels.upToDate,
            upNextSectionTitle: labels.watchingTitle,
            staleSectionTitle: labels.staleTitle,
            premiereLabel: labels.premiereBadge,
            newLabel: labels.newBadge,
            isLoading: showLoading,
            layout: listStyle.toSwift(),
            query: query,
            watchNextGridItems: Array(watchNextItems).map {
                MyShowsGridItem(
                    showId: $0.showId,
                    title: $0.title,
                    posterImageUrl: $0.posterImageUrl,
                    watchProgress: $0.watchProgress
                )
            },
            staleGridItems: Array(staleItems).map {
                MyShowsGridItem(
                    showId: $0.showId,
                    title: $0.title,
                    posterImageUrl: $0.posterImageUrl,
                    watchProgress: $0.watchProgress
                )
            },
            watchNextEpisodes: watchNextEpisodes,
            staleEpisodes: staleEpisodes,
            updatingEpisodeIds: Set(updatingEpisodeIds.map(\.int64Value))
        )
    }
}
