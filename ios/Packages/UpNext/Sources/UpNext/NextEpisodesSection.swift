import Components
import DesignSystem
import Models
import SwiftUI

public struct NextEpisodesSection: View {
    @Environment(\.appTheme) private var theme

    private let title: String
    private let episodes: [SwiftNextEpisode]
    private let chevronStyle: ChevronStyle
    private let onEpisodeClick: (SwiftNextEpisode) -> Void
    private let onSeeAllClick: () -> Void
    private let moreTag: String?
    private let longPressLabel: String
    private let onEpisodeLongPress: (SwiftNextEpisode) -> Void
    private let cardStyle: SwiftEpisodeCardStyle
    private let cardStyleLabel: String
    private let updatingEpisodeIds: Set<Int64>
    private let markWatchedLabel: String
    private let markWatchedLongPressLabel: String
    private let onCheckClick: (SwiftNextEpisode) -> Void
    private let onCheckLongPress: (SwiftNextEpisode) -> Void
    private let onCardStyleClick: () -> Void
    private let cardTag: (Int64) -> String?
    private let checkButtonTag: (Int64) -> String?
    private let menuButtonTag: (Int64) -> String?
    private let watchedRowTag: (Int64) -> String?
    private let cardStyleButtonTag: String?

    public init(
        title: String,
        episodes: [SwiftNextEpisode],
        chevronStyle: ChevronStyle = .none,
        onEpisodeClick: @escaping (SwiftNextEpisode) -> Void,
        onSeeAllClick: @escaping () -> Void = {},
        moreTag: String? = nil,
        longPressLabel: String = "",
        onEpisodeLongPress: @escaping (SwiftNextEpisode) -> Void = { _ in },
        cardStyle: SwiftEpisodeCardStyle = .detailed,
        cardStyleLabel: String = "",
        updatingEpisodeIds: Set<Int64> = [],
        markWatchedLabel: String = "",
        markWatchedLongPressLabel: String = "",
        onCheckClick: @escaping (SwiftNextEpisode) -> Void = { _ in },
        onCheckLongPress: @escaping (SwiftNextEpisode) -> Void = { _ in },
        onCardStyleClick: @escaping () -> Void = {},
        cardTag: @escaping (_ showId: Int64) -> String? = { _ in nil },
        checkButtonTag: @escaping (_ episodeId: Int64) -> String? = { _ in nil },
        menuButtonTag: @escaping (_ episodeId: Int64) -> String? = { _ in nil },
        watchedRowTag: @escaping (_ episodeId: Int64) -> String? = { _ in nil },
        cardStyleButtonTag: String? = nil
    ) {
        self.title = title
        self.episodes = episodes
        self.chevronStyle = chevronStyle
        self.onEpisodeClick = onEpisodeClick
        self.onSeeAllClick = onSeeAllClick
        self.moreTag = moreTag
        self.longPressLabel = longPressLabel
        self.onEpisodeLongPress = onEpisodeLongPress
        self.cardStyle = cardStyle
        self.cardStyleLabel = cardStyleLabel
        self.updatingEpisodeIds = updatingEpisodeIds
        self.markWatchedLabel = markWatchedLabel
        self.markWatchedLongPressLabel = markWatchedLongPressLabel
        self.onCheckClick = onCheckClick
        self.onCheckLongPress = onCheckLongPress
        self.onCardStyleClick = onCardStyleClick
        self.cardTag = cardTag
        self.checkButtonTag = checkButtonTag
        self.menuButtonTag = menuButtonTag
        self.watchedRowTag = watchedRowTag
        self.cardStyleButtonTag = cardStyleButtonTag
    }

    public var body: some View {
        if !episodes.isEmpty {
            VStack {
                ChevronTitle(
                    title: title,
                    chevronStyle: chevronStyle,
                    moreTag: moreTag,
                    action: onSeeAllClick
                )
                .padding(.trailing, theme.spacing.xLarge)
                .overlay(alignment: .trailing) {
                    CardStyleButton(
                        cardStyle: cardStyle,
                        label: cardStyleLabel,
                        testTag: cardStyleButtonTag,
                        action: onCardStyleClick
                    )
                }

                ScrollView(.horizontal, showsIndicators: false) {
                    HStack {
                        ForEach(episodes, id: \.episodeId) { episode in
                            card(for: episode)
                                .padding([.leading, .trailing], theme.spacing.xxSmall + 2)
                                .padding(
                                    .leading,
                                    episode.episodeId == episodes.first?.episodeId ? theme.spacing.small - 2 : 0
                                )
                                .padding(
                                    .trailing,
                                    episode.episodeId == episodes.last?.episodeId ? theme.spacing.xSmall : 0
                                )
                        }
                    }
                    .fixedSize(horizontal: false, vertical: true)
                }
            }
            .padding(.bottom, theme.spacing.medium)
        }
    }

    @ViewBuilder
    private func card(for episode: SwiftNextEpisode) -> some View {
        switch cardStyle {
        case .detailed:
            detailedCard(episode)
                .watchedRowOverlay(
                    episode.watchedLabel,
                    cornerRadius: theme.shapes.large,
                    testTag: watchedRowTag(episode.episodeId)
                )
        case .compact:
            compactCard(episode)
        case .poster:
            posterCard(episode)
                .watchedRowOverlay(
                    episode.watchedLabel,
                    cornerRadius: theme.shapes.small,
                    testTag: watchedRowTag(episode.episodeId)
                )
        }
    }

    private func detailedCard(_ episode: SwiftNextEpisode) -> DetailedEpisodeCard {
        DetailedEpisodeCard(
            imageUrl: episode.imageUrl,
            episodeNumber: episode.episodeNumber,
            episodeTitle: episode.episodeTitle,
            overview: episode.overview,
            isWatched: false,
            hasAired: true,
            daysUntilAir: nil,
            dayLabelFormat: { _ in "" },
            tbdLabel: "",
            markWatchedLabel: markWatchedLabel,
            markWatchedLongPressLabel: markWatchedLongPressLabel,
            moreLabel: longPressLabel,
            showName: episode.showName,
            airDate: episode.airDate,
            runtime: episode.runtime,
            rating: episode.rating,
            testTag: cardTag(episode.showId),
            markWatchedTestTag: checkButtonTag(episode.episodeId),
            menuButtonTestTag: menuButtonTag(episode.episodeId),
            isUpdating: updatingEpisodeIds.contains(episode.episodeId),
            onClick: { onEpisodeClick(episode) },
            onMarkWatched: { onCheckClick(episode) },
            onMarkWatchedLongPress: { onCheckLongPress(episode) },
            onLongClick: { onEpisodeLongPress(episode) },
            onMenuClick: { onEpisodeLongPress(episode) }
        )
    }

    private func compactCard(_ episode: SwiftNextEpisode) -> CompactEpisodeCard {
        CompactEpisodeCard(
            episodeNumber: episode.episodeNumber,
            episodeTitle: episode.episodeTitle,
            imageUrl: episode.imageUrl,
            isWatched: false,
            hasAired: true,
            daysUntilAir: nil,
            watchedLabel: episode.watchedLabel,
            dayLabelFormat: { _ in "" },
            tbdLabel: "",
            testTag: cardTag(episode.showId),
            markWatchedTestTag: checkButtonTag(episode.episodeId),
            markWatchedLabel: markWatchedLabel,
            markWatchedLongPressLabel: markWatchedLongPressLabel,
            watchedRowTag: watchedRowTag(episode.episodeId),
            onClick: { onEpisodeClick(episode) },
            onMarkWatched: { onCheckClick(episode) },
            onMarkWatchedLongPress: { onCheckLongPress(episode) },
            isUpdating: updatingEpisodeIds.contains(episode.episodeId),
            showName: episode.showName,
            longPressLabel: longPressLabel,
            onLongClick: { onEpisodeLongPress(episode) }
        )
    }

    private func posterCard(_ episode: SwiftNextEpisode) -> PosterEpisodeCard {
        PosterEpisodeCard(
            title: episode.showName,
            episodeNumber: episode.episodeNumber,
            imageUrl: episode.imageUrl,
            runtime: episode.runtime,
            longPressLabel: longPressLabel,
            testTag: cardTag(episode.showId),
            onClick: { onEpisodeClick(episode) },
            onLongClick: { onEpisodeLongPress(episode) }
        )
    }
}

#Preview {
    VStack {
        NextEpisodesSection(
            title: "Up Next",
            episodes: [
                SwiftNextEpisode(
                    showId: 123,
                    showName: "The Walking Dead: Daryl Dixon",
                    imageUrl: "https://image.tmdb.org/t/p/w780/ydlY3iPfeOAvu8gVqrxPoMvzNCn.jpg",
                    episodeId: 456,
                    episodeTitle: "L'âme Perdue",
                    episodeNumber: "S02E01",
                    runtime: "45m",
                    overview: "Daryl washes ashore in France and struggles to piece together how he got there and why.",
                    badge: .premiere
                ),
                SwiftNextEpisode(
                    showId: 124,
                    showName: "Wednesday",
                    imageUrl: "https://image.tmdb.org/t/p/w780/dC0oTEMAPnBzM0RU15qArHoqnH5.jpg",
                    episodeId: 789,
                    episodeTitle: "Wednesday's Child Is Full of Woe",
                    episodeNumber: "S02E02",
                    runtime: "50m",
                    overview: "Wednesday arrives at Nevermore Academy.",
                    badge: .new
                ),
            ],
            chevronStyle: .chevronOnly,
            onEpisodeClick: { _ in }
        )
    }
}
