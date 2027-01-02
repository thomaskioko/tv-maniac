package com.thomaskioko.tvmaniac.data.calendar.implementation

import app.cash.turbine.test
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.data.calendar.CalendarEntry
import com.thomaskioko.tvmaniac.data.calendar.RemoteCalendarEntry
import com.thomaskioko.tvmaniac.database.test.BaseDatabaseTest
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.util.testing.FakeDateTimeProvider
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Instant

internal class CalendarEntryStateTest : BaseDatabaseTest() {

    private val testDispatcher = StandardTestDispatcher()
    private val dateTimeProvider = FakeDateTimeProvider(currentTime = Instant.parse(NOW))
    private val calendarDao by lazy {
        DefaultCalendarDao(
            database = database,
            showIdResolver = showIdResolver,
            dateTimeProvider = dateTimeProvider,
            dispatchers = AppCoroutineDispatchers(
                main = testDispatcher,
                io = testDispatcher,
                computation = testDispatcher,
                databaseWrite = testDispatcher,
                databaseRead = testDispatcher,
            ),
        )
    }

    @BeforeTest
    fun setup() {
        insertShow()
    }

    @AfterTest
    fun tearDown() {
        closeDb()
    }

    @Test
    fun `should list an episode on its day in each time zone given only the day is known`() = runTest(testDispatcher) {
        followShow()

        listOf("America/Los_Angeles", "America/New_York", "Europe/Berlin", "Pacific/Auckland").forEach { zoneId ->
            val timeZone = TimeZone.of(zoneId)
            dateTimeProvider.setTimeZone(timeZone)
            insertEntry(airDate = "2026-12-22T05:00:00Z", dayWithoutAirTime = LocalDate(2026, 12, 22))

            val entry = calendarDao.observeEntriesBetweenDates(0, Long.MAX_VALUE).first().single()

            Instant.fromEpochMilliseconds(entry.airDate).toLocalDateTime(timeZone).date shouldBe LocalDate(2026, 12, 22)
            entry.hasAirTime shouldBe false
        }
    }

    @Test
    fun `should give the season id given a stored episode`() = runTest(testDispatcher) {
        followShow()
        insertEpisode()
        insertEntry()

        listedEntry().seasonId shouldBe SEASON_ID
    }

    @Test
    fun `should list a row without a season id given its episode is not stored`() = runTest(testDispatcher) {
        followShow()
        insertEntry()

        listedEntry().seasonId shouldBe null
    }

    @Test
    fun `should list an episode as unwatched given no watch`() = runTest(testDispatcher) {
        followShow()
        insertEpisode()
        insertEntry()

        listedEntry().isWatched shouldBe false
    }

    @Test
    fun `should list an episode as watched given a watch`() = runTest(testDispatcher) {
        followShow()
        insertEpisode()
        insertEntry()
        watchEpisode()

        listedEntry().isWatched shouldBe true
    }

    @Test
    fun `should list an episode as watched given a watch saved without its episode id`() = runTest(testDispatcher) {
        followShow()
        insertEpisode()
        insertEntry()
        watchEpisode(episodeId = null)

        listedEntry().isWatched shouldBe true
    }

    @Test
    fun `should list an episode as unwatched given its watch waits for delete`() = runTest(testDispatcher) {
        followShow()
        insertEpisode()
        insertEntry()
        watchEpisode(pendingAction = "DELETE")

        listedEntry().isWatched shouldBe false
    }

    @Test
    fun `should list an episode as unwatched given its watch is deleted and synced`() = runTest(testDispatcher) {
        followShow()
        insertEpisode()
        insertEntry()
        watchEpisode(pendingAction = "SYNCED_DELETE")

        listedEntry().isWatched shouldBe false
    }

    @Test
    fun `should list one row given a watched episode with rewatches`() = runTest(testDispatcher) {
        followShow()
        insertEpisode()
        insertEntry()
        watchEpisode()
        rewatchEpisode(times = 2)

        val entries = listedEntries()

        entries shouldHaveSize 1
        entries.single().isWatched shouldBe true
    }

    @Test
    fun `should list a show as followed given the user follows it`() = runTest(testDispatcher) {
        followShow()
        insertEntry()

        listedEntry().isShowFollowed shouldBe true
    }

    @Test
    fun `should list a show as followed given it is not followed and has a watched episode`() = runTest(testDispatcher) {
        insertEntry()
        watchEpisode(episodeId = null)

        listedEntry().isShowFollowed shouldBe true
    }

    @Test
    fun `should list no row given the follow waits for delete and nothing is watched`() = runTest(testDispatcher) {
        followShow(pendingAction = "DELETE")
        insertEntry()

        listedEntries().shouldBeEmpty()
    }

    @Test
    fun `should list an episode as aired given its air date has passed`() = runTest(testDispatcher) {
        followShow()
        insertEpisode(firstAired = PAST)
        insertEntry(airDate = PAST)

        listedEntry().hasAired shouldBe true
    }

    @Test
    fun `should list an episode as not aired given its air date is ahead`() = runTest(testDispatcher) {
        followShow()
        insertEpisode(firstAired = FUTURE)
        insertEntry(airDate = FUTURE)

        listedEntry().hasAired shouldBe false
    }

    @Test
    fun `should list an episode as aired given its stored episode has no air date`() = runTest(testDispatcher) {
        followShow()
        insertEpisode(firstAired = null)
        insertEntry(airDate = FUTURE)

        listedEntry().hasAired shouldBe true
    }

    @Test
    fun `should list an episode as not aired given it is not stored and airs later`() = runTest(testDispatcher) {
        followShow()
        insertEntry(airDate = FUTURE)

        listedEntry().hasAired shouldBe false
    }

    @Test
    fun `should list the rows again given the episode is watched`() = runTest(testDispatcher) {
        followShow()
        insertEpisode()
        insertEntry()

        calendarDao.observeEntriesBetweenDates(startDate = 0L, endDate = Long.MAX_VALUE).test {
            awaitItem().map { it.isWatched } shouldBe listOf(false)

            watchEpisode()

            awaitItem().map { it.isWatched } shouldBe listOf(true)
        }
    }

    @Test
    fun `should remove the row given the show is unfollowed`() = runTest(testDispatcher) {
        followShow()
        insertEpisode()
        insertEntry()

        calendarDao.observeEntriesBetweenDates(startDate = 0L, endDate = Long.MAX_VALUE).test {
            awaitItem().map { it.isShowFollowed } shouldBe listOf(true)

            followShow(pendingAction = "DELETE")

            awaitItem().shouldBeEmpty()
        }
    }

    private suspend fun listedEntries(): List<CalendarEntry> =
        calendarDao.observeEntriesBetweenDates(startDate = 0L, endDate = Long.MAX_VALUE).first()

    private suspend fun listedEntry(): CalendarEntry = listedEntries().single()

    private fun insertShow() {
        database.tvShowQueries.upsert(
            tmdb_id = Id(SHOW_ID),
            name = "Breaking Bad",
            overview = "",
            language = "en",
            year = "2024",
            ratings = 8.0,
            vote_count = 100,
            genres = listOf("Drama"),
            status = "Returning Series",
            episode_numbers = null,
            season_numbers = null,
            poster_path = null,
            backdrop_path = null,
        )
    }

    private fun followShow(pendingAction: String = "NOTHING") {
        database.followedShowsQueries.upsert(
            showId = storedShowId(),
            tmdbId = Id(SHOW_ID),
            followedAt = 0L,
            pendingAction = pendingAction,
        )
    }

    private fun insertEntry(airDate: String = PAST, dayWithoutAirTime: LocalDate? = null) {
        calendarDao.upsertFromRemote(
            entry = RemoteCalendarEntry(
                tmdbId = SHOW_ID,
                episodeTraktId = null,
                showTitle = "Breaking Bad",
                episodeTitle = "Pilot",
                seasonNumber = 1,
                episodeNumber = 2,
                firstAiredIso = airDate,
                runtime = 45,
                overview = null,
                rating = null,
                votes = null,
                dayWithoutAirTime = dayWithoutAirTime,
            ),
            posterPath = null,
        )
    }

    private fun insertEpisode(firstAired: String? = PAST) {
        database.seasonsQueries.upsert(
            id = Id(SEASON_ID),
            show_id = storedShowId(),
            season_number = 1,
            episode_count = 2,
            title = "Season 1",
            overview = null,
            image_url = null,
        )
        database.episodesQueries.upsert(
            id = Id(EPISODE_ID),
            season_id = Id(SEASON_ID),
            show_id = storedShowId(),
            title = "Pilot",
            overview = "",
            runtime = 45,
            vote_count = 100,
            ratings = 8.0,
            episode_number = 2,
            image_url = null,
            first_aired = firstAired?.let { Instant.parse(it).toEpochMilliseconds() },
        )
    }

    private fun watchEpisode(episodeId: Long? = EPISODE_ID, pendingAction: String = "NOTHING") {
        database.watchedEpisodesQueries.upsert(
            show_id = storedShowId(),
            episode_id = episodeId?.let { Id(it) },
            season_number = 1L,
            episode_number = 2L,
            watched_at = 0L,
            pending_action = pendingAction,
        )
    }

    private fun rewatchEpisode(times: Int) {
        database.rewatchQueries.openSession(showId = storedShowId(), startedAt = 0L)
        val sessionId = database.rewatchQueries.openSessionForShow(storedShowId()).executeAsOne().id
        repeat(times) { play ->
            database.rewatchQueries.addEpisodeToSession(sessionId = sessionId, episodeId = Id(EPISODE_ID), watchedAt = play.toLong())
        }
    }

    private fun storedShowId() = showIdResolver.showIdForTmdbId(SHOW_ID) ?: error("no show for tmdb $SHOW_ID")

    private companion object {
        private const val SHOW_ID = 1396L
        private const val SEASON_ID = 3572L
        private const val EPISODE_ID = 62085L
        private const val PAST = "2026-01-01T00:00:00Z"
        private const val NOW = "2026-06-01T00:00:00Z"
        private const val FUTURE = "2026-12-01T00:00:00Z"
    }
}
