import Foundation
import TvManiacTestTags

enum FixtureData {
    static let breakingBadId: Int64 = 1396
    static let betterCallSaulId: Int64 = 60059
    static let breakingBadLink = URL(string: "tvmaniac://show/\(breakingBadId)")
    static let breakingBadFirstEpisodeId: Int64 = 73640
    static let breakingBadSecondEpisodeId: Int64 = 73641
    static let breakingBadThirdEpisodeId: Int64 = 73484
    static let breakingBadFirstSeasonLastEpisodeId: Int64 = 73488
    static let breakingBadSecondSeasonEpisodeId: Int64 = 73490
    static let breakingBadTitle = "Breaking Bad"
    static let pilotTitle = "Pilot"
    static let secondEpisodeTitle = "Cat's in the Bag..."
    static let thirdEpisodeTitle = "...And the Bag's in the River"
    static let fourthEpisodeTitle = "Cancer Man"
    static let fifthEpisodeTitle = "Gray Matter"
    static let sixthEpisodeTitle = "Crazy Handful of Nothin'"
    static let seventhEpisodeTitle = "A No-Rough-Stuff-Type Deal"
    static let secondSeasonEpisodeTitle = "Grilled"
    static let pilotGuestStarId: Int64 = 61535
    static let pilotGuestStarName = "Steven Michael Quezada"
    static let unstartedShowId: Int64 = 555_555
    static let lastFeaturedTitle = "Stranger Things"
    static let searchQuery = "Breaking Bad"
    static let directorName = "Alex Graves"
    static let castName = "Aaron Paul"
    static let otherCastName = "Bryan Cranston"
    static let firstCrewId: Int64 = 34396
    static let castRole = "Jesse Pinkman"
    static let castEpisodes = "7 Episodes"
    static let personBirthPlace = "London, England, UK"
    static let personBiography = "is a British actor"
    static let personOtherShowId: Int64 = 1104
    static let personOtherShowTitle = "Mad Men"
    static let mostWatchedShowTitle = "The Wire"
    static let secondGenreSlug = "animation"
    static let thirdGenreSlug = "comedy"
    static let lastGenreSlug = "thriller"
}

enum DiscoverRow {
    case trending
    case upcoming
    case topRated

    var key: String {
        switch self {
        case .trending: DiscoverTestTags.shared.ROW_KEY_TRENDING
        case .upcoming: DiscoverTestTags.shared.ROW_KEY_UPCOMING
        case .topRated: DiscoverTestTags.shared.ROW_KEY_TOP_RATED
        }
    }
}
