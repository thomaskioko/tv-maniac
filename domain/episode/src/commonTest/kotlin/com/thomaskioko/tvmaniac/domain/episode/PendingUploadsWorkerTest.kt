package com.thomaskioko.tvmaniac.domain.episode

import app.cash.turbine.test
import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.accountmanager.testing.FakeAccountManager
import com.thomaskioko.tvmaniac.accountmanager.testing.FakeProviderFeatures
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeLogger
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiHttpException
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiNetworkException
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.core.tasks.api.WorkerResult
import com.thomaskioko.tvmaniac.data.library.testing.FakeLibraryRepository
import com.thomaskioko.tvmaniac.data.ratings.testing.FakeRatingsRepository
import com.thomaskioko.tvmaniac.data.rewatch.testing.FakeRewatchRepository
import com.thomaskioko.tvmaniac.data.user.testing.FakeUserRepository
import com.thomaskioko.tvmaniac.episodes.testing.FakeWatchedEpisodeSyncRepository
import com.thomaskioko.tvmaniac.lists.testing.FakeListRepository
import com.thomaskioko.tvmaniac.syncstate.api.SyncError
import com.thomaskioko.tvmaniac.syncstate.testing.FakeSyncObserver
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

internal class PendingUploadsWorkerTest {

    private val syncRepository = FakeWatchedEpisodeSyncRepository()
    private val libraryRepository = FakeLibraryRepository()
    private val listRepository = FakeListRepository()
    private val rewatchRepository = FakeRewatchRepository()
    private val userRepository = FakeUserRepository()
    private val accountManager = FakeAccountManager()
    private val logger = FakeLogger()
    private val syncObserver = FakeSyncObserver()
    private var providerFeatures = FakeProviderFeatures(supportsLists = true)

    private val interactor = SyncPendingUploadsInteractor(
        syncRepository = syncRepository,
        libraryRepository = libraryRepository,
        listRepository = listRepository,
        rewatchRepository = rewatchRepository,
        ratingsRepository = FakeRatingsRepository(),
        userRepository = userRepository,
        activeProviderFeatures = { providerFeatures },
        accountManager = accountManager,
        logger = logger,
    )

    private val worker = PendingUploadsWorker(
        syncPendingUploadsInteractor = lazy { interactor },
        syncObserver = syncObserver,
        logger = logger,
    )

    @Test
    fun `should return the cancellation as the retry cause`() = runTest {
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        val cause = CancellationException("cancelled")
        syncRepository.setPendingEpisodesError(cause)

        worker.doWork().shouldBeInstanceOf<WorkerResult.Retry>().cause shouldBe cause
    }

    @Test
    fun `should return Success when user is logged in and sync completes`() = runTest {
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        syncRepository.setPendingEpisodesError(null)

        val result = worker.doWork()

        result.shouldBeInstanceOf<WorkerResult.Success>()
    }

    @Test
    fun `should return Success without syncing when user is logged out`() = runTest {
        accountManager.setActiveProvider(null)
        syncRepository.setPendingEpisodesError(RuntimeException("should never run"))

        val result = worker.doWork()

        result.shouldBeInstanceOf<WorkerResult.Success>()
        libraryRepository.syncPendingFollowedShowsInvocations() shouldBe 0
    }

    @Test
    fun `should flush pending followed shows when user is logged in`() = runTest {
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)

        worker.doWork().shouldBeInstanceOf<WorkerResult.Success>()

        libraryRepository.syncPendingFollowedShowsInvocations() shouldBe 1
    }

    @Test
    fun `should return a retry carrying the cause given the episode upload fails with a network error`() = runTest {
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        val cause = ApiNetworkException(kind = ApiResponse.Error.NetworkFailure.Kind.Connectivity, message = "offline")
        syncRepository.setPendingEpisodesError(cause)

        val retry = worker.doWork().shouldBeInstanceOf<WorkerResult.Retry>()

        retry.message shouldBe "offline"
        retry.cause shouldBe cause
    }

    @Test
    fun `should return a failure carrying the cause given the episode upload is rejected with a 404`() = runTest {
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        val cause = ApiHttpException(code = 404, message = "HTTP 404")
        syncRepository.setPendingEpisodesError(cause)

        val failure = worker.doWork().shouldBeInstanceOf<WorkerResult.Failure>()

        failure.message shouldBe "HTTP 404"
        failure.cause shouldBe cause
    }

    @Test
    fun `should return a failure given the episode upload throws an error that is not an API error`() = runTest {
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        val cause = RuntimeException("database locked")
        syncRepository.setPendingEpisodesError(cause)

        worker.doWork().shouldBeInstanceOf<WorkerResult.Failure>().cause shouldBe cause
    }

    @Test
    fun `should return a retry carrying the timeout given the episode upload is rejected and a later upload times out`() = runTest {
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        syncRepository.setPendingEpisodesError(ApiHttpException(code = 404, message = "HTTP 404"))
        val timeout = ApiNetworkException(kind = ApiResponse.Error.NetworkFailure.Kind.Timeout, message = "timeout")
        libraryRepository.setSyncPendingFollowedShowsError(timeout)

        worker.doWork().shouldBeInstanceOf<WorkerResult.Retry>().cause shouldBe timeout
    }

    @Test
    fun `should leave error reporting to the scheduler given an episode upload is rejected`() = runTest {
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        syncRepository.setPendingEpisodesError(ApiHttpException(code = 404, message = "HTTP 404"))

        worker.doWork()

        logger.recordedErrors.size shouldBe 0
        logger.breadcrumbs.size shouldBe 0
        syncObserver.loggedErrors().shouldBeEmpty()
    }

    @Test
    fun `should succeed on the next upload given the network recovers`() = runTest {
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)

        syncRepository.setPendingEpisodesError(
            ApiNetworkException(kind = ApiResponse.Error.NetworkFailure.Kind.Connectivity, message = "flaky"),
        )
        worker.doWork().shouldBeInstanceOf<WorkerResult.Retry>()

        syncRepository.setPendingEpisodesError(null)
        worker.doWork().shouldBeInstanceOf<WorkerResult.Success>()
    }

    @Test
    fun `should sync pending lists given trakt provider supports lists`() = runTest {
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        providerFeatures = FakeProviderFeatures(supportsLists = true)

        worker.doWork().shouldBeInstanceOf<WorkerResult.Success>()

        listRepository.syncPendingListsCalls() shouldBe listOf("test-user")
    }

    @Test
    fun `should skip pending lists sync given provider does not support lists`() = runTest {
        accountManager.setActiveProvider(SyncProviderSource.SIMKL)
        providerFeatures = FakeProviderFeatures(supportsLists = false)

        worker.doWork().shouldBeInstanceOf<WorkerResult.Success>()

        listRepository.syncPendingListsCalls().shouldBeEmpty()
    }

    @Test
    fun `should skip pending lists sync given no current user`() = runTest {
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        providerFeatures = FakeProviderFeatures(supportsLists = true)
        userRepository.setUserProfile(null)

        worker.doWork().shouldBeInstanceOf<WorkerResult.Success>()

        listRepository.syncPendingListsCalls().shouldBeEmpty()
    }

    @Test
    fun `should notify observers given the provider rejects an episode upload`() = runTest {
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        val cause = ApiHttpException(code = 404, message = "HTTP 404")
        syncRepository.setPendingEpisodesError(cause)

        syncObserver.errors.test {
            worker.doWork().shouldBeInstanceOf<WorkerResult.Failure>()
            val event = awaitItem()
            event.shouldBeInstanceOf<SyncError.BackgroundSyncFailed>()
            event.operationId shouldBe PendingUploadsWorker.WORKER_NAME
            event.cause shouldBe cause
        }
    }

    @Test
    fun `should notify observers given an episode upload loses its connection`() = runTest {
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        val cause = ApiNetworkException(kind = ApiResponse.Error.NetworkFailure.Kind.Connectivity, message = "offline")
        syncRepository.setPendingEpisodesError(cause)

        syncObserver.errors.test {
            worker.doWork().shouldBeInstanceOf<WorkerResult.Retry>()
            awaitItem().shouldBeInstanceOf<SyncError.BackgroundSyncFailed>().cause shouldBe cause
        }
    }
}
