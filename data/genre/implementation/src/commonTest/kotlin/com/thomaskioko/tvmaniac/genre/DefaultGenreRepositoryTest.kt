package com.thomaskioko.tvmaniac.genre

import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeLogger
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.core.paging.FetchResult
import com.thomaskioko.tvmaniac.database.test.BaseDatabaseTest
import com.thomaskioko.tvmaniac.datastore.testing.FakeDatastoreRepository
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.TmdbId
import com.thomaskioko.tvmaniac.genre.model.GenreShowCategory
import com.thomaskioko.tvmaniac.requestmanager.testing.FakeRequestManagerRepository
import com.thomaskioko.tvmaniac.shows.testing.FakeTvShowsDao
import com.thomaskioko.tvmaniac.tmdb.testing.FakeTmdbShowsNetworkDataSource
import com.thomaskioko.tvmaniac.trakt.api.model.ShowIds
import com.thomaskioko.tvmaniac.trakt.api.model.TraktShowResponse
import com.thomaskioko.tvmaniac.util.testing.FakeDateTimeProvider
import com.thomaskioko.tvmaniac.util.testing.FakeFormatterUtil
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

@OptIn(ExperimentalCoroutinesApi::class)
internal class DefaultGenreRepositoryTest : BaseDatabaseTest() {

    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = AppCoroutineDispatchers(
        main = testDispatcher,
        io = testDispatcher,
        computation = testDispatcher,
        databaseWrite = testDispatcher,
        databaseRead = testDispatcher,
    )

    private lateinit var traktGenreDao: DefaultTraktGenreDao
    private lateinit var requestManager: FakeRequestManagerRepository
    private lateinit var traktSource: FakeTraktShowsRemoteDataSource
    private lateinit var repository: DefaultGenreRepository

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        traktGenreDao = DefaultTraktGenreDao(database = database, showIdResolver = showIdResolver, dispatchers = dispatchers)
        requestManager = FakeRequestManagerRepository(initialRequestValid = true)
        traktSource = FakeTraktShowsRemoteDataSource()
        repository = buildRepository()
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        closeDb()
    }

    @Test
    fun `should skip a cached fresh page`() {
        addShow(tmdbId = 1L)
        traktGenreDao.upsertGenreShow(genreSlug = SLUG, showId = 1L, pageOrder = 0L, category = CATEGORY.name, page = 1L)
        requestManager.requestExpired = false

        val shouldFetch = repository.shouldFetchGenrePage(SLUG, CATEGORY, page = 1L, forceRefresh = false)

        shouldFetch shouldBe false
    }

    @Test
    fun `should fetch an expired page`() {
        addShow(tmdbId = 1L)
        traktGenreDao.upsertGenreShow(genreSlug = SLUG, showId = 1L, pageOrder = 0L, category = CATEGORY.name, page = 1L)
        requestManager.requestExpired = true

        val shouldFetch = repository.shouldFetchGenrePage(SLUG, CATEGORY, page = 1L, forceRefresh = false)

        shouldFetch shouldBe true
    }

    @Test
    fun `should fetch a missing page`() {
        requestManager.requestExpired = false

        val shouldFetch = repository.shouldFetchGenrePage(SLUG, CATEGORY, page = 2L, forceRefresh = false)

        shouldFetch shouldBe true
    }

    @Test
    fun `should fetch given force refresh is set regardless of cache state`() {
        addShow(tmdbId = 1L)
        traktGenreDao.upsertGenreShow(genreSlug = SLUG, showId = 1L, pageOrder = 0L, category = CATEGORY.name, page = 1L)
        requestManager.requestExpired = false

        val shouldFetch = repository.shouldFetchGenrePage(SLUG, CATEGORY, page = 1L, forceRefresh = true)

        shouldFetch shouldBe true
    }

    @Test
    fun `should replace both stored pages given a refresh changes the order of the shows`() = runTest(testDispatcher) {
        storePage(page = 1L, showIds = 1L..10L)
        storePage(page = 2L, showIds = 11L..20L)
        traktSource.setPopularShowsPage(page = 1, response = shows((1L..9L) + 11L))
        traktSource.setPopularShowsPage(page = 2, response = shows(listOf(10L) + (12L..20L)))

        val firstPageRequest = traktSource.holdPopularShowsPage(page = 1)

        val result = async { refresh() }
        firstPageRequest.started.await()

        traktSource.requestedPopularPages shouldBe listOf(2, 1)
        storedShowIds() shouldBe (1L..20L).toList()

        firstPageRequest.released.complete(Unit)

        result.await() shouldBe FetchResult.Success(endOfPaginationReached = false)
        storedShowIds() shouldBe (1L..9L) + 11L + 10L + (12L..20L)
    }

    @Test
    fun `should keep every stored show given a refresh and page 1 fails`() = runTest(testDispatcher) {
        storePage(page = 1L, showIds = 1L..10L)
        storePage(page = 2L, showIds = 11L..20L)
        traktSource.setPopularShowsPage(page = 1, response = networkError())
        traktSource.setPopularShowsPage(page = 2, response = shows(listOf(10L) + (12L..20L)))

        val result = refresh()

        result.shouldBeInstanceOf<FetchResult.Error>()
        storedShowIds() shouldBe (1L..20L).toList()
    }

    @Test
    fun `should return the error given a refresh and only page 2 fails`() = runTest(testDispatcher) {
        storePage(page = 1L, showIds = 1L..10L)
        storePage(page = 2L, showIds = 11L..20L)
        traktSource.setPopularShowsPage(page = 1, response = shows((1L..9L) + 11L))
        traktSource.setPopularShowsPage(page = 2, response = networkError())

        val result = refresh()

        result.shouldBeInstanceOf<FetchResult.Error>()
        storedShowIds() shouldBe (1L..20L).toList()
    }

    @Test
    fun `should keep every stored show given a refresh is cancelled before page 1 loads`() = runTest(testDispatcher) {
        storePage(page = 1L, showIds = 1L..10L)
        storePage(page = 2L, showIds = 11L..20L)
        traktSource.setPopularShowsPage(page = 1, response = shows((1L..9L) + 11L))
        traktSource.setPopularShowsPage(page = 2, response = shows(listOf(10L) + (12L..20L)))
        val firstPageRequest = traktSource.holdPopularShowsPage(page = 1)

        val result = async { refresh() }
        firstPageRequest.started.await()
        result.cancelAndJoin()

        storedShowIds() shouldBe (1L..20L).toList()
    }

    @Test
    fun `should load only page 1 given a refresh and nothing is stored`() = runTest(testDispatcher) {
        (1L..20L).forEach(::addShow)
        traktSource.setPopularShowsPage(page = 1, response = shows(1L..10L))
        traktSource.setPopularShowsPage(page = 2, response = shows(11L..20L))

        refresh()

        storedShowIds() shouldBe (1L..10L).toList()
    }

    @Test
    fun `should remove every stored show given a refresh and page 1 has no shows`() = runTest(testDispatcher) {
        storePage(page = 1L, showIds = 1L..10L)
        storePage(page = 2L, showIds = 11L..20L)
        traktSource.setPopularShowsPage(page = 1, response = shows(emptyList()))
        traktSource.setPopularShowsPage(page = 2, response = shows(11L..20L))

        val result = refresh()

        result shouldBe FetchResult.Success(endOfPaginationReached = true)
        storedShowIds() shouldBe emptyList()
    }

    private suspend fun refresh(): FetchResult =
        repository.fetchGenrePage(slug = SLUG, category = CATEGORY, page = 1L, forceRefresh = true)

    private fun storePage(page: Long, showIds: LongRange) {
        showIds.forEachIndexed { index, showId ->
            addShow(tmdbId = showId)
            traktGenreDao.upsertGenreShow(
                genreSlug = SLUG,
                showId = showId,
                pageOrder = index.toLong(),
                category = CATEGORY.name,
                page = page,
            )
        }
    }

    private suspend fun storedShowIds(): List<Long> = (1L..2L).flatMap { page ->
        traktGenreDao.observeShowsByGenreSlugCategoryAndPage(SLUG, CATEGORY.name, page).first().map { it.tmdbId }
    }

    private fun shows(showIds: Iterable<Long>): ApiResponse<List<TraktShowResponse>> =
        ApiResponse.Success(showIds.map(::show))

    private fun networkError() = ApiResponse.Error.NetworkFailure(
        kind = ApiResponse.Error.NetworkFailure.Kind.Connectivity,
        cause = IllegalStateException("No connection"),
    )

    private fun show(tmdbId: Long) = TraktShowResponse(
        title = "Show $tmdbId",
        ids = ShowIds(trakt = tmdbId + 1000, tmdb = tmdbId),
    )

    private fun addShow(tmdbId: Long) {
        database.tvShowQueries.upsert(
            tmdb_id = Id<TmdbId>(tmdbId),
            name = "Show $tmdbId",
            overview = "overview",
            language = "en",
            year = "2024",
            ratings = 8.0,
            vote_count = 100,
            genres = listOf("Drama"),
            status = "Returning Series",
            episode_numbers = null,
            season_numbers = null,
            poster_path = "/$tmdbId.jpg",
            backdrop_path = null,
        )
    }

    private fun buildRepository(): DefaultGenreRepository {
        val scope = CoroutineScope(testDispatcher)
        val genreDao = DefaultGenreDao(database = database, dispatchers = dispatchers)
        val tmdbShowsSource = FakeTmdbShowsNetworkDataSource()
        val tmdbDetailsSource = FakeTmdbDetailsSource()
        val tvShowsDao = FakeTvShowsDao()
        val formatterUtil = FakeFormatterUtil()

        return DefaultGenreRepository(
            store = GenreStore(
                genreDao = genreDao,
                tmdbRemoteDataSource = tmdbShowsSource,
                scope = scope,
                dispatchers = dispatchers,
            ),
            genrePosterStore = GenrePosterStore(
                genreDao = genreDao,
                tmdbRemoteDataSource = tmdbShowsSource,
                formatterUtil = formatterUtil,
                scope = scope,
                dispatchers = dispatchers,
            ),
            showsByGenreIdStore = ShowsByGenreIdStore(
                genreDao = genreDao,
                tmdbRemoteDataSource = tmdbShowsSource,
                formatterUtil = formatterUtil,
                scope = scope,
                dispatchers = dispatchers,
            ),
            genreDao = genreDao,
            traktGenresStore = TraktGenresStore(
                traktRemoteDataSource = traktSource,
                traktGenreDao = traktGenreDao,
                requestManagerRepository = requestManager,
                dispatchers = dispatchers,
            ),
            genreShowsStore = GenreShowsStore(
                traktRemoteDataSource = traktSource,
                tmdbDetailsDataSource = tmdbDetailsSource,
                traktGenreDao = traktGenreDao,
                tvShowsDao = tvShowsDao,
                requestManagerRepository = requestManager,
                formatterUtil = formatterUtil,
                dateTimeProvider = FakeDateTimeProvider(),
                databaseTransactionRunner = ImmediateTransactionRunner,
                dispatchers = dispatchers,
            ),
            traktGenreDao = traktGenreDao,
            datastoreRepository = FakeDatastoreRepository(),
            requestManagerRepository = requestManager,
            logger = FakeLogger(),
        )
    }

    private companion object {
        private const val SLUG = "drama"
        private val CATEGORY = GenreShowCategory.POPULAR
    }
}
