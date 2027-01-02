import Components
import Models
import TvManiac

// MARK: - ImageQuality Mapping

public extension TvManiac.ImageQuality {
    func toSwift() -> SwiftImageQuality {
        if self == ImageQuality.auto_ {
            return .auto
        }
        if self == ImageQuality.high {
            return .high
        }
        if self == ImageQuality.medium {
            return .medium
        }
        return .low
    }

    static func fromSwift(_ swiftQuality: SwiftImageQuality) -> TvManiac.ImageQuality {
        switch swiftQuality {
        case .auto: ImageQuality.auto_
        case .high: ImageQuality.high
        case .medium: ImageQuality.medium
        case .low: ImageQuality.low
        }
    }
}

public extension TvManiac.ContinueWatchingItem {
    func toSwift() -> ShowPosterImage {
        .init(
            showId: showId,
            title: title,
            posterUrl: posterImageUrl,
            inLibrary: true
        )
    }
}

public extension TvManiac.StartWatchingItem {
    func toSwift() -> ShowPosterImage {
        .init(
            showId: showId,
            title: title,
            posterUrl: posterImageUrl,
            inLibrary: true
        )
    }
}

public extension TvManiac.SeasonImagesModel {
    func toSwift() -> ShowPosterImage {
        .init(
            showId: id,
            title: "",
            posterUrl: imageUrl,
            inLibrary: false
        )
    }
}

public extension TvManiac.TvShow {
    func toSwift() -> ShowPosterImage {
        .init(
            showId: showId,
            title: title,
            posterUrl: posterImageUrl,
            inLibrary: inLibrary,
            year: year,
            date: date
        )
    }
}

public extension TvManiac.GenreShow {
    func toSwift() -> ShowPosterImage {
        .init(
            showId: showId,
            title: title,
            posterUrl: posterImageUrl,
            inLibrary: inLibrary,
            year: year
        )
    }
}

public extension TvManiac.DiscoverShow {
    func toSwift() -> SwiftShow {
        .init(
            showId: showId,
            title: title,
            posterUrl: posterImageUrl,
            backdropUrl: nil,
            inLibrary: inLibrary,
            score: score?.doubleValue,
            date: date,
            overview: overView,
            logoUrl: logoImageUrl,
            headerImageUrl: headerImageUrl
        )
    }
}

public extension TvManiac.GenreRowModel {
    func toSwift() -> SwiftGenreRow {
        .init(
            id: slug,
            name: name,
            subtitle: subtitle,
            shows: shows.map { show in
                SwiftShow(
                    showId: show.showId,
                    title: show.title,
                    posterUrl: show.posterImageUrl,
                    inLibrary: show.inLibrary
                )
            }
        )
    }
}

public extension TvManiac.ShowModel {
    func toSwift() -> SwiftShow {
        .init(
            showId: showId,
            title: title,
            posterUrl: posterImageUrl,
            backdropUrl: nil,
            inLibrary: isInLibrary
        )
    }
}

public extension TvManiac.TrailerModel {
    func toSwift() -> SwiftTrailer {
        .init(
            showId: showId,
            key: key,
            name: name,
            youtubeThumbnailUrl: youtubeThumbnailUrl
        )
    }
}

public extension TvManiac.Trailer {
    func toSwift() -> SwiftTrailer {
        .init(
            showId: showId,
            key: key,
            name: name,
            youtubeThumbnailUrl: youtubeThumbnailUrl
        )
    }
}

public extension TvManiac.CastModel {
    func toSwift() -> SwiftCast {
        .init(
            castId: id,
            name: name,
            characterName: characterName,
            profileUrl: profileUrl,
            episodeCount: episodeCount
        )
    }
}

public extension TvManiac.CrewDepartmentModel {
    func toSwift() -> SwiftCrewDepartment {
        .init(title: title, members: members.map { $0.toSwift() })
    }
}

public extension TvManiac.CrewMemberModel {
    func toSwift() -> SwiftCrewMember {
        .init(id: id, name: name, profileUrl: profileUrl, job: job)
    }
}

public extension TvManiac.CastTab {
    func toSwift() -> SwiftCastTab {
        self == .crew ? .crew : .cast
    }
}

public extension SwiftCastTab {
    func toKotlin() -> TvManiac.CastTab {
        switch self {
        case .cast: .cast
        case .crew: .crew
        }
    }
}

public extension TvManiac.ProviderModel {
    func toSwift() -> SwiftProviders {
        .init(providerId: id, logoUrl: logoUrl, name: name, offerLabel: offerLabel)
    }
}

public extension TvManiac.SeasonModel {
    func toSwift() -> SwiftSeason {
        .init(
            tvShowId: tvShowId,
            seasonId: seasonId,
            seasonNumber: seasonNumber,
            name: name,
            watchedCount: watchedCount,
            totalCount: totalCount,
            progressPercentage: progressPercentage
        )
    }
}

public extension String {
    func toSwift() -> SwiftGenres {
        .init(name: self)
    }
}

public extension TvManiac.TvShow {
    func toSwift() -> SwiftShow {
        .init(
            showId: showId,
            title: title,
            posterUrl: posterImageUrl,
            inLibrary: inLibrary
        )
    }
}

public extension TvManiac.EpisodeDetailsModel {
    func toSwift() -> SwiftEpisode {
        .init(
            episodeId: id,
            title: episodeNumberTitle,
            overview: overview,
            imageUrl: imageUrl,
            seasonNumber: seasonNumber,
            episodeNumber: Int64(episodeNumber),
            isWatched: isWatched,
            isEpisodeUpdating: isEpisodeUpdating,
            daysUntilAir: daysUntilAir?.int64Value,
            hasPreviousUnwatched: hasPreviousUnwatched,
            hasAired: hasAired
        )
    }
}

public extension TvManiac.SeasonImagesModel {
    func toSwift() -> SwiftShow {
        .init(
            showId: id,
            title: "",
            posterUrl: imageUrl,
            inLibrary: false
        )
    }
}

public extension TvManiac.NextEpisodeUiModel {
    func toSwift() -> SwiftNextEpisode {
        .init(
            showId: showId,
            showName: showName,
            imageUrl: imageUrl,
            episodeId: episodeId,
            episodeTitle: episodeTitle,
            episodeNumber: episodeNumberFormatted,
            seasonId: seasonId,
            seasonNumber: seasonNumber,
            episodeNumberValue: episodeNumber,
            runtime: runtime,
            overview: overview,
            badge: isNew ? .new : .none,
            rating: rating?.doubleValue,
            voteCount: voteCount?.int64Value,
            watchedLabel: watchedLabel,
            airDate: airDate
        )
    }
}

public extension TvManiac.ShowItem {
    func toSwift() -> SwiftShow {
        .init(
            showId: showId,
            title: title,
            posterUrl: posterImageUrl,
            backdropUrl: nil,
            inLibrary: inLibrary
        )
    }
}

public extension TvManiac.ContinueTrackingEpisodeModel {
    func toSwift() -> SwiftContinueTrackingEpisode {
        .init(
            episodeId: episodeId,
            seasonId: seasonId,
            showId: showId,
            episodeNumber: episodeNumber,
            seasonNumber: seasonNumber,
            episodeNumberFormatted: episodeNumberFormatted,
            episodeTitle: episodeTitle,
            imageUrl: imageUrl,
            isWatched: isWatched,
            daysUntilAir: daysUntilAir?.int64Value,
            hasAired: hasAired,
            badge: badge?.toSwift(),
            airDate: airDate,
            overview: overview,
            runtime: runtime,
            rating: rating?.doubleValue,
            isMarkPending: isMarkPending,
            watchedLabel: watchedLabel
        )
    }
}

public extension TvManiac.SettingsEpisodeCardStyle {
    func toSwift() -> SwiftEpisodeCardStyle {
        switch self {
        case .compact: .compact
        case .poster: .poster
        default: .detailed
        }
    }
}

public extension TvManiac.ShowDetailsCardStyle {
    func toSwift() -> SwiftEpisodeCardStyle {
        switch self {
        case .compact: .compact
        case .poster: .poster
        default: .detailed
        }
    }
}

public extension TvManiac.DiscoverCardStyle {
    func toSwift() -> SwiftEpisodeCardStyle {
        switch self {
        case .compact: .compact
        case .poster: .poster
        default: .detailed
        }
    }
}

public extension TvManiac.EpisodeCardBadge {
    func toSwift() -> SwiftEpisodeCardBadge {
        .init(type: type == .watched ? .watched : .upNext, label: label)
    }
}

public extension TvManiac.UpNextEpisodeItem {
    func toSwift() -> SwiftNextEpisode {
        .init(
            showId: showId,
            showName: showName,
            imageUrl: stillImage,
            episodeId: episodeId,
            episodeTitle: episodeTitle,
            episodeNumber: episodeNumberFormatted,
            seasonId: seasonId,
            seasonNumber: seasonNumber,
            episodeNumberValue: episodeNumber,
            runtime: runtime,
            overview: overview,
            badge: badge?.toSwift() ?? .none,
            remainingEpisodes: remainingEpisodes,
            watchedCount: watchedCount,
            totalCount: totalCount,
            watchedLabel: watchedLabel
        )
    }
}

public extension TvManiac.EpisodeBadge {
    func toSwift() -> SwiftEpisodeBadge {
        if self == EpisodeBadge.premiere {
            return .premiere
        }
        return .new
    }
}

public extension TvManiac.UpNextEpisodeUiModel {
    func toSwift() -> SwiftNextEpisode {
        .init(
            showId: showId,
            showName: showName,
            imageUrl: imageUrl,
            episodeId: episodeId?.int64Value ?? 0,
            episodeTitle: episodeName ?? "",
            episodeNumber: formattedEpisodeNumber,
            seasonId: seasonId?.int64Value ?? 0,
            seasonNumber: seasonNumber?.int64Value ?? 0,
            episodeNumberValue: episodeNumber?.int64Value ?? 0,
            runtime: formattedRuntime,
            overview: overview ?? "",
            remainingEpisodes: Int32(remainingEpisodes),
            watchedCount: watchedCount,
            totalCount: totalCount,
            rating: rating?.doubleValue,
            voteCount: voteCount?.int64Value,
            watchedLabel: watchedLabel,
            isNewSeason: isNewSeason,
            timeLeft: timeLeft,
            contentDescription: contentDescription
        )
    }
}

public extension TvManiac.DiscoverFeaturedState {
    var featuredShowsSwift: [SwiftShow] {
        Array(featuredShows).map { $0.toSwift() }
    }
}

public extension TvManiac.DiscoverCatalogState {
    var trendingShowsSwift: [SwiftShow] {
        Array(trendingShows).map { $0.toSwift() }
    }

    var upcomingShowsSwift: [SwiftShow] {
        Array(upcomingShows).map { $0.toSwift() }
    }

    var popularShowsSwift: [SwiftShow] {
        Array(popularShows).map { $0.toSwift() }
    }

    var topRatedShowsSwift: [SwiftShow] {
        Array(topRatedShows).map { $0.toSwift() }
    }
}

public extension TvManiac.DiscoverUpNextState {
    var nextEpisodesSwift: [SwiftNextEpisode] {
        Array(nextEpisodes).map { $0.toSwift() }
    }
}

public extension TvManiac.DiscoverStartWatchingState {
    var startWatchingShowsSwift: [SwiftShow] {
        Array(startWatchingShows).map { $0.toSwift() }
    }
}

public extension ContinueWatchingListStyle {
    func toSwift() -> SwiftListStyle {
        if self == ContinueWatchingListStyle.grid {
            return .grid
        }
        if self == ContinueWatchingListStyle.list {
            return .list
        }
        if self == ContinueWatchingListStyle.compact {
            return .compact
        }
        return .detailed
    }
}
