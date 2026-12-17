package com.thomaskioko.tvmaniac.domain.statistics

import com.thomaskioko.tvmaniac.data.ratings.api.HighestRatedShow
import com.thomaskioko.tvmaniac.data.rewatch.api.RewatchTotals
import com.thomaskioko.tvmaniac.db.WatchStatus
import com.thomaskioko.tvmaniac.domain.statistics.model.GenreCount
import com.thomaskioko.tvmaniac.domain.statistics.model.ReleaseYearCount
import com.thomaskioko.tvmaniac.domain.statistics.model.WatchStatistics
import com.thomaskioko.tvmaniac.domain.statistics.model.WatchStreak
import com.thomaskioko.tvmaniac.episodes.api.WatchedDate
import com.thomaskioko.tvmaniac.episodes.api.model.MostWatchedShow
import com.thomaskioko.tvmaniac.episodes.api.model.WatchedEpisodeRuntime
import com.thomaskioko.tvmaniac.episodes.api.model.WatchedShowComposition
import com.thomaskioko.tvmaniac.util.testing.FakeDateTimeProvider
import io.kotest.matchers.shouldBe
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.time.Instant

internal class WatchStatisticsCalculatorTest {

    private val dateTimeProvider = FakeDateTimeProvider(
        currentTime = Instant.fromEpochMilliseconds(epochMillis(2026, 8, 3, hour = 12)),
    )
    private val calculator = WatchStatisticsCalculator(dateTimeProvider)

    private fun calculate(
        watches: List<WatchedEpisodeRuntime> = emptyList(),
        mostWatchedShows: List<MostWatchedShow> = emptyList(),
        showCountsByStatus: Map<WatchStatus, Long> = emptyMap(),
        ratingCounts: Map<Int, Long> = emptyMap(),
        showComposition: List<WatchedShowComposition> = emptyList(),
        highestRatedShows: List<HighestRatedShow> = emptyList(),
        rewatchTotals: RewatchTotals = RewatchTotals(),
    ): WatchStatistics = calculator.calculate(
        watches = watches,
        mostWatchedShows = mostWatchedShows,
        showCountsByStatus = showCountsByStatus,
        ratingCounts = ratingCounts,
        showComposition = showComposition,
        highestRatedShows = highestRatedShows,
        rewatchTotals = rewatchTotals,
    )

    @Test
    fun `should return a zero count for every day and rating given no watch history`() {
        val statistics = calculate()

        statistics.hasWatchHistory shouldBe false
        statistics.hasRuntimeData shouldBe false
        statistics.dailyCounts.first().date shouldBe FIRST_OF_YEAR
        statistics.dailyCounts.last().date shouldBe TODAY
        statistics.dailyCounts.all { it.episodeCount == 0 } shouldBe true
        statistics.ratingDistribution.shouldBeEmptyList()
        statistics.streak shouldBe WatchStreak.NONE
        statistics.averageRating shouldBe null
        statistics.topWeekday shouldBe null
        statistics.peakYear shouldBe null
        statistics.mostWatchedShows.shouldBeEmptyList()
    }

    @Test
    fun `should count a run ending today as the current streak`() {
        val streak = calculate(
            watches = listOf(watch(2026, 8, 1), watch(2026, 8, 2), watch(2026, 8, 3)),
        ).streak

        streak.currentDays shouldBe 3
        streak.longestDays shouldBe 3
    }

    @Test
    fun `should keep the longest run and reset the current one given a gap`() {
        val streak = calculate(
            watches = listOf(watch(2026, 7, 1), watch(2026, 7, 2), watch(2026, 7, 3), watch(2026, 8, 3)),
        ).streak

        streak.currentDays shouldBe 1
        streak.longestDays shouldBe 3
        streak.longestStart shouldBe LocalDate(2026, 7, 1)
        streak.longestEnd shouldBe LocalDate(2026, 7, 3)
    }

    @Test
    fun `should count a run ending yesterday as still current`() {
        calculate(watches = listOf(watch(2026, 8, 1), watch(2026, 8, 2))).streak.currentDays shouldBe 2
    }

    @Test
    fun `should count several episodes watched on one day as a single streak day`() {
        val statistics = calculate(watches = listOf(watch(2026, 8, 3, hour = 9), watch(2026, 8, 3, hour = 21)))

        statistics.streak.currentDays shouldBe 1
        statistics.streak.longestDays shouldBe 1
    }

    @Test
    fun `should run the daily series from the first of the year up to today`() {
        val days = calculate(watches = listOf(watch(2026, 8, 3))).dailyCounts

        days.size shouldBe FIRST_OF_YEAR.daysUntil(TODAY) + 1
        days.last().date shouldBe TODAY
        days.last().episodeCount shouldBe 1
        days.first().date shouldBe FIRST_OF_YEAR
    }

    @Test
    fun `should keep watches older than the daily series in the totals`() {
        val statistics = calculate(watches = listOf(watch(2024, 1, 3)))

        statistics.hasWatchHistory shouldBe true
        statistics.episodesWatched shouldBe 1L
        statistics.dailyCounts.all { it.episodeCount == 0 } shouldBe true
        statistics.peakYear?.year shouldBe 2024
    }

    @Test
    fun `should leave an undated watch out of every date bucketed chart`() {
        val statistics = calculate(
            watches = listOf(
                watch(2026, 8, 3),
                WatchedEpisodeRuntime(watchedAt = WatchedDate.UNKNOWN_MILLIS, runtimeMinutes = null),
            ),
        )

        statistics.yearlyCounts.map { it.year } shouldBe listOf(2026)
        statistics.monthlyCounts.sumOf { it.episodeCount } shouldBe 1
        statistics.weekdayCounts.sumOf { it.episodeCount } shouldBe 1
        statistics.topWeekday?.episodeCount shouldBe 1
        statistics.peakYear?.year shouldBe 2026
        statistics.peakYear?.episodeCount shouldBe 1
        statistics.streak.longestStart shouldBe LocalDate(2026, 8, 3)
        statistics.streak.longestEnd shouldBe LocalDate(2026, 8, 3)
    }

    @Test
    fun `should count an undated watch in the totals given it is left out of the charts`() {
        val statistics = calculate(
            watches = listOf(
                watch(2026, 8, 3, runtime = 45),
                WatchedEpisodeRuntime(watchedAt = WatchedDate.UNKNOWN_MILLIS, runtimeMinutes = 45),
            ),
        )

        statistics.episodesWatched shouldBe 2L
        statistics.totalWatchTime.totalMinutes shouldBe 90L
    }

    @Test
    fun `should sum runtime from the show when the episode has none`() {
        val statistics = calculate(
            watches = listOf(watch(2026, 8, 3, runtime = 45), watch(2026, 8, 3, runtime = 45)),
        )

        statistics.totalWatchTime.totalMinutes shouldBe 90L
        statistics.hasRuntimeData shouldBe true
    }

    @Test
    fun `should keep the totals unchanged given the account has no rewatches`() {
        val statistics = calculate(
            watches = listOf(watch(2026, 8, 3, runtime = 45), watch(2026, 8, 3, runtime = 45)),
            rewatchTotals = RewatchTotals(),
        )

        statistics.episodesWatched shouldBe 2L
        statistics.totalWatchTime.totalMinutes shouldBe 90L
    }

    @Test
    fun `should count every viewing given an episode was seen three times`() {
        val statistics = calculate(
            watches = listOf(watch(2026, 8, 3, runtime = 45)),
            rewatchTotals = RewatchTotals(viewings = 2, minutes = 90),
        )

        statistics.episodesWatched shouldBe 3L
        statistics.totalWatchTime.totalMinutes shouldBe 135L
    }

    @Test
    fun `should leave the daily counts on first viewings given an episode was seen again`() {
        val watches = listOf(watch(2026, 8, 3, runtime = 45))

        val statistics = calculate(watches = watches, rewatchTotals = RewatchTotals(viewings = 2, minutes = 90))

        statistics.dailyCounts.sumOf { it.episodeCount } shouldBe 1
        statistics.streak.currentDays shouldBe calculate(watches = watches).streak.currentDays
    }

    @Test
    fun `should prefer episode runtime over show runtime`() {
        calculate(watches = listOf(watch(2026, 8, 3, runtime = 45))).totalWatchTime.totalMinutes shouldBe 45L
    }

    @Test
    fun `should report zero runtime when neither episode nor show has one`() {
        val statistics = calculate(watches = listOf(watch(2026, 8, 3, runtime = null)))

        statistics.hasWatchHistory shouldBe true
        statistics.hasRuntimeData shouldBe false
    }

    @Test
    fun `should report the weekday with the most watches`() {
        val top = calculate(watches = listOf(watch(2026, 7, 27), watch(2026, 8, 1), watch(2026, 8, 3))).topWeekday

        top?.dayOfWeek shouldBe DayOfWeek.MONDAY
        top?.episodeCount shouldBe 2
    }

    @Test
    fun `should count watch days against days elapsed this year`() {
        val thisYear = calculate(
            watches = listOf(watch(2025, 5, 5), watch(2026, 1, 5), watch(2026, 8, 3), watch(2026, 8, 3)),
        ).watchDaysThisYear

        thisYear.daysWatched shouldBe 2
        thisYear.daysElapsed shouldBe 215
    }

    @Test
    fun `should count watch days against days elapsed this month`() {
        val thisMonth = calculate(
            watches = listOf(
                watch(2025, 8, 2),
                watch(2026, 7, 30),
                watch(2026, 8, 1),
                watch(2026, 8, 3),
                watch(2026, 8, 3),
            ),
        ).watchDaysThisMonth

        thisMonth.daysWatched shouldBe 2
        thisMonth.daysElapsed shouldBe 3
    }

    @Test
    fun `should keep every year that has watches ordered oldest first`() {
        val years = calculate(
            watches = listOf(
                watch(2024, 3, 9, runtime = 30),
                watch(2026, 1, 5, runtime = 30),
                watch(2026, 8, 3, runtime = 30),
            ),
        ).yearlyCounts

        years.map { it.year } shouldBe listOf(2024, 2026)
        years.map { it.episodeCount } shouldBe listOf(1, 2)
        years.map { it.minutes } shouldBe listOf(30L, 60L)
    }

    @Test
    fun `should report every month including the ones with no watches`() {
        val months = calculate(watches = listOf(watch(2026, 1, 5), watch(2026, 8, 1), watch(2026, 8, 3))).monthlyCounts

        months.size shouldBe 12
        months.first().month shouldBe Month.JANUARY
        months.single { it.month == Month.JANUARY }.episodeCount shouldBe 1
        months.single { it.month == Month.AUGUST }.episodeCount shouldBe 2
        months.filter { it.episodeCount == 0 }.size shouldBe 10
    }

    @Test
    fun `should report every weekday including the ones with no watches`() {
        val weekdays = calculate(
            watches = listOf(watch(2026, 7, 27), watch(2026, 8, 1), watch(2026, 8, 3)),
        ).weekdayCounts

        weekdays.size shouldBe 7
        weekdays.first().dayOfWeek shouldBe DayOfWeek.MONDAY
        weekdays.single { it.dayOfWeek == DayOfWeek.MONDAY }.episodeCount shouldBe 2
        weekdays.single { it.dayOfWeek == DayOfWeek.SATURDAY }.episodeCount shouldBe 1
        weekdays.filter { it.episodeCount == 0 }.size shouldBe 5
    }

    @Test
    fun `should summarise only the last thirty days`() {
        val recent = calculate(
            watches = listOf(watch(2026, 6, 1, runtime = 30), watch(2026, 8, 1, runtime = 30)),
        ).lastThirtyDays

        recent.episodeCount shouldBe 1
        recent.activeDays shouldBe 1
        recent.minutes shouldBe 30L
    }

    @Test
    fun `should average every rating across shows seasons and episodes`() {
        val rating = calculate(ratingCounts = mapOf(6 to 1L, 10 to 1L)).averageRating

        rating?.average shouldBe 8.0
        rating?.ratedCount shouldBe 2L
    }

    @Test
    fun `should count tracked and completed shows`() {
        val tracked = calculate(
            showCountsByStatus = mapOf(WatchStatus.COMPLETED to 1L, WatchStatus.WATCHING to 1L),
        ).showsTracked

        tracked.total shouldBe 2L
        tracked.completed shouldBe 1L
        tracked.completionRate shouldBe 50
    }

    @Test
    fun `should rank shows by watched episode count`() {
        val shows = calculate(
            mostWatchedShows = listOf(mostWatched(THE_WIRE, episodeCount = 2), mostWatched(BREAKING_BAD, episodeCount = 1)),
        ).mostWatchedShows

        shows.map { it.showId } shouldBe listOf(THE_WIRE, BREAKING_BAD)
        shows.first().episodeCount shouldBe 2
    }

    @Test
    fun `should leave out a watch status no show sits in`() {
        val counts = calculate(
            showCountsByStatus = mapOf(WatchStatus.COMPLETED to 2L),
        ).showsByWatchStatus.associate { it.status to it.showCount }

        counts.keys shouldBe setOf(WatchStatus.COMPLETED)
        counts[WatchStatus.COMPLETED] shouldBe 2L
    }

    @Test
    fun `should count a followed show with nothing watched as watchlist`() {
        val counts = calculate(
            showCountsByStatus = mapOf(WatchStatus.WATCHLIST to 1L),
        ).showsByWatchStatus.associate { it.status to it.showCount }

        counts[WatchStatus.WATCHLIST] shouldBe 1L
    }

    @Test
    fun `should count a followed show once given it already has a watch status`() {
        val counts = calculate(
            showCountsByStatus = mapOf(WatchStatus.WATCHING to 1L),
        ).showsByWatchStatus.associate { it.status to it.showCount }

        counts shouldBe mapOf(WatchStatus.WATCHING to 1L)
    }

    @Test
    fun `should leave out a followed show the user is unfollowing`() {
        calculate(showCountsByStatus = emptyMap()).showsByWatchStatus.shouldBeEmptyList()
    }

    @Test
    fun `should combine show season and episode ratings into one distribution`() {
        val distribution = calculate(
            ratingCounts = mapOf(4 to 1L, 9 to 2L),
        ).ratingDistribution.associate { it.rating to it.count }

        distribution[9] shouldBe 2L
        distribution[4] shouldBe 1L
        distribution[1] shouldBe 0L
    }

    @Test
    fun `should exclude ratings pending deletion`() {
        calculate(ratingCounts = emptyMap()).ratingDistribution.shouldBeEmptyList()
    }

    @Test
    fun `should count a genre once for every watched show carrying it`() {
        calculate(
            showComposition = listOf(
                WatchedShowComposition(year = "2008", genres = listOf("Drama", "Crime")),
                WatchedShowComposition(year = "2002", genres = listOf("Drama")),
            ),
        ).genreBreakdown shouldBe listOf(
            GenreCount(name = "Drama", showCount = 2),
            GenreCount(name = "Crime", showCount = 1),
        )
    }

    @Test
    fun `should leave out a show with no genres from the breakdown`() {
        calculate(
            showComposition = listOf(
                WatchedShowComposition(year = "2008", genres = listOf("Drama")),
                WatchedShowComposition(year = "2002", genres = null),
            ),
        ).genreBreakdown shouldBe listOf(GenreCount(name = "Drama", showCount = 1))
    }

    @Test
    fun `should count the release years oldest first`() {
        calculate(
            showComposition = listOf(
                WatchedShowComposition(year = "2008", genres = listOf("Drama")),
                WatchedShowComposition(year = "2002", genres = listOf("Drama")),
            ),
        ).releaseYears shouldBe listOf(
            ReleaseYearCount(year = 2002, showCount = 1),
            ReleaseYearCount(year = 2008, showCount = 1),
        )
    }

    @Test
    fun `should leave out a show with no release year`() {
        calculate(
            showComposition = listOf(WatchedShowComposition(year = null, genres = listOf("Drama"))),
        ).releaseYears.shouldBeEmptyList()
    }

    @Test
    fun `should leave out a show that is not watched`() {
        val statistics = calculate(
            showComposition = listOf(WatchedShowComposition(year = "2008", genres = listOf("Drama"))),
        )

        statistics.genreBreakdown shouldBe listOf(GenreCount(name = "Drama", showCount = 1))
        statistics.releaseYears shouldBe listOf(ReleaseYearCount(year = 2008, showCount = 1))
    }

    private fun watch(year: Int, month: Int, day: Int, hour: Int = 12, runtime: Long? = null) =
        WatchedEpisodeRuntime(watchedAt = epochMillis(year, month, day, hour), runtimeMinutes = runtime)

    private fun mostWatched(showId: Long, episodeCount: Long) = MostWatchedShow(
        showId = showId,
        title = "show-$showId",
        posterPath = null,
        episodeCount = episodeCount,
        totalRuntimeMinutes = 0L,
    )

    private fun List<*>.shouldBeEmptyList() {
        isEmpty() shouldBe true
    }

    private companion object {
        val TODAY = LocalDate(2026, 8, 3)
        val FIRST_OF_YEAR = LocalDate(TODAY.year, 1, 1)

        const val BREAKING_BAD = 1396L
        const val THE_WIRE = 1438L

        fun epochMillis(year: Int, month: Int, day: Int, hour: Int = 12): Long =
            LocalDateTime(year, month, day, hour, 0).toInstant(TimeZone.UTC).toEpochMilliseconds()
    }
}
