import TvManiacTestTags

enum FixtureData {
    static let breakingBadId: Int64 = 1396
    static let unstartedShowId: Int64 = 555_555
    static let searchQuery = "Breaking Bad"
    static let directorName = "Alex Graves"
    static let castName = "Aaron Paul"
    static let otherCastName = "Bryan Cranston"
    static let firstCrewId: Int64 = 34396
    static let personName = "Jared Harris"
    static let personOtherShowId: Int64 = 1104
    static let mostWatchedShowTitle = "The Wire"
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
