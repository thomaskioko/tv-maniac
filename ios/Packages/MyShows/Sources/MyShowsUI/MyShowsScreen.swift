import Components
import DesignSystem
import Models
import SwiftUI

public struct MyShowsScreen: View {
    public struct State {
        public let emptyText: String
        public let upToDateText: String
        public let upNextSectionTitle: String
        public let staleSectionTitle: String
        public let premiereLabel: String
        public let newLabel: String
        public let isLoading: Bool
        public let layout: SwiftListStyle
        public let query: String
        public let watchNextGridItems: [MyShowsGridItem]
        public let staleGridItems: [MyShowsGridItem]
        public let watchNextEpisodes: [SwiftNextEpisode]
        public let staleEpisodes: [SwiftNextEpisode]
        public let updatingEpisodeIds: Set<Int64>

        public init(
            emptyText: String,
            upToDateText: String,
            upNextSectionTitle: String,
            staleSectionTitle: String,
            premiereLabel: String,
            newLabel: String,
            isLoading: Bool,
            layout: SwiftListStyle,
            query: String,
            watchNextGridItems: [MyShowsGridItem],
            staleGridItems: [MyShowsGridItem],
            watchNextEpisodes: [SwiftNextEpisode],
            staleEpisodes: [SwiftNextEpisode],
            updatingEpisodeIds: Set<Int64> = []
        ) {
            self.emptyText = emptyText
            self.upToDateText = upToDateText
            self.upNextSectionTitle = upNextSectionTitle
            self.staleSectionTitle = staleSectionTitle
            self.premiereLabel = premiereLabel
            self.newLabel = newLabel
            self.isLoading = isLoading
            self.layout = layout
            self.query = query
            self.watchNextGridItems = watchNextGridItems
            self.staleGridItems = staleGridItems
            self.watchNextEpisodes = watchNextEpisodes
            self.staleEpisodes = staleEpisodes
            self.updatingEpisodeIds = updatingEpisodeIds
        }
    }

    @Environment(\.appTheme) private var appTheme
    @Environment(\.widthSizeClass) private var widthSizeClass

    private let state: State
    private let emptyStateTag: String?
    private let onShowClicked: (Int64) -> Void
    private let onEpisodeClicked: (Int64, Int64) -> Void
    private let onShowTitleClicked: (Int64) -> Void
    private let onMarkWatched: (SwiftNextEpisode) -> Void
    private let onMarkWatchedLongPress: ((SwiftNextEpisode) -> Void)?
    private let onRefresh: () async -> Void
    private let episodeMenuItems: (Int64) -> [EpisodeRowMenuItem]
    private let watchedRowTag: (Int64) -> String?

    @Namespace private var animation

    public init(
        state: State,
        emptyStateTag: String? = nil,
        onShowClicked: @escaping (Int64) -> Void,
        onEpisodeClicked: @escaping (Int64, Int64) -> Void,
        onShowTitleClicked: @escaping (Int64) -> Void,
        onMarkWatched: @escaping (SwiftNextEpisode) -> Void,
        onMarkWatchedLongPress: ((SwiftNextEpisode) -> Void)? = nil,
        onRefresh: @escaping () async -> Void,
        episodeMenuItems: @escaping (Int64) -> [EpisodeRowMenuItem] = { _ in [] },
        watchedRowTag: @escaping (Int64) -> String? = { _ in nil }
    ) {
        self.state = state
        self.emptyStateTag = emptyStateTag
        self.onShowClicked = onShowClicked
        self.onEpisodeClicked = onEpisodeClicked
        self.onShowTitleClicked = onShowTitleClicked
        self.onMarkWatched = onMarkWatched
        self.onMarkWatchedLongPress = onMarkWatchedLongPress
        self.onRefresh = onRefresh
        self.episodeMenuItems = episodeMenuItems
        self.watchedRowTag = watchedRowTag
    }

    public var body: some View {
        contentView
            .refreshable { await onRefresh() }
    }

    @ViewBuilder
    private var contentView: some View {
        let hasNoGridItems = state.watchNextGridItems.isEmpty && state.staleGridItems.isEmpty
        let hasNoEpisodes = state.watchNextEpisodes.isEmpty && state.staleEpisodes.isEmpty

        if state.isLoading {
            CenteredFullScreenView {
                ProgressView()
                    .progressViewStyle(CircularProgressViewStyle(tint: appTheme.colors.accent))
                    .scaleEffect(1.5)
            }
        } else if state.layout == .grid {
            if hasNoGridItems {
                gridEmptyView
            } else {
                sectionedGridContent
            }
        } else if hasNoEpisodes {
            upNextEmptyView
        } else {
            sectionedEpisodeContent
        }
    }

    /// Compact and detailed rows are cards and sit further apart than the list rows they replace.
    private var episodeRowSpacing: CGFloat {
        switch state.layout {
        case .compact, .detailed: appTheme.spacing.small
        default: appTheme.spacing.xSmall
        }
    }

    private var sectionedEpisodeContent: some View {
        ScrollView(showsIndicators: false) {
            LazyVStack(spacing: episodeRowSpacing, pinnedViews: [.sectionHeaders]) {
                if !state.watchNextEpisodes.isEmpty {
                    Section {
                        ForEach(state.watchNextEpisodes, id: \.showId) { episode in
                            episodeRow(episode)
                                .transition(
                                    .asymmetric(
                                        insertion: .scale(scale: 0.9).combined(with: .opacity),
                                        removal: .scale(scale: 1.1).combined(with: .opacity)
                                    )
                                )
                        }
                    } header: {
                        SectionHeaderView(title: state.upNextSectionTitle)
                    }
                }

                if !state.staleEpisodes.isEmpty {
                    Section {
                        ForEach(state.staleEpisodes, id: \.showId) { episode in
                            episodeRow(episode)
                                .transition(
                                    .asymmetric(
                                        insertion: .scale(scale: 0.9).combined(with: .opacity),
                                        removal: .scale(scale: 1.1).combined(with: .opacity)
                                    )
                                )
                        }
                    } header: {
                        SectionHeaderView(title: state.staleSectionTitle)
                    }
                }
            }
        }
        .animation(.spring(response: 0.4, dampingFraction: 0.8), value: state.layout)
    }

    @ViewBuilder
    private func episodeRow(_ episode: SwiftNextEpisode) -> some View {
        switch state.layout {
        case .compact:
            MyShowsCompactRowView(episode: episode) {
                onEpisodeClicked(episode.showId, episode.episodeId)
            }
        case .detailed:
            MyShowsDetailedCardView(episode: episode) {
                onEpisodeClicked(episode.showId, episode.episodeId)
            }
        case .grid, .list:
            BadgeEpisodeRow(
                showName: episode.showName,
                episodeNumber: episode.episodeNumber,
                remainingEpisodes: Int64(episode.remainingEpisodes),
                episodeTitle: episode.episodeTitle,
                imageUrl: episode.imageUrl,
                premiereLabel: episode.badge == .premiere ? state.premiereLabel : nil,
                newLabel: episode.badge == .new ? state.newLabel : nil,
                watchedLabel: episode.watchedLabel,
                menuItems: episodeMenuItems(episode.episodeId),
                watchedRowTag: watchedRowTag(episode.episodeId),
                onClick: { onEpisodeClicked(episode.showId, episode.episodeId) },
                onShowTitleClick: { onShowTitleClicked(episode.showId) },
                onMarkWatched: { onMarkWatched(episode) },
                onMarkWatchedLongPress: onMarkWatchedLongPress.map { longPress in
                    { longPress(episode) }
                },
                isUpdating: state.updatingEpisodeIds.contains(episode.episodeId)
            )
        }
    }

    private var sectionedGridContent: some View {
        ScrollView(showsIndicators: false) {
            LazyVStack(spacing: appTheme.spacing.small, pinnedViews: [.sectionHeaders]) {
                if !state.watchNextGridItems.isEmpty {
                    Section {
                        gridItemsView(items: state.watchNextGridItems)
                    } header: {
                        SectionHeaderView(title: state.upNextSectionTitle)
                    }
                }

                if !state.staleGridItems.isEmpty {
                    Section {
                        gridItemsView(items: state.staleGridItems)
                    } header: {
                        SectionHeaderView(title: state.staleSectionTitle)
                    }
                }
            }
        }
        .animation(.spring(response: 0.4, dampingFraction: 0.8), value: state.layout)
    }

    private func gridItemsView(items: [MyShowsGridItem]) -> some View {
        LazyVGrid(
            columns: ImageDimens.posterGridColumns(widthSizeClass, spacing: ImageDimens.gridItemSpacing),
            spacing: ImageDimens.gridItemSpacing
        ) {
            ForEach(items) { item in
                ZStack(alignment: .bottom) {
                    PosterItemView(
                        title: item.title,
                        posterUrl: item.posterImageUrl
                    )

                    ProgressView(value: item.watchProgress, total: 1)
                        .progressViewStyle(RoundedRectProgressViewStyle())
                        .offset(y: 2)
                }
                .frame(minWidth: 0, maxWidth: .infinity, minHeight: 0, maxHeight: .infinity)
                .clipped()
                .matchedGeometryEffect(id: item.showId, in: animation)
                .onTapGesture {
                    onShowClicked(item.showId)
                }
            }
        }
        .padding(.horizontal)
    }

    @ViewBuilder
    private var gridEmptyView: some View {
        let subtitle = state.query.isEmpty ? nil : "\(state.emptyText) \"\(state.query)\""

        EmptyStateView(
            title: state.emptyText,
            message: subtitle
        )
        .screenTag(emptyStateTag)
    }

    private var upNextEmptyView: some View {
        EmptyStateView(
            systemName: "checkmark.circle",
            title: state.upToDateText
        )
        .screenTag(emptyStateTag)
    }
}

private let previewEpisodes: [SwiftNextEpisode] = [
    SwiftNextEpisode(
        showId: 1,
        showName: "The Walking Dead: Daryl Dixon",
        imageUrl: nil,
        episodeId: 123,
        episodeTitle: "L'ame Perdue",
        episodeNumber: "S02 | E01",
        runtime: "45 min",
        overview: "Daryl washes ashore in France.",
        watchedCount: 3,
        totalCount: 8
    ),
    SwiftNextEpisode(
        showId: 2,
        showName: "Severance",
        imageUrl: nil,
        episodeId: 456,
        episodeTitle: "Woe's Hollow",
        episodeNumber: "S02 | E05",
        runtime: "52 min",
        overview: "The severed team goes on a retreat.",
        watchedCount: 5,
        totalCount: 10
    ),
]

private func previewState(layout: SwiftListStyle) -> MyShowsScreen.State {
    MyShowsScreen.State(
        emptyText: "Nothing in progress",
        upToDateText: "Up to date",
        upNextSectionTitle: "Up Next",
        staleSectionTitle: "Not watched for a while",
        premiereLabel: "Premiere",
        newLabel: "New",
        isLoading: false,
        layout: layout,
        query: "",
        watchNextGridItems: [],
        staleGridItems: [],
        watchNextEpisodes: previewEpisodes,
        staleEpisodes: []
    )
}

#Preview("Compact") {
    MyShowsScreen(
        state: previewState(layout: .compact),
        onShowClicked: { _ in },
        onEpisodeClicked: { _, _ in },
        onShowTitleClicked: { _ in },
        onMarkWatched: { _ in },
        onRefresh: {}
    )
    .appPreview()
}

#Preview("Detailed") {
    MyShowsScreen(
        state: previewState(layout: .detailed),
        onShowClicked: { _ in },
        onEpisodeClicked: { _, _ in },
        onShowTitleClicked: { _ in },
        onMarkWatched: { _ in },
        onRefresh: {}
    )
    .appPreview()
}
