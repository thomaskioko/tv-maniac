import Foundation

public struct EpisodePage: Identifiable, Equatable {
    public let id: Int64
    public let imageUrl: String?
    public let info: EpisodePageInfo?

    public init(id: Int64, imageUrl: String?, info: EpisodePageInfo? = nil) {
        self.id = id
        self.imageUrl = imageUrl
        self.info = info
    }
}

public struct EpisodePageInfo: Equatable {
    public let episode: EpisodeDetailsEpisode
    public let toggleWatched: String

    public init(episode: EpisodeDetailsEpisode, toggleWatched: String) {
        self.episode = episode
        self.toggleWatched = toggleWatched
    }
}

public struct EpisodeDetailsEpisode: Equatable {
    public let code: String
    public let title: String
    public let rating: Double?
    public let votes: String?
    public let airDate: String?
    public let runtime: String?
    public let overview: String?
    public let isWatched: Bool
    public let userRating: Int?
    public let isUpdating: Bool
    public let watchedDescription: String

    public init(
        code: String,
        title: String,
        rating: Double?,
        votes: String?,
        airDate: String?,
        runtime: String?,
        overview: String?,
        isWatched: Bool,
        userRating: Int?,
        isUpdating: Bool,
        watchedDescription: String
    ) {
        self.code = code
        self.title = title
        self.rating = rating
        self.votes = votes
        self.airDate = airDate
        self.runtime = runtime
        self.overview = overview
        self.isWatched = isWatched
        self.userRating = userRating
        self.isUpdating = isUpdating
        self.watchedDescription = watchedDescription
    }
}

public struct EpisodeWatch: Identifiable, Equatable {
    public let id: String
    public let label: String
    public let date: String
    public let canChangeDate: Bool

    public init(id: String, label: String, date: String, canChangeDate: Bool) {
        self.id = id
        self.label = label
        self.date = date
        self.canChangeDate = canChangeDate
    }
}

public struct EpisodeCredit: Identifiable, Equatable {
    public let id: Int64
    public let name: String
    public let role: String
    public let profileUrl: String?

    public init(id: Int64, name: String, role: String, profileUrl: String?) {
        self.id = id
        self.name = name
        self.role = role
        self.profileUrl = profileUrl
    }
}

public struct EpisodeDetailsLabels: Equatable {
    public let back: String
    public let toggleWatched: String
    public let rate: String
    public let watchHistory: String
    public let watchAgain: String
    public let changeDate: String
    public let removeFromHistory: String
    public let more: String
    public let about: String
    public let cast: String
    public let crew: String
    public let retry: String
    public let goToEpisode: String
    public let chooseSeason: String
    public let numbers: String
    public let images: String
    public let close: String
    public let seasonUnaired: String
    public let watched: String

    public init(
        back: String,
        toggleWatched: String,
        rate: String,
        watchHistory: String,
        watchAgain: String,
        changeDate: String,
        removeFromHistory: String,
        more: String,
        about: String,
        cast: String,
        crew: String,
        retry: String,
        goToEpisode: String,
        chooseSeason: String,
        numbers: String,
        images: String,
        close: String,
        seasonUnaired: String,
        watched: String
    ) {
        self.back = back
        self.toggleWatched = toggleWatched
        self.rate = rate
        self.watchHistory = watchHistory
        self.watchAgain = watchAgain
        self.changeDate = changeDate
        self.removeFromHistory = removeFromHistory
        self.more = more
        self.about = about
        self.cast = cast
        self.crew = crew
        self.retry = retry
        self.goToEpisode = goToEpisode
        self.chooseSeason = chooseSeason
        self.numbers = numbers
        self.images = images
        self.close = close
        self.seasonUnaired = seasonUnaired
        self.watched = watched
    }
}

public struct EpisodeDetailsTags {
    let backButton: String?
    let showTitle: String?
    let imageRow: String?
    let title: String?
    let checkButton: String?
    let watchMenuButton: (String) -> String?
    let pill: String?
    let pickerClose: String?
    let pickerSeasonButton: String?
    let pickerSeason: (Int64) -> String?
    let pickerEpisode: (Int64) -> String?

    public init(
        backButton: String? = nil,
        showTitle: String? = nil,
        imageRow: String? = nil,
        title: String? = nil,
        checkButton: String? = nil,
        watchMenuButton: @escaping (String) -> String? = { _ in nil },
        pill: String? = nil,
        pickerClose: String? = nil,
        pickerSeasonButton: String? = nil,
        pickerSeason: @escaping (Int64) -> String? = { _ in nil },
        pickerEpisode: @escaping (Int64) -> String? = { _ in nil }
    ) {
        self.backButton = backButton
        self.showTitle = showTitle
        self.imageRow = imageRow
        self.title = title
        self.checkButton = checkButton
        self.watchMenuButton = watchMenuButton
        self.pill = pill
        self.pickerClose = pickerClose
        self.pickerSeasonButton = pickerSeasonButton
        self.pickerSeason = pickerSeason
        self.pickerEpisode = pickerEpisode
    }
}

public enum EpisodeDetailsScreenAction: Equatable {
    case back
    case showTapped
    case episodeSelected(Int64)
    case checkTapped
    case checkHeld
    case rateTapped
    case changeDate
    case removeWatch
    case watchAgain
    case personTapped(Int64)
    case seasonTapped
    case adjacentSeasonTapped
    case retry
    case pickerOpened
    case pickerDismissed
    case seasonListOpened
    case seasonListClosed
    case pickerSeasonSelected(Int64)
    case pickerStyleSelected(EpisodePickerMode)
    case pickerRetry
}
