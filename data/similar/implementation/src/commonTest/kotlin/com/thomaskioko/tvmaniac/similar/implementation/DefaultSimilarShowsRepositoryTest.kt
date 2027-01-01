package com.thomaskioko.tvmaniac.similar.implementation

import app.cash.turbine.test
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.database.test.BaseDatabaseTest
import com.thomaskioko.tvmaniac.db.DatabaseTransactionRunner
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.requestmanager.testing.FakeRequestManagerRepository
import com.thomaskioko.tvmaniac.shows.api.ShowToPersist
import com.thomaskioko.tvmaniac.shows.testing.FakeTvShowsDao
import com.thomaskioko.tvmaniac.tmdb.testing.FakeTmdbShowDetailsNetworkDataSource
import com.thomaskioko.tvmaniac.trakt.api.model.ShowIds
import com.thomaskioko.tvmaniac.trakt.api.model.TraktSearchResult
import com.thomaskioko.tvmaniac.trakt.api.model.TraktShowResponse
import com.thomaskioko.tvmaniac.trakt.testing.FakeTraktShowsRemoteDataSource
import com.thomaskioko.tvmaniac.util.testing.FakeDateTimeProvider
import com.thomaskioko.tvmaniac.util.testing.FakeFormatterUtil
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.mobilenativefoundation.store.store5.impl.extensions.get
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
    private val requestManagerRepository = FakeRequestManagerRepository(initialRequestValid = false)
    private val store = createStore()
    private val repository = DefaultSimilarShowsRepository(store = store, dao = similarShowsDao)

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
    fun `should show the similar shows given the Trakt id of the show is not saved`() = runTest(testDispatcher) {
        insertShow(tmdbId = OPEN_TMDB_ID, name = OPEN_NAME)
        insertShow(tmdbId = SIMILAR_TMDB_ID, name = SIMILAR_NAME)
        showIdForTraktId(traktId = OPEN_TRAKT_ID, tmdbId = OPEN_TMDB_ID)
        traktDataSource.setSearchResults(tmdbId = OPEN_TMDB_ID, results = listOf(searchResult(tmdbId = OPEN_TMDB_ID)))
        traktDataSource.setRelatedShows(traktId = OPEN_TRAKT_ID, shows = listOf(similarShow))

        repository.fetchSimilarShows(showId = OPEN_TMDB_ID, forceRefresh = true)

        tvShowsDao.getTraktIdByTmdbId(OPEN_TMDB_ID) shouldBe OPEN_TRAKT_ID
        similarShowNames(OPEN_TMDB_ID) shouldBe listOf(SIMILAR_NAME)
    }

    @Test
    fun `should show no similar shows given Trakt does not have the show`() = runTest(testDispatcher) {
        insertShow(tmdbId = OPEN_TMDB_ID, name = OPEN_NAME)
        traktDataSource.setSearchResults(tmdbId = OPEN_TMDB_ID, results = emptyList())

        repository.fetchSimilarShows(showId = OPEN_TMDB_ID, forceRefresh = true)

        similarShowNames(OPEN_TMDB_ID).shouldBeEmpty()
    }

    @Test
    fun `should not save the Trakt id given Trakt finds a different show`() = runTest(testDispatcher) {
        insertShow(tmdbId = OPEN_TMDB_ID, name = OPEN_NAME)
        traktDataSource.setSearchResults(tmdbId = OPEN_TMDB_ID, results = listOf(searchResult(tmdbId = OTHER_TMDB_ID)))

        repository.fetchSimilarShows(showId = OPEN_TMDB_ID, forceRefresh = true)

        tvShowsDao.getTraktIdByTmdbId(OPEN_TMDB_ID).shouldBeNull()
    }

    @Test
    fun `should not save similar shows given another show has the Trakt id`() = runTest(testDispatcher) {
        insertShow(tmdbId = OPEN_TMDB_ID, name = OPEN_NAME)
        insertShow(tmdbId = OTHER_TMDB_ID, name = "Other Show")
        insertTraktId(traktId = OPEN_TRAKT_ID, tmdbId = OTHER_TMDB_ID)
        insertShow(tmdbId = SIMILAR_TMDB_ID, name = SIMILAR_NAME)
        traktDataSource.setSearchResults(tmdbId = OPEN_TMDB_ID, results = listOf(searchResult(tmdbId = OPEN_TMDB_ID)))
        traktDataSource.setRelatedShows(traktId = OPEN_TRAKT_ID, shows = listOf(similarShow))

        repository.fetchSimilarShows(showId = OPEN_TMDB_ID, forceRefresh = true)

        database.similarShowsQueries.delete(Id(OPEN_TMDB_ID)).value shouldBe 0L
        similarShowNames(OPEN_TMDB_ID).shouldBeEmpty()
        similarShowNames(OTHER_TMDB_ID).shouldBeEmpty()
    }

    @Test
    fun `should use the saved similar shows given the show is opened again`() = runTest(testDispatcher) {
        insertOpenShow()
        insertShow(tmdbId = SIMILAR_TMDB_ID, name = SIMILAR_NAME)
        traktDataSource.setRelatedShows(traktId = OPEN_TRAKT_ID, shows = listOf(similarShow))
        repository.fetchSimilarShows(showId = OPEN_TMDB_ID, forceRefresh = true)
        requestManagerRepository.requestExpired = false
        insertShow(tmdbId = OTHER_TMDB_ID, name = "Other Show")
        traktDataSource.setRelatedShows(traktId = OPEN_TRAKT_ID, shows = listOf(otherShow))

        val savedShows = createStore().get(SimilarParams(showId = OPEN_TMDB_ID))

        savedShows.map { it.name } shouldBe listOf(SIMILAR_NAME)
    }

    @Test
    fun `should keep the similar shows of another show given a show with no Trakt id is cleared`() = runTest(testDispatcher) {
        insertShow(tmdbId = OPEN_TMDB_ID, name = OPEN_NAME)
        insertShow(tmdbId = OTHER_TMDB_ID, name = "Other Show")
        insertTraktId(traktId = OPEN_TMDB_ID, tmdbId = OTHER_TMDB_ID)
        insertShow(tmdbId = SIMILAR_TMDB_ID, name = SIMILAR_NAME)
        traktDataSource.setRelatedShows(traktId = OPEN_TMDB_ID, shows = listOf(similarShow))
        repository.fetchSimilarShows(showId = OTHER_TMDB_ID, forceRefresh = true)

        store.clear(SimilarParams(showId = OPEN_TMDB_ID))

        similarShowNames(OTHER_TMDB_ID) shouldBe listOf(SIMILAR_NAME)
    }

    private fun createStore() = SimilarShowStore(
        traktRemoteDataSource = traktDataSource,
        tmdbDataSource = FakeTmdbShowDetailsNetworkDataSource(),
        tvShowsDao = tvShowsDao,
        similarShowsDao = similarShowsDao,
        requestManagerRepository = requestManagerRepository,
        formatterUtil = FakeFormatterUtil(),
        dateTimeProvider = FakeDateTimeProvider(),
        databaseTransactionRunner = ImmediateTransactionRunner,
        dispatchers = dispatchers,
    )

    private suspend fun similarShowNames(tmdbId: Long): List<String> =
        repository.observeSimilarShows(tmdbId).first().map { it.name }

    private fun searchResult(tmdbId: Long) = TraktSearchResult(
        type = "show",
        show = TraktShowResponse(title = OPEN_NAME, ids = ShowIds(trakt = OPEN_TRAKT_ID, tmdb = tmdbId)),
    )

    private val similarShow = TraktShowResponse(
        title = SIMILAR_NAME,
        ids = ShowIds(trakt = SIMILAR_TRAKT_ID, tmdb = SIMILAR_TMDB_ID),
        overview = "Overview",
    )

    private val otherShow = TraktShowResponse(
        title = "Other Show",
        ids = ShowIds(trakt = OTHER_TRAKT_ID, tmdb = OTHER_TMDB_ID),
    )

    private fun insertOpenShow() {
        insertShow(tmdbId = OPEN_TMDB_ID, name = OPEN_NAME)
        insertTraktId(traktId = OPEN_TRAKT_ID, tmdbId = OPEN_TMDB_ID)
    }

    private fun insertTraktId(traktId: Long, tmdbId: Long) {
        showIdForTraktId(traktId = traktId, tmdbId = tmdbId)
        tvShowsDao.upsert(showToSave(traktId = traktId, tmdbId = tmdbId))
    }

    private fun showToSave(traktId: Long?, tmdbId: Long) = ShowToPersist(
        showId = traktId?.let { Id(it) },
        tmdbId = Id(tmdbId),
        name = "",
        overview = "",
        ratings = 0.0,
        voteCount = 0L,
    )

    private fun insertShow(tmdbId: Long, name: String) {
        tvShowsDao.upsert(showToSave(traktId = null, tmdbId = tmdbId))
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
        private const val OPEN_NAME = "Breaking Bad"
        private const val OPEN_TMDB_ID = 1396L
        private const val OPEN_TRAKT_ID = 1388L
        private const val OTHER_TMDB_ID = 900L
        private const val OTHER_TRAKT_ID = 901L
        private const val SIMILAR_TMDB_ID = 60059L
        private const val SIMILAR_TRAKT_ID = 59660L
        private const val SIMILAR_NAME = "Better Call Saul"
    }
}

private object ImmediateTransactionRunner : DatabaseTransactionRunner {
    override fun <T> invoke(block: () -> T): T = block()
}
