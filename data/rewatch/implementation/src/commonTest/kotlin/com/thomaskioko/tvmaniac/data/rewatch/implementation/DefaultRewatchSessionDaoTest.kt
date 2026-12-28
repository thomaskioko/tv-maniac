package com.thomaskioko.tvmaniac.data.rewatch.implementation

import app.cash.turbine.test
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.data.rewatch.api.RewatchRestore
import com.thomaskioko.tvmaniac.data.rewatch.api.RewatchSessionDao
import com.thomaskioko.tvmaniac.database.test.BaseDatabaseTest
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.TmdbId
import com.thomaskioko.tvmaniac.util.testing.FakeDateTimeProvider
import io.kotest.matchers.collections.shouldBeEmpty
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

@OptIn(ExperimentalCoroutinesApi::class)
internal class DefaultRewatchSessionDaoTest : BaseDatabaseTest() {

    private val testDispatcher = UnconfinedTestDispatcher()
    private val coroutineDispatchers = AppCoroutineDispatchers(
        main = testDispatcher,
        io = testDispatcher,
        computation = testDispatcher,
        databaseWrite = testDispatcher,
        databaseRead = testDispatcher,
    )

    private val dateTimeProvider = FakeDateTimeProvider()
    private lateinit var dao: RewatchSessionDao
    private var showId: Long = 0

    @BeforeTest
    fun setup() {
        dao = DefaultRewatchSessionDao(database, coroutineDispatchers, dateTimeProvider)
        showId = addShow(tmdbId = TMDB_ID)
        addSeason(seasonId = SEASON_ID, showId = showId)
        addEpisode(episodeId = EPISODE_ID, seasonId = SEASON_ID, showId = showId)
    }

    @AfterTest
    fun tearDown() {
        closeDb()
    }

    @Test
    fun `should return a generated id given a session is opened`() = runTest {
        val sessionId = dao.openSession(showId = showId, startedAt = STARTED_AT)

        sessionId shouldBe 1L
    }

    @Test
    fun `should return the open session given a session is started a second time`() = runTest {
        val firstSessionId = dao.openSession(showId = showId, startedAt = STARTED_AT)
        val secondSessionId = dao.openSession(showId = showId, startedAt = REWATCHED_AT)

        secondSessionId shouldBe firstSessionId
        dao.openSessionForShow(showId)?.id shouldBe firstSessionId
        dao.observeSessionsForShow(showId).first().map { it.startedAt } shouldBe listOf(STARTED_AT)
    }

    @Test
    fun `should open a new session given the last one is closed`() = runTest {
        val firstSessionId = dao.openSession(showId = showId, startedAt = STARTED_AT)
        dao.closeSession(sessionId = firstSessionId, closedAt = CLOSED_AT)

        dao.openSession(showId = showId, startedAt = REWATCHED_AT) shouldBe 2L
    }

    @Test
    fun `should open a session given only another show has one open`() = runTest {
        dao.openSession(showId = addShow(tmdbId = OTHER_TMDB_ID), startedAt = STARTED_AT)

        dao.openSession(showId = showId, startedAt = STARTED_AT) shouldBe 2L
    }

    @Test
    fun `should emit an empty list given no session exists for a show`() = runTest {
        dao.observeSessionsForShow(showId).test {
            awaitItem().shouldBeEmpty()
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should emit the open session given sessions for a show are observed`() = runTest {
        val sessionId = dao.openSession(showId = showId, startedAt = STARTED_AT)

        dao.observeSessionsForShow(showId).test {
            val sessions = awaitItem()
            sessions.size shouldBe 1
            sessions.first().id shouldBe sessionId
            sessions.first().showId shouldBe showId
            sessions.first().startedAt shouldBe STARTED_AT
            sessions.first().closedAt shouldBe null
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should set closed at given a session is closed`() = runTest {
        val sessionId = dao.openSession(showId = showId, startedAt = STARTED_AT)

        dao.closeSession(sessionId = sessionId, closedAt = CLOSED_AT)

        dao.observeSessionsForShow(showId).test {
            awaitItem().first().closedAt shouldBe CLOSED_AT
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should clear the plays of a season given the season is removed from watched`() = runTest {
        val sessionId = dao.openSession(showId = showId, startedAt = STARTED_AT)
        dao.addEpisodeToSession(sessionId = sessionId, episodeId = EPISODE_ID, watchedAt = REWATCHED_AT)

        dao.removeSeasonRewatches(showId = showId, seasonNumber = 1L)

        dao.observeEpisodeRewatches(EPISODE_ID).first() shouldBe 0L
    }

    @Test
    fun `should keep the plays of other seasons given one season is removed from watched`() = runTest {
        val sessionId = dao.openSession(showId = showId, startedAt = STARTED_AT)
        dao.addEpisodeToSession(sessionId = sessionId, episodeId = EPISODE_ID, watchedAt = REWATCHED_AT)

        dao.removeSeasonRewatches(showId = showId, seasonNumber = 2L)

        dao.observeEpisodeRewatches(EPISODE_ID).first() shouldBe 1L
    }

    @Test
    fun `should report zero totals given no episode was watched again`() = runTest {
        val totals = dao.observeRewatchTotals().first()

        totals.viewings shouldBe 0L
        totals.minutes shouldBe 0L
    }

    @Test
    fun `should add the episode runtime for each viewing given episodes were watched again`() = runTest {
        val sessionId = dao.openSession(showId = showId, startedAt = STARTED_AT)
        dao.addEpisodeToSession(sessionId = sessionId, episodeId = EPISODE_ID, watchedAt = REWATCHED_AT)
        dao.addEpisodeToSession(sessionId = sessionId, episodeId = EPISODE_ID, watchedAt = SECOND_REWATCHED_AT)

        val totals = dao.observeRewatchTotals().first()

        totals.viewings shouldBe 2L
        totals.minutes shouldBe 80L
    }

    @Test
    fun `should return no rewatches given no rewatch session exists for an episode`() = runTest {
        dao.observeEpisodeRewatches(EPISODE_ID).first() shouldBe 0L
    }

    @Test
    fun `should count the session row given an episode was watched again`() = runTest {
        val sessionId = dao.openSession(showId = showId, startedAt = STARTED_AT)

        dao.addEpisodeToSession(sessionId = sessionId, episodeId = EPISODE_ID, watchedAt = REWATCHED_AT)

        dao.observeEpisodeRewatches(EPISODE_ID).first() shouldBe 1L
    }

    @Test
    fun `should count every session row given an episode was watched again more than once`() = runTest {
        val firstSessionId = dao.openSession(showId = showId, startedAt = STARTED_AT)
        dao.addEpisodeToSession(sessionId = firstSessionId, episodeId = EPISODE_ID, watchedAt = REWATCHED_AT)
        dao.closeSession(sessionId = firstSessionId, closedAt = REWATCHED_AT)
        val secondSessionId = dao.openSession(showId = showId, startedAt = REWATCHED_AT)
        dao.addEpisodeToSession(sessionId = secondSessionId, episodeId = EPISODE_ID, watchedAt = SECOND_REWATCHED_AT)

        dao.observeEpisodeRewatches(EPISODE_ID).first() shouldBe 2L
    }

    @Test
    fun `should return the row id given an episode is added to a session`() = runTest {
        val sessionId = dao.openSession(showId = showId, startedAt = STARTED_AT)

        val rowId = dao.addEpisodeToSession(sessionId = sessionId, episodeId = EPISODE_ID, watchedAt = REWATCHED_AT)

        rowId shouldBe 1L
    }

    @Test
    fun `should include an episode in unsentEpisodes given it was never synced`() = runTest {
        val sessionId = dao.openSession(showId = showId, startedAt = STARTED_AT)
        dao.addEpisodeToSession(sessionId = sessionId, episodeId = EPISODE_ID, watchedAt = REWATCHED_AT)

        val unsent = dao.unsentEpisodes()

        unsent.size shouldBe 1
        unsent.first().sessionId shouldBe sessionId
        unsent.first().showId shouldBe showId
        unsent.first().seasonNumber shouldBe 1L
        unsent.first().episodeNumber shouldBe 1L
        unsent.first().watchedAt shouldBe REWATCHED_AT
    }

    @Test
    fun `should exclude an episode from unsentEpisodes given it was marked synced`() = runTest {
        val sessionId = dao.openSession(showId = showId, startedAt = STARTED_AT)
        val rowId = dao.addEpisodeToSession(sessionId = sessionId, episodeId = EPISODE_ID, watchedAt = REWATCHED_AT)

        dao.markEpisodeSynced(rowId = rowId, syncedAt = REWATCHED_AT)

        dao.unsentEpisodes().shouldBeEmpty()
    }

    @Test
    fun `should count an episode given it was never synced`() = runTest {
        val sessionId = dao.openSession(showId = showId, startedAt = STARTED_AT)
        dao.addEpisodeToSession(sessionId = sessionId, episodeId = EPISODE_ID, watchedAt = REWATCHED_AT)

        dao.countUnsentEpisodes() shouldBe 1L
    }

    @Test
    fun `should not count an episode given it was marked synced`() = runTest {
        val sessionId = dao.openSession(showId = showId, startedAt = STARTED_AT)
        val rowId = dao.addEpisodeToSession(sessionId = sessionId, episodeId = EPISODE_ID, watchedAt = REWATCHED_AT)

        dao.markEpisodeSynced(rowId = rowId, syncedAt = REWATCHED_AT)

        dao.countUnsentEpisodes() shouldBe 0L
    }

    @Test
    fun `should return null given no open session exists for a show`() = runTest {
        dao.openSessionForShow(showId).shouldBeNull()
    }

    @Test
    fun `should return the open session given one exists for a show`() = runTest {
        val sessionId = dao.openSession(showId = showId, startedAt = STARTED_AT)

        val openSession = dao.openSessionForShow(showId)

        openSession.shouldNotBeNull()
        openSession.id shouldBe sessionId
        openSession.closedAt.shouldBeNull()
    }

    @Test
    fun `should return null given the only session for a show is closed`() = runTest {
        val sessionId = dao.openSession(showId = showId, startedAt = STARTED_AT)
        dao.closeSession(sessionId = sessionId, closedAt = CLOSED_AT)

        dao.openSessionForShow(showId).shouldBeNull()
    }

    @Test
    fun `should return the most recently started open session given multiple are open`() = runTest {
        database.rewatchQueries.openSession(showId = Id(showId), startedAt = STARTED_AT)
        database.rewatchQueries.openSession(showId = Id(showId), startedAt = REWATCHED_AT)
        val secondSessionId = database.rewatchQueries.lastInsertRowId().executeAsOne()

        dao.openSessionForShow(showId)?.id shouldBe secondSessionId
    }

    @Test
    fun `should return null given no session exists with the given id`() = runTest {
        dao.sessionById(999L).shouldBeNull()
    }

    @Test
    fun `should return the session given one exists with the given id`() = runTest {
        val sessionId = dao.openSession(showId = showId, startedAt = STARTED_AT)

        dao.sessionById(sessionId)?.id shouldBe sessionId
    }

    @Test
    fun `should return a null provider session id given none was set`() = runTest {
        val sessionId = dao.openSession(showId = showId, startedAt = STARTED_AT)

        dao.sessionById(sessionId)?.providerSessionId.shouldBeNull()
    }

    @Test
    fun `should persist the provider session id given it is set`() = runTest {
        val sessionId = dao.openSession(showId = showId, startedAt = STARTED_AT)

        dao.setProviderSessionId(sessionId = sessionId, providerSessionId = PROVIDER_SESSION_ID)

        dao.sessionById(sessionId)?.providerSessionId shouldBe PROVIDER_SESSION_ID
    }

    @Test
    fun `should carry the provider session id given the open session for a show is fetched`() = runTest {
        val sessionId = dao.openSession(showId = showId, startedAt = STARTED_AT)
        dao.setProviderSessionId(sessionId = sessionId, providerSessionId = PROVIDER_SESSION_ID)

        dao.openSessionForShow(showId)?.providerSessionId shouldBe PROVIDER_SESSION_ID
    }

    @Test
    fun `should return no sessions and a play count of one given all data is cleared`() = runTest {
        val sessionId = dao.openSession(showId = showId, startedAt = STARTED_AT)
        dao.addEpisodeToSession(sessionId = sessionId, episodeId = EPISODE_ID, watchedAt = REWATCHED_AT)

        dao.clearAll()

        dao.observeSessionsForShow(showId).test {
            awaitItem().shouldBeEmpty()
            cancelAndConsumeRemainingEvents()
        }
        dao.observeEpisodeRewatches(EPISODE_ID).first() shouldBe 0L
    }

    @Test
    fun `should restore no viewings to an episode stored later given all data is cleared`() = runTest {
        val sessionId = dao.openSession(showId = showId, startedAt = STARTED_AT)
        dao.replaceRestores(
            showId = showId,
            restores = listOf(
                RewatchRestore(sessionId = sessionId, seasonNumber = 1L, episodeNumber = 2L, watchedAt = REWATCHED_AT, ordinal = 1L),
            ),
        )

        dao.clearAll()
        addEpisode(episodeId = LATE_EPISODE_ID, seasonId = SEASON_ID, showId = showId, episodeNumber = 2L)

        dao.observeEpisodeRewatches(LATE_EPISODE_ID).first() shouldBe 0L
    }

    @Test
    fun `should clear the viewings of a show the account omits given the account reports 250001 shows`() = runTest {
        val omittedShowSessionId = dao.openSession(showId = showId, startedAt = STARTED_AT)
        dao.replaceRestores(
            showId = showId,
            restores = listOf(
                RewatchRestore(sessionId = omittedShowSessionId, seasonNumber = 1L, episodeNumber = 2L, watchedAt = REWATCHED_AT, ordinal = 1L),
            ),
        )
        val reportedShowId = addShow(tmdbId = OTHER_TMDB_ID)
        addSeason(seasonId = OTHER_SEASON_ID, showId = reportedShowId)
        val reportedShowSessionId = dao.openSession(showId = reportedShowId, startedAt = STARTED_AT)
        dao.replaceRestores(
            showId = reportedShowId,
            restores = listOf(
                RewatchRestore(sessionId = reportedShowSessionId, seasonNumber = 1L, episodeNumber = 2L, watchedAt = REWATCHED_AT, ordinal = 1L),
            ),
        )
        val reportedShowIds = listOf(reportedShowId) + (1L..250_000L).map { it + UNSTORED_SHOW_ID_OFFSET }

        dao.clearRestoresExcept(showIds = reportedShowIds)
        addEpisode(episodeId = LATE_EPISODE_ID, seasonId = SEASON_ID, showId = showId, episodeNumber = 2L)
        addEpisode(episodeId = OTHER_LATE_EPISODE_ID, seasonId = OTHER_SEASON_ID, showId = reportedShowId, episodeNumber = 2L)

        dao.observeEpisodeRewatches(LATE_EPISODE_ID).first() shouldBe 0L
        dao.observeEpisodeRewatches(OTHER_LATE_EPISODE_ID).first() shouldBe 1L
    }

    private fun addShow(tmdbId: Long): Long {
        database.tvShowQueries.upsert(
            tmdb_id = Id<TmdbId>(tmdbId),
            name = "Test Show $tmdbId",
            overview = "Overview",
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
        return database.tvShowQueries.getShowIdByTmdbId(Id(tmdbId)).executeAsOne().id
    }

    private fun addSeason(seasonId: Long, showId: Long) {
        database.seasonsQueries.upsert(
            id = Id(seasonId),
            show_id = Id(showId),
            season_number = 1L,
            episode_count = 10L,
            title = "Season $seasonId",
            overview = "Overview",
            image_url = null,
        )
    }

    private fun addEpisode(
        episodeId: Long,
        seasonId: Long,
        showId: Long,
        episodeNumber: Long = 1L,
        firstAired: Long? = null,
    ) {
        database.episodesQueries.upsert(
            id = Id(episodeId),
            season_id = Id(seasonId),
            show_id = Id(showId),
            title = "Episode $episodeId",
            overview = "Overview",
            runtime = 40L,
            vote_count = 10L,
            ratings = 8.0,
            episode_number = episodeNumber,
            image_url = null,
            first_aired = firstAired,
        )
    }

    @Test
    fun `should emit an empty status given the show has no sessions`() = runTest {
        dao.observeRewatchStatus(showId).test {
            val status = awaitItem()

            status.finishedCount shouldBe 0
            status.openSession.shouldBeNull()
        }
    }

    @Test
    fun `should emit the open session given one is under way`() = runTest {
        val sessionId = dao.openSession(showId = showId, startedAt = STARTED_AT)
        dao.addEpisodeToSession(sessionId = sessionId, episodeId = EPISODE_ID, watchedAt = REWATCHED_AT)

        dao.observeRewatchStatus(showId).test {
            val status = awaitItem()

            status.openSession.shouldNotBeNull().id shouldBe sessionId
            status.openSession.shouldNotBeNull().watchedEpisodes shouldBe 1
            status.finishedCount shouldBe 0
        }
    }

    @Test
    fun `should count an episode that airs while the status is open given the database changes`() = runTest {
        dateTimeProvider.setCurrentTimeMillis(STARTED_AT)
        addEpisode(episodeId = 777L, seasonId = SEASON_ID, showId = showId, episodeNumber = 7L, firstAired = REWATCHED_AT)
        dao.openSession(showId = showId, startedAt = STARTED_AT)

        dao.observeRewatchStatus(showId).test {
            val airedBefore = awaitItem().openSession.shouldNotBeNull().airedEpisodes

            dateTimeProvider.setCurrentTimeMillis(REWATCHED_AT)
            addShow(tmdbId = OTHER_TMDB_ID)

            awaitItem().openSession.shouldNotBeNull().airedEpisodes shouldBe airedBefore + 1
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should emit the finished count given a session was closed`() = runTest {
        val sessionId = dao.openSession(showId = showId, startedAt = STARTED_AT)
        dao.closeSession(sessionId = sessionId, closedAt = CLOSED_AT)

        dao.observeRewatchStatus(showId).test {
            val status = awaitItem()

            status.finishedCount shouldBe 1
            status.openSession.shouldBeNull()
        }
    }

    private companion object {
        private const val TMDB_ID = 555L
        private const val OTHER_TMDB_ID = 556L
        private const val SEASON_ID = 100L
        private const val OTHER_SEASON_ID = 101L
        private const val EPISODE_ID = 200L
        private const val LATE_EPISODE_ID = 299L
        private const val OTHER_LATE_EPISODE_ID = 298L
        private const val UNSTORED_SHOW_ID_OFFSET = 10_000L
        private const val STARTED_AT = 1_700_000_000_000L
        private const val REWATCHED_AT = 1_750_000_000_000L
        private const val SECOND_REWATCHED_AT = 1_800_000_000_000L
        private const val CLOSED_AT = 1_760_000_000_000L
        private const val PROVIDER_SESSION_ID = 7482L
    }
}
