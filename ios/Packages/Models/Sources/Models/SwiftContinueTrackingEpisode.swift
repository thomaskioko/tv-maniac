import Foundation

public struct SwiftEpisodeCardBadge: Equatable {
    public enum BadgeType {
        case upNext
        case watched
    }

    public let type: BadgeType
    public let label: String

    public init(type: BadgeType, label: String) {
        self.type = type
        self.label = label
    }
}

public struct SwiftContinueTrackingEpisode: Identifiable {
    public var id: Int64 {
        episodeId
    }

    public let episodeId: Int64
    public let seasonId: Int64
    public let showId: Int64
    public let episodeNumber: Int64
    public let seasonNumber: Int64
    public let episodeNumberFormatted: String
    public let episodeTitle: String
    public let imageUrl: String?
    public let isWatched: Bool
    public let daysUntilAir: Int64?
    public let hasAired: Bool
    public let badge: SwiftEpisodeCardBadge?
    public let airDate: String?
    public let overview: String?
    public let runtime: String?
    public let rating: Double?
    public let isMarkPending: Bool
    public let watchedLabel: String?

    public init(
        episodeId: Int64,
        seasonId: Int64,
        showId: Int64,
        episodeNumber: Int64,
        seasonNumber: Int64,
        episodeNumberFormatted: String,
        episodeTitle: String,
        imageUrl: String?,
        isWatched: Bool,
        daysUntilAir: Int64?,
        hasAired: Bool,
        badge: SwiftEpisodeCardBadge? = nil,
        airDate: String? = nil,
        overview: String? = nil,
        runtime: String? = nil,
        rating: Double? = nil,
        isMarkPending: Bool = false,
        watchedLabel: String? = nil
    ) {
        self.episodeId = episodeId
        self.seasonId = seasonId
        self.showId = showId
        self.episodeNumber = episodeNumber
        self.seasonNumber = seasonNumber
        self.episodeNumberFormatted = episodeNumberFormatted
        self.episodeTitle = episodeTitle
        self.imageUrl = imageUrl
        self.isWatched = isWatched
        self.daysUntilAir = daysUntilAir
        self.hasAired = hasAired
        self.badge = badge
        self.airDate = airDate
        self.overview = overview
        self.runtime = runtime
        self.rating = rating
        self.isMarkPending = isMarkPending
        self.watchedLabel = watchedLabel
    }
}
