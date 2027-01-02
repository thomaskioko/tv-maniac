package com.thomaskioko.tvmaniac.data.upcomingshows.implementation

import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeLogger
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.data.upcomingshows.api.UpcomingList
import com.thomaskioko.tvmaniac.database.test.BaseDatabaseTest
import com.thomaskioko.tvmaniac.requestmanager.testing.FakeRequestManagerRepository
import com.thomaskioko.tvmaniac.shows.testing.FakeTvShowsDao
import com.thomaskioko.tvmaniac.tmdb.api.model.TmdbShowResult
import com.thomaskioko.tvmaniac.tmdb.testing.FakeTmdbShowsNetworkDataSource
import com.thomaskioko.tvmaniac.trakt.testing.FakeTraktShowsRemoteDataSource
import com.thomaskioko.tvmaniac.util.testing.FakeDateTimeProvider
import com.thomaskioko.tvmaniac.util.testing.FakeFormatterUtil
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

@OptIn(ExperimentalCoroutinesApi::class)
internal class DefaultUpcomingShowsRepositoryTest : BaseDatabaseTest() {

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
    private lateinit var repository: DefaultUpcomingShowsRepository

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        dateTimeProvider.setFakeToday(year = 2026, month = 12, day = 29)
        dao = DefaultUpcomingShowsDao(database = database, dispatchers = dispatchers)
        val store = UpcomingShowsStore(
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
        repository = DefaultUpcomingShowsRepository(
            dateTimeProvider = dateTimeProvider,
            store = store,
            dao = dao,
            requestManagerRepository = requestManagerRepository,
            logger = FakeLogger(),
        )
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        closeDb()
    }

    @Test
    fun `should request another month given one month was loaded`() = runTest(testDispatcher) {
        tmdbSource.setUpcomingShows(
            ApiResponse.Success(TmdbShowResult(page = 1, totalPages = 1, totalResults = 0)),
        )

        repository.fetchUpcomingShows(forceRefresh = false, list = UpcomingList.Month("2027-01"))
        repository.fetchUpcomingShows(forceRefresh = false, list = UpcomingList.Month("2027-01"))
        repository.fetchUpcomingShows(forceRefresh = false, list = UpcomingList.Month("2027-02"))
        repository.fetchUpcomingShows(forceRefresh = false)

        tmdbSource.upcomingShowsDates().map { it.start } shouldBe listOf("2027-01-01", "2027-02-01", "2026-12-29")
    }

    @Test
    fun `should give each list and page its own request id`() {
        val lists = listOf(UpcomingList.Next) + (1..12).map { UpcomingList.Month("2027-${it.toString().padStart(2, '0')}") }

        val ids = lists.flatMap { list -> (1L..50L).map { page -> upcomingShowsRequestId(list, page) } }

        ids.distinct().size shouldBe ids.size
    }
}
