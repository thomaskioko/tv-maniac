package com.thomaskioko.tvmaniac.data.watchproviders.implementation

import app.cash.turbine.test
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.core.networkutil.api.model.SyncError
import com.thomaskioko.tvmaniac.core.networkutil.api.model.toSyncError
import com.thomaskioko.tvmaniac.database.test.BaseDatabaseTest
import com.thomaskioko.tvmaniac.db.DatabaseTransactionRunner
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.TmdbId
import com.thomaskioko.tvmaniac.db.Watch_providers
import com.thomaskioko.tvmaniac.locale.testing.FakeLocaleProvider
import com.thomaskioko.tvmaniac.requestmanager.testing.FakeRequestManagerRepository
import com.thomaskioko.tvmaniac.tmdb.api.TmdbShowDetailsNetworkDataSource
import com.thomaskioko.tvmaniac.tmdb.api.model.CountryWatchProviders
import com.thomaskioko.tvmaniac.tmdb.api.model.WatchProviderEntry
import com.thomaskioko.tvmaniac.tmdb.api.model.WatchProvidersResult
import com.thomaskioko.tvmaniac.tmdb.testing.FakeTmdbShowDetailsNetworkDataSource
import com.thomaskioko.tvmaniac.util.testing.FakeFormatterUtil
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.nulls.shouldNotBeNull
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
    private var requestCount = 0
    private var onRequest: () -> Unit = {}
    private lateinit var localeProvider: FakeLocaleProvider
    private lateinit var requestManagerRepository: FakeRequestManagerRepository
    private lateinit var dao: DefaultWatchProviderDao
    private lateinit var store: WatchProvidersStore
    private lateinit var repository: DefaultWatchProviderRepository

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        tmdbSource = FakeTmdbShowDetailsNetworkDataSource()
        localeProvider = FakeLocaleProvider()
        requestManagerRepository = FakeRequestManagerRepository(initialRequestValid = false)
        dao = DefaultWatchProviderDao(
            database = database,
            showIdResolver = showIdResolver,
            dispatcher = dispatchers,
        )
        store = WatchProvidersStore(
            remoteDataSource = object : TmdbShowDetailsNetworkDataSource by tmdbSource {
                override suspend fun getShowWatchProviders(id: Long): ApiResponse<WatchProvidersResult> {
                    requestCount++
                    onRequest()
                    return tmdbSource.getShowWatchProviders(id)
                }
            },
            showIdResolver = showIdResolver,
            dao = dao,
            mapper = WatchProvidersMapper(FakeFormatterUtil()),
            localeProvider = localeProvider,
            requestManagerRepository = requestManagerRepository,
            databaseTransactionRunner = ImmediateTransactionRunner,
            dispatchers = dispatchers,
        )
        repository = DefaultWatchProviderRepository(store = store, dao = dao, localeProvider = localeProvider)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        closeDb()
    }

    @Test
    fun `should show the watch providers given the show is saved after the screen opens`() = runTest(testDispatcher) {
        dao.observeWatchProvidersByShowId(SHOW_TMDB_ID, "US").test {
            awaitItem().shouldBeEmpty()

            addShow()
            dao.upsert(
                Watch_providers(
                    id = Id(8),
                    tmdb_id = Id(SHOW_TMDB_ID),
                    show_id = showIdResolver.showIdForTmdbId(SHOW_TMDB_ID).shouldNotBeNull(),
                    logo_path = null,
                    name = "Netflix",
                    country = "US",
                    offer_types = "STREAM",
                    display_order = 0,
                ),
            )
            testScheduler.advanceUntilIdle()

            expectMostRecentItem().map { it.name } shouldBe listOf("Netflix")
        }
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
    fun `should fail with an offline error given no internet connection`() = runTest(testDispatcher) {
        tmdbSource.setShowWatchProviders(ApiResponse.Error.OfflineError())

        val error = store.errorOfFreshRead(SHOW_TMDB_ID)

        error.toSyncError().shouldBeInstanceOf<SyncError.Retryable.Offline>()
    }

    @Test
    fun `should read the rows of the country in their order given rows of two countries`() = runTest(testDispatcher) {
        addShow()
        saveRow(id = 2, name = "Apple TV", offerTypes = "FREE,ADS", displayOrder = 1)
        saveRow(id = 350, name = "Apple TV+", offerTypes = "STREAM", displayOrder = 0)
        saveRow(id = 30, name = "WOW", offerTypes = "STREAM", displayOrder = 0, country = "DE")

        repository.observeWatchProviders(SHOW_TMDB_ID).test {
            awaitItem().map { it.name to it.offer_types } shouldBe listOf(
                "Apple TV+" to "STREAM",
                "Apple TV" to "FREE,ADS",
            )
        }
    }

    @Test
    fun `should give the library every saved service in order given two similar names`() = runTest(testDispatcher) {
        addShow()
        saveRow(id = 350, name = "Apple TV+", offerTypes = "STREAM", displayOrder = 1)
        saveRow(id = 2, name = "Apple TV", offerTypes = "FREE", displayOrder = 2)
        saveRow(id = 8, name = "Netflix", offerTypes = "STREAM", displayOrder = 0)

        val names = listOf("Netflix", "Apple TV+", "Apple TV")
        dao.fetchWatchProviders(SHOW_TMDB_ID).map { it.name } shouldBe names
        dao.observeWatchProviders(SHOW_TMDB_ID).first().map { it.name } shouldBe names
    }

    @Test
    fun `should save the offers of the US given a device in the US and a response with two countries`() = runTest(testDispatcher) {
        addShow()
        answerWith(
            "US" to CountryWatchProviders(free = listOf(APPLE_TV), ads = listOf(APPLE_TV)),
            "DE" to CountryWatchProviders(flatrate = listOf(NETFLIX)),
        )

        store.fresh(SHOW_TMDB_ID)

        savedServices() shouldBe listOf("Apple TV" to "FREE,ADS")
    }

    @Test
    fun `should remove the saved service given the new response no longer has it`() = runTest(testDispatcher) {
        addShow()
        answerWith("US" to CountryWatchProviders(flatrate = listOf(NETFLIX), free = listOf(APPLE_TV)))
        store.fresh(SHOW_TMDB_ID)

        answerWith("US" to CountryWatchProviders(flatrate = listOf(NETFLIX)))
        store.fresh(SHOW_TMDB_ID)

        savedServices() shouldBe listOf("Netflix" to "STREAM")
    }

    @Test
    fun `should remove every saved service given a device in the US and a new response without the US`() = runTest(testDispatcher) {
        addShow()
        answerWith("US" to CountryWatchProviders(flatrate = listOf(NETFLIX)))
        store.fresh(SHOW_TMDB_ID)

        answerWith("DE" to CountryWatchProviders(flatrate = listOf(NETFLIX)))
        store.fresh(SHOW_TMDB_ID)

        savedServices().shouldBeEmpty()
    }

    @Test
    fun `should save and return the offers of DE given a device in DE`() = runTest(testDispatcher) {
        addShow()
        localeProvider.setCountryCode("DE")
        answerWithOffersOfTwoCountries()

        repository.fetchWatchProviders(SHOW_TMDB_ID, forceRefresh = false)

        repository.observeWatchProviders(SHOW_TMDB_ID).first().map { it.name } shouldBe listOf("WOW")
        savedServices("DE") shouldBe listOf("WOW" to "STREAM")
        dao.observeWatchProviders(SHOW_TMDB_ID).first().map { it.name } shouldBe listOf("WOW")
    }

    @Test
    fun `should show the offers of DE given the region changes from US to DE`() = runTest(testDispatcher) {
        addShow()
        requestManagerRepository.requestExpired = false
        answerWithOffersOfTwoCountries()
        repository.fetchWatchProviders(SHOW_TMDB_ID, forceRefresh = false)

        localeProvider.setCountryCode("DE")

        repository.observeWatchProviders(SHOW_TMDB_ID).test {
            awaitItem().shouldBeEmpty()

            repository.fetchWatchProviders(SHOW_TMDB_ID, forceRefresh = false)
            testScheduler.advanceUntilIdle()

            expectMostRecentItem().map { it.name } shouldBe listOf("WOW")
        }
    }

    @Test
    fun `should start one request and give no US offers given the region changes from US to DE`() = runTest(testDispatcher) {
        addShow()
        requestManagerRepository.requestExpired = false
        answerWithOffersOfTwoCountries()
        repository.fetchWatchProviders(SHOW_TMDB_ID, forceRefresh = false)

        localeProvider.setCountryCode("DE")

        store.stream(StoreReadRequest.cached(SHOW_TMDB_ID, refresh = false)).test {
            awaitItem().shouldBeInstanceOf<StoreReadResponse.Loading>()
            awaitItem().dataOrNull()?.map { it.name } shouldBe listOf("WOW")
            testScheduler.advanceUntilIdle()
            expectNoEvents()
        }
        requestCount shouldBe 2
    }

    @Test
    fun `should save the offers of the US given the region changes to DE during the request`() = runTest(testDispatcher) {
        addShow()
        answerWithOffersOfTwoCountries()
        onRequest = { localeProvider.setCountryCode("DE") }

        repository.fetchWatchProviders(SHOW_TMDB_ID, forceRefresh = false)

        savedServices("US") shouldBe listOf("Netflix" to "STREAM")
        savedServices("DE").shouldBeEmpty()
    }

    @Test
    fun `should save no offers given a region that the response does not have`() = runTest(testDispatcher) {
        addShow()
        localeProvider.setCountryCode("FR")
        answerWithOffersOfTwoCountries()

        repository.fetchWatchProviders(SHOW_TMDB_ID, forceRefresh = false)

        repository.observeWatchProviders(SHOW_TMDB_ID).first().shouldBeEmpty()
        dao.observeWatchProviders(SHOW_TMDB_ID).first().shouldBeEmpty()
    }

    @Test
    fun `should save and return the offers of the US given a device with no region`() = runTest(testDispatcher) {
        addShow()
        localeProvider.setCountryCode(null)
        answerWithOffersOfTwoCountries()

        repository.fetchWatchProviders(SHOW_TMDB_ID, forceRefresh = false)

        repository.observeWatchProviders(SHOW_TMDB_ID).first().map { it.name } shouldBe listOf("Netflix")
        savedServices("US") shouldBe listOf("Netflix" to "STREAM")
    }

    private fun answerWithOffersOfTwoCountries() {
        answerWith(
            "US" to CountryWatchProviders(flatrate = listOf(NETFLIX)),
            "DE" to CountryWatchProviders(flatrate = listOf(WOW)),
        )
    }

    private fun answerWith(vararg countries: Pair<String, CountryWatchProviders>) {
        tmdbSource.setShowWatchProviders(
            ApiResponse.Success(WatchProvidersResult(id = SHOW_TMDB_ID.toInt(), results = mapOf(*countries))),
        )
    }

    private suspend fun savedServices(country: String = "US"): List<Pair<String?, String>> =
        dao.observeWatchProvidersByShowId(SHOW_TMDB_ID, country).first().map { it.name to it.offer_types }

    private fun saveRow(id: Long, name: String, offerTypes: String, displayOrder: Long, country: String = "US") {
        dao.upsert(
            Watch_providers(
                id = Id(id),
                tmdb_id = Id(SHOW_TMDB_ID),
                show_id = showIdResolver.showIdForTmdbId(SHOW_TMDB_ID).shouldNotBeNull(),
                logo_path = null,
                name = name,
                country = country,
                offer_types = offerTypes,
                display_order = displayOrder,
            ),
        )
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

    private suspend fun WatchProvidersStore.errorOfFreshRead(tmdbShowId: Long): Throwable =
        stream(StoreReadRequest.fresh(tmdbShowId))
            .first { it is StoreReadResponse.Error }
            .shouldBeInstanceOf<StoreReadResponse.Error.Exception>()
            .error

    private companion object {
        private const val SHOW_TMDB_ID = 1000L
        private val NETFLIX = WatchProviderEntry(providerId = 8, providerName = "Netflix")
        private val APPLE_TV = WatchProviderEntry(providerId = 2, providerName = "Apple TV")
        private val WOW = WatchProviderEntry(providerId = 30, providerName = "WOW")
    }
}

private object ImmediateTransactionRunner : DatabaseTransactionRunner {
    override fun <T> invoke(block: () -> T): T = block()
}
