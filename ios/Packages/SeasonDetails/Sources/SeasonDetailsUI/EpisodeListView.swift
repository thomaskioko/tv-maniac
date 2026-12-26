import Components
import DesignSystem
import Models
import SwiftUI

public struct EpisodeListView: View {
    @Environment(\.appTheme) private var theme

    private let title: String
    private let episodeCount: Int64
    private let watchProgress: Float
    private let expandEpisodeItems: Bool
    private let isSeasonWatched: Bool
    private let items: [SwiftEpisode]
    private let dayLabelFormat: (_ count: Int) -> String
    private let tbdLabel: String
    private let onEpisodeHeaderClicked: () -> Void
    private let onWatchedStateClicked: () -> Void
    private let onEpisodeWatchToggle: (SwiftEpisode) -> Void
    private let onEpisodeWatchLongPress: ((SwiftEpisode) -> Void)?
    private let onEpisodeTapped: (SwiftEpisode) -> Void
    private let episodeMenuItems: (Int64) -> [EpisodeRowMenuItem]

    public init(
        title: String,
        episodeCount: Int64,
        watchProgress: Float,
        expandEpisodeItems: Bool,
        isSeasonWatched: Bool,
        items: [SwiftEpisode],
        dayLabelFormat: @escaping (_ count: Int) -> String = { count in count == 1 ? "day" : "days" },
        tbdLabel: String = "TBD",
        onEpisodeHeaderClicked: @escaping () -> Void,
        onWatchedStateClicked: @escaping () -> Void,
        onEpisodeWatchToggle: @escaping (SwiftEpisode) -> Void = { _ in },
        onEpisodeWatchLongPress: ((SwiftEpisode) -> Void)? = nil,
        onEpisodeTapped: @escaping (SwiftEpisode) -> Void = { _ in },
        episodeMenuItems: @escaping (Int64) -> [EpisodeRowMenuItem] = { _ in [] }
    ) {
        self.title = title
        self.episodeCount = episodeCount
        self.watchProgress = watchProgress
        self.expandEpisodeItems = expandEpisodeItems
        self.isSeasonWatched = isSeasonWatched
        self.items = items
        self.dayLabelFormat = dayLabelFormat
        self.tbdLabel = tbdLabel
        self.onEpisodeHeaderClicked = onEpisodeHeaderClicked
        self.onWatchedStateClicked = onWatchedStateClicked
        self.onEpisodeWatchToggle = onEpisodeWatchToggle
        self.onEpisodeWatchLongPress = onEpisodeWatchLongPress
        self.onEpisodeTapped = onEpisodeTapped
        self.episodeMenuItems = episodeMenuItems
    }

    public var body: some View {
        VStack {
            EpisodeCollapsible(
                title: title,
                episodeCount: episodeCount,
                watchProgress: CGFloat(watchProgress),
                isCollapsed: expandEpisodeItems,
                isSeasonWatched: isSeasonWatched,
                onCollapseClicked: onEpisodeHeaderClicked,
                onWatchedStateClicked: onWatchedStateClicked
            ) {
                verticalEpisodeListView
            }
        }
        .padding(.top, theme.spacing.medium)
    }

    private var verticalEpisodeListView: some View {
        VStack {
            ScrollView(.vertical, showsIndicators: false) {
                LazyVStack(spacing: theme.spacing.xSmall) {
                    ForEach(items, id: \.episodeId) { item in
                        EpisodeItemView(
                            imageUrl: item.imageUrl,
                            episodeTitle: item.title,
                            episodeOverView: item.overview,
                            isWatched: item.isWatched,
                            isEpisodeUpdating: item.isEpisodeUpdating,
                            daysUntilAir: item.daysUntilAir,
                            hasAired: item.hasAired,
                            dayLabelFormat: dayLabelFormat,
                            tbdLabel: tbdLabel,
                            onWatchedToggle: { onEpisodeWatchToggle(item) },
                            onWatchedLongPress: onEpisodeWatchLongPress.map { longPress in
                                { longPress(item) }
                            },
                            menuItems: episodeMenuItems(item.episodeId)
                        )
                        .contentShape(Rectangle())
                        .onTapGesture { onEpisodeTapped(item) }
                    }
                }
            }
        }
    }
}

#Preview {
    EpisodeListView(
        title: "Episodes",
        episodeCount: 3,
        watchProgress: 0.4,
        expandEpisodeItems: false,
        isSeasonWatched: false,
        items: [
            .init(
                episodeId: 123,
                title: "E1 Model 101",
                overview: "In 1997, a haunted scientist brushes his family aside for an all-consuming project. In 2022, a renegade fighter battles a powerful robot for vital data.",
                imageUrl: "https://image.tmdb.org/t/p/w780/https://image.tmdb.org/t/p/w780/8rjILRAlcvI9y7vJuH9yNjKYhta.jpg"
            ),
            .init(
                episodeId: 1234,
                title: "E2 Model 102",
                overview: "Eiko and the Terminator arrive in 1997 with identical missions: find Dr. Malcolm Lee. Meanwhile, Lee's three children sneak out of their apartment.",
                imageUrl: "https://image.tmdb.org/t/p/w780/https://image.tmdb.org/t/p/w780/xfy7Z5IL5QMJo9XCx69s3HlP8Sl.jpg"
            ),
            .init(
                episodeId: 1233,
                title: "E3 Model 103",
                overview: "Malcolm confides in Kokoro about his recurring nightmare. The three children continue their underground trek, unaware of looming danger.",
                imageUrl: "https://image.tmdb.org/t/p/w780/https://image.tmdb.org/t/p/w780/uNXoR4PR4Uh2ymXz12Z1mhwZoJS.jpg"
            ),
        ],
        onEpisodeHeaderClicked: {},
        onWatchedStateClicked: {}
    )
}
