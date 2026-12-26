package com.thomaskioko.tvmaniac.data.showdetails.implementation

import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.data.showdetails.implementation.testing.FakeTmdbShowDetailsSource
import com.thomaskioko.tvmaniac.data.showdetails.implementation.testing.FakeTraktShowsSource
import com.thomaskioko.tvmaniac.data.showdetails.implementation.testing.ImmediateTransactionRunner
import com.thomaskioko.tvmaniac.database.test.BaseDatabaseTest
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.TmdbId
import com.thomaskioko.tvmaniac.requestmanager.testing.FakeRequestManagerRepository
import com.thomaskioko.tvmaniac.seasons.testing.FakeSeasonsDao
import com.thomaskioko.tvmaniac.shows.testing.FakeTvShowsDao
import com.thomaskioko.tvmaniac.util.testing.FakeDateTimeProvider
import com.thomaskioko.tvmaniac.util.testing.FakeFormatterUtil
import io.kotest.assertions.throwables.shouldNotThrowAny
import io.kotest.assertions.throwables.shouldThrowAny
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test

internal class DefaultShowDetailsRepositoryTest : BaseDatabaseTest() {

    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = AppCoroutineDispatchers(
        main = testDispatcher,
        io = testDispatcher,
        computation = testDispatcher,
        databaseWrite = testDispatcher,
        databaseRead = testDispatcher,
    )
    private val tmdbSource = FakeTmdbShowDetailsSource().apply {
        setShowDetails(ApiResponse.Error.HttpError(code = 503, errorBody = null, errorMessage = "error"))
    }
    private val repository by lazy {
        val dao = DefaultShowDetailsDao(database = database, dispatchers = dispatchers)
        DefaultShowDetailsRepository(
            showStore = ShowDetailsStore(
                traktRemoteDataSource = FakeTraktShowsSource(),
                tmdbRemoteDataSource = tmdbSource,
                tvShowsDao = FakeTvShowsDao(),
                showDetailsDao = dao,
                seasonDao = FakeSeasonsDao(),
                showIdResolver = showIdResolver,
                formatterUtil = FakeFormatterUtil(),
                dateTimeProvider = FakeDateTimeProvider(),
                requestManagerRepository = FakeRequestManagerRepository(initialRequestValid = false),
                databaseTransactionRunner = ImmediateTransactionRunner,
                dispatchers = dispatchers,
            ),
            dao = dao,
            dispatchers = dispatchers,
        )
    }

    @AfterTest
    fun tearDown() {
        closeDb()
    }

    @Test
    fun `should not fail given an out of date show is stored and its request fails`() = runTest(testDispatcher) {
        addShow()

        shouldNotThrowAny { repository.fetchShowDetailsIfMissing(SHOW_TMDB_ID) }
    }

    @Test
    fun `should fail given the show is missing and its request fails`() = runTest(testDispatcher) {
        shouldThrowAny { repository.fetchShowDetailsIfMissing(SHOW_TMDB_ID) }
    }

    private fun addShow() {
        database.tvShowQueries.upsert(
            tmdb_id = Id<TmdbId>(SHOW_TMDB_ID),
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
    }

    private companion object {
        private const val SHOW_TMDB_ID = 1000L
    }
}
