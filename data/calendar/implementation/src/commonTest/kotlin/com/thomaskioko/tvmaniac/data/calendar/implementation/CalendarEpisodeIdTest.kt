package com.thomaskioko.tvmaniac.data.calendar.implementation

import app.cash.turbine.test
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.data.calendar.RemoteCalendarEntry
import com.thomaskioko.tvmaniac.database.test.BaseDatabaseTest
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.util.testing.FakeDateTimeProvider
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

internal class CalendarEpisodeIdTest : BaseDatabaseTest() {

    private val testDispatcher = StandardTestDispatcher()
    private val calendarDao by lazy {
        DefaultCalendarDao(
            database = database,
            showIdResolver = showIdResolver,
            dateTimeProvider = FakeDateTimeProvider(),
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
        insertFollowedShow()
    }

    @AfterTest
    fun tearDown() {
        closeDb()
    }

    @Test
    fun `should return the stored episode id given a Trakt entry`() = runTest(testDispatcher) {
        insertEpisode()
        calendarDao.upsertFromRemote(remoteEntry(episodeTraktId = TRAKT_EPISODE_ID), posterPath = null)

        listedEpisodeIds() shouldBe listOf(EPISODE_ID)
    }

    @Test
    fun `should return the stored episode id given a Simkl entry`() = runTest(testDispatcher) {
        insertEpisode()
        calendarDao.upsertFromRemote(remoteEntry(episodeTraktId = null), posterPath = null)

        listedEpisodeIds() shouldBe listOf(EPISODE_ID)
    }

    @Test
    fun `should list an entry without an id given its episode is not stored`() = runTest(testDispatcher) {
        calendarDao.upsertFromRemote(remoteEntry(episodeTraktId = TRAKT_EPISODE_ID), posterPath = null)

        listedEpisodeIds() shouldBe listOf(null)
    }

    @Test
    fun `should add the id to a listed entry given its episode is stored later`() = runTest(testDispatcher) {
        calendarDao.upsertFromRemote(remoteEntry(episodeTraktId = TRAKT_EPISODE_ID), posterPath = null)

        calendarDao.observeEntriesBetweenDates(startDate = 0L, endDate = Long.MAX_VALUE).test {
            awaitItem().map { it.episodeId } shouldBe listOf(null)

            database.transaction { insertEpisode() }

            awaitItem().map { it.episodeId } shouldBe listOf(EPISODE_ID)
        }
    }

    private suspend fun listedEpisodeIds(): List<Long?> =
        calendarDao.observeEntriesBetweenDates(startDate = 0L, endDate = Long.MAX_VALUE).first().map { it.episodeId }

    private fun remoteEntry(episodeTraktId: Long?): RemoteCalendarEntry = RemoteCalendarEntry(
        tmdbId = SHOW_ID,
        episodeTraktId = episodeTraktId,
        showTitle = "Breaking Bad",
        episodeTitle = "Pilot",
        seasonNumber = 1,
        episodeNumber = 2,
        firstAiredIso = "1970-01-02T00:00:00Z",
        runtime = 45,
        overview = null,
        rating = null,
        votes = null,
    )

    private fun insertFollowedShow() {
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
        database.followedShowsQueries.upsert(
            showId = storedShowId(),
            tmdbId = Id(SHOW_ID),
            followedAt = 0L,
            pendingAction = "NOTHING",
        )
    }

    private fun insertEpisode() {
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
            first_aired = null,
        )
    }

    private fun storedShowId() = showIdResolver.showIdForTmdbId(SHOW_ID) ?: error("no show for tmdb $SHOW_ID")

    private companion object {
        private const val SHOW_ID = 1396L
        private const val SEASON_ID = 3572L
        private const val EPISODE_ID = 62085L
        private const val TRAKT_EPISODE_ID = 73640L
    }
}
