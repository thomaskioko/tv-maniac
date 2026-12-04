package com.thomaskioko.tvmaniac.followedshows.implementation

import app.cash.turbine.test
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeLogger
import com.thomaskioko.tvmaniac.database.test.BaseDatabaseTest
import com.thomaskioko.tvmaniac.db.DatabaseTransactionRunner
import com.thomaskioko.tvmaniac.db.DbTransactionRunner
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.ShowId
import com.thomaskioko.tvmaniac.db.TmdbId
import com.thomaskioko.tvmaniac.followedshows.api.DroppedShowEntry
import com.thomaskioko.tvmaniac.followedshows.api.FollowedShowEntry
import com.thomaskioko.tvmaniac.followedshows.api.PendingAction
import com.thomaskioko.tvmaniac.util.testing.FakeDateTimeProvider
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Instant

private val testInstant = Instant.DISTANT_PAST
private val seededDroppedAt = Instant.parse("2026-05-01T08:00:00Z")
private val unfollowedAt = Instant.parse("2026-05-20T12:00:00Z")

@OptIn(ExperimentalCoroutinesApi::class)
internal class DefaultFollowedShowsRepositoryTest : BaseDatabaseTest() {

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
    private val fakeDateTimeProvider: FakeDateTimeProvider = FakeDateTimeProvider(currentTime = unfollowedAt)
    private lateinit var transactionRunner: DatabaseTransactionRunner

    @BeforeTest
    fun setup() {
        dao = DefaultFollowedShowsDao(database, showIdResolver, coroutineDispatcher)
        droppedShowsDao = DefaultDroppedShowsDao(database, showIdResolver)
        transactionRunner = DbTransactionRunner(database)
        repository = DefaultFollowedShowsRepository(
            followedShowsDao = dao,
            droppedShowsDao = droppedShowsDao,
            transactionRunner = transactionRunner,
            dateTimeProvider = fakeDateTimeProvider,
            dispatchers = coroutineDispatcher,
            logger = FakeLogger(),
        )
        insertTestShows()
    }

    private fun insertTestShows() {
        listOf(1L, 2L, 3L).forEach { id ->
            database.tvShowQueries.upsert(
                tmdb_id = Id<TmdbId>(id),
                name = "Test Show $id",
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
            showIdForTraktId(id)
        }
    }

    @AfterTest
    fun tearDown() {
        closeDb()
    }

    @Test
    fun `should add followed show with pending upload`() = runTest {
        repository.addFollowedShow(1L)

        val entries = dao.entries()

        entries.size shouldBe 1
        entries.first().showId shouldBe 1L
        entries.first().pendingAction shouldBe PendingAction.UPLOAD
    }

    @Test
    fun `should re-add show marked for deletion`() = runTest {
        dao.upsert(
            FollowedShowEntry(
                showId = 1L,
                followedAt = testInstant,
                pendingAction = PendingAction.DELETE,
            ),
        )

        repository.addFollowedShow(1L)

        val entry = dao.entryWithTraktId(1L)
        entry?.pendingAction shouldBe PendingAction.UPLOAD
    }

    @Test
    fun `should not add show already in watchlist`() = runTest {
        dao.upsert(
            FollowedShowEntry(
                showId = 1L,
                followedAt = testInstant,
                pendingAction = PendingAction.NOTHING,
            ),
        )

        repository.addFollowedShow(1L)

        val entries = dao.entries()
        entries.size shouldBe 1
        entries.first().pendingAction shouldBe PendingAction.NOTHING
    }

    @Test
    fun `should mark show for deletion given trakt id exists`() = runTest {
        dao.upsert(
            FollowedShowEntry(
                showId = 1L,
                followedAt = testInstant,
                pendingAction = PendingAction.NOTHING,
            ),
        )

        repository.removeFollowedShow(1L)

        val entry = dao.entryWithTraktId(1L)
        entry?.pendingAction shouldBe PendingAction.DELETE
    }

    @Test
    fun `should mark show for deletion given pending upload`() = runTest {
        dao.upsert(
            FollowedShowEntry(
                showId = 1L,
                followedAt = testInstant,
                pendingAction = PendingAction.UPLOAD,
            ),
        )

        repository.removeFollowedShow(1L)

        val entry = dao.entryWithTraktId(1L)
        entry?.pendingAction shouldBe PendingAction.DELETE
    }

    @Test
    fun `should get followed shows`() = runTest {
        dao.upsert(
            FollowedShowEntry(
                showId = 1L,
                followedAt = testInstant,
                pendingAction = PendingAction.NOTHING,
            ),
        )
        dao.upsert(
            FollowedShowEntry(
                showId = 2L,
                followedAt = testInstant,
                pendingAction = PendingAction.NOTHING,
            ),
        )

        val entries = repository.getFollowedShows()
        entries.size shouldBe 2
        entries.map { it.showId }.toSet() shouldBe setOf(1L, 2L)
    }

    @Test
    fun `should emit true given show is followed`() = runTest {
        repository.addFollowedShow(1L)

        repository.observeIsTracked(1L).test {
            awaitItem() shouldBe true
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should emit false given show is not followed and has no watch history`() = runTest {
        repository.observeIsTracked(2L).test {
            awaitItem() shouldBe false
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should emit false given show marked for deletion and has no watch history`() = runTest {
        dao.upsert(
            FollowedShowEntry(
                showId = 1L,
                followedAt = testInstant,
                pendingAction = PendingAction.DELETE,
            ),
        )

        repository.observeIsTracked(1L).test {
            awaitItem() shouldBe false
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should emit true given a watched episode and no follow and no dropped show`() = runTest {
        insertWatchedEpisode(tmdbId = 1L, episodeNumber = 1L, pendingAction = "NOTHING")

        repository.observeIsTracked(1L).test {
            awaitItem() shouldBe true
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should emit true given a continue watching row and no follow and no dropped show`() = runTest {
        insertContinueWatching(tmdbId = 1L)

        repository.observeIsTracked(1L).test {
            awaitItem() shouldBe true
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should emit false given a watched episode and a dropped show and no follow`() = runTest {
        insertWatchedEpisode(tmdbId = 1L, episodeNumber = 1L, pendingAction = "NOTHING")
        insertDroppedShow(tmdbId = 1L, pendingAction = PendingAction.NOTHING)

        repository.observeIsTracked(1L).test {
            awaitItem() shouldBe false
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should emit false given a watched episode and a follow that waits for delete and a dropped show`() = runTest {
        insertFollowedShow(tmdbId = 1L, pendingAction = PendingAction.DELETE)
        insertWatchedEpisode(tmdbId = 1L, episodeNumber = 1L, pendingAction = "NOTHING")
        insertDroppedShow(tmdbId = 1L, pendingAction = PendingAction.UPLOAD)

        repository.observeIsTracked(1L).test {
            awaitItem() shouldBe false
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should emit true then false then true given a followed show is unfollowed and followed again`() = runTest {
        insertFollowedShow(tmdbId = 1L, pendingAction = PendingAction.NOTHING)
        insertWatchedEpisode(tmdbId = 1L, episodeNumber = 1L, pendingAction = "NOTHING")

        repository.observeIsTracked(1L).test {
            awaitItem() shouldBe true
            repository.removeFollowedShow(1L)
            awaitItem() shouldBe false
            repository.addFollowedShow(1L)
            awaitItem() shouldBe true
            cancelAndConsumeRemainingEvents()
        }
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

    @Test
    fun `should add a dropped show waiting for upload given an unfollow of a show with a watched episode`() = runTest {
        insertFollowedShow(tmdbId = 1L, pendingAction = PendingAction.NOTHING)
        insertWatchedEpisode(tmdbId = 1L, episodeNumber = 1L, pendingAction = "NOTHING")

        repository.removeFollowedShow(1L)

        droppedShowsDao.getEntryWithTmdbId(1L)?.pendingAction shouldBe PendingAction.UPLOAD
        droppedShowsDao.getEntryWithTmdbId(1L)?.droppedAt shouldBe unfollowedAt
    }

    @Test
    fun `should add a dropped show given an unfollow of a show that waits for upload`() = runTest {
        insertFollowedShow(tmdbId = 1L, pendingAction = PendingAction.UPLOAD)
        insertWatchedEpisode(tmdbId = 1L, episodeNumber = 1L, pendingAction = "UPLOAD")

        repository.removeFollowedShow(1L)

        droppedShowsDao.getEntryWithTmdbId(1L)?.pendingAction shouldBe PendingAction.UPLOAD
        droppedShowsDao.getEntryWithTmdbId(1L)?.droppedAt shouldBe unfollowedAt
    }

    @Test
    fun `should add no dropped show given an unfollow of a show with no watched episode`() = runTest {
        insertFollowedShow(tmdbId = 1L, pendingAction = PendingAction.NOTHING)

        repository.removeFollowedShow(1L)

        droppedShowsDao.getEntryWithTmdbId(1L) shouldBe null
    }

    @Test
    fun `should add no dropped show given every watched episode waits for delete`() = runTest {
        insertFollowedShow(tmdbId = 1L, pendingAction = PendingAction.NOTHING)
        insertWatchedEpisode(tmdbId = 1L, episodeNumber = 1L, pendingAction = "DELETE")
        insertWatchedEpisode(tmdbId = 1L, episodeNumber = 2L, pendingAction = "SYNCED_DELETE")

        repository.removeFollowedShow(1L)

        droppedShowsDao.getEntryWithTmdbId(1L) shouldBe null
    }

    @Test
    fun `should change the dropped show to upload given an unfollow of a show whose dropped row waits for delete`() = runTest {
        insertFollowedShow(tmdbId = 1L, pendingAction = PendingAction.NOTHING)
        insertWatchedEpisode(tmdbId = 1L, episodeNumber = 1L, pendingAction = "NOTHING")
        insertDroppedShow(tmdbId = 1L, pendingAction = PendingAction.DELETE)

        repository.removeFollowedShow(1L)

        droppedShowsDao.getEntryWithTmdbId(1L)?.pendingAction shouldBe PendingAction.UPLOAD
        droppedShowsDao.getEntryWithTmdbId(1L)?.droppedAt shouldBe unfollowedAt
    }

    @Test
    fun `should keep the dropped show with no pending action given an unfollow of the show`() = runTest {
        insertFollowedShow(tmdbId = 1L, pendingAction = PendingAction.NOTHING)
        insertWatchedEpisode(tmdbId = 1L, episodeNumber = 1L, pendingAction = "NOTHING")
        insertDroppedShow(tmdbId = 1L, pendingAction = PendingAction.NOTHING)

        repository.removeFollowedShow(1L)

        droppedShowsDao.getEntryWithTmdbId(1L)?.pendingAction shouldBe PendingAction.NOTHING
        droppedShowsDao.getEntryWithTmdbId(1L)?.droppedAt shouldBe seededDroppedAt
    }

    @Test
    fun `should keep the dropped show waiting for upload given an unfollow of the show`() = runTest {
        insertFollowedShow(tmdbId = 1L, pendingAction = PendingAction.NOTHING)
        insertWatchedEpisode(tmdbId = 1L, episodeNumber = 1L, pendingAction = "NOTHING")
        insertDroppedShow(tmdbId = 1L, pendingAction = PendingAction.UPLOAD)

        repository.removeFollowedShow(1L)

        droppedShowsDao.getEntryWithTmdbId(1L)?.pendingAction shouldBe PendingAction.UPLOAD
        droppedShowsDao.getEntryWithTmdbId(1L)?.droppedAt shouldBe seededDroppedAt
    }

    @Test
    fun `should add a dropped show with the row id of the show given an unfollow of a show whose row id differs from its TMDB id`() = runTest {
        val showId = insertShowWithOwnRowId(tmdbId = HIGH_TMDB_ID)
        insertFollowedShow(tmdbId = HIGH_TMDB_ID, pendingAction = PendingAction.NOTHING)
        insertWatchedEpisode(tmdbId = HIGH_TMDB_ID, episodeNumber = 1L, pendingAction = "NOTHING")

        repository.removeFollowedShow(HIGH_TMDB_ID)

        database.droppedShowsQueries.entryWithShowId(showId).executeAsOneOrNull()?.pending_action shouldBe PendingAction.UPLOAD.value
    }

    @Test
    fun `should add a dropped show with the row id of the show given an unfollow of a started show that was never followed`() = runTest {
        val showId = insertShowWithOwnRowId(tmdbId = HIGH_TMDB_ID)
        insertWatchedEpisode(tmdbId = HIGH_TMDB_ID, episodeNumber = 1L, pendingAction = "NOTHING")

        repository.removeFollowedShow(HIGH_TMDB_ID)

        val droppedRow = database.droppedShowsQueries.entryWithShowId(showId).executeAsOneOrNull()
        droppedRow?.pending_action shouldBe PendingAction.UPLOAD.value
        droppedRow?.dropped_at shouldBe unfollowedAt.toEpochMilliseconds()
    }

    @Test
    fun `should add no dropped show given an unfollow of a show that was never followed and has no watched episode`() = runTest {
        val showId = insertShowWithOwnRowId(tmdbId = HIGH_TMDB_ID)

        repository.removeFollowedShow(HIGH_TMDB_ID)

        database.droppedShowsQueries.entryWithShowId(showId).executeAsOneOrNull() shouldBe null
    }

    @Test
    fun `should mark the dropped show of the row id for delete given a follow of a show whose row id differs from its TMDB id`() = runTest {
        val showId = insertShowWithOwnRowId(tmdbId = HIGH_TMDB_ID)
        database.droppedShowsQueries.upsert(
            showId = showId,
            droppedAt = seededDroppedAt.toEpochMilliseconds(),
            pendingAction = PendingAction.UPLOAD.value,
        )

        repository.addFollowedShow(HIGH_TMDB_ID)

        database.droppedShowsQueries.entryWithShowId(showId).executeAsOneOrNull()?.pending_action shouldBe PendingAction.DELETE.value
    }

    @Test
    fun `should add a dropped show given an unfollow of a show whose only watched episode is a special`() = runTest {
        insertFollowedShow(tmdbId = 1L, pendingAction = PendingAction.NOTHING)
        insertWatchedEpisode(tmdbId = 1L, episodeNumber = 1L, pendingAction = "NOTHING", seasonNumber = 0L)

        repository.removeFollowedShow(1L)

        droppedShowsDao.getEntryWithTmdbId(1L)?.pendingAction shouldBe PendingAction.UPLOAD
    }

    @Test
    fun `should mark the dropped show for delete given a follow of a show whose dropped row waits for upload`() = runTest {
        insertDroppedShow(tmdbId = 1L, pendingAction = PendingAction.UPLOAD)

        repository.addFollowedShow(1L)

        droppedShowsDao.getEntryWithTmdbId(1L)?.pendingAction shouldBe PendingAction.DELETE
        dao.entryWithTmdbId(1L)?.pendingAction shouldBe PendingAction.UPLOAD
    }

    @Test
    fun `should mark the dropped show for delete given a follow of a show whose dropped row has no pending action`() = runTest {
        insertDroppedShow(tmdbId = 1L, pendingAction = PendingAction.NOTHING)

        repository.addFollowedShow(1L)

        droppedShowsDao.getEntryWithTmdbId(1L)?.pendingAction shouldBe PendingAction.DELETE
        droppedShowsDao.getEntryWithTmdbId(1L)?.droppedAt shouldBe seededDroppedAt
    }

    @Test
    fun `should keep the dropped show waiting for delete given a follow of the show`() = runTest {
        insertDroppedShow(tmdbId = 1L, pendingAction = PendingAction.DELETE)

        repository.addFollowedShow(1L)

        droppedShowsDao.getEntryWithTmdbId(1L)?.pendingAction shouldBe PendingAction.DELETE
    }

    @Test
    fun `should add no dropped show given a follow of a show that is not dropped`() = runTest {
        repository.addFollowedShow(1L)

        droppedShowsDao.getEntryWithTmdbId(1L) shouldBe null
    }

    private fun insertFollowedShow(tmdbId: Long, pendingAction: PendingAction) {
        dao.upsert(
            FollowedShowEntry(
                showId = tmdbId,
                followedAt = testInstant,
                pendingAction = pendingAction,
            ),
        )
    }

    private fun insertDroppedShow(tmdbId: Long, pendingAction: PendingAction) {
        droppedShowsDao.upsert(
            DroppedShowEntry(
                showId = tmdbId,
                droppedAt = seededDroppedAt,
                pendingAction = pendingAction,
            ),
        )
    }

    private fun insertShowWithOwnRowId(tmdbId: Long): Id<ShowId> {
        database.tvShowQueries.upsert(
            tmdb_id = Id<TmdbId>(tmdbId),
            name = "Test Show $tmdbId",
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
        val showId = database.tvShowQueries.getShowIdByTmdbId(Id<TmdbId>(tmdbId)).executeAsOne()
        showId.id shouldNotBe tmdbId
        return showId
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

    private fun insertWatchedEpisode(tmdbId: Long, episodeNumber: Long, pendingAction: String, seasonNumber: Long = 1L) {
        database.watchedEpisodesQueries.upsert(
            show_id = showIdResolver.showIdForTmdbId(tmdbId)!!,
            episode_id = null,
            season_number = seasonNumber,
            episode_number = episodeNumber,
            watched_at = 1_000L,
            pending_action = pendingAction,
        )
    }

    private companion object {
        private const val HIGH_TMDB_ID = 9_001L
    }
}
