package com.thomaskioko.tvmaniac.followedshows.implementation

import com.thomaskioko.tvmaniac.database.test.BaseDatabaseTest
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.TmdbId
import com.thomaskioko.tvmaniac.followedshows.api.DroppedShowEntry
import com.thomaskioko.tvmaniac.followedshows.api.DroppedShowsDao
import com.thomaskioko.tvmaniac.followedshows.api.PendingAction
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Instant

internal class DefaultDroppedShowsDaoTest : BaseDatabaseTest() {

    private lateinit var dao: DroppedShowsDao

    @BeforeTest
    fun setup() {
        dao = DefaultDroppedShowsDao(database, showIdResolver)
        insertShow(tmdbId = 1L)
        insertShow(tmdbId = 2L)
        insertShow(tmdbId = 3L)
    }

    @AfterTest
    fun tearDown() {
        closeDb()
    }

    @Test
    fun `should return only the shows that wait for upload given rows with every pending action`() {
        dao.upsert(droppedShow(tmdbId = 1L, pendingAction = PendingAction.UPLOAD))
        dao.upsert(droppedShow(tmdbId = 2L, pendingAction = PendingAction.DELETE))
        dao.upsert(droppedShow(tmdbId = 3L, pendingAction = PendingAction.NOTHING))

        dao.entriesWithUploadPendingAction().map { it.showId } shouldBe listOf(1L)
    }

    @Test
    fun `should return only the shows that wait for delete given rows with every pending action`() {
        dao.upsert(droppedShow(tmdbId = 1L, pendingAction = PendingAction.UPLOAD))
        dao.upsert(droppedShow(tmdbId = 2L, pendingAction = PendingAction.DELETE))
        dao.upsert(droppedShow(tmdbId = 3L, pendingAction = PendingAction.NOTHING))

        dao.entriesWithDeletePendingAction().map { it.showId } shouldBe listOf(2L)
    }

    @Test
    fun `should return the trakt id of a show that waits for upload given the show has a trakt id`() {
        showIdForTraktId(traktId = 100L, tmdbId = 1L)
        dao.upsert(droppedShow(tmdbId = 1L, pendingAction = PendingAction.UPLOAD))
        dao.upsert(droppedShow(tmdbId = 2L, pendingAction = PendingAction.UPLOAD))

        dao.entriesWithUploadPendingAction().associate { it.showId to it.traktId } shouldBe
            mapOf(1L to 100L, 2L to null)
    }

    @Test
    fun `should count the rows that wait for upload or delete given rows with every pending action`() {
        dao.upsert(droppedShow(tmdbId = 1L, pendingAction = PendingAction.UPLOAD))
        dao.upsert(droppedShow(tmdbId = 2L, pendingAction = PendingAction.DELETE))
        dao.upsert(droppedShow(tmdbId = 3L, pendingAction = PendingAction.NOTHING))

        dao.countPendingActions() shouldBe 2L
    }

    @Test
    fun `should change the action given the row still has the action that was read`() {
        val id = dao.upsert(droppedShow(tmdbId = 1L, pendingAction = PendingAction.UPLOAD))

        dao.changePendingAction(id = id, from = PendingAction.UPLOAD, to = PendingAction.NOTHING)

        dao.getEntryWithTmdbId(1L).shouldNotBeNull().pendingAction shouldBe PendingAction.NOTHING
    }

    @Test
    fun `should keep the action given the row changed after it was read`() {
        val id = dao.upsert(droppedShow(tmdbId = 1L, pendingAction = PendingAction.UPLOAD))
        dao.updatePendingAction(id = id, action = PendingAction.DELETE)

        dao.changePendingAction(id = id, from = PendingAction.UPLOAD, to = PendingAction.NOTHING)

        dao.getEntryWithTmdbId(1L).shouldNotBeNull().pendingAction shouldBe PendingAction.DELETE
    }

    @Test
    fun `should delete the row given it still has the action that was read`() {
        val id = dao.upsert(droppedShow(tmdbId = 1L, pendingAction = PendingAction.DELETE))

        dao.deleteByIdWithPendingAction(id = id, action = PendingAction.DELETE)

        dao.getEntryWithTmdbId(1L).shouldBeNull()
    }

    @Test
    fun `should keep the row given it changed after it was read`() {
        val id = dao.upsert(droppedShow(tmdbId = 1L, pendingAction = PendingAction.DELETE))
        dao.upsert(droppedShow(tmdbId = 1L, pendingAction = PendingAction.UPLOAD))

        dao.deleteByIdWithPendingAction(id = id, action = PendingAction.DELETE)

        dao.getEntryWithTmdbId(1L).shouldNotBeNull().pendingAction shouldBe PendingAction.UPLOAD
    }

    @Test
    fun `should replace the synced rows with the provider list given rows with every pending action`() {
        dao.upsert(droppedShow(tmdbId = 1L, pendingAction = PendingAction.NOTHING))
        dao.upsert(droppedShow(tmdbId = 2L, pendingAction = PendingAction.UPLOAD))
        dao.upsert(droppedShow(tmdbId = 3L, pendingAction = PendingAction.DELETE))
        insertShow(tmdbId = 4L)

        dao.replaceEntriesWithNoPendingAction(
            listOf(
                droppedShow(tmdbId = 3L, droppedAt = Instant.fromEpochMilliseconds(5_000)),
                droppedShow(tmdbId = 4L, droppedAt = Instant.fromEpochMilliseconds(6_000)),
            ),
        )

        dao.getEntryWithTmdbId(1L).shouldBeNull()
        dao.getEntryWithTmdbId(2L).shouldNotBeNull().pendingAction shouldBe PendingAction.UPLOAD
        dao.getEntryWithTmdbId(3L).shouldNotBeNull().pendingAction shouldBe PendingAction.DELETE
        dao.getEntryWithTmdbId(4L).shouldNotBeNull().let {
            it.pendingAction shouldBe PendingAction.NOTHING
            it.droppedAt shouldBe Instant.fromEpochMilliseconds(6_000)
        }
    }

    @Test
    fun `should skip a show with no local row given the provider list holds it`() {
        dao.replaceEntriesWithNoPendingAction(listOf(droppedShow(tmdbId = 99L)))

        dao.getEntryWithTmdbId(99L).shouldBeNull()
        dao.countPendingActions() shouldBe 0L
    }

    @Test
    fun `should remove every synced row given the provider list is empty`() {
        dao.upsert(droppedShow(tmdbId = 1L, pendingAction = PendingAction.NOTHING))
        dao.upsert(droppedShow(tmdbId = 2L, pendingAction = PendingAction.NOTHING))

        dao.replaceEntriesWithNoPendingAction(emptyList())

        dao.getEntryWithTmdbId(1L).shouldBeNull()
        dao.getEntryWithTmdbId(2L).shouldBeNull()
    }

    private fun droppedShow(
        tmdbId: Long,
        pendingAction: PendingAction = PendingAction.NOTHING,
        droppedAt: Instant = Instant.fromEpochMilliseconds(1_000),
    ): DroppedShowEntry = DroppedShowEntry(
        showId = tmdbId,
        droppedAt = droppedAt,
        pendingAction = pendingAction,
    )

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
}
