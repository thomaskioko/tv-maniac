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
    private let dayLabelFormat: (_ count: Int) -> String
    private let tbdLabel: String
    private let openHint: String
    private let onOpen: (SwiftContinueTrackingEpisode) -> Void
    private let onMarkWatched: (SwiftContinueTrackingEpisode) -> Void
    private let onMarkWatchedLongPress: ((SwiftContinueTrackingEpisode) -> Void)?
    private let updatingEpisodeIds: Set<Int64>
    private let episodeMenuItems: (Int64) -> [EpisodeRowMenuItem]
    private let watchedRowTag: (Int64) -> String?
    private let watchedButtonTag: (Int64) -> String?

    public init(
        title: String,
        episodes: [SwiftContinueTrackingEpisode],
        scrollIndex: Int,
        dayLabelFormat: @escaping (_ count: Int) -> String,
        tbdLabel: String,
        openHint: String = "",
        onOpen: @escaping (SwiftContinueTrackingEpisode) -> Void = { _ in },
        onMarkWatched: @escaping (SwiftContinueTrackingEpisode) -> Void,
        onMarkWatchedLongPress: ((SwiftContinueTrackingEpisode) -> Void)? = nil,
        updatingEpisodeIds: Set<Int64> = [],
        episodeMenuItems: @escaping (Int64) -> [EpisodeRowMenuItem] = { _ in [] },
        watchedRowTag: @escaping (Int64) -> String? = { _ in nil },
        watchedButtonTag: @escaping (Int64) -> String? = { _ in nil }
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
        self.watchedRowTag = watchedRowTag
        self.watchedButtonTag = watchedButtonTag
    }

    public var body: some View {
        if !episodes.isEmpty {
            VStack(alignment: .leading, spacing: theme.spacing.small) {
                Text(title)
                    .textStyle(theme.typography.titleMedium)
                    .foregroundStyle(.appOnSurface)
                    .padding(.horizontal, theme.spacing.medium)

                ScrollViewReader { proxy in
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(spacing: theme.spacing.xSmall) {
                            ForEach(episodes) { episode in
                                ContinueTrackingCard(
                                    episode: episode,
                                    dayLabelFormat: dayLabelFormat,
                                    tbdLabel: tbdLabel,
                                    openHint: openHint,
                                    onOpen: { onOpen(episode) },
                                    onMarkWatched: { onMarkWatched(episode) },
                                    onMarkWatchedLongPress: onMarkWatchedLongPress.map { longPress in
                                        { longPress(episode) }
                                    },
                                    isUpdating: updatingEpisodeIds.contains(episode.episodeId),
                                    menuItems: episodeMenuItems(episode.episodeId),
                                    watchedRowTag: watchedRowTag(episode.episodeId),
                                    watchedButtonTag: watchedButtonTag(episode.episodeId)
                                )
                                .id(episode.id)
                            }
                        }
                    }
                    .contentMargins(.horizontal, theme.spacing.medium, for: .scrollContent)
                    .task(id: nextEpisodeId) {
                        guard let nextEpisodeId else { return }

                        try? await Task.sleep(for: .milliseconds(100))

                        guard !Task.isCancelled else { return }

                        await MainActor.run {
                            withAnimation(reduceMotion ? nil : .easeInOut(duration: 0.3)) {
                                proxy.scrollTo(nextEpisodeId, anchor: .leading)
                            }
                        }
                    }
                }
            }
            .padding(.vertical, theme.spacing.medium)
        }
    }

    private var nextEpisodeId: SwiftContinueTrackingEpisode.ID? {
        episodes.indices.contains(scrollIndex) ? episodes[scrollIndex].id : nil
    }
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
            dayLabelFormat: { count in count == 1 ? "day" : "days" },
            tbdLabel: "TBD",
            onMarkWatched: { _ in }
        )
    }
}
