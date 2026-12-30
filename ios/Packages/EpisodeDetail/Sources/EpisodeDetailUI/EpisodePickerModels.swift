public struct EpisodePicker: Equatable {
    public let seasons: [PickerSeason]
    public let isChoosingSeason: Bool
    public let style: EpisodePickerMode
    public let episodes: [PickerEpisode]
    public let isLoading: Bool
    public let error: String?

    public init(
        seasons: [PickerSeason],
        isChoosingSeason: Bool,
        style: EpisodePickerMode,
        episodes: [PickerEpisode],
        isLoading: Bool,
        error: String?
    ) {
        self.seasons = seasons
        self.isChoosingSeason = isChoosingSeason
        self.style = style
        self.episodes = episodes
        self.isLoading = isLoading
        self.error = error
    }
}

public enum EpisodePickerMode: CaseIterable, Equatable {
    case numbers
    case images
}

public struct PickerSeason: Identifiable, Equatable {
    public var id: Int64 {
        number
    }

    public let number: Int64
    public let title: String
    public let episodeCount: String
    public let isSelected: Bool

    public init(number: Int64, title: String, episodeCount: String, isSelected: Bool) {
        self.number = number
        self.title = title
        self.episodeCount = episodeCount
        self.isSelected = isSelected
    }
}

public struct PickerEpisode: Identifiable, Equatable {
    public let id: Int64
    public let number: Int
    public let label: String
    public let title: String
    public let imageUrl: String?
    public let isCurrent: Bool

    public init(id: Int64, number: Int, label: String, title: String, imageUrl: String?, isCurrent: Bool) {
        self.id = id
        self.number = number
        self.label = label
        self.title = title
        self.imageUrl = imageUrl
        self.isCurrent = isCurrent
    }
}
