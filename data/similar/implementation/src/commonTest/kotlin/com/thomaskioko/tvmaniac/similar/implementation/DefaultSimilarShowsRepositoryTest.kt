package com.thomaskioko.tvmaniac.similar.implementation

import app.cash.turbine.test
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.database.test.BaseDatabaseTest
import com.thomaskioko.tvmaniac.db.DatabaseTransactionRunner
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.requestmanager.testing.FakeRequestManagerRepository
import com.thomaskioko.tvmaniac.shows.testing.FakeTvShowsDao
import com.thomaskioko.tvmaniac.tmdb.testing.FakeTmdbShowDetailsNetworkDataSource
import com.thomaskioko.tvmaniac.trakt.api.model.ShowIds
import com.thomaskioko.tvmaniac.trakt.api.model.TraktShowResponse
import com.thomaskioko.tvmaniac.util.testing.FakeDateTimeProvider
import com.thomaskioko.tvmaniac.util.testing.FakeFormatterUtil
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test

internal class DefaultSimilarShowsRepositoryTest : BaseDatabaseTest() {

    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = AppCoroutineDispatchers(
        main = testDispatcher,
        io = testDispatcher,
        computation = testDispatcher,
        databaseWrite = testDispatcher,
        databaseRead = testDispatcher,
    )
    private val tvShowsDao = FakeTvShowsDao()
    private val traktDataSource = FakeTraktShowsRemoteDataSource()
    private val similarShowsDao = DefaultSimilarShowsDao(
        database = database,
        showIdResolver = showIdResolver,
        dispatchers = dispatchers,
    )
    private val repository = DefaultSimilarShowsRepository(
        store = SimilarShowStore(
            traktRemoteDataSource = traktDataSource,
            tmdbDataSource = FakeTmdbShowDetailsNetworkDataSource(),
            tvShowsDao = tvShowsDao,
            similarShowsDao = similarShowsDao,
            requestManagerRepository = FakeRequestManagerRepository(initialRequestValid = false),
            formatterUtil = FakeFormatterUtil(),
            dateTimeProvider = FakeDateTimeProvider(),
            databaseTransactionRunner = ImmediateTransactionRunner,
            dispatchers = dispatchers,
        ),
        dao = similarShowsDao,
    )

    @AfterTest
    fun tearDown() {
        closeDb()
    }

    @Test
    fun `should show the saved similar shows given the show has different Trakt and TMDB ids`() = runTest(testDispatcher) {
        insertOpenShow()
        insertShow(tmdbId = SIMILAR_TMDB_ID, name = SIMILAR_NAME)
        traktDataSource.setRelatedShows(traktId = OPEN_TRAKT_ID, shows = listOf(similarShow))

        repository.fetchSimilarShows(showId = OPEN_TMDB_ID, forceRefresh = true)

        repository.observeSimilarShows(OPEN_TMDB_ID).test {
            awaitItem().map { it.name } shouldBe listOf(SIMILAR_NAME)
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should show the similar shows given the show is saved after the screen opens`() = runTest(testDispatcher) {
        insertShow(tmdbId = SIMILAR_TMDB_ID, name = SIMILAR_NAME)
        traktDataSource.setRelatedShows(traktId = OPEN_TRAKT_ID, shows = listOf(similarShow))

        repository.observeSimilarShows(OPEN_TMDB_ID).test {
            awaitItem().shouldBeEmpty()

            insertOpenShow()
            repository.fetchSimilarShows(showId = OPEN_TMDB_ID, forceRefresh = true)
            testScheduler.advanceUntilIdle()

            expectMostRecentItem().map { it.name } shouldBe listOf(SIMILAR_NAME)
        }
    }

    @Test
    fun `should not show the similar shows of another show given the show has no Trakt id`() = runTest(testDispatcher) {
        insertShow(tmdbId = OPEN_TMDB_ID, name = "Open Show")
        insertShow(tmdbId = OTHER_TMDB_ID, name = "Other Show")
        insertTraktId(traktId = OPEN_TMDB_ID, tmdbId = OTHER_TMDB_ID)
        insertShow(tmdbId = SIMILAR_TMDB_ID, name = SIMILAR_NAME)
        traktDataSource.setRelatedShows(traktId = OPEN_TMDB_ID, shows = listOf(similarShow))

        repository.fetchSimilarShows(showId = OPEN_TMDB_ID, forceRefresh = true)

        repository.observeSimilarShows(OPEN_TMDB_ID).test {
            awaitItem().shouldBeEmpty()
            cancelAndConsumeRemainingEvents()
        }
        repository.observeSimilarShows(OTHER_TMDB_ID).test {
            awaitItem().shouldBeEmpty()
            cancelAndConsumeRemainingEvents()
        }
    }

    private val similarShow = TraktShowResponse(
        title = SIMILAR_NAME,
        ids = ShowIds(trakt = SIMILAR_TRAKT_ID, tmdb = SIMILAR_TMDB_ID),
        overview = "Overview",
    )

    private fun insertOpenShow() {
        insertShow(tmdbId = OPEN_TMDB_ID, name = "Open Show")
        insertTraktId(traktId = OPEN_TRAKT_ID, tmdbId = OPEN_TMDB_ID)
    }

    private fun insertTraktId(traktId: Long, tmdbId: Long) {
        showIdForTraktId(traktId = traktId, tmdbId = tmdbId)
        tvShowsDao.setTraktIdForTmdbId(tmdbId = tmdbId, traktId = traktId)
    }

    private fun insertShow(tmdbId: Long, name: String) {
        database.tvShowQueries.upsert(
            tmdb_id = Id(tmdbId),
            name = name,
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
    }

    private companion object {
        private const val OPEN_TMDB_ID = 1396L
        private const val OPEN_TRAKT_ID = 1388L
        private const val OTHER_TMDB_ID = 900L
        private const val SIMILAR_TMDB_ID = 60059L
        private const val SIMILAR_TRAKT_ID = 59660L
        private const val SIMILAR_NAME = "Better Call Saul"
    }
}

private object ImmediateTransactionRunner : DatabaseTransactionRunner {
    override fun <T> invoke(block: () -> T): T = block()
}
