import SwiftUI

public struct StatisticsTags {
    let lockedState: String?
    let backButton: String?
    let loadingIndicator: String?
    let emptyState: String?
    let content: String?
    let markedWatchedNote: String?
    let watchTimeHero: String?
    let tileGrid: String?
    let heatMap: String?
    let heatMapLegend: String?
    let yearlyActivity: String?
    let monthlyActivity: String?
    let weekdayActivity: String?
    let releaseYears: String?
    let activityTooltip: String?
    let genresSection: String?
    let genresEmptyMessage: String?
    let watchStatusSection: String?
    let ratingsSection: String?
    let highestRatedRow: String?
    let mostWatchedRow: String?
    let tile: (String) -> String?
    let genreRow: (String) -> String?
    let watchStatusRow: (String) -> String?
    let ratingRow: (Int32) -> String?
    let activityBar: (String, String) -> String?
    let highestRatedShowCard: (Int64) -> String?
    let mostWatchedShowCard: (Int64) -> String?

    public init(
        lockedState: String?,
        backButton: String?,
        loadingIndicator: String?,
        emptyState: String?,
        content: String?,
        markedWatchedNote: String?,
        watchTimeHero: String?,
        tileGrid: String?,
        heatMap: String?,
        heatMapLegend: String?,
        yearlyActivity: String?,
        monthlyActivity: String?,
        weekdayActivity: String?,
        releaseYears: String?,
        activityTooltip: String?,
        genresSection: String?,
        genresEmptyMessage: String?,
        watchStatusSection: String?,
        ratingsSection: String?,
        highestRatedRow: String?,
        mostWatchedRow: String?,
        tile: @escaping (String) -> String?,
        genreRow: @escaping (String) -> String?,
        watchStatusRow: @escaping (String) -> String?,
        ratingRow: @escaping (Int32) -> String?,
        activityBar: @escaping (String, String) -> String?,
        highestRatedShowCard: @escaping (Int64) -> String?,
        mostWatchedShowCard: @escaping (Int64) -> String?
    ) {
        self.lockedState = lockedState
        self.backButton = backButton
        self.loadingIndicator = loadingIndicator
        self.emptyState = emptyState
        self.content = content
        self.markedWatchedNote = markedWatchedNote
        self.watchTimeHero = watchTimeHero
        self.tileGrid = tileGrid
        self.heatMap = heatMap
        self.heatMapLegend = heatMapLegend
        self.yearlyActivity = yearlyActivity
        self.monthlyActivity = monthlyActivity
        self.weekdayActivity = weekdayActivity
        self.releaseYears = releaseYears
        self.activityTooltip = activityTooltip
        self.genresSection = genresSection
        self.genresEmptyMessage = genresEmptyMessage
        self.watchStatusSection = watchStatusSection
        self.ratingsSection = ratingsSection
        self.highestRatedRow = highestRatedRow
        self.mostWatchedRow = mostWatchedRow
        self.tile = tile
        self.genreRow = genreRow
        self.watchStatusRow = watchStatusRow
        self.ratingRow = ratingRow
        self.activityBar = activityBar
        self.highestRatedShowCard = highestRatedShowCard
        self.mostWatchedShowCard = mostWatchedShowCard
    }

    static let none = StatisticsTags(
        lockedState: nil,
        backButton: nil,
        loadingIndicator: nil,
        emptyState: nil,
        content: nil,
        markedWatchedNote: nil,
        watchTimeHero: nil,
        tileGrid: nil,
        heatMap: nil,
        heatMapLegend: nil,
        yearlyActivity: nil,
        monthlyActivity: nil,
        weekdayActivity: nil,
        releaseYears: nil,
        activityTooltip: nil,
        genresSection: nil,
        genresEmptyMessage: nil,
        watchStatusSection: nil,
        ratingsSection: nil,
        highestRatedRow: nil,
        mostWatchedRow: nil,
        tile: { _ in nil },
        genreRow: { _ in nil },
        watchStatusRow: { _ in nil },
        ratingRow: { _ in nil },
        activityBar: { _, _ in nil },
        highestRatedShowCard: { _ in nil },
        mostWatchedShowCard: { _ in nil }
    )
}

public extension EnvironmentValues {
    @Entry var statisticsTags: StatisticsTags = .none
}
