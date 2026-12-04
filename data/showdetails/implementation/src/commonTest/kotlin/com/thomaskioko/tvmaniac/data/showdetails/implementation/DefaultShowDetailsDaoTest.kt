package com.thomaskioko.tvmaniac.data.showdetails.implementation

import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.database.test.BaseDatabaseTest
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.ShowId
import com.thomaskioko.tvmaniac.db.TmdbId
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

@OptIn(ExperimentalCoroutinesApi::class)
internal class DefaultShowDetailsDaoTest : BaseDatabaseTest() {

    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = AppCoroutineDispatchers(
        main = testDispatcher,
        io = testDispatcher,
        computation = testDispatcher,
        databaseWrite = testDispatcher,
        databaseRead = testDispatcher,
    )

    private lateinit var showDetailsDao: DefaultShowDetailsDao
    private var showId: Id<ShowId> = Id(0L)

    @BeforeTest
    fun setUp() {
        showDetailsDao = DefaultShowDetailsDao(database = database, dispatchers = dispatchers)
        database.tvShowQueries.upsert(
            tmdb_id = Id<TmdbId>(TMDB_ID),
            name = "Test Show",
            overview = "",
            language = null,
            year = null,
            ratings = 0.0,
            vote_count = 0L,
            genres = null,
            status = null,
            episode_numbers = null,
            season_numbers = null,
            poster_path = null,
            backdrop_path = null,
        )
        showId = showIdForTraktId(traktId = TRAKT_ID, tmdbId = TMDB_ID)
    }

    @AfterTest
    fun tearDown() {
        closeDb()
    }

    @Test
    fun `should mark the show as tracked given a watched episode and a continue watching row and no follow`() {
        insertWatchedEpisode(pendingAction = "NOTHING")
        insertContinueWatching()

        isTracked() shouldBe true
    }

    @Test
    fun `should mark the show as tracked given a watched episode and no follow and no dropped show`() {
        insertWatchedEpisode(pendingAction = "NOTHING")

        isTracked() shouldBe true
    }

    @Test
    fun `should mark the show as tracked given a continue watching row and no watched episode`() {
        insertContinueWatching()

        isTracked() shouldBe true
    }

    @Test
    fun `should mark the show as not tracked given a watched episode and a dropped show and no follow`() {
        insertWatchedEpisode(pendingAction = "NOTHING")
        insertContinueWatching()
        insertDroppedShow(pendingAction = "UPLOAD")

        isTracked() shouldBe false
    }

    @Test
    fun `should mark the show as tracked given a watched episode and a dropped show that waits for delete`() {
        insertWatchedEpisode(pendingAction = "NOTHING")
        insertDroppedShow(pendingAction = "DELETE")

        isTracked() shouldBe true
    }

    @Test
    fun `should mark the show as not tracked given only watched episodes that wait for delete`() {
        insertWatchedEpisode(pendingAction = "DELETE")

        isTracked() shouldBe false
    }

    @Test
    fun `should mark the show as tracked given a follow and a dropped show`() {
        insertFollowedShow(pendingAction = "NOTHING")
        insertDroppedShow(pendingAction = "UPLOAD")

        isTracked() shouldBe true
    }

    @Test
    fun `should mark the show as not tracked given a follow that waits for delete and no watch history`() {
        insertFollowedShow(pendingAction = "DELETE")

        isTracked() shouldBe false
    }

    @Test
    fun `should mark the show as not tracked given no follow and no watch history`() {
        isTracked() shouldBe false
    }

    private fun isTracked(): Boolean = showDetailsDao.getTvShow(TMDB_ID).in_library == 1L

    private fun insertWatchedEpisode(pendingAction: String) {
        database.watchedEpisodesQueries.upsert(
            show_id = showId,
            episode_id = null,
            season_number = 1L,
            episode_number = 1L,
            watched_at = 1_000L,
            pending_action = pendingAction,
        )
    }

    private fun insertContinueWatching() {
        database.continueWatchingQueries.upsertMembershipForLocalMark(
            showId = showId,
            tmdbId = Id<TmdbId>(TMDB_ID),
            watchedAt = 1_000L,
        )
    }

    private fun insertFollowedShow(pendingAction: String) {
        database.followedShowsQueries.upsert(
            showId = showId,
            tmdbId = Id<TmdbId>(TMDB_ID),
            followedAt = 1_000L,
            pendingAction = pendingAction,
        )
    }

    private fun insertDroppedShow(pendingAction: String) {
        database.droppedShowsQueries.upsert(showId = showId, droppedAt = 1_000L, pendingAction = pendingAction)
    }

    private companion object {
        private const val TMDB_ID = 42L
        private const val TRAKT_ID = 1001L
    }
}
