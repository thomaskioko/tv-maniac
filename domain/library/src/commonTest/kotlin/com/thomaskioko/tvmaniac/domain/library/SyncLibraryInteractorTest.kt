package com.thomaskioko.tvmaniac.domain.library

import app.cash.turbine.test
import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.accountmanager.testing.FakeAccountManager
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.logger.CrashReportKeys
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeLogger
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiHttpException
import com.thomaskioko.tvmaniac.core.networkutil.api.model.SyncException
import com.thomaskioko.tvmaniac.data.library.LibraryRepository
import com.thomaskioko.tvmaniac.data.library.testing.FakeLibraryRepository
import com.thomaskioko.tvmaniac.data.rewatch.testing.FakeRewatchRepository
import com.thomaskioko.tvmaniac.data.showdetails.api.ShowDetailsRepository
import com.thomaskioko.tvmaniac.data.showdetails.testing.FakeShowDetailsRepository
import com.thomaskioko.tvmaniac.data.watchproviders.testing.FakeWatchProviderRepository
import com.thomaskioko.tvmaniac.datastore.testing.FakeDatastoreRepository
import com.thomaskioko.tvmaniac.domain.showdetails.ShowMetadataSyncHelper
import com.thomaskioko.tvmaniac.domain.showdetails.SyncShowMetadataInteractor
import com.thomaskioko.tvmaniac.domain.syncactivity.SyncActivityInteractor
import com.thomaskioko.tvmaniac.episodes.api.WatchedEpisodeSyncRepository
import com.thomaskioko.tvmaniac.episodes.api.model.ShowMetadataSyncInfo
import com.thomaskioko.tvmaniac.episodes.testing.FakeEpisodeRepository
import com.thomaskioko.tvmaniac.episodes.testing.FakeWatchedEpisodeSyncRepository
import com.thomaskioko.tvmaniac.followedshows.api.FollowedShowEntry
import com.thomaskioko.tvmaniac.followedshows.testing.FakeFollowedShowsRepository
import com.thomaskioko.tvmaniac.seasondetails.testing.FakeSeasonDetailsRepository
import com.thomaskioko.tvmaniac.syncactivity.api.ActivitySyncRepository
import com.thomaskioko.tvmaniac.syncactivity.api.ActivitySyncTypes
import com.thomaskioko.tvmaniac.syncactivity.api.model.ActivityType
import com.thomaskioko.tvmaniac.syncactivity.testing.FakeActivitySyncRepository
import com.thomaskioko.tvmaniac.syncactivity.testing.FakeTraktActivityRepository
import com.thomaskioko.tvmaniac.syncstate.api.SyncError
import com.thomaskioko.tvmaniac.syncstate.testing.FakeSyncObserver
import com.thomaskioko.tvmaniac.util.testing.FakeDateTimeProvider
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainAll
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.time.Instant
import com.thomaskioko.tvmaniac.core.networkutil.api.model.SyncError as NetworkSyncError

@OptIn(ExperimentalCoroutinesApi::class)
class SyncLibraryInteractorTest {

    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = AppCoroutineDispatchers(
        main = testDispatcher,
        io = testDispatcher,
        computation = testDispatcher,
        databaseWrite = testDispatcher,
        databaseRead = testDispatcher,
    )
    private val followedShowsRepository = FakeFollowedShowsRepository()
    private val showDetailsRepository = FakeShowDetailsRepository()
    private val seasonDetailsRepository = FakeSeasonDetailsRepository()
    private val episodeRepository = FakeEpisodeRepository()
    private val accountManager = FakeAccountManager().apply { setActiveProvider(SyncProviderSource.TRAKT) }
    private val syncObserver = FakeSyncObserver()
    private val logger = FakeLogger()
    private val watchedEpisodeSyncRepository = FakeWatchedEpisodeSyncRepository()
    private val rewatchRepository = FakeRewatchRepository()
    private val activitySyncRepository = FakeActivitySyncRepository()
    private val syncSteps = mutableListOf<String>()
    private var libraryFails: Throwable? = null
    private var runningLibrarySync: CompletableDeferred<Unit>? = null
    private val showDetailsFailures = mutableMapOf<Long, Throwable>()
    private val showDetailsWithFailures = ShowDetailsFailureRecorder(showDetailsRepository) { showDetailsFailures }

    private val interactor = SyncLibraryInteractor(
        accountManager = accountManager,
        libraryRepository = LibraryStepRecorder(
            library = FakeLibraryRepository(),
            activitySyncRepository = activitySyncRepository,
            steps = syncSteps,
            error = { libraryFails },
            waitUntil = { runningLibrarySync },
        ),
        followedShowsRepository = followedShowsRepository,
        syncActivityInteractor = SyncActivityInteractor(
            traktActivityRepository = FakeTraktActivityRepository(),
            dispatchers = dispatchers,
        ),
        syncShowMetadataInteractor = SyncShowMetadataInteractor(
            showDetailsRepository = showDetailsWithFailures,
            seasonDetailsRepository = seasonDetailsRepository,
            watchProviderRepository = FakeWatchProviderRepository(),
            dispatchers = dispatchers,
        ),
        showMetadataSyncHelper = ShowMetadataSyncHelper(episodeRepository),
        watchedEpisodeSyncRepository = WatchedEpisodeStepRecorder(watchedEpisodeSyncRepository, syncSteps),
        rewatchRepository = rewatchRepository,
        showDetailsRepository = showDetailsWithFailures,
        syncRepository = activitySyncRepository,
        datastoreRepository = FakeDatastoreRepository(),
        dateTimeProvider = FakeDateTimeProvider(),
        dispatchers = dispatchers,
        syncObserver = syncObserver,
        logger = logger,
    )

    @Test
    fun `should not force refresh per-show metadata given background sync is forced`() = runTest(testDispatcher) {
        followedShowsRepository.setEntries(listOf(followedShow(showId = 7L)))

        interactor.executeSync(SyncLibraryInteractor.Param(forceRefresh = true))

        showDetailsRepository.fetchInvocations().map { it.forceRefresh } shouldBe listOf(false)
        seasonDetailsRepository.getSyncedShowIds() shouldBe listOf(7L)
    }

    @Test
    fun `should force refresh per-show metadata given sync is user initiated`() = runTest(testDispatcher) {
        followedShowsRepository.setEntries(listOf(followedShow(showId = 7L)))

        interactor.executeSync(SyncLibraryInteractor.Param(forceRefresh = true, isUserInitiated = true))

        showDetailsRepository.fetchInvocations().map { it.forceRefresh } shouldBe listOf(true)
        seasonDetailsRepository.getSyncedShowIds() shouldBe listOf(7L)
    }

    @Test
    fun `should send each request once given two syncs that need no forced refresh start together`() = runTest(testDispatcher) {
        val libraryDownloadDone = CompletableDeferred<Unit>()
        runningLibrarySync = libraryDownloadDone
        val firstSync = launch { interactor.executeSync(SyncLibraryInteractor.Param(forceRefresh = false)) }
        runCurrent()
        val secondSync = launch { interactor.executeSync(SyncLibraryInteractor.Param(forceRefresh = false)) }
        runCurrent()

        firstSync.isCompleted shouldBe false
        secondSync.isCompleted shouldBe false

        libraryDownloadDone.complete(Unit)
        advanceUntilIdle()

        firstSync.isCompleted shouldBe true
        secondSync.isCompleted shouldBe true
        syncSteps shouldBe listOf("watched episodes", "library")
    }

    @Test
    fun `should run after the running sync given a forced refresh starts during it`() = runTest(testDispatcher) {
        val libraryDownloadDone = CompletableDeferred<Unit>()
        runningLibrarySync = libraryDownloadDone
        val firstSync = launch { interactor.executeSync(SyncLibraryInteractor.Param(forceRefresh = false)) }
        runCurrent()
        val forcedSync = launch { interactor.executeSync(SyncLibraryInteractor.Param(forceRefresh = true)) }
        runCurrent()

        syncSteps shouldBe listOf("watched episodes", "library")

        libraryDownloadDone.complete(Unit)
        advanceUntilIdle()

        firstSync.isCompleted shouldBe true
        forcedSync.isCompleted shouldBe true
        syncSteps shouldBe listOf("watched episodes", "library", "watched episodes", "library")
    }

    @Test
    fun `should sync the watched episodes before the library given the library sync runs`() = runTest(testDispatcher) {
        interactor.executeSync(SyncLibraryInteractor.Param(forceRefresh = true))

        syncSteps shouldBe listOf("watched episodes", "library")
    }

    @Test
    fun `should sync the library given the watched episode sync fails`() = runTest(testDispatcher) {
        watchedEpisodeSyncRepository.setSyncAllError(IllegalStateException("sync failed"))

        runCatching { interactor.executeSync(SyncLibraryInteractor.Param(forceRefresh = true)) }

        syncSteps shouldBe listOf("watched episodes", "library")
    }

    @Test
    fun `should sync the show details and genres given the watched episode sync fails`() = runTest(testDispatcher) {
        followedShowsRepository.setEntries(listOf(followedShow(showId = 7L)))
        watchedEpisodeSyncRepository.setWatchedShowsMissingGenres(listOf(11L))
        watchedEpisodeSyncRepository.setSyncAllError(IllegalStateException("sync failed"))

        runCatching { interactor.executeSync(SyncLibraryInteractor.Param(forceRefresh = true)) }

        showDetailsRepository.fetchInvocations().map { it.id } shouldContainAll listOf(7L, 11L)
    }

    @Test
    fun `should throw the watched episode sync error given the later steps ran`() = runTest(testDispatcher) {
        followedShowsRepository.setEntries(listOf(followedShow(showId = 7L)))
        watchedEpisodeSyncRepository.setWatchedShowsMissingGenres(listOf(11L))
        watchedEpisodeSyncRepository.setSyncAllError(IllegalStateException("sync failed"))

        val error = shouldThrow<IllegalStateException> {
            interactor.executeSync(SyncLibraryInteractor.Param(forceRefresh = true))
        }

        error.message shouldBe "sync failed"
        syncSteps shouldBe listOf("watched episodes", "library")
        showDetailsRepository.fetchInvocations().map { it.id } shouldContainAll listOf(7L, 11L)
    }

    @Test
    fun `should send only the library sync error and log the watched episode sync error given both fail`() = runTest(testDispatcher) {
        val watchedEpisodeError = IllegalStateException("sync failed")
        val libraryError = IllegalArgumentException("library failed")
        watchedEpisodeSyncRepository.setSyncAllError(watchedEpisodeError)
        libraryFails = libraryError

        syncObserver.errors.test {
            val error = shouldThrow<IllegalArgumentException> {
                interactor.executeSync(SyncLibraryInteractor.Param(forceRefresh = true))
            }

            error.message shouldBe "library failed"
            (awaitItem() as SyncError.BackgroundSyncFailed).cause shouldBe libraryError
        }

        logger.recordedWarnings.filter { it.throwable == watchedEpisodeError }.map { it.keys } shouldBe
            listOf(mapOf(CrashReportKeys.SYNC to "SyncLibraryInteractor"))
    }

    @Test
    fun `should leave the error message out of the logged text given both the watched episode sync and the library sync fail`() =
        runTest(testDispatcher) {
            val watchedEpisodeError = IllegalStateException("sync failed")
            watchedEpisodeSyncRepository.setSyncAllError(watchedEpisodeError)
            libraryFails = IllegalArgumentException("library failed")

            shouldThrow<IllegalArgumentException> {
                interactor.executeSync(SyncLibraryInteractor.Param(forceRefresh = true))
            }

            logger.recordedWarnings.filter { it.throwable == watchedEpisodeError }.map { it.message } shouldBe
                listOf("Watched episode sync failed")
        }

    @Test
    fun `should send no error and log the watched episode sync error given the library sync is cancelled`() = runTest(testDispatcher) {
        val watchedEpisodeError = IllegalStateException("sync failed")
        watchedEpisodeSyncRepository.setSyncAllError(watchedEpisodeError)
        libraryFails = CancellationException("cancelled")

        syncObserver.errors.test {
            val error = shouldThrow<CancellationException> {
                interactor.executeSync(SyncLibraryInteractor.Param(forceRefresh = true))
            }

            error.message shouldBe "cancelled"
            expectNoEvents()
        }

        logger.recordedWarnings.filter { it.throwable == watchedEpisodeError }.map { it.keys } shouldBe
            listOf(mapOf(CrashReportKeys.SYNC to "SyncLibraryInteractor"))
    }

    @Test
    fun `should stop at once given the watched episode sync is cancelled`() = runTest(testDispatcher) {
        followedShowsRepository.setEntries(listOf(followedShow(showId = 7L)))
        watchedEpisodeSyncRepository.setWatchedShowsMissingGenres(listOf(11L))
        watchedEpisodeSyncRepository.setSyncAllError(CancellationException("cancelled"))

        shouldThrow<CancellationException> {
            interactor.executeSync(SyncLibraryInteractor.Param(forceRefresh = true))
        }

        syncSteps shouldBe listOf("watched episodes")
        showDetailsRepository.fetchInvocations().shouldBeEmpty()
        rewatchRepository.hasSyncedRewatchSessions() shouldBe false
    }

    @Test
    fun `should skip sync given no active account`() = runTest(testDispatcher) {
        accountManager.setActiveProvider(null)
        followedShowsRepository.setEntries(listOf(followedShow(showId = 7L)))

        interactor.executeSync(SyncLibraryInteractor.Param(forceRefresh = true, isUserInitiated = true))

        showDetailsRepository.fetchInvocations().shouldBeEmpty()
        seasonDetailsRepository.getSyncedShowIds().shouldBeEmpty()
    }

    @Test
    fun `should skip metadata fan-out for ended show with complete episode data`() = runTest(testDispatcher) {
        followedShowsRepository.setEntries(
            listOf(
                followedShow(showId = 42L),
                followedShow(showId = 99L),
            ),
        )
        episodeRepository.setShowMetadataSyncInfo(
            showId = 42L,
            info = ShowMetadataSyncInfo(status = "Ended", metadataEpisodeCount = 10, localEpisodeCount = 10),
        )
        episodeRepository.setShowMetadataSyncInfo(
            showId = 99L,
            info = ShowMetadataSyncInfo(status = "Returning Series", metadataEpisodeCount = 10, localEpisodeCount = 8),
        )

        interactor.executeSync(SyncLibraryInteractor.Param(forceRefresh = true, isUserInitiated = true))

        showDetailsRepository.fetchInvocations().map { it.id } shouldBe listOf(99L)
        seasonDetailsRepository.getSyncedShowIds() shouldBe listOf(99L)
    }

    @Test
    fun `should announce active sync given library sync runs`() = runTest(testDispatcher) {
        followedShowsRepository.setEntries(listOf(followedShow(showId = 7L)))

        syncObserver.syncStarted.test {
            interactor.executeSync(SyncLibraryInteractor.Param(forceRefresh = true))

            awaitItem() shouldBe Unit
        }
        syncObserver.isSyncing.value shouldBe false
    }

    @Test
    fun `should not announce sync given no active account`() = runTest(testDispatcher) {
        accountManager.setActiveProvider(null)
        followedShowsRepository.setEntries(listOf(followedShow(showId = 7L)))

        syncObserver.syncStarted.test {
            interactor.executeSync(SyncLibraryInteractor.Param(forceRefresh = true))

            expectNoEvents()
        }
        syncObserver.isSyncing.value shouldBe false
    }

    @Test
    fun `should fetch show details for watched shows missing genres`() = runTest(testDispatcher) {
        watchedEpisodeSyncRepository.setWatchedShowsMissingGenres(listOf(11L, 22L))

        interactor.executeSync(SyncLibraryInteractor.Param(forceRefresh = true))

        showDetailsRepository.fetchInvocations().map { it.id } shouldContainAll listOf(11L, 22L)
    }

    @Test
    fun `should not fetch show details given no watched show is missing genres`() = runTest(testDispatcher) {
        watchedEpisodeSyncRepository.setWatchedShowsMissingGenres(emptyList())

        interactor.executeSync(SyncLibraryInteractor.Param(forceRefresh = true))

        showDetailsRepository.fetchInvocations().shouldBeEmpty()
    }

    @Test
    fun `should backfill genres given the watchlist has not changed`() = runTest(testDispatcher) {
        watchedEpisodeSyncRepository.setWatchedShowsMissingGenres(listOf(11L))

        interactor.executeSync(SyncLibraryInteractor.Param(forceRefresh = false))

        showDetailsRepository.fetchInvocations().map { it.id } shouldContainAll listOf(11L)
    }

    @Test
    fun `should stop the genre backfill given the account is logged out`() = runTest(testDispatcher) {
        accountManager.setActiveProvider(null)
        watchedEpisodeSyncRepository.setWatchedShowsMissingGenres(listOf(11L, 22L))

        interactor.executeSync(SyncLibraryInteractor.Param(forceRefresh = true))

        showDetailsRepository.fetchInvocations().shouldBeEmpty()
    }

    @Test
    fun `should sync the details of the followed shows given the watchlist changed and no force refresh`() =
        runTest(testDispatcher) {
            followedShowsRepository.setEntries(listOf(followedShow(showId = 7L)))
            activitySyncRepository.setRemoteTimestamp(ActivityType.SHOWS_WATCHLISTED, Instant.fromEpochMilliseconds(2_000L))
            activitySyncRepository.setCheckpoint(
                consumerId = ActivitySyncTypes.LIBRARY_WATCHLIST,
                activityType = ActivityType.SHOWS_WATCHLISTED,
                instant = Instant.fromEpochMilliseconds(1_000L),
            )

            interactor.executeSync(SyncLibraryInteractor.Param(forceRefresh = false))

            showDetailsRepository.fetchInvocations().map { it.id } shouldBe listOf(7L)
            seasonDetailsRepository.getSyncedShowIds() shouldBe listOf(7L)
        }

    @Test
    fun `should skip the details of the followed shows given the watchlist did not change and no force refresh`() =
        runTest(testDispatcher) {
            followedShowsRepository.setEntries(listOf(followedShow(showId = 7L)))
            activitySyncRepository.setRemoteTimestamp(ActivityType.SHOWS_WATCHLISTED, Instant.fromEpochMilliseconds(2_000L))
            activitySyncRepository.setCheckpoint(
                consumerId = ActivitySyncTypes.LIBRARY_WATCHLIST,
                activityType = ActivityType.SHOWS_WATCHLISTED,
                instant = Instant.fromEpochMilliseconds(2_000L),
            )

            interactor.executeSync(SyncLibraryInteractor.Param(forceRefresh = false))

            showDetailsRepository.fetchInvocations().shouldBeEmpty()
            seasonDetailsRepository.getSyncedShowIds().shouldBeEmpty()
        }

    @Test
    fun `should propagate cancellation given the metadata fan-out is cancelled`() = runTest(testDispatcher) {
        followedShowsRepository.setEntries(listOf(followedShow(showId = 7L)))
        showDetailsRepository.setFetchError(CancellationException("cancelled"))

        shouldThrow<CancellationException> {
            interactor.executeSync(SyncLibraryInteractor.Param(forceRefresh = true))
        }
    }

    @Test
    fun `should send one error with the first failure given the details request fails for three shows`() = runTest(testDispatcher) {
        val firstShowError = SyncException(NetworkSyncError.Unknown("first show"))
        followedShowsRepository.setEntries(listOf(followedShow(showId = 1L), followedShow(showId = 2L), followedShow(showId = 3L)))
        showDetailsFailures[1L] = firstShowError
        showDetailsFailures[2L] = SyncException(NetworkSyncError.Unknown("second show"))
        showDetailsFailures[3L] = SyncException(NetworkSyncError.Unknown("third show"))

        syncObserver.errors.test {
            interactor.executeSync(SyncLibraryInteractor.Param(forceRefresh = true))

            (awaitItem() as SyncError.BackgroundSyncFailed).cause shouldBe firstShowError
            expectNoEvents()
        }

        showDetailsRepository.fetchInvocations().map { it.id } shouldBe listOf(1L, 2L, 3L)
    }

    @Test
    fun `should send no error and sync the other shows given tmdb no longer has one show`() = runTest(testDispatcher) {
        followedShowsRepository.setEntries(listOf(followedShow(showId = 1L), followedShow(showId = 2L), followedShow(showId = 3L)))
        val notFound = ApiHttpException(code = 404, message = "HTTP 404")
        showDetailsFailures[1L] = notFound

        syncObserver.errors.test {
            interactor.executeSync(SyncLibraryInteractor.Param(forceRefresh = true))

            expectNoEvents()
        }

        showDetailsRepository.fetchInvocations().map { it.id } shouldBe listOf(1L, 2L, 3L)
        logger.recordedWarnings.filter { it.throwable == notFound }.map { it.message } shouldBe
            listOf("syncShowMetadata failed for 1")
    }

    @Test
    fun `should send the first other failure given tmdb no longer has the first show`() = runTest(testDispatcher) {
        val secondShowError = SyncException(NetworkSyncError.Unknown("second show"))
        followedShowsRepository.setEntries(listOf(followedShow(showId = 1L), followedShow(showId = 2L)))
        showDetailsFailures[1L] = ApiHttpException(code = 404, message = "HTTP 404")
        showDetailsFailures[2L] = secondShowError

        syncObserver.errors.test {
            interactor.executeSync(SyncLibraryInteractor.Param(forceRefresh = true))

            (awaitItem() as SyncError.BackgroundSyncFailed).cause shouldBe secondShowError
            expectNoEvents()
        }
    }

    @Test
    fun `should stop the details requests after the first show given the details request fails with a 503`() = runTest(testDispatcher) {
        val unavailable = ApiHttpException(code = 503, message = "HTTP 503")
        followedShowsRepository.setEntries(listOf(followedShow(showId = 1L), followedShow(showId = 2L), followedShow(showId = 3L)))
        showDetailsFailures[1L] = unavailable

        syncObserver.errors.test {
            interactor.executeSync(SyncLibraryInteractor.Param(forceRefresh = true))

            (awaitItem() as SyncError.BackgroundSyncFailed).cause shouldBe unavailable
            expectNoEvents()
        }

        showDetailsRepository.fetchInvocations().map { it.id } shouldBe listOf(1L)
    }

    @Test
    fun `should send the first failure given the details request of a later show is cancelled`() = runTest(testDispatcher) {
        val firstShowError = SyncException(NetworkSyncError.Unknown("first show"))
        val cancellation = CancellationException("cancelled")
        followedShowsRepository.setEntries(listOf(followedShow(showId = 1L), followedShow(showId = 2L)))
        showDetailsFailures[1L] = firstShowError
        showDetailsFailures[2L] = cancellation

        syncObserver.errors.test {
            val thrown = shouldThrow<CancellationException> {
                interactor.executeSync(SyncLibraryInteractor.Param(forceRefresh = true))
            }

            thrown shouldBe cancellation
            (awaitItem() as SyncError.BackgroundSyncFailed).cause shouldBe firstShowError
            expectNoEvents()
        }
    }

    @Test
    fun `should propagate cancellation given the genre backfill is cancelled`() = runTest(testDispatcher) {
        watchedEpisodeSyncRepository.setWatchedShowsMissingGenres(listOf(11L))
        showDetailsRepository.setFetchError(CancellationException("cancelled"))

        shouldThrow<CancellationException> {
            interactor.executeSync(SyncLibraryInteractor.Param(forceRefresh = true))
        }
    }

    @Test
    fun `should restore the repeat viewings given the library sync runs`() = runTest(testDispatcher) {
        interactor.executeSync(SyncLibraryInteractor.Param(forceRefresh = true))

        rewatchRepository.hasSyncedRewatchSessions() shouldBe true
    }

    @Test
    fun `should not restore the repeat viewings given no active account`() = runTest(testDispatcher) {
        accountManager.setActiveProvider(null)

        interactor.executeSync(SyncLibraryInteractor.Param(forceRefresh = true))

        rewatchRepository.hasSyncedRewatchSessions() shouldBe false
    }

    @Test
    fun `should not restore the repeat viewings given the watched episode sync fails`() = runTest(testDispatcher) {
        watchedEpisodeSyncRepository.setSyncAllError(IllegalStateException("sync failed"))

        runCatching { interactor.executeSync(SyncLibraryInteractor.Param(forceRefresh = true)) }

        rewatchRepository.hasSyncedRewatchSessions() shouldBe false
    }

    private fun followedShow(showId: Long): FollowedShowEntry = FollowedShowEntry(
        showId = showId,
        followedAt = Instant.fromEpochMilliseconds(0L),
    )
}

private class LibraryStepRecorder(
    private val library: LibraryRepository,
    private val activitySyncRepository: ActivitySyncRepository,
    private val steps: MutableList<String>,
    private val error: () -> Throwable?,
    private val waitUntil: () -> CompletableDeferred<Unit>?,
) : LibraryRepository by library {

    override suspend fun syncLibrary(forceRefresh: Boolean) {
        steps.add("library")
        waitUntil()?.await()
        error()?.let { throw it }
        library.syncLibrary(forceRefresh)
        activitySyncRepository.markSyncedTo(ActivitySyncTypes.LIBRARY_WATCHLIST, ActivityType.SHOWS_WATCHLISTED)
    }
}

private class WatchedEpisodeStepRecorder(
    private val watchedEpisodes: WatchedEpisodeSyncRepository,
    private val steps: MutableList<String>,
) : WatchedEpisodeSyncRepository by watchedEpisodes {

    override suspend fun syncAllWatchedEpisodes(forceRefresh: Boolean) {
        steps.add("watched episodes")
        watchedEpisodes.syncAllWatchedEpisodes(forceRefresh)
    }
}

private class ShowDetailsFailureRecorder(
    private val showDetails: ShowDetailsRepository,
    private val failures: () -> Map<Long, Throwable>,
) : ShowDetailsRepository by showDetails {

    override suspend fun fetchShowDetails(id: Long, forceRefresh: Boolean) {
        showDetails.fetchShowDetails(id, forceRefresh)
        failures()[id]?.let { throw it }
    }
}
