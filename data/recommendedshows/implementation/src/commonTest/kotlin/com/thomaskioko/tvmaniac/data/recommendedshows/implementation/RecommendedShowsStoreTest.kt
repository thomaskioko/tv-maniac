package com.thomaskioko.tvmaniac.data.recommendedshows.implementation

import app.cash.turbine.test
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.data.recommendedshows.api.RecommendedShowsParams
import com.thomaskioko.tvmaniac.database.test.BaseDatabaseTest
import com.thomaskioko.tvmaniac.db.DatabaseTransactionRunner
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.requestmanager.testing.FakeRequestManagerRepository
import com.thomaskioko.tvmaniac.shows.testing.FakeTvShowsDao
import com.thomaskioko.tvmaniac.tmdb.api.model.TmdbShowResponse
import com.thomaskioko.tvmaniac.tmdb.api.model.TmdbShowResult
import com.thomaskioko.tvmaniac.tmdb.testing.FakeTmdbShowDetailsNetworkDataSource
import com.thomaskioko.tvmaniac.util.testing.FakeDateTimeProvider
import com.thomaskioko.tvmaniac.util.testing.FakeFormatterUtil
import io.kotest.assertions.throwables.shouldThrowAny
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.mobilenativefoundation.store.store5.impl.extensions.fresh
import org.mobilenativefoundation.store.store5.impl.extensions.get
import kotlin.test.AfterTest
import kotlin.test.Test

internal class RecommendedShowsStoreTest : BaseDatabaseTest() {

    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = AppCoroutineDispatchers(
        main = testDispatcher,
        io = testDispatcher,
        computation = testDispatcher,
        databaseWrite = testDispatcher,
        databaseRead = testDispatcher,
    )
    private val tvShowsDao = FakeTvShowsDao()
    private val requestManager = FakeRequestManagerRepository(isRecordingRequests = true)
    private val tmdbSource = FakeTmdbShowDetailsNetworkDataSource()
    private val recommendedShowsDao = DefaultRecommendedShowsDao(
        database = database,
        showIdResolver = showIdResolver,
        dispatchers = dispatchers,
    )
    private val store = createStore()

    @AfterTest
    fun tearDown() {
        closeDb()
    }

    @Test
    fun `should show the recommended shows in the order of TMDB given the open show is not saved`() = runTest(testDispatcher) {
        insertShow(tmdbId = FIRST_TMDB_ID, name = "First")
        insertShow(tmdbId = SECOND_TMDB_ID, name = "Second")
        setRecommendedShows(SECOND_TMDB_ID, FIRST_TMDB_ID)

        store.fresh(openShow)

        savedNames() shouldBe listOf("Second", "First")
    }

    @Test
    fun `should leave out a show given it is a similar show of the open show`() = runTest(testDispatcher) {
        insertShow(tmdbId = OPEN_TMDB_ID, name = "Open")
        showIdForTraktId(traktId = OPEN_TRAKT_ID, tmdbId = OPEN_TMDB_ID)
        insertShow(tmdbId = FIRST_TMDB_ID, name = "First")
        insertShow(tmdbId = SECOND_TMDB_ID, name = "Second")
        setRecommendedShows(FIRST_TMDB_ID, SECOND_TMDB_ID)
        store.fresh(openShow)

        recommendedShowsDao.observeRecommendedShows(OPEN_TMDB_ID).test {
            awaitItem().map { it.name } shouldBe listOf("First", "Second")

            insertSimilarShow(parentTraktId = OPEN_TRAKT_ID, tmdbId = FIRST_TMDB_ID)

            awaitItem().map { it.name } shouldBe listOf("Second")
        }
    }

    @Test
    fun `should keep a show given it is a similar show of another show`() = runTest(testDispatcher) {
        insertShow(tmdbId = OTHER_TMDB_ID, name = "Other")
        showIdForTraktId(traktId = OPEN_TRAKT_ID, tmdbId = OTHER_TMDB_ID)
        insertShow(tmdbId = FIRST_TMDB_ID, name = "First")
        insertSimilarShow(parentTraktId = OPEN_TRAKT_ID, tmdbId = FIRST_TMDB_ID)
        setRecommendedShows(FIRST_TMDB_ID)

        store.fresh(openShow)

        savedNames() shouldBe listOf("First")
    }

    @Test
    fun `should remove a show given TMDB no longer recommends it`() = runTest(testDispatcher) {
        insertShow(tmdbId = FIRST_TMDB_ID, name = "First")
        insertShow(tmdbId = SECOND_TMDB_ID, name = "Second")
        setRecommendedShows(FIRST_TMDB_ID, SECOND_TMDB_ID)
        store.fresh(openShow)
        setRecommendedShows(SECOND_TMDB_ID)

        store.fresh(openShow)

        savedNames() shouldBe listOf("Second")
    }

    @Test
    fun `should use the saved shows given the show is opened again`() = runTest(testDispatcher) {
        insertShow(tmdbId = FIRST_TMDB_ID, name = "First")
        insertShow(tmdbId = SECOND_TMDB_ID, name = "Second")
        setRecommendedShows(FIRST_TMDB_ID)
        store.fresh(openShow)
        setRecommendedShows(SECOND_TMDB_ID)

        createStore().get(openShow).map { it.name } shouldBe listOf("First")
    }

    @Test
    fun `should download the shows again given a refresh is forced`() = runTest(testDispatcher) {
        insertShow(tmdbId = FIRST_TMDB_ID, name = "First")
        insertShow(tmdbId = SECOND_TMDB_ID, name = "Second")
        val repository = DefaultRecommendedShowsRepository(store = store, dao = recommendedShowsDao, dispatchers = dispatchers)
        setRecommendedShows(FIRST_TMDB_ID)
        repository.fetchRecommendedShows(id = OPEN_TMDB_ID, forceRefresh = false)
        setRecommendedShows(SECOND_TMDB_ID)

        repository.fetchRecommendedShows(id = OPEN_TMDB_ID, forceRefresh = false)
        savedNames() shouldBe listOf("First")

        repository.fetchRecommendedShows(id = OPEN_TMDB_ID, forceRefresh = true)
        savedNames() shouldBe listOf("Second")
    }

    @Test
    fun `should keep the saved shows given the download fails`() = runTest(testDispatcher) {
        insertShow(tmdbId = FIRST_TMDB_ID, name = "First")
        setRecommendedShows(FIRST_TMDB_ID)
        store.fresh(openShow)
        tmdbSource.setRecommendedShows(ApiResponse.Error.HttpError(code = 500, errorBody = null, errorMessage = "Server error"))

        shouldThrowAny { store.fresh(openShow) }

        savedNames() shouldBe listOf("First")
    }

    @Test
    fun `should show nothing given TMDB recommends nothing`() = runTest(testDispatcher) {
        setRecommendedShows()

        store.fresh(openShow)

        savedNames().shouldBeEmpty()
    }

    private val openShow = RecommendedShowsParams(page = 1L, showId = OPEN_TMDB_ID)

    private suspend fun savedNames(): List<String> =
        recommendedShowsDao.observeRecommendedShows(OPEN_TMDB_ID).first().map { it.name }

    private fun setRecommendedShows(vararg tmdbIds: Long) {
        tmdbSource.setRecommendedShows(
            ApiResponse.Success(
                TmdbShowResult(
                    page = 1,
                    totalPages = 1,
                    totalResults = tmdbIds.size,
                    results = ArrayList(tmdbIds.map { recommendedShow(tmdbId = it) }),
                ),
            ),
        )
    }

    private fun recommendedShow(tmdbId: Long) = TmdbShowResponse(
        id = tmdbId.toInt(),
        name = "Show $tmdbId",
        overview = "Overview",
        popularity = 9.0,
        voteAverage = 7.5,
        voteCount = 300,
        genreIds = arrayListOf(),
        originCountry = arrayListOf("US"),
    )

    private fun insertSimilarShow(parentTraktId: Long, tmdbId: Long) {
        database.similarShowsQueries.insertOrReplace(
            show_id = checkNotNull(showIdResolver.showIdForTmdbId(tmdbId)),
            tmdb_id = Id(tmdbId),
            trakt_id = Id(parentTraktId),
            page_order = 0L,
        )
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

    private fun createStore() = RecommendedShowsStore(
        tmdbDataSource = tmdbSource,
        tvShowsDao = tvShowsDao,
        recommendedShowsDao = recommendedShowsDao,
        requestManagerRepository = requestManager,
        formatterUtil = FakeFormatterUtil(),
        dateTimeProvider = FakeDateTimeProvider(),
        databaseTransactionRunner = ImmediateTransactionRunner,
        dispatchers = dispatchers,
    )

    private companion object {
        private const val OPEN_TMDB_ID = 1396L
        private const val OPEN_TRAKT_ID = 1388L
        private const val OTHER_TMDB_ID = 900L
        private const val FIRST_TMDB_ID = 60059L
        private const val SECOND_TMDB_ID = 69740L
    }
}

private object ImmediateTransactionRunner : DatabaseTransactionRunner {
    override fun <T> invoke(block: () -> T): T = block()
}
