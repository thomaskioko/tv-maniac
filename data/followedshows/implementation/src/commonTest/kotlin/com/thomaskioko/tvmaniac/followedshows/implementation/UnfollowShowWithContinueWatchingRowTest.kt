package com.thomaskioko.tvmaniac.followedshows.implementation

import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeLogger
import com.thomaskioko.tvmaniac.database.test.BaseDatabaseTest
import com.thomaskioko.tvmaniac.db.DbTransactionRunner
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.TmdbId
import com.thomaskioko.tvmaniac.followedshows.api.PendingAction
import com.thomaskioko.tvmaniac.util.testing.FakeDateTimeProvider
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Instant

private val unfollowedAt = Instant.parse("2026-05-20T12:00:00Z")

@OptIn(ExperimentalCoroutinesApi::class)
internal class UnfollowShowWithContinueWatchingRowTest : BaseDatabaseTest() {

    private val testDispatcher = UnconfinedTestDispatcher()
    private val coroutineDispatcher = AppCoroutineDispatchers(
        main = testDispatcher,
        io = testDispatcher,
        computation = testDispatcher,
        databaseWrite = testDispatcher,
        databaseRead = testDispatcher,
    )

    private lateinit var dao: DefaultFollowedShowsDao
    private lateinit var droppedShowsDao: DefaultDroppedShowsDao
    private lateinit var repository: DefaultFollowedShowsRepository

    @BeforeTest
    fun setup() {
        dao = DefaultFollowedShowsDao(
            database = database,
            showIdResolver = showIdResolver,
            dispatchers = coroutineDispatcher,
        )
        droppedShowsDao = DefaultDroppedShowsDao(database, showIdResolver)
        repository = DefaultFollowedShowsRepository(
            followedShowsDao = dao,
            droppedShowsDao = droppedShowsDao,
            transactionRunner = DbTransactionRunner(database),
            dateTimeProvider = FakeDateTimeProvider(currentTime = unfollowedAt),
            dispatchers = coroutineDispatcher,
            logger = FakeLogger(),
        )
        database.tvShowQueries.upsert(
            tmdb_id = Id<TmdbId>(1L),
            name = "Test Show 1",
            overview = "overview",
            language = "en",
            year = "2023-01-01",
            ratings = 8.0,
            vote_count = 100,
            genres = emptyList(),
            status = "Returning Series",
            episode_numbers = null,
            season_numbers = null,
            poster_path = null,
            backdrop_path = null,
        )
        showIdForTraktId(1L)
    }

    @AfterTest
    fun tearDown() {
        closeDb()
    }

    @Test
    fun `should remove the show from the shows to watch given an unfollow of a show with a continue watching row and no watched episode`() = runTest {
        insertContinueWatching(tmdbId = 1L)
        showsToWatch() shouldBe listOf(1L)

        repository.removeFollowedShow(1L)

        showsToWatch() shouldBe emptyList()
        droppedShowsDao.getEntryWithTmdbId(1L)?.pendingAction shouldBe PendingAction.UPLOAD
    }

    @Test
    fun `should add a dropped show waiting for upload given an unfollow of a show that was never followed and has a continue watching row`() = runTest {
        insertContinueWatching(tmdbId = 1L)

        repository.removeFollowedShow(1L)

        droppedShowsDao.getEntryWithTmdbId(1L)?.pendingAction shouldBe PendingAction.UPLOAD
        dao.entryWithTmdbId(1L) shouldBe null
    }

    private fun insertContinueWatching(tmdbId: Long) {
        database.continueWatchingQueries.upsertMembershipForLocalMark(
            showId = showIdResolver.showIdForTmdbId(tmdbId)!!,
            tmdbId = Id<TmdbId>(tmdbId),
            watchedAt = 1_000L,
        )
    }

    private fun showsToWatch(): List<Long> =
        database.showsNextToWatchQueries
            .nextEpisodesForWatchlist(includeSpecials = 0L, nowMillis = unfollowedAt.toEpochMilliseconds())
            .executeAsList()
            .map { it.show_id.id }
}
