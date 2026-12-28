package com.thomaskioko.tvmaniac.followedshows.implementation

import app.cash.turbine.test
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.database.test.BaseDatabaseTest
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.Provider
import com.thomaskioko.tvmaniac.db.TmdbId
import com.thomaskioko.tvmaniac.followedshows.api.FollowedShowEntry
import com.thomaskioko.tvmaniac.followedshows.api.FollowedShowsDao
import com.thomaskioko.tvmaniac.followedshows.api.PendingAction
import com.thomaskioko.tvmaniac.util.testing.FakeDateTimeProvider
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Clock

@OptIn(ExperimentalCoroutinesApi::class)
internal class DefaultFollowedShowsDaoTest : BaseDatabaseTest() {

    private val testDispatcher = UnconfinedTestDispatcher()
    private val coroutineDispatcher = AppCoroutineDispatchers(
        main = testDispatcher,
        io = testDispatcher,
        computation = testDispatcher,
        databaseWrite = testDispatcher,
        databaseRead = testDispatcher,
    )

    private val dateTimeProvider: FakeDateTimeProvider = FakeDateTimeProvider()
    private lateinit var dao: FollowedShowsDao

    @BeforeTest
    fun setup() {
        dao = DefaultFollowedShowsDao(database, showIdResolver, coroutineDispatcher)
        insertTestShows()
    }

    @AfterTest
    fun tearDown() {
        closeDb()
    }

    @Test
    fun `should leave out unsynced shows given pending follow and dropped changes`() = runTest {
        listOf(1L to PendingAction.NOTHING, 2L to PendingAction.UPLOAD, 3L to PendingAction.NOTHING).forEach { (showId, action) ->
            dao.upsert(FollowedShowEntry(showId = showId, followedAt = Clock.System.now(), pendingAction = action))
        }
        database.droppedShowsQueries.upsert(
            showId = showIdResolver.showIdForTmdbId(3L).shouldNotBeNull(),
            droppedAt = 0L,
            pendingAction = PendingAction.DELETE.value,
        )

        dao.observeSyncedTmdbIds().test {
            awaitItem() shouldBe setOf(1L)

            database.droppedShowsQueries.deleteAll()

            awaitItem() shouldBe setOf(1L, 3L)
        }
    }

    @Test
    fun `should be tracked given the show is saved and followed after the screen opens`() = runTest {
        dao.observeIsTracked(tmdbId = 4L).test {
            awaitItem() shouldBe false

            insertShow(tmdbId = 4L)
            dao.upsert(FollowedShowEntry(showId = 4L, followedAt = Clock.System.now(), pendingAction = PendingAction.UPLOAD))

            expectMostRecentItem() shouldBe true
        }
    }

    @Test
    fun `should upsert followed show entry`() {
        val entry = FollowedShowEntry(
            showId = 1L,
            followedAt = Clock.System.now(),
            pendingAction = PendingAction.UPLOAD,
        )

        val resultId = dao.upsert(entry)

        resultId shouldBe 1L
        val entries = dao.entries()
        entries.size shouldBe 1
        entries.first().showId shouldBe 1L
        entries.first().pendingAction shouldBe PendingAction.UPLOAD
    }

    @Test
    fun `should update existing entry on upsert`() {
        val entry = FollowedShowEntry(
            showId = 1L,
            followedAt = Clock.System.now(),
            pendingAction = PendingAction.UPLOAD,
        )

        val id = dao.upsert(entry)

        val updatedEntry = entry.copy(id = id, pendingAction = PendingAction.NOTHING)
        dao.upsert(updatedEntry)

        val entries = dao.entries()
        entries.size shouldBe 1
        entries.first().pendingAction shouldBe PendingAction.NOTHING
        entries.first().tmdbId shouldBe 1L
    }

    @Test
    fun `should return the trakt id given the show is not followed`() {
        insertShow(tmdbId = 4L)
        showIdForTraktId(traktId = 400L, tmdbId = 4L)

        dao.entries().size shouldBe 0
        dao.traktIdForTmdbId(4L) shouldBe 400L
    }

    @Test
    fun `should return null trakt id given the show has no trakt link`() {
        insertShow(tmdbId = 5L)

        dao.traktIdForTmdbId(5L).shouldBeNull()
    }

    @Test
    fun `should get all entries`() {
        dao.upsert(
            FollowedShowEntry(
                showId = 1L,
                followedAt = Clock.System.now(),
                pendingAction = PendingAction.NOTHING,
            ),
        )
        dao.upsert(
            FollowedShowEntry(
                showId = 2L,
                followedAt = Clock.System.now(),
                pendingAction = PendingAction.UPLOAD,
            ),
        )

        val entries = dao.entries()

        entries.size shouldBe 2
        entries.map { it.showId }.toSet() shouldBe setOf(1L, 2L)
    }

    @Test
    fun `should observe entries`() = runTest {
        dao.upsert(
            FollowedShowEntry(
                showId = 1L,
                followedAt = Clock.System.now(),
                pendingAction = PendingAction.NOTHING,
            ),
        )

        dao.entriesObservable().test {
            val entries = awaitItem()
            entries.size shouldBe 1
            entries.first().showId shouldBe 1L

            dao.upsert(
                FollowedShowEntry(
                    showId = 2L,
                    followedAt = Clock.System.now(),
                    pendingAction = PendingAction.UPLOAD,
                ),
            )

            val updatedEntries = awaitItem()
            updatedEntries.size shouldBe 2

            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should get entry by show id`() {
        dao.upsert(
            FollowedShowEntry(
                showId = 1L,
                followedAt = Clock.System.now(),
                pendingAction = PendingAction.UPLOAD,
            ),
        )
        dao.upsert(
            FollowedShowEntry(
                showId = 2L,
                followedAt = Clock.System.now(),
                pendingAction = PendingAction.NOTHING,
            ),
        )

        val entry = dao.entryWithTraktId(1L)

        entry.shouldNotBeNull()
        entry.showId shouldBe 1L
        entry.pendingAction shouldBe PendingAction.UPLOAD
    }

    @Test
    fun `should return null given show id does not exist`() {
        val entry = dao.entryWithTraktId(999L)

        entry.shouldBeNull()
    }

    @Test
    fun `should get entries with no pending action`() {
        dao.upsert(
            FollowedShowEntry(
                showId = 1L,
                followedAt = Clock.System.now(),
                pendingAction = PendingAction.NOTHING,
            ),
        )
        dao.upsert(
            FollowedShowEntry(
                showId = 2L,
                followedAt = Clock.System.now(),
                pendingAction = PendingAction.UPLOAD,
            ),
        )
        dao.upsert(
            FollowedShowEntry(
                showId = 3L,
                followedAt = Clock.System.now(),
                pendingAction = PendingAction.NOTHING,
            ),
        )

        val entries = dao.entriesWithNoPendingAction()

        entries.size shouldBe 2
        entries.map { it.showId }.toSet() shouldBe setOf(1L, 3L)
        entries.all { it.pendingAction == PendingAction.NOTHING } shouldBe true
    }

    @Test
    fun `should include followed show given no trakt external id`() {
        database.tvShowQueries.upsert(
            tmdb_id = Id(4),
            name = "The Walking Dead",
            overview = "",
            language = null,
            year = null,
            ratings = 0.0,
            vote_count = 0,
            genres = null,
            status = null,
            episode_numbers = null,
            season_numbers = null,
            poster_path = null,
            backdrop_path = null,
        )
        dao.upsert(
            FollowedShowEntry(
                showId = 4L,
                followedAt = Clock.System.now(),
                pendingAction = PendingAction.NOTHING,
            ),
        )

        val entries = dao.entriesWithNoPendingAction()

        entries.size shouldBe 1
        entries.first().showId shouldBe 4L
    }

    @Test
    fun `should include followed show in entries given no trakt external id`() {
        database.tvShowQueries.upsert(
            tmdb_id = Id(4),
            name = "The Walking Dead",
            overview = "",
            language = null,
            year = null,
            ratings = 0.0,
            vote_count = 0,
            genres = null,
            status = null,
            episode_numbers = null,
            season_numbers = null,
            poster_path = null,
            backdrop_path = null,
        )
        dao.upsert(
            FollowedShowEntry(
                showId = 4L,
                followedAt = Clock.System.now(),
                pendingAction = PendingAction.UPLOAD,
            ),
        )

        val entries = dao.entries()

        entries.size shouldBe 1
        entries.first().showId shouldBe 4L
    }

    @Test
    fun `should get entries with upload pending action`() {
        dao.upsert(
            FollowedShowEntry(
                showId = 1L,
                followedAt = Clock.System.now(),
                pendingAction = PendingAction.UPLOAD,
            ),
        )
        dao.upsert(
            FollowedShowEntry(
                showId = 2L,
                followedAt = Clock.System.now(),
                pendingAction = PendingAction.NOTHING,
            ),
        )
        dao.upsert(
            FollowedShowEntry(
                showId = 3L,
                followedAt = Clock.System.now(),
                pendingAction = PendingAction.UPLOAD,
            ),
        )

        val entries = dao.entriesWithUploadPendingAction()

        entries.size shouldBe 2
        entries.map { it.showId }.toSet() shouldBe setOf(1L, 3L)
        entries.all { it.pendingAction == PendingAction.UPLOAD } shouldBe true
    }

    @Test
    fun `should get entries with delete pending action`() {
        dao.upsert(
            FollowedShowEntry(
                showId = 1L,
                followedAt = Clock.System.now(),
                pendingAction = PendingAction.DELETE,
            ),
        )
        dao.upsert(
            FollowedShowEntry(
                showId = 2L,
                followedAt = Clock.System.now(),
                pendingAction = PendingAction.NOTHING,
            ),
        )
        dao.upsert(
            FollowedShowEntry(
                showId = 3L,
                followedAt = Clock.System.now(),
                pendingAction = PendingAction.DELETE,
            ),
        )

        val entries = dao.entriesWithDeletePendingAction()

        entries.size shouldBe 2
        entries.map { it.showId }.toSet() shouldBe setOf(1L, 3L)
        entries.all { it.pendingAction == PendingAction.DELETE } shouldBe true
    }

    @Test
    fun `should update pending action`() {
        val id = dao.upsert(
            FollowedShowEntry(
                showId = 1L,
                followedAt = Clock.System.now(),
                pendingAction = PendingAction.UPLOAD,
            ),
        )

        dao.changePendingAction(id = id, from = PendingAction.UPLOAD, to = PendingAction.NOTHING)

        val entry = dao.entryWithTraktId(1L)
        entry.shouldNotBeNull()
        entry.pendingAction shouldBe PendingAction.NOTHING
    }

    @Test
    fun `should keep the unfollow given the show is unfollowed while the upload request is in progress`() {
        val id = dao.upsert(
            FollowedShowEntry(
                showId = 1L,
                followedAt = Clock.System.now(),
                pendingAction = PendingAction.UPLOAD,
            ),
        )
        dao.upsert(
            FollowedShowEntry(
                showId = 1L,
                followedAt = Clock.System.now(),
                pendingAction = PendingAction.DELETE,
            ),
        )

        dao.changePendingAction(id = id, from = PendingAction.UPLOAD, to = PendingAction.NOTHING)

        dao.entryWithTraktId(1L).shouldNotBeNull().pendingAction shouldBe PendingAction.DELETE
    }

    @Test
    fun `should delete the row given it still has the action that was read`() {
        val id = dao.upsert(
            FollowedShowEntry(
                showId = 1L,
                followedAt = Clock.System.now(),
                pendingAction = PendingAction.DELETE,
            ),
        )

        dao.deleteByIdWithPendingAction(id = id, action = PendingAction.DELETE)

        dao.entryWithTraktId(1L) shouldBe null
    }

    @Test
    fun `should keep the follow given the show is followed while the removal request is in progress`() {
        val id = dao.upsert(
            FollowedShowEntry(
                showId = 1L,
                followedAt = Clock.System.now(),
                pendingAction = PendingAction.DELETE,
            ),
        )
        dao.upsert(
            FollowedShowEntry(
                showId = 1L,
                followedAt = Clock.System.now(),
                pendingAction = PendingAction.UPLOAD,
            ),
        )

        dao.deleteByIdWithPendingAction(id = id, action = PendingAction.DELETE)

        dao.entryWithTraktId(1L).shouldNotBeNull().pendingAction shouldBe PendingAction.UPLOAD
    }

    @Test
    fun `should delete by id`() {
        val id = dao.upsert(
            FollowedShowEntry(
                showId = 1L,
                followedAt = Clock.System.now(),
                pendingAction = PendingAction.NOTHING,
            ),
        )
        dao.upsert(
            FollowedShowEntry(
                showId = 2L,
                followedAt = Clock.System.now(),
                pendingAction = PendingAction.NOTHING,
            ),
        )

        dao.deleteById(id)

        val entries = dao.entries()
        entries.size shouldBe 1
        entries.first().showId shouldBe 2L
    }

    @Test
    fun `should delete by show id`() {
        dao.upsert(
            FollowedShowEntry(
                showId = 1L,
                followedAt = Clock.System.now(),
                pendingAction = PendingAction.NOTHING,
            ),
        )
        dao.upsert(
            FollowedShowEntry(
                showId = 2L,
                followedAt = Clock.System.now(),
                pendingAction = PendingAction.NOTHING,
            ),
        )

        dao.deleteByShowId(1L)

        val entries = dao.entries()
        entries.size shouldBe 1
        entries.first().showId shouldBe 2L
    }

    @Test
    fun `should preserve followed at timestamp`() {
        val now = dateTimeProvider.now()
        dao.upsert(
            FollowedShowEntry(
                showId = 1L,
                followedAt = now,
                pendingAction = PendingAction.NOTHING,
            ),
        )

        val entry = dao.entryWithTraktId(1L)

        entry.shouldNotBeNull()
        entry.followedAt.toEpochMilliseconds() shouldBe now.toEpochMilliseconds()
    }

    @Test
    fun `should return the tmdb id of the show given an entry`() {
        insertRestoredShow(tmdbId = 4L)
        dao.upsert(
            FollowedShowEntry(
                showId = 4L,
                followedAt = Clock.System.now(),
                pendingAction = PendingAction.NOTHING,
            ),
        )

        val entry = dao.entryWithTmdbId(4L)

        entry.shouldNotBeNull()
        entry.tmdbId shouldBe 4L
        entry.traktId.shouldBeNull()
    }

    @Test
    fun `should return entry given show has no trakt id`() {
        insertRestoredShow(tmdbId = 4L)
        dao.upsert(
            FollowedShowEntry(
                showId = 4L,
                followedAt = Clock.System.now(),
                pendingAction = PendingAction.UPLOAD,
            ),
        )

        dao.entryWithTmdbId(4L).shouldNotBeNull()
    }

    @Test
    fun `should include entry with upload pending action given show has no trakt id`() {
        insertRestoredShow(tmdbId = 4L)
        dao.upsert(
            FollowedShowEntry(
                showId = 4L,
                followedAt = Clock.System.now(),
                pendingAction = PendingAction.UPLOAD,
            ),
        )

        val entries = dao.entriesWithUploadPendingAction()

        entries.map { it.showId } shouldBe listOf(4L)
    }

    @Test
    fun `should include entry with delete pending action given show has no trakt id`() {
        insertRestoredShow(tmdbId = 4L)
        dao.upsert(
            FollowedShowEntry(
                showId = 4L,
                followedAt = Clock.System.now(),
                pendingAction = PendingAction.DELETE,
            ),
        )

        val entries = dao.entriesWithDeletePendingAction()

        entries.map { it.showId } shouldBe listOf(4L)
    }

    @Test
    fun `should return the simkl id of a pending upload given the show has a simkl id`() {
        insertSimklId(tmdbId = 1L, simklId = 7001L)
        dao.upsert(
            FollowedShowEntry(
                showId = 1L,
                followedAt = Clock.System.now(),
                pendingAction = PendingAction.UPLOAD,
            ),
        )

        val entries = dao.entriesWithUploadPendingAction()

        entries.map { it.simklId } shouldBe listOf(7001L)
    }

    @Test
    fun `should return the simkl id of a pending removal given the show has a simkl id`() {
        insertSimklId(tmdbId = 1L, simklId = 7001L)
        dao.upsert(
            FollowedShowEntry(
                showId = 1L,
                followedAt = Clock.System.now(),
                pendingAction = PendingAction.DELETE,
            ),
        )

        val entries = dao.entriesWithDeletePendingAction()

        entries.map { it.simklId } shouldBe listOf(7001L)
    }

    private fun insertSimklId(tmdbId: Long, simklId: Long) {
        val showId = database.tvShowQueries.getShowIdByTmdbId(Id<TmdbId>(tmdbId)).executeAsOne()
        database.tvshowExternalIdQueries.insert(
            showId = showId,
            provider = Provider.SIMKL,
            externalId = simklId.toString(),
        )
    }

    private fun insertRestoredShow(tmdbId: Long) {
        database.tvShowQueries.upsert(
            tmdb_id = Id<TmdbId>(tmdbId),
            name = "Restored Show",
            overview = "",
            language = null,
            year = null,
            ratings = 0.0,
            vote_count = 0,
            genres = null,
            status = null,
            episode_numbers = null,
            season_numbers = null,
            poster_path = null,
            backdrop_path = null,
        )
    }

    @Test
    fun `should mark a watched show as tracked and a dropped show as not tracked given neither is followed`() = runTest {
        listOf(1L, 2L).forEach { tmdbId ->
            database.watchedEpisodesQueries.upsert(
                show_id = showIdResolver.showIdForTmdbId(tmdbId)!!,
                episode_id = null,
                season_number = 1L,
                episode_number = 1L,
                watched_at = 1_000L,
                pending_action = "NOTHING",
            )
        }
        database.droppedShowsQueries.upsert(
            showId = showIdResolver.showIdForTmdbId(2L)!!,
            droppedAt = 1_000L,
            pendingAction = "NOTHING",
        )

        dao.observeIsTracked(1L).first() shouldBe true
        dao.observeIsTracked(2L).first() shouldBe false
    }

    @Test
    fun `should mark a show as not tracked given no show has that id`() {
        database.followedShowsQueries.isTracked(Id(9_999L)).executeAsOne() shouldBe false
    }

    private fun insertShow(tmdbId: Long) {
        database.tvShowQueries.upsert(
            tmdb_id = Id<TmdbId>(tmdbId),
            name = "Test Show $tmdbId",
            overview = "Test overview",
            language = "en",
            year = "2023-01-01",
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

    private fun insertTestShows() {
        database.tvShowQueries.upsert(
            tmdb_id = Id<TmdbId>(1),
            name = "Test Show 1",
            overview = "Test overview 1",
            language = "en",
            year = "2023-01-01",
            ratings = 8.0,
            vote_count = 100,
            genres = listOf("Drama", "Action"),
            status = "Returning Series",
            episode_numbers = null,
            season_numbers = null,
            poster_path = "/test1.jpg",
            backdrop_path = "/backdrop1.jpg",
        )
        showIdForTraktId(1L)

        database.tvShowQueries.upsert(
            tmdb_id = Id<TmdbId>(2),
            name = "Test Show 2",
            overview = "Test overview 2",
            language = "en",
            year = "2023-02-01",
            ratings = 7.5,
            vote_count = 200,
            genres = listOf("Comedy", "Drama"),
            status = "Ended",
            episode_numbers = null,
            season_numbers = null,
            poster_path = "/test2.jpg",
            backdrop_path = "/backdrop2.jpg",
        )
        showIdForTraktId(2L)

        database.tvShowQueries.upsert(
            tmdb_id = Id<TmdbId>(3),
            name = "Test Show 3",
            overview = "Test overview 3",
            language = "en",
            year = "2023-03-01",
            ratings = 9.0,
            vote_count = 300,
            genres = listOf("Drama", "Thriller"),
            status = "Returning Series",
            episode_numbers = null,
            season_numbers = null,
            poster_path = "/test3.jpg",
            backdrop_path = "/backdrop3.jpg",
        )
        showIdForTraktId(3L)
    }
}
