package com.thomaskioko.tvmaniac.domain.calendar

import app.cash.turbine.test
import com.thomaskioko.tvmaniac.data.calendar.CalendarEntry
import com.thomaskioko.tvmaniac.data.calendar.testing.FakeCalendarRepository
import com.thomaskioko.tvmaniac.util.testing.FakeDateTimeProvider
import com.thomaskioko.tvmaniac.util.testing.FakeFormatterUtil
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.test.Test
import kotlin.time.Instant

internal class ObserveCalendarInteractorTest {

    private val calendarRepository = FakeCalendarRepository()
    private val dateTimeProvider = FakeDateTimeProvider()
    private val formatterUtil = FakeFormatterUtil()

    @Test
    fun `should return empty list given no entries`() = runTest {
        val interactor = createInteractor()
        val (startEpoch, endEpoch) = epochRange()

        interactor(ObserveCalendarInteractor.Params(startEpoch, endEpoch))

        interactor.flow.test {
            awaitItem().shouldBeEmpty()
        }
    }

    @Test
    fun `should group entries by date given entries on same day`() = runTest {
        val airDate = todayEpochMillis()
        calendarRepository.setCalendarEntries(
            listOf(
                createTestEntry(showId = 1, episodeId = 10, airDate = airDate),
                createTestEntry(showId = 2, episodeId = 20, airDate = airDate),
            ),
        )
        val interactor = createInteractor()
        val (startEpoch, endEpoch) = epochRange()

        interactor(ObserveCalendarInteractor.Params(startEpoch, endEpoch))

        interactor.flow.test {
            val groups = awaitItem()
            groups shouldHaveSize 1
            groups[0].episodes shouldHaveSize 2
        }
    }

    @Test
    fun `should create separate groups given entries on different days`() = runTest {
        val todayEpoch = todayEpochMillis()
        val tomorrowEpoch = tomorrowEpochMillis()
        calendarRepository.setCalendarEntries(
            listOf(
                createTestEntry(showId = 1, episodeId = 10, airDate = todayEpoch),
                createTestEntry(showId = 2, episodeId = 20, airDate = tomorrowEpoch),
            ),
        )
        val interactor = createInteractor()
        val (startEpoch, endEpoch) = epochRange()

        interactor(ObserveCalendarInteractor.Params(startEpoch, endEpoch))

        interactor.flow.test {
            val groups = awaitItem()
            groups shouldHaveSize 2
            groups[0].episodes shouldHaveSize 1
            groups[1].episodes shouldHaveSize 1
        }
    }

    @Test
    fun `should group multiple episodes of the same show given same date`() = runTest {
        val airDate = todayEpochMillis()
        calendarRepository.setCalendarEntries(
            listOf(
                createTestEntry(showId = 1, episodeId = 10, seasonNumber = 1, episodeNumber = 1, airDate = airDate),
                createTestEntry(showId = 1, episodeId = 11, seasonNumber = 1, episodeNumber = 2, airDate = airDate),
            ),
        )
        val interactor = createInteractor()
        val (startEpoch, endEpoch) = epochRange()

        interactor(ObserveCalendarInteractor.Params(startEpoch, endEpoch))

        interactor.flow.test {
            val groups = awaitItem()
            groups shouldHaveSize 1
            groups[0].episodes shouldHaveSize 1
            groups[0].episodes[0].additionalEpisodesCount shouldBe 1
        }
    }

    @Test
    fun `should give no air time given only the day is known`() = runTest {
        val airDate = todayEpochMillis()
        calendarRepository.setCalendarEntries(
            listOf(
                createTestEntry(showId = 1, airDate = airDate, hasAirTime = true),
                createTestEntry(showId = 2, airDate = airDate, hasAirTime = false),
            ),
        )
        val interactor = createInteractor()
        val (startEpoch, endEpoch) = epochRange()

        interactor(ObserveCalendarInteractor.Params(startEpoch, endEpoch))

        interactor.flow.test {
            val episodes = awaitItem().single().episodes
            episodes.map { it.showId to (it.airTime == null) } shouldBe listOf(1L to false, 2L to true)
        }
    }

    @Test
    fun `should format episode info with title given title is present`() = runTest {
        val airDate = todayEpochMillis()
        calendarRepository.setCalendarEntries(
            listOf(
                createTestEntry(
                    showId = 1,
                    episodeId = 10,
                    seasonNumber = 2,
                    episodeNumber = 5,
                    episodeTitle = "The One",
                    airDate = airDate,
                ),
            ),
        )
        val interactor = createInteractor()
        val (startEpoch, endEpoch) = epochRange()

        interactor(ObserveCalendarInteractor.Params(startEpoch, endEpoch))

        interactor.flow.test {
            val groups = awaitItem()
            groups[0].episodes[0].episodeInfo shouldBe "S02E05 · The One"
        }
    }

    @Test
    fun `should format episode info without title given title is null`() = runTest {
        val airDate = todayEpochMillis()
        calendarRepository.setCalendarEntries(
            listOf(
                createTestEntry(
                    showId = 1,
                    episodeId = 10,
                    seasonNumber = 1,
                    episodeNumber = 3,
                    episodeTitle = null,
                    airDate = airDate,
                ),
            ),
        )
        val interactor = createInteractor()
        val (startEpoch, endEpoch) = epochRange()

        interactor(ObserveCalendarInteractor.Params(startEpoch, endEpoch))

        interactor.flow.test {
            val groups = awaitItem()
            groups[0].episodes[0].episodeInfo shouldBe "S01E03"
        }
    }

    @Test
    fun `should map show metadata to grouped episode entry`() = runTest {
        val airDate = todayEpochMillis()
        calendarRepository.setCalendarEntries(
            listOf(
                createTestEntry(
                    showId = 1,
                    episodeId = 10,
                    showTitle = "Breaking Bad",
                    showPosterPath = "/poster.jpg",
                    network = "AMC",
                    overview = "A great episode",
                    rating = 9.5,
                    votes = 1000,
                    runtime = 45,
                    airDate = airDate,
                ),
            ),
        )
        val interactor = createInteractor()
        val (startEpoch, endEpoch) = epochRange()

        interactor(ObserveCalendarInteractor.Params(startEpoch, endEpoch))

        interactor.flow.test {
            val episode = awaitItem()[0].episodes[0]
            episode.showId shouldBe 1L
            episode.episodeId shouldBe 10L
            episode.showTitle shouldBe "Breaking Bad"
            episode.posterUrl shouldBe "/poster.jpg"
            episode.network shouldBe "AMC"
            episode.overview shouldBe "A great episode"
            episode.rating shouldBe 9.5
            episode.votes shouldBe 1000
            episode.runtime shouldBe 45
        }
    }

    @Test
    fun `should sort date groups chronologically given multiple dates`() = runTest {
        val todayEpoch = todayEpochMillis()
        val tomorrowEpoch = tomorrowEpochMillis()
        calendarRepository.setCalendarEntries(
            listOf(
                createTestEntry(showId = 2, episodeId = 20, airDate = tomorrowEpoch),
                createTestEntry(showId = 1, episodeId = 10, airDate = todayEpoch),
            ),
        )
        val interactor = createInteractor()
        val (startEpoch, endEpoch) = epochRange()

        interactor(ObserveCalendarInteractor.Params(startEpoch, endEpoch))

        interactor.flow.test {
            val groups = awaitItem()
            groups shouldHaveSize 2
            groups[0].episodes[0].showId shouldBe 1
            groups[1].episodes[0].showId shouldBe 2
        }
    }

    @Test
    fun `should use first episode when grouping by show given multiple episodes`() = runTest {
        val airDate = todayEpochMillis()
        calendarRepository.setCalendarEntries(
            listOf(
                createTestEntry(
                    showId = 1,
                    episodeId = 11,
                    seasonNumber = 1,
                    episodeNumber = 2,
                    episodeTitle = "Second",
                    airDate = airDate,
                ),
                createTestEntry(
                    showId = 1,
                    episodeId = 10,
                    seasonNumber = 1,
                    episodeNumber = 1,
                    episodeTitle = "First",
                    airDate = airDate,
                ),
            ),
        )
        val interactor = createInteractor()
        val (startEpoch, endEpoch) = epochRange()

        interactor(ObserveCalendarInteractor.Params(startEpoch, endEpoch))

        interactor.flow.test {
            val episode = awaitItem()[0].episodes[0]
            episode.episodeId shouldBe 10L
            episode.episodeInfo shouldBe "S01E01 · First"
            episode.additionalEpisodesCount shouldBe 1
        }
    }

    @Test
    fun `should give a grouped row the state of its first episode`() = runTest {
        val airDate = todayEpochMillis()
        calendarRepository.setCalendarEntries(
            listOf(
                createTestEntry(episodeId = 11, seasonId = 8, seasonNumber = 2, episodeNumber = 4, airDate = airDate),
                createTestEntry(
                    episodeId = 10,
                    seasonId = 7,
                    seasonNumber = 1,
                    episodeNumber = 3,
                    isWatched = true,
                    hasAired = false,
                    isShowFollowed = false,
                    airDate = airDate,
                ),
            ),
        )
        val interactor = createInteractor()

        interactor(ObserveCalendarInteractor.Params(startDate = 0L, endDate = Long.MAX_VALUE))

        interactor.flow.test {
            val episode = awaitItem()[0].episodes[0]
            episode.seasonId shouldBe 7L
            episode.seasonNumber shouldBe 1
            episode.episodeNumber shouldBe 3
            episode.isWatched shouldBe true
            episode.hasAired shouldBe false
            episode.isShowFollowed shouldBe false
        }
    }

    @Test
    fun `should show the local air time given a device outside UTC`() = runTest {
        dateTimeProvider.setTimeZone(TimeZone.of("America/New_York"))
        calendarRepository.setCalendarEntries(listOf(createTestEntry(airDate = epochOf("2026-04-19T03:00:00Z"))))
        val interactor = createInteractor()

        interactor(ObserveCalendarInteractor.Params(startDate = 0L, endDate = Long.MAX_VALUE))

        interactor.flow.test {
            val episode = awaitItem()[0].episodes[0]
            episode.airTime shouldBe "2026-04-18T23:00"
            episode.formattedAirDate shouldBe "2026-04-18T23:00"
        }
    }

    @Test
    fun `should list shows in air order given the clock goes back that night`() = runTest {
        dateTimeProvider.setTimeZone(TimeZone.of("Europe/Berlin"))
        calendarRepository.setCalendarEntries(
            listOf(
                createTestEntry(showId = 2, airDate = epochOf("2026-10-25T01:10:00Z")),
                createTestEntry(showId = 1, airDate = epochOf("2026-10-25T00:50:00Z")),
            ),
        )
        val interactor = createInteractor()

        interactor(ObserveCalendarInteractor.Params(startDate = 0L, endDate = Long.MAX_VALUE))

        interactor.flow.test {
            awaitItem()[0].episodes.map { it.showId } shouldBe listOf(1L, 2L)
        }
    }

    private fun epochOf(instant: String): Long = Instant.parse(instant).toEpochMilliseconds()

    private fun createInteractor(): ObserveCalendarInteractor {
        val calendarWeekCalculator = CalendarWeekCalculator(
            dateTimeProvider = dateTimeProvider,
        )
        val calendarEpisodeFormatter = CalendarEpisodeFormatter(
            formatterUtil = formatterUtil,
        )
        return ObserveCalendarInteractor(
            repository = calendarRepository,
            calendarWeekCalculator = calendarWeekCalculator,
            calendarEpisodeFormatter = calendarEpisodeFormatter,
            dateTimeProvider = dateTimeProvider,
        )
    }

    private fun todayEpochMillis(): Long {
        val timeZone = TimeZone.currentSystemDefault()
        val today = dateTimeProvider.now().toLocalDateTime(timeZone).date
        return today.atStartOfDayIn(timeZone).toEpochMilliseconds()
    }

    private fun tomorrowEpochMillis(): Long {
        val timeZone = TimeZone.currentSystemDefault()
        val today = dateTimeProvider.now().toLocalDateTime(timeZone).date
        val tomorrow = today.plus(1, DateTimeUnit.DAY)
        return tomorrow.atStartOfDayIn(timeZone).toEpochMilliseconds()
    }

    private fun epochRange(): Pair<Long, Long> {
        val timeZone = TimeZone.currentSystemDefault()
        val today = dateTimeProvider.now().toLocalDateTime(timeZone).date
        val endDate = today.plus(CalendarWeekCalculator.DAYS_IN_WEEK, DateTimeUnit.DAY)
        return today.atStartOfDayIn(timeZone).toEpochMilliseconds() to
            endDate.atStartOfDayIn(timeZone).toEpochMilliseconds()
    }

    @Suppress("LongParameterList")
    private fun createTestEntry(
        showId: Long = 1,
        episodeId: Long = 10,
        seasonId: Long? = 100,
        seasonNumber: Int = 1,
        episodeNumber: Int = 1,
        episodeTitle: String? = "Test Episode",
        airDate: Long = 0L,
        hasAirTime: Boolean = true,
        showTitle: String = "Test Show",
        showPosterPath: String? = null,
        network: String? = "HBO",
        runtime: Int? = 60,
        overview: String? = "Test overview",
        rating: Double? = 8.0,
        votes: Int? = 100,
        isWatched: Boolean = false,
        hasAired: Boolean = true,
        isShowFollowed: Boolean = true,
    ): CalendarEntry = CalendarEntry(
        showId = showId,
        episodeId = episodeId,
        seasonId = seasonId,
        seasonNumber = seasonNumber,
        episodeNumber = episodeNumber,
        episodeTitle = episodeTitle,
        airDate = airDate,
        hasAirTime = hasAirTime,
        showTitle = showTitle,
        showPosterPath = showPosterPath,
        network = network,
        runtime = runtime,
        overview = overview,
        rating = rating,
        votes = votes,
        isWatched = isWatched,
        hasAired = hasAired,
        isShowFollowed = isShowFollowed,
    )
}
