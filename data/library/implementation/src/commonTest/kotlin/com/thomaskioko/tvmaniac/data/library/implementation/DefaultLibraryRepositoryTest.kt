package com.thomaskioko.tvmaniac.data.library.implementation

import app.cash.turbine.test
import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.accountmanager.testing.FakeAccountManager
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeLogger
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.core.networkutil.api.model.SyncError
import com.thomaskioko.tvmaniac.core.networkutil.api.model.SyncException
import com.thomaskioko.tvmaniac.data.library.LibraryRemoteDataSource
import com.thomaskioko.tvmaniac.data.library.model.RemoteDroppedShow
import com.thomaskioko.tvmaniac.data.library.model.RemoteFollowedShow
import com.thomaskioko.tvmaniac.data.library.model.RemoteLibrary
import com.thomaskioko.tvmaniac.data.library.model.WatchlistShowIds
import com.thomaskioko.tvmaniac.data.library.model.WatchlistSyncResult
import com.thomaskioko.tvmaniac.data.library.testing.FakeLibraryRemoteDataSource
import com.thomaskioko.tvmaniac.data.watchproviders.api.WatchProviderDao
import com.thomaskioko.tvmaniac.database.test.BaseDatabaseTest
import com.thomaskioko.tvmaniac.datastore.testing.FakeDatastoreRepository
import com.thomaskioko.tvmaniac.db.DbTransactionRunner
import com.thomaskioko.tvmaniac.db.WatchProviders
import com.thomaskioko.tvmaniac.db.WatchProvidersByShowId
import com.thomaskioko.tvmaniac.db.Watch_providers
import com.thomaskioko.tvmaniac.followedshows.api.DroppedShowEntry
import com.thomaskioko.tvmaniac.followedshows.api.FollowedShowEntry
import com.thomaskioko.tvmaniac.followedshows.api.PendingAction
import com.thomaskioko.tvmaniac.followedshows.testing.FakeDroppedShowsDao
import com.thomaskioko.tvmaniac.followedshows.testing.FakeFollowedShowsDao
import com.thomaskioko.tvmaniac.followedshows.testing.PendingActionChange
import com.thomaskioko.tvmaniac.requestmanager.testing.FakeRequestManagerRepository
import com.thomaskioko.tvmaniac.shows.api.ShowResolveOutcome
import com.thomaskioko.tvmaniac.shows.testing.FakeShowReconciler
import com.thomaskioko.tvmaniac.shows.testing.FakeTvShowsDao
import com.thomaskioko.tvmaniac.syncactivity.testing.FakeActivitySyncRepository
import com.thomaskioko.tvmaniac.syncstate.testing.FakeSyncObserver
import com.thomaskioko.tvmaniac.tmdb.testing.FakeTmdbShowDetailsNetworkDataSource
import com.thomaskioko.tvmaniac.util.testing.FakeDateTimeProvider
import com.thomaskioko.tvmaniac.util.testing.FakeFormatterUtil
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Instant
import com.thomaskioko.tvmaniac.syncstate.api.SyncError as SyncStateError

@OptIn(ExperimentalCoroutinesApi::class)
internal class DefaultLibraryRepositoryTest : BaseDatabaseTest() {

    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = AppCoroutineDispatchers(
        main = testDispatcher,
        io = testDispatcher,
        computation = testDispatcher,
        databaseWrite = testDispatcher,
        databaseRead = testDispatcher,
    )

    private val fakeAccountManager = FakeAccountManager()
    private val fakeSyncObserver = FakeSyncObserver()
    private val fakeRemoteSource = FakeLibraryRemoteDataSource()

    private val followedShowsDao = FakeFollowedShowsDao()
    private val droppedShowsDao = FakeDroppedShowsDao()
    private val showReconciler = FakeShowReconciler()
    private var droppedUploads: List<DroppedShowEntry> = emptyList()
    private var droppedDeletes: List<DroppedShowEntry> = emptyList()
    private lateinit var repository: DefaultLibraryRepository
    private var activeSource: LibraryRemoteDataSource = fakeRemoteSource

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeAccountManager.setActiveProvider(SyncProviderSource.TRAKT)
        listOf(TMDB_ID, OTHER_TMDB_ID, THIRD_TMDB_ID).forEach { tmdbId ->
            showReconciler.setOutcome(tmdbId = tmdbId, imdbId = null, outcome = Result.success(ShowResolveOutcome.Resolved(tmdbId)))
        }
        val requestManager = FakeRequestManagerRepository(initialRequestValid = false)
        val transactionRunner = DbTransactionRunner(database)
        val formatterUtil = FakeFormatterUtil()
        val libraryDao = DefaultLibraryDao(
            database = database,
            dispatchers = dispatchers,
            dateTimeProvider = FakeDateTimeProvider(),
        )
        val libraryStore = LibraryStore(
            activeSource = { activeSource },
            tmdbDataSource = FakeTmdbShowDetailsNetworkDataSource(),
            followedShowsDao = followedShowsDao,
            droppedShowsDao = droppedShowsDao,
            libraryDao = libraryDao,
            tvShowsDao = FakeTvShowsDao(),
            requestManagerRepository = requestManager,
            syncRepository = FakeActivitySyncRepository(),
            transactionRunner = transactionRunner,
            showReconciler = showReconciler,
            formatterUtil = formatterUtil,
            dispatchers = dispatchers,
        )
        repository = DefaultLibraryRepository(
            libraryDao = libraryDao,
            watchProviderDao = EmptyWatchProviderDao(),
            libraryStore = libraryStore,
            datastoreRepository = FakeDatastoreRepository(),
            followedShowsDao = followedShowsDao,
            droppedShowsDao = droppedShowsDao,
            activeSource = { activeSource },
            accountManager = fakeAccountManager,
            requestManagerRepository = requestManager,
            transactionRunner = transactionRunner,
            formatterUtil = formatterUtil,
            syncObserver = fakeSyncObserver,
            logger = FakeLogger(),
            syncMutex = Mutex(),
        )
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        closeDb()
    }

    @Test
    fun `should keep show followed given show is followed while library fetch is in flight`() = runTest(testDispatcher) {
        val entered = CompletableDeferred<Unit>()
        val gate = CompletableDeferred<Unit>()
        activeSource = GatedLibrarySource(entered = entered, gate = gate)

        val fetch = launch { repository.syncLibrary(forceRefresh = true) }
        entered.await()

        insertFollowedShow(tmdbId = TMDB_ID, pendingAction = PendingAction.UPLOAD)
        val push = launch { repository.syncPendingFollowedShows() }
        advanceUntilIdle()

        followedShowsDao.entryWithTmdbId(TMDB_ID)?.pendingAction shouldBe PendingAction.UPLOAD

        gate.complete(Unit)
        advanceUntilIdle()
        fetch.join()
        push.join()

        followedShowsDao.entryWithTmdbId(TMDB_ID).shouldNotBeNull()
        followedShowsDao.entryWithTmdbId(TMDB_ID)?.pendingAction shouldBe PendingAction.NOTHING
    }

    @Test
    fun `should report the rejected follow and keep it pending given the provider does not find a followed show`() = runTest(testDispatcher) {
        fakeRemoteSource.setAddResponse(ApiResponse.Success(WatchlistSyncResult(notFoundCount = 1, notFoundTmdbIds = setOf(TMDB_ID))))
        insertFollowedShow(tmdbId = TMDB_ID, pendingAction = PendingAction.UPLOAD)

        fakeSyncObserver.errors.test {
            repository.syncPendingFollowedShows()

            val error = awaitItem().shouldBeInstanceOf<SyncStateError.FollowRejected>()
            error.showCount shouldBe 1
            val syncError = error.cause.shouldBeInstanceOf<SyncException>().syncError
            syncError.shouldBeInstanceOf<SyncError.Permanent.NotFound>()
        }

        followedShowsDao.entryWithTmdbId(TMDB_ID)?.pendingAction shouldBe PendingAction.UPLOAD
    }

    @Test
    fun `should mark only the accepted follow as synced given the provider does not find one of two followed shows`() = runTest(testDispatcher) {
        fakeRemoteSource.setAddResponse(ApiResponse.Success(WatchlistSyncResult(notFoundCount = 1, notFoundTmdbIds = setOf(TMDB_ID))))
        insertFollowedShow(tmdbId = TMDB_ID, pendingAction = PendingAction.UPLOAD)
        insertFollowedShow(tmdbId = OTHER_TMDB_ID, pendingAction = PendingAction.UPLOAD, traktId = OTHER_TRAKT_ID)

        fakeSyncObserver.errors.test {
            repository.syncPendingFollowedShows()

            awaitItem().shouldBeInstanceOf<SyncStateError.FollowRejected>().showCount shouldBe 1
        }

        followedShowsDao.entryWithTmdbId(TMDB_ID)?.pendingAction shouldBe PendingAction.UPLOAD
        followedShowsDao.entryWithTmdbId(OTHER_TMDB_ID)?.pendingAction shouldBe PendingAction.NOTHING
    }

    @Test
    fun `should keep both follows pending given the provider does not find either followed show`() = runTest(testDispatcher) {
        fakeRemoteSource.setAddResponse(
            ApiResponse.Success(WatchlistSyncResult(notFoundCount = 2, notFoundTmdbIds = setOf(TMDB_ID, OTHER_TMDB_ID))),
        )
        insertFollowedShow(tmdbId = TMDB_ID, pendingAction = PendingAction.UPLOAD)
        insertFollowedShow(tmdbId = OTHER_TMDB_ID, pendingAction = PendingAction.UPLOAD, traktId = OTHER_TRAKT_ID)

        fakeSyncObserver.errors.test {
            repository.syncPendingFollowedShows()

            awaitItem().shouldBeInstanceOf<SyncStateError.FollowRejected>().showCount shouldBe 2
        }

        followedShowsDao.entryWithTmdbId(TMDB_ID)?.pendingAction shouldBe PendingAction.UPLOAD
        followedShowsDao.entryWithTmdbId(OTHER_TMDB_ID)?.pendingAction shouldBe PendingAction.UPLOAD
    }

    @Test
    fun `should mark both follows as synced and report nothing given the provider accepts both followed shows`() = runTest(testDispatcher) {
        insertFollowedShow(tmdbId = TMDB_ID, pendingAction = PendingAction.UPLOAD)
        insertFollowedShow(tmdbId = OTHER_TMDB_ID, pendingAction = PendingAction.UPLOAD, traktId = OTHER_TRAKT_ID)

        fakeSyncObserver.errors.test {
            repository.syncPendingFollowedShows()

            expectNoEvents()
        }

        followedShowsDao.entryWithTmdbId(TMDB_ID)?.pendingAction shouldBe PendingAction.NOTHING
        followedShowsDao.entryWithTmdbId(OTHER_TMDB_ID)?.pendingAction shouldBe PendingAction.NOTHING
    }

    @Test
    fun `should send the rejected follow again and download the library at the next sync given the provider does not find it`() =
        runTest(testDispatcher) {
            fakeRemoteSource.setAddResponse(ApiResponse.Success(WatchlistSyncResult(notFoundCount = 1, notFoundTmdbIds = setOf(TMDB_ID))))
            fakeRemoteSource.setLibrary(RemoteLibrary(followedShows = listOf(remoteFollowedShow(OTHER_TMDB_ID)), droppedShows = emptyList()))
            insertFollowedShow(tmdbId = TMDB_ID, pendingAction = PendingAction.UPLOAD)

            repository.syncLibrary(forceRefresh = true)

            fakeRemoteSource.setLibrary(
                RemoteLibrary(followedShows = listOf(remoteFollowedShow(OTHER_TMDB_ID), remoteFollowedShow(THIRD_TMDB_ID)), droppedShows = emptyList()),
            )
            repository.syncLibrary(forceRefresh = true)

            fakeRemoteSource.addedShows().map { shows -> shows.map { it.tmdbId } } shouldBe listOf(listOf(TMDB_ID), listOf(TMDB_ID))
            followedShowsDao.entryWithTmdbId(TMDB_ID).shouldNotBeNull().pendingAction shouldBe PendingAction.UPLOAD
            followedShowsDao.entryWithTmdbId(THIRD_TMDB_ID).shouldNotBeNull()
        }

    @Test
    fun `should keep the follows pending given the upload request finds the user signed out`() = runTest(testDispatcher) {
        fakeRemoteSource.setAddResponse(ApiResponse.Unauthenticated)
        insertFollowedShow(tmdbId = TMDB_ID, pendingAction = PendingAction.UPLOAD)

        repository.syncPendingFollowedShows()

        followedShowsDao.entryWithTmdbId(TMDB_ID)?.pendingAction shouldBe PendingAction.UPLOAD
    }

    @Test
    fun `should keep the follows pending given the upload request fails with a server error`() = runTest(testDispatcher) {
        fakeRemoteSource.setAddResponse(ApiResponse.Error.HttpError(code = 500, errorBody = null, errorMessage = null))
        insertFollowedShow(tmdbId = TMDB_ID, pendingAction = PendingAction.UPLOAD)

        repository.syncPendingFollowedShows()

        followedShowsDao.entryWithTmdbId(TMDB_ID)?.pendingAction shouldBe PendingAction.UPLOAD
    }

    @Test
    fun `should keep the follows pending given the upload request is cancelled`() = runTest(testDispatcher) {
        val entered = CompletableDeferred<Unit>()
        val gate = CompletableDeferred<Unit>()
        activeSource = GatedWatchlistSource(entered = entered, gate = gate, isHoldingRemoval = false, delegate = fakeRemoteSource)
        insertFollowedShow(tmdbId = TMDB_ID, pendingAction = PendingAction.UPLOAD)

        val push = launch { repository.syncPendingFollowedShows() }
        entered.await()
        push.cancel()
        push.join()

        followedShowsDao.entryWithTmdbId(TMDB_ID)?.pendingAction shouldBe PendingAction.UPLOAD
    }

    @Test
    fun `should send the simkl id given a pending removal of a show with a simkl id`() = runTest(testDispatcher) {
        insertFollowedShow(tmdbId = TMDB_ID, pendingAction = PendingAction.DELETE)
        insertSimklId(tmdbId = TMDB_ID, simklId = SIMKL_ID)

        repository.syncPendingFollowedShows()

        fakeRemoteSource.removedShows().flatten().map { it.simklId } shouldBe listOf(SIMKL_ID)
    }

    @Test
    fun `should send the dropped shows after the followed shows given both are pending`() = runTest(testDispatcher) {
        insertFollowedShow(tmdbId = TMDB_ID, pendingAction = PendingAction.UPLOAD)
        insertFollowedShow(tmdbId = OTHER_TMDB_ID, pendingAction = PendingAction.DELETE, traktId = OTHER_TRAKT_ID)
        insertDroppedShow(tmdbId = OTHER_TMDB_ID, pendingAction = PendingAction.DELETE)
        insertDroppedShow(tmdbId = TMDB_ID, pendingAction = PendingAction.UPLOAD)

        repository.syncPendingFollowedShows()

        fakeRemoteSource.requests() shouldBe listOf(
            "addToWatchlist",
            "removeFromWatchlist",
            "addToDroppedShows",
            "removeFromDroppedShows",
        )
    }

    @Test
    fun `should send the trakt id of the show given a pending dropped show with a trakt id`() = runTest(testDispatcher) {
        insertDroppedShow(tmdbId = TMDB_ID, pendingAction = PendingAction.UPLOAD)

        repository.syncPendingFollowedShows()

        fakeRemoteSource.addedDroppedShows() shouldBe listOf(listOf(WatchlistShowIds(tmdbId = TMDB_ID, traktId = TRAKT_ID)))
    }

    @Test
    fun `should mark the dropped show as synced given the upload succeeds`() = runTest(testDispatcher) {
        insertDroppedShow(tmdbId = TMDB_ID, pendingAction = PendingAction.UPLOAD)

        repository.syncPendingFollowedShows()

        droppedShowsDao.pendingActionChanges() shouldBe listOf(markedAsSynced(TMDB_ID))
    }

    @Test
    fun `should delete the dropped show given the removal succeeds`() = runTest(testDispatcher) {
        insertDroppedShow(tmdbId = TMDB_ID, pendingAction = PendingAction.DELETE)

        repository.syncPendingFollowedShows()

        fakeRemoteSource.removedDroppedShows() shouldBe listOf(listOf(WatchlistShowIds(tmdbId = TMDB_ID, traktId = TRAKT_ID)))
        droppedShowsDao.pendingActionDeletions() shouldBe listOf(droppedId(TMDB_ID) to PendingAction.DELETE)
    }

    @Test
    fun `should keep the new upload given the show is unfollowed again while the removal request is in progress`() =
        runTest(testDispatcher) {
            val entered = CompletableDeferred<Unit>()
            val gate = CompletableDeferred<Unit>()
            activeSource = GatedDroppedShowsSource(entered = entered, gate = gate, delegate = fakeRemoteSource)
            insertDroppedShow(tmdbId = TMDB_ID, pendingAction = PendingAction.DELETE)

            val push = launch { repository.syncPendingFollowedShows() }
            entered.await()
            val newUpload = DroppedShowEntry(
                id = droppedId(TMDB_ID),
                showId = TMDB_ID,
                traktId = TRAKT_ID,
                droppedAt = FOLLOWED_AT,
                pendingAction = PendingAction.UPLOAD,
            )
            droppedShowsDao.upsert(newUpload)
            gate.complete(Unit)
            advanceUntilIdle()
            push.join()

            droppedShowsDao.upsertedEntries() shouldBe listOf(newUpload)
            droppedShowsDao.pendingActionUpdates() shouldBe emptyList()
            droppedShowsDao.pendingActionDeletions() shouldBe listOf(droppedId(TMDB_ID) to PendingAction.DELETE)
        }

    @Test
    fun `should send the removal and not follow the show again given the show is unfollowed while the upload request is in progress`() =
        runTest(testDispatcher) {
            val entered = CompletableDeferred<Unit>()
            val gate = CompletableDeferred<Unit>()
            activeSource = GatedWatchlistSource(entered = entered, gate = gate, isHoldingRemoval = false, delegate = fakeRemoteSource)
            insertFollowedShow(tmdbId = TMDB_ID, pendingAction = PendingAction.UPLOAD)

            val push = launch { repository.syncPendingFollowedShows() }
            entered.await()
            markFollowedShowForRemoval(TMDB_ID)
            gate.complete(Unit)
            advanceUntilIdle()
            push.join()

            fakeRemoteSource.removedShows() shouldBe listOf(listOf(WatchlistShowIds(tmdbId = TMDB_ID, traktId = TRAKT_ID)))
            followedShowsDao.entryWithTmdbId(TMDB_ID).shouldBeNull()

            repository.syncLibrary(forceRefresh = true)

            followedShowsDao.entryWithTmdbId(TMDB_ID).shouldBeNull()
        }

    @Test
    fun `should send the follow at the next sync given the show is followed while the removal request is in progress`() =
        runTest(testDispatcher) {
            val entered = CompletableDeferred<Unit>()
            val gate = CompletableDeferred<Unit>()
            activeSource = GatedWatchlistSource(entered = entered, gate = gate, isHoldingRemoval = true, delegate = fakeRemoteSource)
            insertFollowedShow(tmdbId = TMDB_ID, pendingAction = PendingAction.DELETE)

            val push = launch { repository.syncPendingFollowedShows() }
            entered.await()
            markFollowedShowForUpload(TMDB_ID)
            gate.complete(Unit)
            advanceUntilIdle()
            push.join()

            followedShowsDao.entryWithTmdbId(TMDB_ID).shouldNotBeNull().pendingAction shouldBe PendingAction.UPLOAD

            val sourceOfNextSync = FakeLibraryRemoteDataSource()
            activeSource = sourceOfNextSync
            repository.syncPendingFollowedShows()

            sourceOfNextSync.addedShows() shouldBe listOf(listOf(WatchlistShowIds(tmdbId = TMDB_ID, traktId = TRAKT_ID)))
            followedShowsDao.entryWithTmdbId(TMDB_ID).shouldNotBeNull().pendingAction shouldBe PendingAction.NOTHING
        }

    @Test
    fun `should send the removal at the next sync given the show is followed while the upload request is in progress`() =
        runTest(testDispatcher) {
            val entered = CompletableDeferred<Unit>()
            val gate = CompletableDeferred<Unit>()
            activeSource = GatedDroppedShowsSource(entered = entered, gate = gate, delegate = fakeRemoteSource)
            fakeRemoteSource.setRemoveDroppedResponse(ApiResponse.Error.HttpError(code = 500, errorBody = null, errorMessage = null))
            insertFollowedShow(tmdbId = TMDB_ID, pendingAction = PendingAction.DELETE)
            insertDroppedShow(tmdbId = TMDB_ID, pendingAction = PendingAction.UPLOAD)

            val push = launch { repository.syncPendingFollowedShows() }
            entered.await()
            markFollowedShowForUpload(TMDB_ID)
            gate.complete(Unit)
            advanceUntilIdle()
            push.join()

            droppedShowsDao.pendingActionUpdates() shouldBe listOf(droppedId(TMDB_ID) to PendingAction.DELETE)
            droppedShowsDao.pendingActionChanges() shouldBe listOf(markedAsSynced(TMDB_ID))
            droppedShowsDao.pendingActionDeletions() shouldBe emptyList()

            val sourceOfNextSync = FakeLibraryRemoteDataSource()
            activeSource = sourceOfNextSync
            repository.syncPendingFollowedShows()

            sourceOfNextSync.removedDroppedShows() shouldBe listOf(listOf(WatchlistShowIds(tmdbId = TMDB_ID, traktId = TRAKT_ID)))
            droppedShowsDao.pendingActionDeletions() shouldBe listOf(droppedId(TMDB_ID) to PendingAction.DELETE)
        }

    @Test
    fun `should send the removal at the next sync given the show is followed while the upload request fails`() =
        runTest(testDispatcher) {
            followShowWhileUploadRequestReturns(ApiResponse.Error.HttpError(code = 500, errorBody = null, errorMessage = null))

            droppedShowsDao.pendingActionUpdates() shouldBe listOf(droppedId(TMDB_ID) to PendingAction.DELETE)
            droppedShowsDao.pendingActionChanges() shouldBe emptyList()

            val sourceOfNextSync = FakeLibraryRemoteDataSource()
            activeSource = sourceOfNextSync
            repository.syncPendingFollowedShows()

            sourceOfNextSync.removedDroppedShows() shouldBe listOf(listOf(WatchlistShowIds(tmdbId = TMDB_ID, traktId = TRAKT_ID)))
            droppedShowsDao.pendingActionDeletions() shouldBe listOf(droppedId(TMDB_ID) to PendingAction.DELETE)
        }

    @Test
    fun `should send the removal at the next sync given the show is followed while the upload request finds the user signed out`() =
        runTest(testDispatcher) {
            followShowWhileUploadRequestReturns(ApiResponse.Unauthenticated)

            droppedShowsDao.pendingActionUpdates() shouldBe listOf(droppedId(TMDB_ID) to PendingAction.DELETE)
            droppedShowsDao.pendingActionChanges() shouldBe emptyList()

            val sourceOfNextSync = FakeLibraryRemoteDataSource()
            activeSource = sourceOfNextSync
            repository.syncPendingFollowedShows()

            sourceOfNextSync.removedDroppedShows() shouldBe listOf(listOf(WatchlistShowIds(tmdbId = TMDB_ID, traktId = TRAKT_ID)))
            droppedShowsDao.pendingActionDeletions() shouldBe listOf(droppedId(TMDB_ID) to PendingAction.DELETE)
        }

    @Test
    fun `should send the removal at the next sync given the show is followed while the upload request is cancelled`() =
        runTest(testDispatcher) {
            val entered = CompletableDeferred<Unit>()
            val gate = CompletableDeferred<Unit>()
            activeSource = GatedDroppedShowsSource(entered = entered, gate = gate, delegate = fakeRemoteSource)
            insertFollowedShow(tmdbId = TMDB_ID, pendingAction = PendingAction.DELETE)
            insertDroppedShow(tmdbId = TMDB_ID, pendingAction = PendingAction.UPLOAD)

            val push = launch { repository.syncPendingFollowedShows() }
            entered.await()
            markFollowedShowForUpload(TMDB_ID)
            push.cancel()
            push.join()

            droppedShowsDao.pendingActionUpdates() shouldBe listOf(droppedId(TMDB_ID) to PendingAction.DELETE)
            droppedShowsDao.pendingActionChanges() shouldBe emptyList()

            val sourceOfNextSync = FakeLibraryRemoteDataSource()
            activeSource = sourceOfNextSync
            repository.syncPendingFollowedShows()

            sourceOfNextSync.removedDroppedShows() shouldBe listOf(listOf(WatchlistShowIds(tmdbId = TMDB_ID, traktId = TRAKT_ID)))
            droppedShowsDao.pendingActionDeletions() shouldBe listOf(droppedId(TMDB_ID) to PendingAction.DELETE)
        }

    @Test
    fun `should send the removal at the next sync given the show is followed after the upload request fails`() =
        runTest(testDispatcher) {
            fakeRemoteSource.setAddDroppedResponse(ApiResponse.Error.HttpError(code = 500, errorBody = null, errorMessage = null))
            insertFollowedShow(tmdbId = TMDB_ID, pendingAction = PendingAction.DELETE)
            insertDroppedShow(tmdbId = TMDB_ID, pendingAction = PendingAction.UPLOAD)

            repository.syncPendingFollowedShows()
            markFollowedShowForUpload(TMDB_ID)

            val sourceOfNextSync = FakeLibraryRemoteDataSource()
            activeSource = sourceOfNextSync
            repository.syncPendingFollowedShows()

            sourceOfNextSync.removedDroppedShows() shouldBe listOf(listOf(WatchlistShowIds(tmdbId = TMDB_ID, traktId = TRAKT_ID)))
            droppedShowsDao.pendingActionDeletions() shouldBe listOf(droppedId(TMDB_ID) to PendingAction.DELETE)
        }

    @Test
    fun `should send no removal at the next sync given a backup is restored while the upload request succeeds`() =
        runTest(testDispatcher) {
            restoreBackupWhileUploadRequestReturns(ApiResponse.Success(WatchlistSyncResult(notFoundCount = 0)))

            assertNextSyncSendsNoRemoval()
        }

    @Test
    fun `should send no removal at the next sync given a backup is restored while the upload request fails`() =
        runTest(testDispatcher) {
            restoreBackupWhileUploadRequestReturns(ApiResponse.Error.HttpError(code = 500, errorBody = null, errorMessage = null))

            assertNextSyncSendsNoRemoval()
        }

    @Test
    fun `should send no removal at the next sync given a backup is restored while the upload request finds the user signed out`() =
        runTest(testDispatcher) {
            restoreBackupWhileUploadRequestReturns(ApiResponse.Unauthenticated)

            assertNextSyncSendsNoRemoval()
        }

    @Test
    fun `should keep no dropped show given the user switches account while the upload request is in progress`() =
        runTest(testDispatcher) {
            val entered = CompletableDeferred<Unit>()
            val gate = CompletableDeferred<Unit>()
            activeSource = GatedDroppedShowsSource(entered = entered, gate = gate, delegate = fakeRemoteSource)
            fakeRemoteSource.setRemoveDroppedResponse(ApiResponse.Error.HttpError(code = 500, errorBody = null, errorMessage = null))
            insertFollowedShow(tmdbId = TMDB_ID, pendingAction = PendingAction.DELETE)
            insertDroppedShow(tmdbId = TMDB_ID, pendingAction = PendingAction.UPLOAD)

            val push = launch { repository.syncPendingFollowedShows() }
            entered.await()
            followedShowsDao.deleteAll()
            clearDroppedShows()
            gate.complete(Unit)
            advanceUntilIdle()
            push.join()

            droppedShowsDao.upsertedEntries() shouldBe emptyList()
            droppedShowsDao.replacedEntries() shouldBe emptyList()
            droppedShowsDao.pendingActionDeletions() shouldBe emptyList()
            fakeRemoteSource.removedDroppedShows() shouldBe emptyList()
        }

    @Test
    fun `should keep the dropped show and skip the library pull given the dropped upload fails with a server error`() = runTest(testDispatcher) {
        insertDroppedShow(tmdbId = TMDB_ID, pendingAction = PendingAction.UPLOAD)
        fakeRemoteSource.setAddDroppedResponse(ApiResponse.Error.HttpError(code = 500, errorBody = null, errorMessage = null))
        fakeRemoteSource.setLibrary(RemoteLibrary(followedShows = listOf(remoteFollowedShow(OTHER_TMDB_ID)), droppedShows = emptyList()))

        repository.syncLibrary(forceRefresh = true)

        droppedShowsDao.pendingActionChanges() shouldBe emptyList()
        droppedShowsDao.pendingActionUpdates() shouldBe emptyList()
        followedShowsDao.entryWithTmdbId(OTHER_TMDB_ID).shouldBeNull()
    }

    @Test
    fun `should keep the dropped show and skip the library pull given the dropped removal fails with a server error`() = runTest(testDispatcher) {
        insertDroppedShow(tmdbId = TMDB_ID, pendingAction = PendingAction.DELETE)
        fakeRemoteSource.setRemoveDroppedResponse(ApiResponse.Error.HttpError(code = 500, errorBody = null, errorMessage = null))
        fakeRemoteSource.setLibrary(RemoteLibrary(followedShows = listOf(remoteFollowedShow(OTHER_TMDB_ID)), droppedShows = emptyList()))

        repository.syncLibrary(forceRefresh = true)

        droppedShowsDao.pendingActionDeletions() shouldBe emptyList()
        droppedShowsDao.pendingActionChanges() shouldBe emptyList()
        droppedShowsDao.pendingActionUpdates() shouldBe emptyList()
        followedShowsDao.entryWithTmdbId(OTHER_TMDB_ID).shouldBeNull()
    }

    @Test
    fun `should keep the follow pending and download the library given Trakt rejects the follow at the account limit`() = runTest(testDispatcher) {
        insertFollowedShow(tmdbId = TMDB_ID, pendingAction = PendingAction.UPLOAD)
        fakeRemoteSource.setAddResponse(ApiResponse.Error.HttpError(code = 420, errorBody = null, errorMessage = null))
        fakeRemoteSource.setLibrary(RemoteLibrary(followedShows = listOf(remoteFollowedShow(OTHER_TMDB_ID)), droppedShows = emptyList()))

        fakeSyncObserver.errors.test {
            repository.syncLibrary(forceRefresh = true)

            awaitItem().shouldBeInstanceOf<SyncStateError.AccountLimitExceeded>()
        }

        followedShowsDao.entryWithTmdbId(TMDB_ID).shouldNotBeNull().pendingAction shouldBe PendingAction.UPLOAD
        followedShowsDao.entryWithTmdbId(OTHER_TMDB_ID).shouldNotBeNull()
    }

    @Test
    fun `should send a dropped show added while signed out given the first sync after sign in`() = runTest(testDispatcher) {
        fakeAccountManager.setActiveProvider(null)
        insertDroppedShow(tmdbId = TMDB_ID, pendingAction = PendingAction.UPLOAD)

        repository.syncLibrary(forceRefresh = true)

        fakeRemoteSource.addedDroppedShows() shouldBe emptyList()
        droppedShowsDao.pendingActionChanges() shouldBe emptyList()

        fakeAccountManager.setActiveProvider(SyncProviderSource.TRAKT)
        fakeRemoteSource.setLibrary(
            RemoteLibrary(followedShows = emptyList(), droppedShows = listOf(RemoteDroppedShow(tmdbId = TMDB_ID, droppedAt = FOLLOWED_AT))),
        )
        repository.syncLibrary(forceRefresh = true)

        fakeRemoteSource.addedDroppedShows() shouldBe listOf(listOf(WatchlistShowIds(tmdbId = TMDB_ID, traktId = TRAKT_ID)))
        droppedShowsDao.pendingActionChanges() shouldBe listOf(markedAsSynced(TMDB_ID))
    }

    @Test
    fun `should count the dropped shows that wait for upload or removal given pending follows`() = runTest(testDispatcher) {
        insertFollowedShow(tmdbId = TMDB_ID, pendingAction = PendingAction.UPLOAD)
        droppedShowsDao.setPendingActionCount(2L)

        repository.countPendingFollowedShows() shouldBe 3L
    }

    @Test
    fun `should send only the dropped show and no watchlist request given an unfollow of a watched show that is not followed`() =
        runTest(testDispatcher) {
            markShowAsDropped(TMDB_ID)
            repository.syncPendingFollowedShows()

            droppedShowsDao.pendingActionChanges() shouldBe listOf(markedAsSynced(TMDB_ID))
            fakeRemoteSource.requests() shouldBe listOf("addToDroppedShows")
            fakeRemoteSource.addedDroppedShows() shouldBe listOf(listOf(WatchlistShowIds(tmdbId = TMDB_ID, traktId = TRAKT_ID)))
        }

    private suspend fun TestScope.followShowWhileUploadRequestReturns(response: ApiResponse<WatchlistSyncResult>) {
        val entered = CompletableDeferred<Unit>()
        val gate = CompletableDeferred<Unit>()
        activeSource = GatedDroppedShowsSource(entered = entered, gate = gate, delegate = fakeRemoteSource)
        fakeRemoteSource.setAddDroppedResponse(response)
        insertFollowedShow(tmdbId = TMDB_ID, pendingAction = PendingAction.DELETE)
        insertDroppedShow(tmdbId = TMDB_ID, pendingAction = PendingAction.UPLOAD)

        val push = launch { repository.syncPendingFollowedShows() }
        entered.await()
        markFollowedShowForUpload(TMDB_ID)
        gate.complete(Unit)
        advanceUntilIdle()
        push.join()
    }

    private suspend fun TestScope.restoreBackupWhileUploadRequestReturns(response: ApiResponse<WatchlistSyncResult>) {
        val entered = CompletableDeferred<Unit>()
        val gate = CompletableDeferred<Unit>()
        activeSource = GatedDroppedShowsSource(entered = entered, gate = gate, delegate = fakeRemoteSource)
        fakeRemoteSource.setAddDroppedResponse(response)
        insertFollowedShow(tmdbId = TMDB_ID, pendingAction = PendingAction.DELETE)
        insertDroppedShow(tmdbId = TMDB_ID, pendingAction = PendingAction.UPLOAD)

        val push = launch { repository.syncPendingFollowedShows() }
        entered.await()
        followedShowsDao.deleteAll()
        clearDroppedShows()
        followedShowsDao.upsert(
            FollowedShowEntry(showId = TMDB_ID, tmdbId = TMDB_ID, traktId = TRAKT_ID, followedAt = FOLLOWED_AT),
        )
        gate.complete(Unit)
        advanceUntilIdle()
        push.join()
    }

    private suspend fun assertNextSyncSendsNoRemoval() {
        fakeRemoteSource.removedDroppedShows() shouldBe emptyList()
        val sourceOfNextSync = FakeLibraryRemoteDataSource()
        activeSource = sourceOfNextSync
        repository.syncPendingFollowedShows()

        sourceOfNextSync.removedDroppedShows() shouldBe emptyList()
        droppedShowsDao.pendingActionDeletions() shouldBe emptyList()
        droppedShowsDao.upsertedEntries() shouldBe emptyList()
        droppedShowsDao.replacedEntries() shouldBe emptyList()
    }

    private fun droppedId(tmdbId: Long): Long = tmdbId + DROPPED_ID_OFFSET

    private fun markedAsSynced(tmdbId: Long): PendingActionChange =
        PendingActionChange(id = droppedId(tmdbId), from = PendingAction.UPLOAD, to = PendingAction.NOTHING)

    private fun clearDroppedShows() {
        droppedShowsDao.deleteAll()
        droppedUploads = emptyList()
        droppedDeletes = emptyList()
        droppedShowsDao.setEntriesWithUploadPendingAction(droppedUploads)
        droppedShowsDao.setEntriesWithDeletePendingAction(droppedDeletes)
    }

    private fun markFollowedShowForRemoval(tmdbId: Long) {
        val entry = followedShowsDao.entryWithTmdbId(tmdbId).shouldNotBeNull()
        followedShowsDao.upsert(entry.copy(pendingAction = PendingAction.DELETE))
    }

    private fun markFollowedShowForUpload(tmdbId: Long) {
        val existing = followedShowsDao.entryWithTmdbId(tmdbId)
        followedShowsDao.upsert(
            FollowedShowEntry(
                showId = tmdbId,
                tmdbId = existing?.tmdbId,
                traktId = TRAKT_ID,
                followedAt = FOLLOWED_AT,
                pendingAction = PendingAction.UPLOAD,
            ),
        )
        droppedUploads.find { it.showId == tmdbId }?.let { dropped ->
            droppedShowsDao.updatePendingAction(dropped.id, PendingAction.DELETE)
            droppedUploads -= dropped
            droppedDeletes += dropped.copy(pendingAction = PendingAction.DELETE)
            droppedShowsDao.setEntriesWithUploadPendingAction(droppedUploads)
            droppedShowsDao.setEntriesWithDeletePendingAction(droppedDeletes)
        }
    }

    private fun markShowAsDropped(tmdbId: Long) {
        insertDroppedShow(tmdbId = tmdbId, pendingAction = PendingAction.UPLOAD)
    }

    private fun remoteFollowedShow(tmdbId: Long): RemoteFollowedShow = RemoteFollowedShow(
        tmdbId = tmdbId,
        imdbId = null,
        providerShowId = null,
        provider = SyncProviderSource.TRAKT,
        title = SHOW_TITLE,
        year = 2022,
        followedAt = FOLLOWED_AT,
    )

    private fun insertDroppedShow(tmdbId: Long, pendingAction: PendingAction, traktId: Long = TRAKT_ID) {
        val entry = DroppedShowEntry(
            id = droppedId(tmdbId),
            showId = tmdbId,
            traktId = traktId,
            droppedAt = FOLLOWED_AT,
            pendingAction = pendingAction,
        )
        when (pendingAction) {
            PendingAction.UPLOAD -> {
                droppedUploads += entry
                droppedShowsDao.setEntriesWithUploadPendingAction(droppedUploads)
            }
            PendingAction.DELETE -> {
                droppedDeletes += entry
                droppedShowsDao.setEntriesWithDeletePendingAction(droppedDeletes)
            }
            PendingAction.NOTHING -> Unit
        }
    }

    private fun insertFollowedShow(tmdbId: Long, pendingAction: PendingAction, traktId: Long = TRAKT_ID) {
        followedShowsDao.upsert(
            FollowedShowEntry(
                showId = tmdbId,
                tmdbId = tmdbId,
                traktId = traktId,
                followedAt = FOLLOWED_AT,
                pendingAction = pendingAction,
            ),
        )
    }

    private fun insertSimklId(tmdbId: Long, simklId: Long) {
        val entry = followedShowsDao.entryWithTmdbId(tmdbId).shouldNotBeNull()
        followedShowsDao.upsert(entry.copy(simklId = simklId))
    }

    private companion object {
        private const val TMDB_ID = 42L
        private const val SIMKL_ID = 7007L
        private const val DROPPED_ID_OFFSET = 5000L
        private const val OTHER_TMDB_ID = 43L
        private const val THIRD_TMDB_ID = 44L
        private const val TRAKT_ID = 1001L
        private const val OTHER_TRAKT_ID = 1002L
        private const val THIRD_TRAKT_ID = 1003L
        private const val SHOW_TITLE = "Test Show"
        private val FOLLOWED_AT = Instant.parse("2025-03-01T00:00:00Z")
    }
}

private class EmptyWatchProviderDao : WatchProviderDao {
    override fun upsert(entity: Watch_providers) {}

    override fun fetchWatchProviders(tmdbId: Long): List<WatchProviders> = emptyList()

    override fun observeWatchProviders(tmdbId: Long): Flow<List<WatchProviders>> = flowOf(emptyList())

    override fun observeWatchProvidersByShowId(showId: Long, country: String): Flow<List<WatchProvidersByShowId>> = flowOf(emptyList())

    override fun deleteByShowId(showId: Long) {}

    override fun deleteAll() {}
}

private class GatedLibrarySource(
    private val entered: CompletableDeferred<Unit>,
    private val gate: CompletableDeferred<Unit>,
) : LibraryRemoteDataSource {

    override val provider: SyncProviderSource = SyncProviderSource.TRAKT

    override val isRemovingShowWhenEpisodeWatched: Boolean = true

    override suspend fun getLibrary(): ApiResponse<RemoteLibrary> {
        entered.complete(Unit)
        gate.await()
        return ApiResponse.Success(RemoteLibrary(followedShows = emptyList(), droppedShows = emptyList()))
    }

    override suspend fun addToWatchlist(shows: List<WatchlistShowIds>): ApiResponse<WatchlistSyncResult> =
        ApiResponse.Success(WatchlistSyncResult(notFoundCount = 0))

    override suspend fun removeFromWatchlist(shows: List<WatchlistShowIds>): ApiResponse<WatchlistSyncResult> =
        ApiResponse.Success(WatchlistSyncResult(notFoundCount = 0))

    override suspend fun addToDroppedShows(shows: List<WatchlistShowIds>): ApiResponse<WatchlistSyncResult> =
        ApiResponse.Success(WatchlistSyncResult(notFoundCount = 0))

    override suspend fun removeFromDroppedShows(shows: List<WatchlistShowIds>): ApiResponse<WatchlistSyncResult> =
        ApiResponse.Success(WatchlistSyncResult(notFoundCount = 0))
}

private class GatedDroppedShowsSource(
    private val entered: CompletableDeferred<Unit>,
    private val gate: CompletableDeferred<Unit>,
    private val delegate: FakeLibraryRemoteDataSource,
) : LibraryRemoteDataSource by delegate {

    override suspend fun addToDroppedShows(shows: List<WatchlistShowIds>): ApiResponse<WatchlistSyncResult> {
        entered.complete(Unit)
        gate.await()
        return delegate.addToDroppedShows(shows)
    }

    override suspend fun removeFromDroppedShows(shows: List<WatchlistShowIds>): ApiResponse<WatchlistSyncResult> {
        entered.complete(Unit)
        gate.await()
        return delegate.removeFromDroppedShows(shows)
    }
}

private class GatedWatchlistSource(
    private val entered: CompletableDeferred<Unit>,
    private val gate: CompletableDeferred<Unit>,
    private val isHoldingRemoval: Boolean,
    private val delegate: FakeLibraryRemoteDataSource,
) : LibraryRemoteDataSource by delegate {

    private val watchlist = mutableSetOf<Long>()
    override suspend fun getLibrary(): ApiResponse<RemoteLibrary> = ApiResponse.Success(
        RemoteLibrary(
            followedShows = watchlist.map { tmdbId ->
                RemoteFollowedShow(
                    tmdbId = tmdbId,
                    imdbId = null,
                    providerShowId = null,
                    provider = SyncProviderSource.TRAKT,
                    title = "Test Show",
                    year = 2022,
                    followedAt = Instant.parse("2025-03-01T00:00:00Z"),
                )
            },
            droppedShows = emptyList(),
        ),
    )

    override suspend fun addToWatchlist(shows: List<WatchlistShowIds>): ApiResponse<WatchlistSyncResult> {
        if (!isHoldingRemoval) {
            entered.complete(Unit)
            gate.await()
        }
        watchlist += shows.map { it.tmdbId }
        return delegate.addToWatchlist(shows)
    }

    override suspend fun removeFromWatchlist(shows: List<WatchlistShowIds>): ApiResponse<WatchlistSyncResult> {
        if (isHoldingRemoval) {
            entered.complete(Unit)
            gate.await()
        }
        watchlist -= shows.map { it.tmdbId }.toSet()
        return delegate.removeFromWatchlist(shows)
    }
}
