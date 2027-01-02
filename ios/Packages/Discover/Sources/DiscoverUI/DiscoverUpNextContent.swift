import Components
import DesignSystem
import Models
import SwiftUI
import UpNext

public struct DiscoverUpNextContent: View {
    private let title: String
    private let seeAllLabel: String
    private let episodes: [SwiftNextEpisode]
    private let moreTag: String?
    private let onEpisodeClicked: (SwiftNextEpisode) -> Void
    private let onMoreClicked: () -> Void
    private let longPressLabel: String
    private let onEpisodeLongPressed: (SwiftNextEpisode) -> Void
    private let cardStyle: SwiftEpisodeCardStyle
    private let updatingEpisodeIds: Set<Int64>
    private let markWatchedLabel: String
    private let markWatchedLongPressLabel: String
    private let onCheckClicked: (SwiftNextEpisode) -> Void
    private let onCheckLongPressed: (SwiftNextEpisode) -> Void
    private let cardTag: (Int64) -> String?
    private let checkButtonTag: (Int64) -> String?
    private let menuButtonTag: (Int64) -> String?
    private let watchedRowTag: (Int64) -> String?

    public init(
        title: String,
        seeAllLabel: String,
        episodes: [SwiftNextEpisode],
        moreTag: String? = nil,
        onEpisodeClicked: @escaping (SwiftNextEpisode) -> Void,
        onMoreClicked: @escaping () -> Void,
        longPressLabel: String = "",
        onEpisodeLongPressed: @escaping (SwiftNextEpisode) -> Void = { _ in },
        cardStyle: SwiftEpisodeCardStyle = .detailed,
        updatingEpisodeIds: Set<Int64> = [],
        markWatchedLabel: String = "",
        markWatchedLongPressLabel: String = "",
        onCheckClicked: @escaping (SwiftNextEpisode) -> Void = { _ in },
        onCheckLongPressed: @escaping (SwiftNextEpisode) -> Void = { _ in },
        cardTag: @escaping (_ showId: Int64) -> String? = { _ in nil },
        checkButtonTag: @escaping (_ episodeId: Int64) -> String? = { _ in nil },
        menuButtonTag: @escaping (_ episodeId: Int64) -> String? = { _ in nil },
        watchedRowTag: @escaping (_ episodeId: Int64) -> String? = { _ in nil }
    ) {
        self.title = title
        self.seeAllLabel = seeAllLabel
        self.episodes = episodes
        self.moreTag = moreTag
        self.onEpisodeClicked = onEpisodeClicked
        self.onMoreClicked = onMoreClicked
        self.longPressLabel = longPressLabel
        self.onEpisodeLongPressed = onEpisodeLongPressed
        self.cardStyle = cardStyle
        self.updatingEpisodeIds = updatingEpisodeIds
        self.markWatchedLabel = markWatchedLabel
        self.markWatchedLongPressLabel = markWatchedLongPressLabel
        self.onCheckClicked = onCheckClicked
        self.onCheckLongPressed = onCheckLongPressed
        self.cardTag = cardTag
        self.checkButtonTag = checkButtonTag
        self.menuButtonTag = menuButtonTag
        self.watchedRowTag = watchedRowTag
    }

    public var body: some View {
        NextEpisodesSection(
            title: title,
            episodes: episodes,
            chevronStyle: .withTitle(seeAllLabel),
            onEpisodeClick: onEpisodeClicked,
            onSeeAllClick: onMoreClicked,
            moreTag: moreTag,
            longPressLabel: longPressLabel,
            onEpisodeLongPress: onEpisodeLongPressed,
            cardStyle: cardStyle,
            updatingEpisodeIds: updatingEpisodeIds,
            markWatchedLabel: markWatchedLabel,
            markWatchedLongPressLabel: markWatchedLongPressLabel,
            onCheckClick: onCheckClicked,
            onCheckLongPress: onCheckLongPressed,
            cardTag: cardTag,
            checkButtonTag: checkButtonTag,
            menuButtonTag: menuButtonTag,
            watchedRowTag: watchedRowTag
        )
    }
}

#Preview("Up Next - Empty") {
    DiscoverUpNextContent(
        title: "Up Next",
        seeAllLabel: "See All",
        episodes: [],
        onEpisodeClicked: { _ in },
        onMoreClicked: {}
    )
    .appPreview()
}

#Preview("Up Next - Content") {
    DiscoverUpNextContent(
        title: "Up Next",
        seeAllLabel: "See All",
        episodes: [
            SwiftNextEpisode(
                showId: 1,
                showName: "Breaking Bad",
                imageUrl: nil,
                episodeId: 101,
                episodeTitle: "Pilot",
                episodeNumber: "S01E01",
                runtime: "58m",
                overview: "A high school chemistry teacher turns to manufacturing methamphetamine.",
                badge: .premiere,
                remainingEpisodes: 7,
                watchedCount: 1,
                totalCount: 8
            ),
            SwiftNextEpisode(
                showId: 2,
                showName: "Game of Thrones",
                imageUrl: nil,
                episodeId: 201,
                episodeTitle: "Winter Is Coming",
                episodeNumber: "S01E01",
                runtime: "62m",
                overview: "Eddard Stark is torn between his family and an old friend.",
                badge: .new,
                remainingEpisodes: 9,
                watchedCount: 0,
                totalCount: 10
            ),
        ],
        onEpisodeClicked: { _ in },
        onMoreClicked: {}
    )
    .appPreview()
}
