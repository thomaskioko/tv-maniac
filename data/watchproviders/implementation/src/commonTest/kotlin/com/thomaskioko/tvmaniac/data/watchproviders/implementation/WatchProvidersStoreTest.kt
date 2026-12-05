package com.thomaskioko.tvmaniac.data.watchproviders.implementation

import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.core.networkutil.api.model.SyncError
import com.thomaskioko.tvmaniac.core.networkutil.api.model.toSyncError
import com.thomaskioko.tvmaniac.database.test.BaseDatabaseTest
import com.thomaskioko.tvmaniac.db.DatabaseTransactionRunner
import com.thomaskioko.tvmaniac.requestmanager.testing.FakeRequestManagerRepository
import com.thomaskioko.tvmaniac.tmdb.testing.FakeTmdbShowDetailsNetworkDataSource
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
internal class WatchProvidersStoreTest : BaseDatabaseTest() {

    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = AppCoroutineDispatchers(
        main = testDispatcher,
        io = testDispatcher,
        computation = testDispatcher,
        databaseWrite = testDispatcher,
        databaseRead = testDispatcher,
    )

    private lateinit var tmdbSource: FakeTmdbShowDetailsNetworkDataSource
    private lateinit var store: WatchProvidersStore

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        tmdbSource = FakeTmdbShowDetailsNetworkDataSource()
        store = WatchProvidersStore(
            remoteDataSource = tmdbSource,
            showIdResolver = showIdResolver,
            dao = DefaultWatchProviderDao(
                database = database,
                showIdResolver = showIdResolver,
                dispatcher = dispatchers,
            ),
            mapper = WatchProvidersMapper(FakeFormatterUtil()),
            requestManagerRepository = FakeRequestManagerRepository(initialRequestValid = false),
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
        tmdbSource.setShowWatchProviders(
            ApiResponse.Error.NetworkFailure(kind = ApiResponse.Error.NetworkFailure.Kind.Timeout),
        )

        val error = store.errorOfFreshRead(SHOW_TMDB_ID)

        error.toSyncError().shouldBeInstanceOf<SyncError.Retryable.Timeout>()
    }

    @Test
    fun `should fail with a network error given no internet connection`() = runTest(testDispatcher) {
        tmdbSource.setShowWatchProviders(ApiResponse.Error.OfflineError())

        val error = store.errorOfFreshRead(SHOW_TMDB_ID)

        error.toSyncError().shouldBeInstanceOf<SyncError.Retryable.NetworkError>()
    }

    private suspend fun WatchProvidersStore.errorOfFreshRead(tmdbShowId: Long): Throwable =
        stream(StoreReadRequest.fresh(tmdbShowId))
            .first { it is StoreReadResponse.Error }
            .shouldBeInstanceOf<StoreReadResponse.Error.Exception>()
            .error

    private companion object {
        private const val SHOW_TMDB_ID = 1000L
    }
}

private object ImmediateTransactionRunner : DatabaseTransactionRunner {
    override fun <T> invoke(block: () -> T): T = block()
}
