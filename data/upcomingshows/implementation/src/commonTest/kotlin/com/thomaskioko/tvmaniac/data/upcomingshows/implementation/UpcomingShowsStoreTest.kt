package com.thomaskioko.tvmaniac.data.upcomingshows.implementation

import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.core.networkutil.api.model.SyncError
import com.thomaskioko.tvmaniac.core.networkutil.api.model.toSyncError
import com.thomaskioko.tvmaniac.data.upcomingshows.api.UpcomingList
import com.thomaskioko.tvmaniac.data.upcomingshows.implementation.model.UpcomingShowsKey
import com.thomaskioko.tvmaniac.database.test.BaseDatabaseTest
import com.thomaskioko.tvmaniac.db.DatabaseTransactionRunner
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.TmdbId
import com.thomaskioko.tvmaniac.requestmanager.testing.FakeRequestManagerRepository
import com.thomaskioko.tvmaniac.shows.testing.FakeTvShowsDao
import com.thomaskioko.tvmaniac.tmdb.api.model.TmdbShowResponse
import com.thomaskioko.tvmaniac.tmdb.api.model.TmdbShowResult
import com.thomaskioko.tvmaniac.tmdb.testing.FakeTmdbShowsNetworkDataSource
import com.thomaskioko.tvmaniac.trakt.api.model.ShowIds
import com.thomaskioko.tvmaniac.trakt.api.model.TraktSearchResult
import com.thomaskioko.tvmaniac.trakt.api.model.TraktShowResponse
import com.thomaskioko.tvmaniac.trakt.testing.FakeTraktShowsRemoteDataSource
import com.thomaskioko.tvmaniac.util.testing.FakeDateTimeProvider
import com.thomaskioko.tvmaniac.util.testing.FakeFormatterUtil
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.mobilenativefoundation.store.store5.StoreReadRequest
import org.mobilenativefoundation.store.store5.StoreReadResponse
import org.mobilenativefoundation.store.store5.impl.extensions.fresh
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

@OptIn(ExperimentalCoroutinesApi::class)
internal class UpcomingShowsStoreTest : BaseDatabaseTest() {

    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = AppCoroutineDispatchers(
        main = testDispatcher,
        io = testDispatcher,
        computation = testDispatcher,
        databaseWrite = testDispatcher,
        databaseRead = testDispatcher,
    )

    private val requestManagerRepository = FakeRequestManagerRepository(isRecordingRequests = true)
    private val dateTimeProvider = FakeDateTimeProvider()
    private val traktSource = FakeTraktShowsRemoteDataSource()
    private val tmdbSource = FakeTmdbShowsNetworkDataSource()
    private lateinit var dao: DefaultUpcomingShowsDao
    private lateinit var store: UpcomingShowsStore

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        dateTimeProvider.setFakeToday(year = 2026, month = 12, day = 29)
        dao = DefaultUpcomingShowsDao(database = database, dispatchers = dispatchers)
        store = UpcomingShowsStore(
            tmdbRemoteDataSource = tmdbSource,
            traktRemoteDataSource = traktSource,
            requestManagerRepository = requestManagerRepository,
            upcomingShowsDao = dao,
            tvShowsDao = FakeTvShowsDao(),
            showIdResolver = showIdResolver,
            formatterUtil = FakeFormatterUtil(),
            dateTimeProvider = dateTimeProvider,
            databaseTransactionRunner = ImmediateTransactionRunner,
            dispatchers = dispatchers,
        )
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        closeDb()
    }

    @Test
    fun `should fail with a timeout given the request times out`() = runTest(testDispatcher) {
        tmdbSource.setUpcomingShows(
            ApiResponse.Error.NetworkFailure(kind = ApiResponse.Error.NetworkFailure.Kind.Timeout),
        )

        val error = store.errorOfFreshRead(NEXT_KEY)

        error.toSyncError().shouldBeInstanceOf<SyncError.Retryable.Timeout>()
    }

    @Test
    fun `should fail with an offline error given no internet connection`() = runTest(testDispatcher) {
        tmdbSource.setUpcomingShows(ApiResponse.Error.OfflineError())

        val error = store.errorOfFreshRead(NEXT_KEY)

        error.toSyncError().shouldBeInstanceOf<SyncError.Retryable.Offline>()
    }

    @Test
    fun `should request the dates of the list given each list`() = runTest(testDispatcher) {
        tmdbSource.setUpcomingShows(showResult())
        val expectedDates = mapOf(
            UpcomingList.Next to "2026-12-29".."2027-04-30",
            UpcomingList.Month("2026-12") to "2026-12-29".."2026-12-31",
            UpcomingList.Month("2027-02") to "2027-02-01".."2027-02-28",
            UpcomingList.Month("2027-01") to "2027-01-01".."2027-01-31",
        )

        expectedDates.keys.forEach { list -> store.fresh(UpcomingShowsKey(list)) }

        tmdbSource.upcomingShowsDates() shouldBe expectedDates.values.toList()
    }

    @Test
    fun `should store only the shows that start in the month given other dates in the response`() = runTest(testDispatcher) {
        addShowsToDatabase(1L..6L)
        tmdbSource.setUpcomingShows(
            showResult(1 to "2027-01-01", 2 to null, 3 to "", 4 to "2026-12-31", 5 to "2027-01-31", 6 to "2027-02-01"),
        )

        val shows = store.fresh(UpcomingShowsKey(UpcomingList.Month("2027-01")))

        shows.map { it.showId to it.firstAirDate } shouldBe listOf(1L to "2027-01-01", 5L to "2027-01-31")
    }

    @Test
    fun `should keep the other lists given the first page of a month is stored`() = runTest(testDispatcher) {
        addShowsToDatabase(1L..2L)
        val january = UpcomingList.Month("2027-01")
        tmdbSource.setUpcomingShows(showResult(1 to "2027-01-15"))
        store.fresh(NEXT_KEY)
        store.fresh(UpcomingShowsKey(january))

        tmdbSource.setUpcomingShows(showResult(2 to "2027-01-20"))
        store.fresh(UpcomingShowsKey(january))

        storedShowIds(UpcomingList.Next) shouldBe listOf(1L)
        storedShowIds(january) shouldBe listOf(2L)
    }

    @Test
    fun `should keep the stored shows given Trakt does not answer`() = runTest(testDispatcher) {
        addShowsToDatabase(1L..2L)
        tmdbSource.setUpcomingShows(showResult(1 to "2027-01-15"))
        store.fresh(NEXT_KEY)
        tmdbSource.setUpcomingShows(showResult(1 to "2027-01-15", 2 to "2027-01-20"))
        traktSource.setSearchError(
            tmdbId = 2L,
            error = ApiResponse.Error.NetworkFailure(kind = ApiResponse.Error.NetworkFailure.Kind.Timeout),
        )

        store.errorOfFreshRead(NEXT_KEY).toSyncError().shouldBeInstanceOf<SyncError.Retryable.Timeout>()

        storedShowIds(UpcomingList.Next) shouldBe listOf(1L)
    }

    @Test
    fun `should store the shows of the next page given Trakt knows no show of the first page`() = runTest(testDispatcher) {
        addShowsToDatabase(1L..2L)
        traktSource.setSearchResults(tmdbId = 1L, results = emptyList())
        tmdbSource.setUpcomingShows(showResult(1 to "2027-01-15", totalPages = 2), page = 1L)
        tmdbSource.setUpcomingShows(showResult(2 to "2027-01-20", totalPages = 2), page = 2L)

        store.fresh(NEXT_KEY).map { it.showId } shouldBe listOf(2L)
    }

    @Test
    fun `should show a show of the second page in the row given the second page loads and the first has none`() = runTest(testDispatcher) {
        addShowsToDatabase(1L..2L)
        traktSource.setSearchResults(tmdbId = 1L, results = emptyList())
        tmdbSource.setUpcomingShows(showResult(1 to "2027-01-15", totalPages = 2), page = 1L)
        tmdbSource.setUpcomingShows(showResult(2 to "2027-01-20", totalPages = 2), page = 2L)
        store.fresh(NEXT_KEY)

        store.fresh(NEXT_KEY.copy(page = 2L)).map { it.showId } shouldBe listOf(2L)

        storedShowIds(UpcomingList.Next) shouldBe listOf(2L)
    }

    @Test
    fun `should remove a show from a later page and keep the first page given the later page loads again`() = runTest(testDispatcher) {
        addShowsToDatabase(1L..3L)
        tmdbSource.setUpcomingShows(showResult(1 to "2027-01-15"), page = 1L)
        tmdbSource.setUpcomingShows(showResult(2 to "2027-01-20", 3 to "2027-01-21"), page = 2L)
        store.fresh(NEXT_KEY)
        store.fresh(NEXT_KEY.copy(page = 2L))

        tmdbSource.setUpcomingShows(showResult(3 to "2027-01-21"), page = 2L)
        store.fresh(NEXT_KEY.copy(page = 2L))

        storedShowIds(UpcomingList.Next) shouldBe listOf(1L)
        storedShowIds(UpcomingList.Next, page = 2L) shouldBe listOf(3L)
    }

    @Test
    fun `should send no request given the month is over`() = runTest(testDispatcher) {
        store.fresh(UpcomingShowsKey(UpcomingList.Month("2026-11"))) shouldBe emptyList()

        tmdbSource.upcomingShowsDates() shouldBe emptyList()
    }

    private suspend fun storedShowIds(list: UpcomingList, page: Long = 1L): List<Long> =
        dao.observeUpcomingShows(list = list, page = page, today = dateTimeProvider.todayAsIsoDate()).first().map { it.showId }

    private fun showResult(vararg shows: Pair<Int, String?>, totalPages: Int = 1): ApiResponse<TmdbShowResult> = ApiResponse.Success(
        TmdbShowResult(
            page = 1,
            totalPages = totalPages,
            totalResults = shows.size,
            results = shows.mapTo(arrayListOf()) { (id, firstAirDate) ->
                TmdbShowResponse(
                    id = id,
                    name = "Show $id",
                    overview = "",
                    popularity = 1.0,
                    voteAverage = 8.0,
                    voteCount = 100,
                    genreIds = arrayListOf(),
                    originCountry = arrayListOf(),
                    firstAirDate = firstAirDate,
                )
            },
        ),
    )

    private fun addShowsToDatabase(ids: LongRange) {
        ids.forEach { id ->
            database.tvShowQueries.upsert(
                tmdb_id = Id<TmdbId>(id),
                name = "Show $id",
                overview = "",
                language = "en",
                year = "2027",
                ratings = 8.0,
                vote_count = 100,
                genres = listOf("Drama"),
                status = null,
                episode_numbers = null,
                season_numbers = null,
                poster_path = null,
                backdrop_path = null,
            )
            traktSource.setSearchResults(
                tmdbId = id,
                results = listOf(TraktSearchResult(type = "show", show = TraktShowResponse(title = "Show $id", ids = ShowIds(trakt = id)))),
            )
        }
    }

    private suspend fun UpcomingShowsStore.errorOfFreshRead(key: UpcomingShowsKey): Throwable =
        stream(StoreReadRequest.fresh(key))
            .first { it is StoreReadResponse.Error }
            .shouldBeInstanceOf<StoreReadResponse.Error.Exception>()
            .error

    private companion object {
        private val NEXT_KEY = UpcomingShowsKey(list = UpcomingList.Next)
    }
}

internal object ImmediateTransactionRunner : DatabaseTransactionRunner {
    override fun <T> invoke(block: () -> T): T = block()
}
