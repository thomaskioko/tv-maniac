import Components
import DesignSystem
import Models
import SwiftUI

public struct ContinueTrackingSection: View {
    @Environment(\.appTheme) private var theme
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    private let title: String
    private let episodes: [SwiftContinueTrackingEpisode]
    private let scrollIndex: Int
    private let cardStyle: SwiftEpisodeCardStyle
    private let cardStyleLabel: String
    private let markWatchedLabel: String
    private let markUnwatchedLabel: String
    private let markWatchedLongPressLabel: String
    private let moreLabel: String
    private let watchedMarkLabel: String
    private let dayLabelFormat: (_ count: Int) -> String
    private let tbdLabel: String
    private let openHint: String
    private let onOpen: (SwiftContinueTrackingEpisode) -> Void
    private let onMarkWatched: (SwiftContinueTrackingEpisode) -> Void
    private let onMarkWatchedLongPress: ((SwiftContinueTrackingEpisode) -> Void)?
    private let updatingEpisodeIds: Set<Int64>
    private let episodeMenuItems: (Int64) -> [EpisodeRowMenuItem]
    private let watchedButtonTag: (Int64) -> String?
    private let watchedRowTag: (Int64) -> String?
    private let sectionTag: String?
    private let listTag: String?
    private let cardTag: (Int64) -> String?
    private let menuButtonTag: (Int64) -> String?
    private let cardStyleButtonTag: String?
    private let onCardStyleClick: () -> Void

    @State private var isSliding = false

    public init(
        title: String,
        episodes: [SwiftContinueTrackingEpisode],
        scrollIndex: Int,
        cardStyle: SwiftEpisodeCardStyle,
        cardStyleLabel: String = "",
        dayLabelFormat: @escaping (_ count: Int) -> String,
        tbdLabel: String,
        markWatchedLabel: String = "",
        markUnwatchedLabel: String = "",
        markWatchedLongPressLabel: String = "",
        moreLabel: String = "",
        watchedMarkLabel: String = "",
        openHint: String = "",
        onCardStyleClick: @escaping () -> Void = {},
        onOpen: @escaping (SwiftContinueTrackingEpisode) -> Void = { _ in },
        onMarkWatched: @escaping (SwiftContinueTrackingEpisode) -> Void,
        onMarkWatchedLongPress: ((SwiftContinueTrackingEpisode) -> Void)? = nil,
        updatingEpisodeIds: Set<Int64> = [],
        episodeMenuItems: @escaping (Int64) -> [EpisodeRowMenuItem] = { _ in [] },
        watchedButtonTag: @escaping (Int64) -> String? = { _ in nil },
        watchedRowTag: @escaping (Int64) -> String? = { _ in nil },
        sectionTag: String? = nil,
        listTag: String? = nil,
        cardTag: @escaping (Int64) -> String? = { _ in nil },
        menuButtonTag: @escaping (Int64) -> String? = { _ in nil },
        cardStyleButtonTag: String? = nil
    ) {
        self.title = title
        self.episodes = episodes
        self.scrollIndex = scrollIndex
        self.dayLabelFormat = dayLabelFormat
        self.tbdLabel = tbdLabel
        self.openHint = openHint
        self.onOpen = onOpen
        self.onMarkWatched = onMarkWatched
        self.onMarkWatchedLongPress = onMarkWatchedLongPress
        self.updatingEpisodeIds = updatingEpisodeIds
        self.episodeMenuItems = episodeMenuItems
        self.watchedButtonTag = watchedButtonTag
        self.watchedRowTag = watchedRowTag
        self.sectionTag = sectionTag
        self.listTag = listTag
        self.cardTag = cardTag
        self.menuButtonTag = menuButtonTag
        self.cardStyleButtonTag = cardStyleButtonTag
        self.onCardStyleClick = onCardStyleClick
        self.cardStyle = cardStyle
        self.cardStyleLabel = cardStyleLabel
        self.markWatchedLabel = markWatchedLabel
        self.markUnwatchedLabel = markUnwatchedLabel
        self.markWatchedLongPressLabel = markWatchedLongPressLabel
        self.moreLabel = moreLabel
        self.watchedMarkLabel = watchedMarkLabel
    }

    public var body: some View {
        if !episodes.isEmpty {
            VStack(alignment: .leading, spacing: theme.spacing.small) {
                titleRow

                ScrollViewReader { proxy in
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(alignment: .top, spacing: theme.spacing.xSmall) {
                            ForEach(episodes) { episode in
                                card(for: episode)
                                    .id(episode.id)
                            }
                        }
                        .fixedSize(horizontal: false, vertical: true)
                        .scrollTargetLayout()
                    }
                    .contentMargins(.horizontal, theme.spacing.medium, for: .scrollContent)
                    .scrollTargetBehavior(.viewAligned(limitBehavior: .never))
                    .onScrollPhaseChange { _, phase in
                        isSliding = phase == .animating
                    }
                    .allowsHitTesting(!isSliding)
                    .screenTag(listTag)
                    .onAppear {
                        proxy.scrollTo(nextEpisodeId, anchor: .leading)
                    }
                    .onChange(of: nextEpisodeId) { _, newId in
                        withAnimation(reduceMotion ? nil : .easeInOut(duration: 0.3)) {
                            proxy.scrollTo(newId, anchor: .leading)
                        }
                    }
                    .onChange(of: cardStyle) {
                        proxy.scrollTo(nextEpisodeId, anchor: .leading)
                    }
                }
            }
            .padding(.vertical, theme.spacing.medium)
            .animation(reduceMotion ? nil : .easeInOut(duration: 0.3), value: cardStyle)
            .screenTag(sectionTag)
        }
    }

    private var titleRow: some View {
        Text(title)
            .textStyle(theme.typography.titleMedium)
            .foregroundStyle(.appOnSurface)
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(.leading, theme.spacing.medium)
            .padding(.trailing, theme.spacing.xxLarge)
            .overlay(alignment: .trailing) {
                Button(action: onCardStyleClick) {
                    Image(systemName: nextStyleIcon)
                        .dynamicTypeSize(...DynamicTypeSize.xxxLarge)
                        .frame(width: DimensionConstants.touchTarget, height: DimensionConstants.touchTarget)
                        .contentShape(Rectangle())
                }
                .foregroundStyle(.appOnSurface)
                .accessibilityLabel(cardStyleLabel)
                .testTag(cardStyleButtonTag)
                .padding(.trailing, theme.spacing.xxSmall)
            }
    }

    private var nextStyleIcon: String {
        switch cardStyle {
        case .detailed: "list.bullet"
        case .compact: "photo"
        case .poster: "rectangle.grid.2x2"
        }
    }

    @ViewBuilder
    private func card(for episode: SwiftContinueTrackingEpisode) -> some View {
        switch cardStyle {
        case .detailed:
            detailedCard(episode)
        case .compact:
            compactCard(episode)
        case .poster:
            posterCard(episode)
                .episodeRowMenu(episodeMenuItems(episode.episodeId)) {
                    posterCard(episode)
                }
        }
    }

    private func detailedCard(_ episode: SwiftContinueTrackingEpisode) -> DetailedEpisodeCard {
        DetailedEpisodeCard(
            imageUrl: episode.imageUrl,
            episodeNumber: episode.episodeNumberFormatted,
            episodeTitle: episode.episodeTitle,
            overview: episode.overview,
            isWatched: episode.isWatched,
            hasAired: episode.hasAired,
            daysUntilAir: episode.daysUntilAir.map { Int($0) },
            dayLabelFormat: dayLabelFormat,
            tbdLabel: tbdLabel,
            markWatchedLabel: episode.isWatched ? markUnwatchedLabel : markWatchedLabel,
            markWatchedLongPressLabel: markWatchedLongPressLabel,
            moreLabel: moreLabel,
            openHint: openHint,
            badge: episode.badge?.label,
            airDate: episode.airDate,
            runtime: episode.runtime,
            rating: episode.rating,
            menuItems: episodeMenuItems(episode.episodeId),
            testTag: cardTag(episode.episodeId),
            markWatchedTestTag: watchedButtonTag(episode.episodeId),
            menuButtonTestTag: menuButtonTag(episode.episodeId),
            isUpdating: isUpdating(episode),
            onClick: { onOpen(episode) },
            onMarkWatched: { onMarkWatched(episode) },
            onMarkWatchedLongPress: longPress(episode)
        )
    }

    private func compactCard(_ episode: SwiftContinueTrackingEpisode) -> CompactEpisodeCard {
        CompactEpisodeCard(
            episodeNumber: episode.episodeNumberFormatted,
            episodeTitle: episode.episodeTitle,
            imageUrl: episode.imageUrl,
            isWatched: episode.isWatched,
            hasAired: episode.hasAired,
            daysUntilAir: episode.daysUntilAir.map { Int($0) },
            watchedLabel: episode.watchedLabel,
            dayLabelFormat: dayLabelFormat,
            tbdLabel: tbdLabel,
            openHint: openHint,
            menuItems: episodeMenuItems(episode.episodeId),
            testTag: cardTag(episode.episodeId),
            markWatchedTestTag: watchedButtonTag(episode.episodeId),
            markWatchedLabel: episode.isWatched ? markUnwatchedLabel : markWatchedLabel,
            markWatchedLongPressLabel: markWatchedLongPressLabel,
            watchedRowTag: watchedRowTag(episode.episodeId),
            onClick: { onOpen(episode) },
            onMarkWatched: { onMarkWatched(episode) },
            onMarkWatchedLongPress: longPress(episode),
            isUpdating: isUpdating(episode)
        )
    }

    private func posterCard(_ episode: SwiftContinueTrackingEpisode) -> PosterEpisodeCard {
        PosterEpisodeCard(
            title: episode.episodeTitle,
            episodeNumber: episode.episodeNumberFormatted,
            imageUrl: episode.imageUrl,
            runtime: episode.runtime,
            isWatched: episode.isWatched,
            hasAired: episode.hasAired,
            daysUntilAir: episode.daysUntilAir.map { Int($0) },
            dayLabelFormat: dayLabelFormat,
            tbdLabel: tbdLabel,
            watchedMarkLabel: watchedMarkLabel,
            openHint: openHint,
            testTag: cardTag(episode.episodeId),
            onClick: { onOpen(episode) }
        )
    }

    private func isUpdating(_ episode: SwiftContinueTrackingEpisode) -> Bool {
        updatingEpisodeIds.contains(episode.episodeId) && !episode.isMarkPending
    }

    private func longPress(_ episode: SwiftContinueTrackingEpisode) -> (() -> Void)? {
        onMarkWatchedLongPress.map { longPress in
            { longPress(episode) }
        }
    }

    private var nextEpisodeId: SwiftContinueTrackingEpisode.ID? {
        episodes.indices.contains(scrollIndex) ? episodes[scrollIndex].id : nil
    }
}

private enum DimensionConstants {
    static let touchTarget: CGFloat = 44
}

#Preview {
    VStack {
        ContinueTrackingSection(
            title: "Continue tracking",
            episodes: [
                SwiftContinueTrackingEpisode(
                    episodeId: 1,
                    seasonId: 1,
                    showId: 1,
                    episodeNumber: 1,
                    seasonNumber: 2,
                    episodeNumberFormatted: "S02 | E01 (E14)",
                    episodeTitle: "First Episode",
                    imageUrl: nil,
                    isWatched: true,
                    daysUntilAir: nil,
                    hasAired: true
                ),
                SwiftContinueTrackingEpisode(
                    episodeId: 2,
                    seasonId: 1,
                    showId: 1,
                    episodeNumber: 2,
                    seasonNumber: 2,
                    episodeNumberFormatted: "S02 | E02 (E15)",
                    episodeTitle: "Second Episode",
                    imageUrl: nil,
                    isWatched: true,
                    daysUntilAir: nil,
                    hasAired: true
                ),
                SwiftContinueTrackingEpisode(
                    episodeId: 3,
                    seasonId: 1,
                    showId: 1,
                    episodeNumber: 3,
                    seasonNumber: 2,
                    episodeNumberFormatted: "S02 | E03 (E16)",
                    episodeTitle: "Re:start",
                    imageUrl: nil,
                    isWatched: false,
                    daysUntilAir: nil,
                    hasAired: true
                ),
                SwiftContinueTrackingEpisode(
                    episodeId: 4,
                    seasonId: 1,
                    showId: 1,
                    episodeNumber: 4,
                    seasonNumber: 2,
                    episodeNumberFormatted: "S02 | E04 (E17)",
                    episodeTitle: "Fourth Episode",
                    imageUrl: nil,
                    isWatched: false,
                    daysUntilAir: 5,
                    hasAired: false
                ),
            ],
            scrollIndex: 2,
            cardStyle: .detailed,
            dayLabelFormat: { count in count == 1 ? "day" : "days" },
            tbdLabel: "TBD",
            onMarkWatched: { _ in }
        )
    }
}
