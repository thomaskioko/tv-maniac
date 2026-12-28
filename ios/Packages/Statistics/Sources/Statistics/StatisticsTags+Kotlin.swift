import StatisticsUI
import TvManiac

extension StatisticsTags {
    static var kotlin: StatisticsTags {
        let tags = StatisticsTestTags.shared
        return StatisticsTags(
            lockedState: tags.LOCKED_STATE_TEST_TAG,
            backButton: tags.BACK_BUTTON_TEST_TAG,
            loadingIndicator: tags.LOADING_INDICATOR_TEST_TAG,
            emptyState: tags.EMPTY_STATE_TEST_TAG,
            content: tags.CONTENT_TEST_TAG,
            markedWatchedNote: tags.MARKED_WATCHED_NOTE_TEST_TAG,
            watchTimeHero: tags.WATCH_TIME_HERO_TEST_TAG,
            tileGrid: tags.TILE_GRID_TEST_TAG,
            heatMap: tags.HEAT_MAP_TEST_TAG,
            heatMapLegend: tags.HEAT_MAP_LEGEND_TEST_TAG,
            yearlyActivity: tags.YEARLY_ACTIVITY_TEST_TAG,
            monthlyActivity: tags.MONTHLY_ACTIVITY_TEST_TAG,
            weekdayActivity: tags.WEEKDAY_ACTIVITY_TEST_TAG,
            releaseYears: tags.RELEASE_YEARS_TEST_TAG,
            activityTooltip: tags.ACTIVITY_TOOLTIP_TEST_TAG,
            genresSection: tags.GENRES_SECTION_TEST_TAG,
            genresEmptyMessage: tags.GENRES_EMPTY_MESSAGE_TEST_TAG,
            watchStatusSection: tags.WATCH_STATUS_SECTION_TEST_TAG,
            ratingsSection: tags.RATINGS_SECTION_TEST_TAG,
            highestRatedRow: tags.HIGHEST_RATED_ROW_TEST_TAG,
            mostWatchedRow: tags.MOST_WATCHED_ROW_TEST_TAG,
            tile: { tags.tile(id: $0) },
            genreRow: { tags.genreRow(name: $0) },
            watchStatusRow: { tags.watchStatusRow(id: $0) },
            ratingRow: { tags.ratingRow(rating: $0) },
            activityBar: { tags.activityBar(section: $0, label: $1) },
            highestRatedShowCard: { tags.highestRatedShowCard(showId: $0) },
            mostWatchedShowCard: { tags.mostWatchedShowCard(showId: $0) }
        )
    }
}
