package com.thomaskioko.tvmaniac.data.library.implementation

import app.cash.sqldelight.db.QueryResult
import app.cash.turbine.test
import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeLogger
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.data.library.LibraryDao
import com.thomaskioko.tvmaniac.data.library.LibraryRemoteDataSource
import com.thomaskioko.tvmaniac.data.library.model.LibrarySortOption
import com.thomaskioko.tvmaniac.data.library.model.RemoteDroppedShow
import com.thomaskioko.tvmaniac.data.library.model.RemoteFollowedShow
import com.thomaskioko.tvmaniac.data.library.model.RemoteLibrary
import com.thomaskioko.tvmaniac.data.library.model.WatchlistShowIds
import com.thomaskioko.tvmaniac.data.library.model.WatchlistSyncResult
import com.thomaskioko.tvmaniac.database.test.BaseDatabaseTest
import com.thomaskioko.tvmaniac.db.DatabaseTransactionRunner
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.Provider
import com.thomaskioko.tvmaniac.db.TmdbId
import com.thomaskioko.tvmaniac.followedshows.api.DroppedShowEntry
import com.thomaskioko.tvmaniac.followedshows.api.DroppedShowsDao
import com.thomaskioko.tvmaniac.followedshows.api.FollowedShowEntry
import com.thomaskioko.tvmaniac.followedshows.api.FollowedShowsDao
import com.thomaskioko.tvmaniac.followedshows.api.PendingAction
import com.thomaskioko.tvmaniac.followedshows.implementation.DefaultDroppedShowsDao
import com.thomaskioko.tvmaniac.followedshows.implementation.DefaultFollowedShowsDao
import com.thomaskioko.tvmaniac.requestmanager.testing.FakeRequestManagerRepository
import com.thomaskioko.tvmaniac.shows.api.TvShowsDao
import com.thomaskioko.tvmaniac.shows.implementation.DefaultShowReconciler
import com.thomaskioko.tvmaniac.shows.implementation.DefaultTvShowsDao
import com.thomaskioko.tvmaniac.syncactivity.api.ActivitySyncTypes
import com.thomaskioko.tvmaniac.syncactivity.api.model.ActivityType
import com.thomaskioko.tvmaniac.syncactivity.testing.FakeActivitySyncRepository
import com.thomaskioko.tvmaniac.tmdb.api.TmdbShowDetailsNetworkDataSource
import com.thomaskioko.tvmaniac.tmdb.api.model.CreditsResponse
import com.thomaskioko.tvmaniac.tmdb.api.model.NetworksResponse
import com.thomaskioko.tvmaniac.tmdb.api.model.TmdbShowDetailsResponse
import com.thomaskioko.tvmaniac.tmdb.api.model.VideosResponse
import com.thomaskioko.tvmaniac.tmdb.testing.FakeTmdbShowDetailsNetworkDataSource
import com.thomaskioko.tvmaniac.tmdb.testing.FakeTmdbShowsNetworkDataSource
import com.thomaskioko.tvmaniac.util.testing.FakeDateTimeProvider
import com.thomaskioko.tvmaniac.util.testing.FakeFormatterUtil
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.mobilenativefoundation.store.store5.StoreReadRequest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
internal class LibraryStoreTest : BaseDatabaseTest() {

    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = AppCoroutineDispatchers(
        main = testDispatcher,
        io = testDispatcher,
        computation = testDispatcher,
        databaseWrite = testDispatcher,
        databaseRead = testDispatcher,
    )

    private val fakeRequestManager = FakeRequestManagerRepository(initialRequestValid = false)
    private val fakeActivitySync = FakeActivitySyncRepository()
    private val fakeTmdbDetailsSource = RecordingTmdbShowDetailsSource(FakeTmdbShowDetailsNetworkDataSource())
    private val fakeTmdbShowsSource = FakeTmdbShowsNetworkDataSource()
    private val fakeFormatterUtil = FakeFormatterUtil()

    private lateinit var tvShowsDao: TvShowsDao
    private lateinit var followedShowsDao: FollowedShowsDao
    private lateinit var droppedShowsDao: DroppedShowsDao
    private lateinit var libraryDao: LibraryDao
    private lateinit var showReconciler: DefaultShowReconciler

    private val traktSource = FakeLibrarySource(provider = SyncProviderSource.TRAKT, isRemovingShowWhenEpisodeWatched = true)
    private val simklSource = FakeLibrarySource(provider = SyncProviderSource.SIMKL, isRemovingShowWhenEpisodeWatched = false)
    private val transactionRunner = ImmediateTransactionRunner()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        tvShowsDao = DefaultTvShowsDao(database = database, dispatchers = dispatchers)
        followedShowsDao = DefaultFollowedShowsDao(
            database = database,
            showIdResolver = showIdResolver,
            dispatchers = dispatchers,
        )
        droppedShowsDao = DefaultDroppedShowsDao(database = database, showIdResolver = showIdResolver)
        libraryDao = DefaultLibraryDao(
            database = database,
            dispatchers = dispatchers,
            dateTimeProvider = FakeDateTimeProvider(),
        )
        showReconciler = DefaultShowReconciler(
            tmdbDataSource = fakeTmdbShowsSource,
            database = database,
            logger = FakeLogger(),
        )
    }

    private fun buildStore(activeSource: () -> LibraryRemoteDataSource?): LibraryStore = LibraryStore(
        activeSource = activeSource,
        tmdbDataSource = fakeTmdbDetailsSource,
        followedShowsDao = followedShowsDao,
        droppedShowsDao = droppedShowsDao,
        libraryDao = libraryDao,
        tvShowsDao = tvShowsDao,
        requestManagerRepository = fakeRequestManager,
        syncRepository = fakeActivitySync,
        transactionRunner = transactionRunner,
        showReconciler = showReconciler,
        formatterUtil = fakeFormatterUtil,
        dispatchers = dispatchers,
    )

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        closeDb()
    }

    @Test
    fun `should write followed shows and trakt external id given trakt watchlist show with tmdb id`() = runTest(testDispatcher) {
        val store = buildStore { traktSource }
        traktSource.setWatchlist(
            listOf(
                RemoteFollowedShow(
                    tmdbId = TMDB_ID,
                    imdbId = IMDB_ID,
                    providerShowId = TRAKT_ID.toString(),
                    provider = SyncProviderSource.TRAKT,
                    title = SHOW_TITLE,
                    year = 2022,
                    followedAt = FOLLOWED_AT,
                ),
            ),
        )
        fakeTmdbDetailsSource.delegate.setDefaultShowDetails(
            ApiResponse.Success(
                buildMinimalTmdbDetailsResponse(
                    id = TMDB_ID.toInt(),
                    name = SHOW_TITLE,
                    posterPath = "/poster.jpg",
                    backdropPath = "/backdrop.jpg",
                ),
            ),
        )

        store.stream(StoreReadRequest.fresh(LibrarySortOption.ADDED_DESC)).test {
            awaitItem()
            awaitItem()
            cancelAndConsumeRemainingEvents()
        }

        val tvshow = database.tvShowQueries.tvshowByTmdbId(Id<TmdbId>(TMDB_ID)).executeAsOneOrNull()
        tvshow.shouldNotBeNull()
        tvshow.name shouldBe SHOW_TITLE

        val followedEntry = followedShowsDao.entryWithTmdbId(TMDB_ID)
        followedEntry.shouldNotBeNull()
        followedEntry.showId shouldBe TMDB_ID
        followedEntry.tmdbId shouldBe TMDB_ID

        val traktExternalId = database.tvshowExternalIdQueries.showIdForExternalId(
            provider = Provider.TRAKT,
            externalId = TRAKT_ID.toString(),
        ).executeAsOneOrNull()
        traktExternalId.shouldNotBeNull()
    }

    @Test
    fun `should write followed shows and simkl external id given simkl show resolved via imdb id`() = runTest(testDispatcher) {
        val store = buildStore { simklSource }
        fakeTmdbShowsSource.setFindShowByExternalId(ApiResponse.Success(TMDB_ID))
        simklSource.setWatchlist(
            listOf(
                RemoteFollowedShow(
                    tmdbId = null,
                    imdbId = IMDB_ID,
                    providerShowId = SIMKL_ID,
                    provider = SyncProviderSource.SIMKL,
                    title = SHOW_TITLE,
                    year = 2021,
                    followedAt = FOLLOWED_AT,
                ),
            ),
        )
        fakeTmdbDetailsSource.delegate.setDefaultShowDetails(
            ApiResponse.Success(
                buildMinimalTmdbDetailsResponse(
                    id = TMDB_ID.toInt(),
                    name = SHOW_TITLE,
                    posterPath = null,
                    backdropPath = null,
                ),
            ),
        )

        store.stream(StoreReadRequest.fresh(LibrarySortOption.ADDED_DESC)).test {
            awaitItem()
            awaitItem()
            cancelAndConsumeRemainingEvents()
        }

        val tvshow = database.tvShowQueries.tvshowByTmdbId(Id<TmdbId>(TMDB_ID)).executeAsOneOrNull()
        tvshow.shouldNotBeNull()

        val showId = database.tvShowQueries.getShowIdByTmdbId(Id<TmdbId>(TMDB_ID)).executeAsOneOrNull()
        showId.shouldNotBeNull()
        val followedCount = database.followedShowsQueries.countEntries().executeAsOne()
        followedCount shouldBe 1L

        val simklExternalId = database.tvshowExternalIdQueries.showIdForExternalId(
            provider = Provider.SIMKL,
            externalId = SIMKL_ID,
        ).executeAsOneOrNull()
        simklExternalId.shouldNotBeNull()

        val traktExternalId = database.tvshowExternalIdQueries.showIdForExternalId(
            provider = Provider.TRAKT,
            externalId = TRAKT_ID.toString(),
        ).executeAsOneOrNull()
        traktExternalId.shouldBeNull()
    }

    @Test
    fun `should skip show given no tmdb id and imdb lookup returns null`() = runTest(testDispatcher) {
        val store = buildStore { simklSource }
        fakeTmdbShowsSource.setFindShowByExternalId(ApiResponse.Success(null))
        simklSource.setWatchlist(
            listOf(
                RemoteFollowedShow(
                    tmdbId = null,
                    imdbId = IMDB_ID,
                    providerShowId = SIMKL_ID,
                    provider = SyncProviderSource.SIMKL,
                    title = SHOW_TITLE,
                    year = 2021,
                    followedAt = FOLLOWED_AT,
                ),
            ),
        )

        store.stream(StoreReadRequest.fresh(LibrarySortOption.ADDED_DESC)).test {
            awaitItem()
            awaitItem()
            cancelAndConsumeRemainingEvents()
        }

        val tvshow = database.tvShowQueries.tvshowByTmdbId(Id<TmdbId>(TMDB_ID)).executeAsOneOrNull()
        tvshow.shouldBeNull()

        val followedCount = database.followedShowsQueries.countEntries().executeAsOne()
        followedCount shouldBe 0L
    }

    @Test
    fun `should keep followed show given imdb lookup fails`() = runTest(testDispatcher) {
        val store = buildStore { simklSource }
        insertFollowedShow(tmdbId = TMDB_ID)
        fakeTmdbShowsSource.setFindShowByExternalId(
            ApiResponse.Error.HttpError(code = 500, errorBody = null, errorMessage = "Server error"),
        )
        simklSource.setWatchlist(
            listOf(
                RemoteFollowedShow(
                    tmdbId = null,
                    imdbId = IMDB_ID,
                    providerShowId = SIMKL_ID,
                    provider = SyncProviderSource.SIMKL,
                    title = SHOW_TITLE,
                    year = 2021,
                    followedAt = FOLLOWED_AT,
                ),
            ),
        )

        store.stream(StoreReadRequest.fresh(LibrarySortOption.ADDED_DESC)).test {
            awaitItem()
            awaitItem()
            cancelAndConsumeRemainingEvents()
        }

        followedShowsDao.entryWithTmdbId(TMDB_ID).shouldNotBeNull()
        followedShowsDao.entryWithTmdbId(TMDB_ID)?.pendingAction shouldBe PendingAction.NOTHING
    }

    @Test
    fun `should save the other shows given the imdb lookup for one show fails`() = runTest(testDispatcher) {
        val store = buildStore { simklSource }
        insertFollowedShow(tmdbId = TMDB_ID)
        insertFollowedShow(tmdbId = UNLISTED_TMDB_ID)
        fakeTmdbShowsSource.setFindShowByExternalId(
            ApiResponse.Error.HttpError(code = 500, errorBody = null, errorMessage = "Server error"),
        )
        fakeTmdbDetailsSource.delegate.setDefaultShowDetails(
            ApiResponse.Success(
                buildMinimalTmdbDetailsResponse(
                    id = OTHER_TMDB_ID.toInt(),
                    name = OTHER_SHOW_TITLE,
                    posterPath = null,
                    backdropPath = null,
                ),
            ),
        )
        simklSource.setWatchlist(
            listOf(
                RemoteFollowedShow(
                    tmdbId = null,
                    imdbId = IMDB_ID,
                    providerShowId = SIMKL_ID,
                    provider = SyncProviderSource.SIMKL,
                    title = SHOW_TITLE,
                    year = 2021,
                    followedAt = FOLLOWED_AT,
                ),
                RemoteFollowedShow(
                    tmdbId = OTHER_TMDB_ID,
                    imdbId = null,
                    providerShowId = OTHER_SIMKL_ID,
                    provider = SyncProviderSource.SIMKL,
                    title = OTHER_SHOW_TITLE,
                    year = 2022,
                    followedAt = FOLLOWED_AT,
                ),
            ),
        )

        store.stream(StoreReadRequest.fresh(LibrarySortOption.ADDED_DESC)).test {
            awaitItem()
            awaitItem()
            cancelAndConsumeRemainingEvents()
        }

        database.tvShowQueries.tvshowByTmdbId(Id<TmdbId>(OTHER_TMDB_ID)).executeAsOneOrNull().shouldNotBeNull()
        followedShowsDao.entryWithTmdbId(OTHER_TMDB_ID).shouldNotBeNull()
        followedShowsDao.entryWithTmdbId(TMDB_ID).shouldNotBeNull()
        followedShowsDao.entryWithTmdbId(UNLISTED_TMDB_ID).shouldNotBeNull()
        fakeRequestManager.upsertCalled shouldBe false
        fakeActivitySync.markSyncedToCalls() shouldBe emptyList()
    }

    @Test
    fun `should not attach trakt external id given simkl show resolved via tmdb id`() = runTest(testDispatcher) {
        val store = buildStore { simklSource }
        simklSource.setWatchlist(
            listOf(
                RemoteFollowedShow(
                    tmdbId = TMDB_ID,
                    imdbId = IMDB_ID,
                    providerShowId = SIMKL_ID,
                    provider = SyncProviderSource.SIMKL,
                    title = SHOW_TITLE,
                    year = 2021,
                    followedAt = FOLLOWED_AT,
                ),
            ),
        )
        fakeTmdbDetailsSource.delegate.setDefaultShowDetails(
            ApiResponse.Success(
                buildMinimalTmdbDetailsResponse(
                    id = TMDB_ID.toInt(),
                    name = SHOW_TITLE,
                    posterPath = null,
                    backdropPath = null,
                ),
            ),
        )

        store.stream(StoreReadRequest.fresh(LibrarySortOption.ADDED_DESC)).test {
            awaitItem()
            awaitItem()
            cancelAndConsumeRemainingEvents()
        }

        val followedCount = database.followedShowsQueries.countEntries().executeAsOne()
        followedCount shouldBe 1L

        val simklExternalId = database.tvshowExternalIdQueries.showIdForExternalId(
            provider = Provider.SIMKL,
            externalId = SIMKL_ID,
        ).executeAsOneOrNull()
        simklExternalId.shouldNotBeNull()

        val traktExternalId = database.tvshowExternalIdQueries.showIdForExternalId(
            provider = Provider.TRAKT,
            externalId = TRAKT_ID.toString(),
        ).executeAsOneOrNull()
        traktExternalId.shouldBeNull()
    }

    @Test
    fun `should keep the unfollow given the library pull lists a show the user unfollowed`() = runTest(testDispatcher) {
        val store = buildStore { traktSource }
        insertFollowedShow(tmdbId = TMDB_ID, pendingAction = PendingAction.DELETE)
        traktSource.setWatchlist(listOf(watchlistShow()))
        fakeTmdbDetailsSource.delegate.setDefaultShowDetails(ApiResponse.Success(minimalTmdbDetails()))

        store.stream(StoreReadRequest.fresh(LibrarySortOption.ADDED_DESC)).test {
            awaitItem()
            awaitItem()
            cancelAndConsumeRemainingEvents()
        }

        followedShowsDao.entryWithTmdbId(TMDB_ID)?.pendingAction shouldBe PendingAction.DELETE
        database.followedShowsQueries.followedShows().executeAsList() shouldBe emptyList()
    }

    @Test
    fun `should save the show details given the library pull lists a show the user unfollowed`() = runTest(testDispatcher) {
        val store = buildStore { traktSource }
        insertFollowedShow(tmdbId = TMDB_ID, pendingAction = PendingAction.DELETE)
        traktSource.setWatchlist(listOf(watchlistShow()))
        fakeTmdbDetailsSource.delegate.setDefaultShowDetails(ApiResponse.Success(minimalTmdbDetails()))

        store.stream(StoreReadRequest.fresh(LibrarySortOption.ADDED_DESC)).test {
            awaitItem()
            awaitItem()
            cancelAndConsumeRemainingEvents()
        }

        database.tvShowQueries.tvshowByTmdbId(Id<TmdbId>(TMDB_ID)).executeAsOne().year shouldBe "2022"
        followedShowsDao.entryWithTmdbId(TMDB_ID)?.pendingAction shouldBe PendingAction.DELETE
    }

    @Test
    fun `should save the show as followed given the library pull lists a show with a pending upload`() = runTest(testDispatcher) {
        val store = buildStore { traktSource }
        insertFollowedShow(tmdbId = TMDB_ID, pendingAction = PendingAction.UPLOAD)
        traktSource.setWatchlist(listOf(watchlistShow()))
        fakeTmdbDetailsSource.delegate.setDefaultShowDetails(ApiResponse.Success(minimalTmdbDetails()))

        store.stream(StoreReadRequest.fresh(LibrarySortOption.ADDED_DESC)).test {
            awaitItem()
            awaitItem()
            cancelAndConsumeRemainingEvents()
        }

        followedShowsDao.entryWithTmdbId(TMDB_ID)?.pendingAction shouldBe PendingAction.NOTHING
        database.followedShowsQueries.followedShows().executeAsList().map { it.show_id.id } shouldBe listOf(TMDB_ID)
    }

    @Test
    fun `should save the show as followed given the library pull lists a followed show`() = runTest(testDispatcher) {
        val store = buildStore { traktSource }
        insertFollowedShow(tmdbId = TMDB_ID, pendingAction = PendingAction.NOTHING)
        traktSource.setWatchlist(listOf(watchlistShow()))
        fakeTmdbDetailsSource.delegate.setDefaultShowDetails(ApiResponse.Success(minimalTmdbDetails()))

        store.stream(StoreReadRequest.fresh(LibrarySortOption.ADDED_DESC)).test {
            awaitItem()
            awaitItem()
            cancelAndConsumeRemainingEvents()
        }

        followedShowsDao.entryWithTmdbId(TMDB_ID)?.pendingAction shouldBe PendingAction.NOTHING
        followedShowsDao.entryWithTmdbId(TMDB_ID)?.followedAt shouldBe FOLLOWED_AT
        database.followedShowsQueries.followedShows().executeAsList().map { it.show_id.id } shouldBe listOf(TMDB_ID)
    }

    @Test
    fun `should keep the followed show given the trakt library pull does not list a show with a watched episode`() = runTest(testDispatcher) {
        val store = buildStore { traktSource }
        insertFollowedShow(tmdbId = TMDB_ID)
        insertWatchedEpisode(tmdbId = TMDB_ID)

        store.stream(StoreReadRequest.fresh(LibrarySortOption.ADDED_DESC)).test {
            awaitItem()
            awaitItem()
            cancelAndConsumeRemainingEvents()
        }

        followedShowsDao.entryWithTmdbId(TMDB_ID)?.pendingAction shouldBe PendingAction.NOTHING
        database.followedShowsQueries.followedShows().executeAsList().map { it.show_id.id } shouldBe listOf(TMDB_ID)
    }

    @Test
    fun `should delete the followed show given the trakt library pull does not list a show with no watched episode`() = runTest(testDispatcher) {
        val store = buildStore { traktSource }
        insertFollowedShow(tmdbId = TMDB_ID)

        store.stream(StoreReadRequest.fresh(LibrarySortOption.ADDED_DESC)).test {
            awaitItem()
            awaitItem()
            cancelAndConsumeRemainingEvents()
        }

        followedShowsDao.entryWithTmdbId(TMDB_ID).shouldBeNull()
    }

    @Test
    fun `should delete the followed show given the trakt library pull does not list a show with only a watched special`() = runTest(testDispatcher) {
        val store = buildStore { traktSource }
        insertFollowedShow(tmdbId = TMDB_ID)
        insertWatchedEpisode(tmdbId = TMDB_ID, seasonNumber = 0L)

        store.stream(StoreReadRequest.fresh(LibrarySortOption.ADDED_DESC)).test {
            awaitItem()
            awaitItem()
            cancelAndConsumeRemainingEvents()
        }

        followedShowsDao.entryWithTmdbId(TMDB_ID).shouldBeNull()
    }

    @Test
    fun `should delete the followed show given the trakt library pull does not list a show with only an unwatched episode`() = runTest(testDispatcher) {
        val store = buildStore { traktSource }
        insertFollowedShow(tmdbId = TMDB_ID)
        insertWatchedEpisode(tmdbId = TMDB_ID, pendingAction = "DELETE")

        store.stream(StoreReadRequest.fresh(LibrarySortOption.ADDED_DESC)).test {
            awaitItem()
            awaitItem()
            cancelAndConsumeRemainingEvents()
        }

        followedShowsDao.entryWithTmdbId(TMDB_ID).shouldBeNull()
    }

    @Test
    fun `should delete the followed show given the simkl library pull does not list a show with a watched episode`() = runTest(testDispatcher) {
        val store = buildStore { simklSource }
        insertFollowedShow(tmdbId = TMDB_ID)
        insertWatchedEpisode(tmdbId = TMDB_ID)

        store.stream(StoreReadRequest.fresh(LibrarySortOption.ADDED_DESC)).test {
            awaitItem()
            awaitItem()
            cancelAndConsumeRemainingEvents()
        }

        followedShowsDao.entryWithTmdbId(TMDB_ID).shouldBeNull()
    }

    @Test
    fun `should keep the followed shows given the trakt library pull does not list them and the watched history is not imported`() = runTest(testDispatcher) {
        val store = buildStore { traktSource }
        insertFollowedShow(tmdbId = TMDB_ID)
        insertFollowedShow(tmdbId = OTHER_TMDB_ID)
        insertWatchedEpisode(tmdbId = OTHER_TMDB_ID, pendingAction = "DELETE")
        fakeActivitySync.setRemoteTimestamp(ActivityType.EPISODES_WATCHED, FOLLOWED_AT)

        store.stream(StoreReadRequest.fresh(LibrarySortOption.ADDED_DESC)).test {
            awaitItem()
            awaitItem()
            cancelAndConsumeRemainingEvents()
        }

        followedShowsDao.entryWithTmdbId(TMDB_ID).shouldNotBeNull()
        followedShowsDao.entryWithTmdbId(OTHER_TMDB_ID).shouldNotBeNull()
    }

    @Test
    fun `should delete the followed show given the trakt library pull does not list it and the watched history is imported`() = runTest(testDispatcher) {
        val store = buildStore { traktSource }
        insertFollowedShow(tmdbId = TMDB_ID)
        fakeActivitySync.setRemoteTimestamp(ActivityType.EPISODES_WATCHED, FOLLOWED_AT)
        fakeActivitySync.setCheckpoint(
            consumerId = ActivitySyncTypes.BULK_WATCHED_EPISODES,
            activityType = ActivityType.EPISODES_WATCHED,
            instant = FOLLOWED_AT,
        )

        store.stream(StoreReadRequest.fresh(LibrarySortOption.ADDED_DESC)).test {
            awaitItem()
            awaitItem()
            cancelAndConsumeRemainingEvents()
        }

        followedShowsDao.entryWithTmdbId(TMDB_ID).shouldBeNull()
    }

    @Test
    fun `should delete the followed show given the simkl library pull does not list it and the watched history is not imported`() = runTest(testDispatcher) {
        val store = buildStore { simklSource }
        insertFollowedShow(tmdbId = TMDB_ID)
        fakeActivitySync.setRemoteTimestamp(ActivityType.EPISODES_WATCHED, FOLLOWED_AT)

        store.stream(StoreReadRequest.fresh(LibrarySortOption.ADDED_DESC)).test {
            awaitItem()
            awaitItem()
            cancelAndConsumeRemainingEvents()
        }

        followedShowsDao.entryWithTmdbId(TMDB_ID).shouldBeNull()
    }

    @Test
    fun `should replace the synced dropped shows with the provider list given a pull`() = runTest(testDispatcher) {
        val store = buildStore { traktSource }
        insertShow(tmdbId = TMDB_ID)
        insertShow(tmdbId = OTHER_TMDB_ID)
        insertShow(tmdbId = UNLISTED_TMDB_ID)
        droppedShowsDao.upsert(DroppedShowEntry(showId = UNLISTED_TMDB_ID, droppedAt = LOCAL_FOLLOWED_AT))
        traktSource.setDroppedShows(
            listOf(
                RemoteDroppedShow(tmdbId = TMDB_ID, droppedAt = FOLLOWED_AT),
                RemoteDroppedShow(tmdbId = OTHER_TMDB_ID, droppedAt = FOLLOWED_AT),
            ),
        )

        store.pull()

        droppedShowsDao.getEntryWithTmdbId(TMDB_ID).shouldNotBeNull().droppedAt shouldBe FOLLOWED_AT
        droppedShowsDao.getEntryWithTmdbId(OTHER_TMDB_ID).shouldNotBeNull().pendingAction shouldBe PendingAction.NOTHING
        droppedShowsDao.getEntryWithTmdbId(UNLISTED_TMDB_ID).shouldBeNull()
        droppedShowRows() shouldBe listOf(
            internalShowId(TMDB_ID) to PendingAction.NOTHING,
            internalShowId(OTHER_TMDB_ID) to PendingAction.NOTHING,
        )
    }

    @Test
    fun `should keep the dropped shows that wait for upload or removal given a pull that does not list them`() = runTest(testDispatcher) {
        val store = buildStore { traktSource }
        insertShow(tmdbId = TMDB_ID)
        insertShow(tmdbId = OTHER_TMDB_ID)
        droppedShowsDao.upsert(DroppedShowEntry(showId = TMDB_ID, droppedAt = LOCAL_FOLLOWED_AT, pendingAction = PendingAction.UPLOAD))
        droppedShowsDao.upsert(DroppedShowEntry(showId = OTHER_TMDB_ID, droppedAt = LOCAL_FOLLOWED_AT, pendingAction = PendingAction.DELETE))

        store.pull()

        droppedShowsDao.getEntryWithTmdbId(TMDB_ID).shouldNotBeNull().pendingAction shouldBe PendingAction.UPLOAD
        droppedShowsDao.getEntryWithTmdbId(OTHER_TMDB_ID).shouldNotBeNull().pendingAction shouldBe PendingAction.DELETE
        droppedShowRows() shouldBe listOf(
            internalShowId(TMDB_ID) to PendingAction.UPLOAD,
            internalShowId(OTHER_TMDB_ID) to PendingAction.DELETE,
        )
    }

    @Test
    fun `should skip a dropped show given the show has no local row`() = runTest(testDispatcher) {
        val store = buildStore { traktSource }
        traktSource.setDroppedShows(listOf(RemoteDroppedShow(tmdbId = UNLISTED_TMDB_ID, droppedAt = FOLLOWED_AT)))

        store.pull()

        droppedShowRows() shouldBe emptyList()
        database.tvShowQueries.tvshowByTmdbId(Id<TmdbId>(UNLISTED_TMDB_ID)).executeAsOneOrNull().shouldBeNull()
    }

    @Test
    fun `should not request show details given the provider lists a dropped show`() = runTest(testDispatcher) {
        val store = buildStore { traktSource }
        insertShow(tmdbId = OTHER_TMDB_ID)
        traktSource.setDroppedShows(listOf(RemoteDroppedShow(tmdbId = OTHER_TMDB_ID, droppedAt = FOLLOWED_AT)))

        store.pull()

        fakeTmdbDetailsSource.requestedIds() shouldBe emptyList()
    }

    @Test
    fun `should delete the followed show given the trakt library pull lists a show with a watched episode as dropped`() = runTest(testDispatcher) {
        val store = buildStore { traktSource }
        insertFollowedShow(tmdbId = TMDB_ID)
        insertWatchedEpisode(tmdbId = TMDB_ID)
        traktSource.setDroppedShows(listOf(RemoteDroppedShow(tmdbId = TMDB_ID, droppedAt = FOLLOWED_AT)))

        store.pull()

        followedShowsDao.entryWithTmdbId(TMDB_ID).shouldBeNull()
        droppedShowsDao.getEntryWithTmdbId(TMDB_ID).shouldNotBeNull().pendingAction shouldBe PendingAction.NOTHING
    }

    @Test
    fun `should replace the synced dropped shows and keep the followed show given the lookup of a followed show by its IMDb id fails`() =
        runTest(testDispatcher) {
            val store = buildStore { traktSource }
            insertFollowedShow(tmdbId = TMDB_ID)
            insertShow(tmdbId = OTHER_TMDB_ID)
            insertShow(tmdbId = UNLISTED_TMDB_ID)
            droppedShowsDao.upsert(DroppedShowEntry(showId = UNLISTED_TMDB_ID, droppedAt = LOCAL_FOLLOWED_AT))
            fakeTmdbShowsSource.setFindShowByExternalId(
                ApiResponse.Error.HttpError(code = 500, errorBody = null, errorMessage = "Server error"),
            )
            traktSource.setWatchlist(
                listOf(
                    RemoteFollowedShow(
                        tmdbId = null,
                        imdbId = IMDB_ID,
                        providerShowId = TRAKT_ID.toString(),
                        provider = SyncProviderSource.TRAKT,
                        title = OTHER_SHOW_TITLE,
                        year = 2021,
                        followedAt = FOLLOWED_AT,
                    ),
                ),
            )
            traktSource.setDroppedShows(listOf(RemoteDroppedShow(tmdbId = OTHER_TMDB_ID, droppedAt = FOLLOWED_AT)))

            store.pull()

            droppedShowRows() shouldBe listOf(internalShowId(OTHER_TMDB_ID) to PendingAction.NOTHING)
            followedShowsDao.entryWithTmdbId(TMDB_ID).shouldNotBeNull().pendingAction shouldBe PendingAction.NOTHING
        }

    private fun internalShowId(tmdbId: Long): Long =
        database.tvShowQueries.getShowIdByTmdbId(Id<TmdbId>(tmdbId)).executeAsOne().id

    private fun droppedShowRows(): List<Pair<Long, PendingAction>> = sqlDriver.executeQuery(
        identifier = null,
        sql = "SELECT show_id, pending_action FROM dropped_shows ORDER BY show_id",
        mapper = { cursor ->
            val rows = mutableListOf<Pair<Long, PendingAction>>()
            while (cursor.next().value) {
                rows += cursor.getLong(0)!! to PendingAction.fromValue(cursor.getString(1)!!)
            }
            QueryResult.Value(rows)
        },
        parameters = 0,
    ).value

    private suspend fun LibraryStore.pull() {
        stream(StoreReadRequest.fresh(LibrarySortOption.ADDED_DESC)).test {
            awaitItem()
            awaitItem()
            cancelAndConsumeRemainingEvents()
        }
    }

    private fun insertShow(tmdbId: Long) {
        database.tvShowQueries.upsert(
            tmdb_id = Id<TmdbId>(tmdbId),
            name = SHOW_TITLE,
            overview = "",
            language = null,
            year = null,
            ratings = 0.0,
            vote_count = 0,
            genres = null,
            status = null,
            episode_numbers = null,
            season_numbers = null,
            poster_path = null,
            backdrop_path = null,
        )
        showIdForTraktId(traktId = tmdbId + TRAKT_ID, tmdbId = tmdbId)
    }

    private fun watchlistShow(): RemoteFollowedShow = RemoteFollowedShow(
        tmdbId = TMDB_ID,
        imdbId = IMDB_ID,
        providerShowId = TRAKT_ID.toString(),
        provider = SyncProviderSource.TRAKT,
        title = SHOW_TITLE,
        year = 2022,
        followedAt = FOLLOWED_AT,
    )

    private fun minimalTmdbDetails(): TmdbShowDetailsResponse = buildMinimalTmdbDetailsResponse(
        id = TMDB_ID.toInt(),
        name = SHOW_TITLE,
        posterPath = null,
        backdropPath = null,
    )

    private fun insertFollowedShow(tmdbId: Long, pendingAction: PendingAction = PendingAction.NOTHING) {
        database.tvShowQueries.upsert(
            tmdb_id = Id<TmdbId>(tmdbId),
            name = SHOW_TITLE,
            overview = "",
            language = null,
            year = null,
            ratings = 0.0,
            vote_count = 0,
            genres = null,
            status = null,
            episode_numbers = null,
            season_numbers = null,
            poster_path = null,
            backdrop_path = null,
        )
        showIdForTraktId(traktId = TRAKT_ID, tmdbId = tmdbId)
        followedShowsDao.upsert(
            FollowedShowEntry(
                showId = tmdbId,
                tmdbId = tmdbId,
                followedAt = LOCAL_FOLLOWED_AT,
                pendingAction = pendingAction,
            ),
        )
    }

    private fun insertWatchedEpisode(tmdbId: Long, seasonNumber: Long = 1L, pendingAction: String = "NOTHING") {
        database.watchedEpisodesQueries.markAsWatched(
            show_id = database.tvShowQueries.getShowIdByTmdbId(Id<TmdbId>(tmdbId)).executeAsOne(),
            episode_id = null,
            season_number = seasonNumber,
            episode_number = 1L,
            watched_at = FOLLOWED_AT.toEpochMilliseconds(),
            pending_action = pendingAction,
        )
    }

    private companion object {
        private const val TMDB_ID = 42L
        private const val OTHER_TMDB_ID = 43L
        private const val UNLISTED_TMDB_ID = 44L
        private const val TRAKT_ID = 1001L
        private const val OTHER_SIMKL_ID = "583437"
        private const val SIMKL_ID = "583436"
        private const val IMDB_ID = "tt1234567"
        private const val OTHER_SHOW_TITLE = "Other Show"
        private const val SHOW_TITLE = "Test Show"
        private val FOLLOWED_AT = Instant.parse("2025-03-01T00:00:00Z")
        private val LOCAL_FOLLOWED_AT = Instant.parse("2025-01-01T00:00:00Z")
    }
}

private class ImmediateTransactionRunner : DatabaseTransactionRunner {
    override fun <T> invoke(block: () -> T): T = block()
}

private class FakeLibrarySource(
    override val provider: SyncProviderSource,
    override val isRemovingShowWhenEpisodeWatched: Boolean,
) : LibraryRemoteDataSource {

    private var watchlistShows: List<RemoteFollowedShow> = emptyList()
    private var droppedShows: List<RemoteDroppedShow> = emptyList()

    fun setWatchlist(shows: List<RemoteFollowedShow>) {
        watchlistShows = shows
    }

    fun setDroppedShows(shows: List<RemoteDroppedShow>) {
        droppedShows = shows
    }

    override suspend fun getLibrary(): ApiResponse<RemoteLibrary> =
        ApiResponse.Success(RemoteLibrary(followedShows = watchlistShows, droppedShows = droppedShows))

    override suspend fun addToWatchlist(shows: List<WatchlistShowIds>): ApiResponse<WatchlistSyncResult> =
        ApiResponse.Success(WatchlistSyncResult(notFoundCount = 0))

    override suspend fun removeFromWatchlist(shows: List<WatchlistShowIds>): ApiResponse<WatchlistSyncResult> =
        ApiResponse.Success(WatchlistSyncResult(notFoundCount = 0))

    override suspend fun addToDroppedShows(shows: List<WatchlistShowIds>): ApiResponse<WatchlistSyncResult> =
        ApiResponse.Success(WatchlistSyncResult(notFoundCount = 0))

    override suspend fun removeFromDroppedShows(shows: List<WatchlistShowIds>): ApiResponse<WatchlistSyncResult> =
        ApiResponse.Success(WatchlistSyncResult(notFoundCount = 0))
}

private class RecordingTmdbShowDetailsSource(
    val delegate: FakeTmdbShowDetailsNetworkDataSource,
) : TmdbShowDetailsNetworkDataSource by delegate {

    private val requestedIds = mutableListOf<Long>()

    fun requestedIds(): List<Long> = requestedIds

    override suspend fun getShowDetails(id: Long): ApiResponse<TmdbShowDetailsResponse> {
        requestedIds += id
        return delegate.getShowDetails(id)
    }
}

private fun buildMinimalTmdbDetailsResponse(
    id: Int,
    name: String,
    posterPath: String?,
    backdropPath: String?,
): TmdbShowDetailsResponse = TmdbShowDetailsResponse(
    adult = false,
    backdropPath = backdropPath,
    episodeRunTime = arrayListOf(),
    firstAirDate = null,
    genres = arrayListOf(),
    id = id,
    lastAirDate = null,
    lastEpisodeToAir = null,
    name = name,
    nextEpisodeToAir = null,
    networks = arrayListOf(NetworksResponse(id = 1, name = "Test Network")),
    numberOfEpisodes = 0,
    numberOfSeasons = 0,
    overview = "",
    popularity = 0.0,
    posterPath = posterPath,
    seasons = arrayListOf(),
    status = "Returning Series",
    voteAverage = 0.0,
    voteCount = 0,
    videos = VideosResponse(results = arrayListOf()),
    credits = CreditsResponse(cast = arrayListOf()),
    originalLanguage = "en",
)
