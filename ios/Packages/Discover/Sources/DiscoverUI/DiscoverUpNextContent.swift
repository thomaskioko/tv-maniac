import Components
import DesignSystem
import Models
import SwiftUI
import UpNext

public struct DiscoverUpNextContent: View {
    private let title: String
    private let episodes: [SwiftNextEpisode]
    private let moreTag: String?
    private let onEpisodeClicked: (SwiftNextEpisode) -> Void
    private let onMoreClicked: () -> Void
    private let longPressLabel: String
    private let onEpisodeLongPressed: (SwiftNextEpisode) -> Void

    public init(
        title: String,
        episodes: [SwiftNextEpisode],
        moreTag: String? = nil,
        onEpisodeClicked: @escaping (SwiftNextEpisode) -> Void,
        onMoreClicked: @escaping () -> Void,
        longPressLabel: String = "",
        onEpisodeLongPressed: @escaping (SwiftNextEpisode) -> Void = { _ in }
    ) {
        self.title = title
        self.episodes = episodes
        self.moreTag = moreTag
        self.onEpisodeClicked = onEpisodeClicked
        self.onMoreClicked = onMoreClicked
        self.longPressLabel = longPressLabel
        self.onEpisodeLongPressed = onEpisodeLongPressed
    }

    public var body: some View {
        NextEpisodesSection(
            title: title,
            episodes: episodes,
            chevronStyle: .chevronOnly,
            onEpisodeClick: onEpisodeClicked,
            onSeeAllClick: onMoreClicked,
            moreTag: moreTag,
            longPressLabel: longPressLabel,
            onEpisodeLongPress: onEpisodeLongPressed
        )
    }
}

#Preview("Up Next - Empty") {
    DiscoverUpNextContent(
        title: "Up Next",
        episodes: [],
        onEpisodeClicked: { _ in },
        onMoreClicked: {}
    )
    .appPreview()
}

#Preview("Up Next - Content") {
    DiscoverUpNextContent(
        title: "Up Next",
        episodes: [
            SwiftNextEpisode(
                showId: 1,
                showName: "Breaking Bad",
                imageUrl: nil,
                episodeId: 101,
                episodeTitle: "Pilot",
                episodeNumber: "S01E01",
                runtime: "58 min",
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
                runtime: "62 min",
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
