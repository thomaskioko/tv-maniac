import Foundation

public enum SwiftEpisodeBadge {
    case premiere
    case new
    case none
}

public struct SwiftNextEpisode: Identifiable {
    public let id: UUID = .init()
    public let showId: Int64
    public let showName: String
    public let imageUrl: String?
    public let episodeId: Int64
    public let episodeTitle: String
    public let episodeNumber: String
    public let seasonId: Int64
    public let seasonNumber: Int64
    public let episodeNumberValue: Int64
    public let runtime: String?
    public let overview: String
    public let badge: SwiftEpisodeBadge
    public let remainingEpisodes: Int32
    public let watchedCount: Int64
    public let totalCount: Int64
    public let rating: Double?
    public let voteCount: Int64?
    public let watchedLabel: String?
    public let airDate: String?
    public let isNewSeason: Bool
    public let timeLeft: String?
    public let contentDescription: String

    public init(
        showId: Int64,
        showName: String,
        imageUrl: String?,
        episodeId: Int64,
        episodeTitle: String,
        episodeNumber: String,
        seasonId: Int64 = 0,
        seasonNumber: Int64 = 0,
        episodeNumberValue: Int64 = 0,
        runtime: String?,
        overview: String,
        badge: SwiftEpisodeBadge = .none,
        remainingEpisodes: Int32 = 0,
        watchedCount: Int64 = 0,
        totalCount: Int64 = 0,
        rating: Double? = nil,
        voteCount: Int64? = nil,
        watchedLabel: String? = nil,
        airDate: String? = nil,
        isNewSeason: Bool = false,
        timeLeft: String? = nil,
        contentDescription: String = ""
    ) {
        self.showId = showId
        self.showName = showName
        self.imageUrl = imageUrl
        self.episodeId = episodeId
        self.episodeTitle = episodeTitle
        self.episodeNumber = episodeNumber
        self.seasonId = seasonId
        self.seasonNumber = seasonNumber
        self.episodeNumberValue = episodeNumberValue
        self.runtime = runtime
        self.overview = overview
        self.badge = badge
        self.remainingEpisodes = remainingEpisodes
        self.watchedCount = watchedCount
        self.totalCount = totalCount
        self.rating = rating
        self.voteCount = voteCount
        self.watchedLabel = watchedLabel
        self.airDate = airDate
        self.isNewSeason = isNewSeason
        self.timeLeft = timeLeft
        self.contentDescription = contentDescription
    }
}
