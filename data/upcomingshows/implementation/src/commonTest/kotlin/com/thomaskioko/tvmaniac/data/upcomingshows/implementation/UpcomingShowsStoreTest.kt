package com.thomaskioko.tvmaniac.data.upcomingshows.implementation

import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.core.networkutil.api.model.SyncError
import com.thomaskioko.tvmaniac.core.networkutil.api.model.toSyncError
import com.thomaskioko.tvmaniac.data.upcomingshows.implementation.model.UpcomingParams
import com.thomaskioko.tvmaniac.database.test.BaseDatabaseTest
import com.thomaskioko.tvmaniac.db.DatabaseTransactionRunner
import com.thomaskioko.tvmaniac.requestmanager.testing.FakeRequestManagerRepository
import com.thomaskioko.tvmaniac.shows.testing.FakeTvShowsDao
import com.thomaskioko.tvmaniac.tmdb.testing.FakeTmdbShowsNetworkDataSource
import com.thomaskioko.tvmaniac.trakt.api.TimePeriod
import com.thomaskioko.tvmaniac.trakt.api.TraktShowsRemoteDataSource
import com.thomaskioko.tvmaniac.trakt.api.model.TraktGenreResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktSearchResult
import com.thomaskioko.tvmaniac.trakt.api.model.TraktShowPeopleResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktShowResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktShowsResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktVideosResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktWatchedProgressResponse
import com.thomaskioko.tvmaniac.util.testing.FakeDateTimeProvider
import com.thomaskioko.tvmaniac.util.testing.FakeFormatterUtil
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

    private lateinit var tmdbSource: FakeTmdbShowsNetworkDataSource
    private lateinit var store: UpcomingShowsStore

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        tmdbSource = FakeTmdbShowsNetworkDataSource()
        store = UpcomingShowsStore(
            tmdbRemoteDataSource = tmdbSource,
            traktRemoteDataSource = UnusedTraktSource(),
            requestManagerRepository = FakeRequestManagerRepository(initialRequestValid = false),
            upcomingShowsDao = DefaultUpcomingShowsDao(
                database = database,
                showIdResolver = showIdResolver,
                dispatchers = dispatchers,
            ),
            tvShowsDao = FakeTvShowsDao(),
            showIdResolver = showIdResolver,
            formatterUtil = FakeFormatterUtil(),
            dateTimeProvider = FakeDateTimeProvider(),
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

        val error = store.errorOfFreshRead(UPCOMING_PARAMS)

        error.toSyncError().shouldBeInstanceOf<SyncError.Retryable.Timeout>()
    }

    @Test
    fun `should fail with a network error given no internet connection`() = runTest(testDispatcher) {
        tmdbSource.setUpcomingShows(ApiResponse.Error.OfflineError())

        val error = store.errorOfFreshRead(UPCOMING_PARAMS)

        error.toSyncError().shouldBeInstanceOf<SyncError.Retryable.NetworkError>()
    }

    private suspend fun UpcomingShowsStore.errorOfFreshRead(params: UpcomingParams): Throwable =
        stream(StoreReadRequest.fresh(params))
            .first { it is StoreReadResponse.Error }
            .shouldBeInstanceOf<StoreReadResponse.Error.Exception>()
            .error

    private companion object {
        private val UPCOMING_PARAMS = UpcomingParams(startDate = "2026-12-01", endDate = "2026-12-31", page = 1L)
    }
}

private object ImmediateTransactionRunner : DatabaseTransactionRunner {
    override fun <T> invoke(block: () -> T): T = block()
}

private class UnusedTraktSource : TraktShowsRemoteDataSource {
    override suspend fun getTrendingShows(page: Int, limit: Int, genres: String?): ApiResponse<List<TraktShowsResponse>> = error("not configured")
    override suspend fun getGenres(): ApiResponse<List<TraktGenreResponse>> = error("not configured")
    override suspend fun getPopularShows(page: Int, limit: Int, genres: String?): ApiResponse<List<TraktShowResponse>> = error("not configured")
    override suspend fun getFavoritedShows(page: Int, limit: Int, period: TimePeriod, genres: String?): ApiResponse<List<TraktShowsResponse>> = error("not configured")
    override suspend fun getMostWatchedShows(page: Int, limit: Int, period: TimePeriod, genres: String?): ApiResponse<List<TraktShowsResponse>> = error("not configured")
    override suspend fun getRelatedShows(showId: Long, page: Int, limit: Int): ApiResponse<List<TraktShowResponse>> = error("not configured")
    override suspend fun getShowDetails(showId: Long): ApiResponse<TraktShowResponse> = error("not configured")
    override suspend fun getShowByTmdbId(tmdbId: Long): ApiResponse<List<TraktSearchResult>> = error("not configured")
    override suspend fun searchShows(query: String, page: Int, limit: Int): ApiResponse<List<TraktSearchResult>> = error("not configured")
    override suspend fun getShowPeople(showId: Long): ApiResponse<TraktShowPeopleResponse> = error("not configured")
    override suspend fun getShowVideos(showId: Long): ApiResponse<List<TraktVideosResponse>> = error("not configured")
    override suspend fun getWatchedProgress(showId: Long): ApiResponse<TraktWatchedProgressResponse> = error("not configured")
}
