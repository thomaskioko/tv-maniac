package com.thomaskioko.tvmaniac.domain.episode

import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.accountmanager.testing.FakeAccountManager
import com.thomaskioko.tvmaniac.accountmanager.testing.FakeProviderFeatures
import com.thomaskioko.tvmaniac.core.base.interactor.executeSync
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeLogger
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiHttpException
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiNetworkException
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.data.library.testing.FakeLibraryRepository
import com.thomaskioko.tvmaniac.data.ratings.testing.FakeRatingsRepository
import com.thomaskioko.tvmaniac.data.rewatch.testing.FakeRewatchRepository
import com.thomaskioko.tvmaniac.data.user.testing.FakeUserRepository
import com.thomaskioko.tvmaniac.episodes.testing.FakeWatchedEpisodeSyncRepository
import com.thomaskioko.tvmaniac.lists.testing.FakeListRepository
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import kotlin.coroutines.cancellation.CancellationException
import kotlin.test.Test

internal class SyncPendingUploadsInteractorTest {

    private val syncRepository = FakeWatchedEpisodeSyncRepository()
    private val libraryRepository = FakeLibraryRepository()
    private val listRepository = FakeListRepository()
    private val rewatchRepository = FakeRewatchRepository()
    private val ratingsRepository = FakeRatingsRepository()
    private val userRepository = FakeUserRepository()
    private val accountManager = FakeAccountManager()
    private val logger = FakeLogger()
    private var providerFeatures = FakeProviderFeatures(supportsLists = true)

    private val interactor = SyncPendingUploadsInteractor(
        syncRepository = syncRepository,
        libraryRepository = libraryRepository,
        listRepository = listRepository,
        rewatchRepository = rewatchRepository,
        ratingsRepository = ratingsRepository,
        userRepository = userRepository,
        activeProviderFeatures = { providerFeatures },
        accountManager = accountManager,
        logger = logger,
    )

    @Test
    fun `should push every pending queue given an active account`() = runTest {
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        providerFeatures = FakeProviderFeatures(supportsLists = true)

        interactor.executeSync()

        syncRepository.syncPendingCallCount() shouldBe 1
        libraryRepository.syncPendingFollowedShowsInvocations() shouldBe 1
        rewatchRepository.hasSentPendingRewatches() shouldBe true
        listRepository.syncPendingListsCalls() shouldBe listOf("test-user")
        ratingsRepository.hasSentPendingRatings() shouldBe true
    }

    @Test
    fun `should skip the list push given the provider has no list support`() = runTest {
        accountManager.setActiveProvider(SyncProviderSource.SIMKL)
        providerFeatures = FakeProviderFeatures(supportsLists = false)

        interactor.executeSync()

        syncRepository.syncPendingCallCount() shouldBe 1
        libraryRepository.syncPendingFollowedShowsInvocations() shouldBe 1
        listRepository.syncPendingListsCalls().shouldBeEmpty()
    }

    @Test
    fun `should skip the list push given no current user slug`() = runTest {
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        providerFeatures = FakeProviderFeatures(supportsLists = true)
        userRepository.setUserProfile(null)

        interactor.executeSync()

        listRepository.syncPendingListsCalls().shouldBeEmpty()
        ratingsRepository.hasSentPendingRatings() shouldBe true
    }

    @Test
    fun `should make no request given no active account`() = runTest {
        accountManager.setActiveProvider(null)
        syncRepository.setPendingEpisodesError(RuntimeException("should never run"))

        interactor.executeSync()

        syncRepository.syncPendingCallCount() shouldBe 0
        libraryRepository.syncPendingFollowedShowsInvocations() shouldBe 0
        rewatchRepository.hasSentPendingRewatches() shouldBe false
        listRepository.syncPendingListsCalls().shouldBeEmpty()
        ratingsRepository.hasSentPendingRatings() shouldBe false
    }

    @Test
    fun `should throw the error and report no repeat viewings sent given the repeat viewing upload fails`() = runTest {
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        val uploadError = RuntimeException("repeat viewing upload failed")
        rewatchRepository.setSyncException(uploadError)

        val thrown = shouldThrow<RuntimeException> { interactor.executeSync() }

        thrown shouldBe uploadError
        rewatchRepository.hasSentPendingRewatches() shouldBe false
    }

    @Test
    fun `should upload the follows and the repeat viewings and the lists and the ratings given the episode upload is rejected`() = runTest {
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        val rejected = ApiHttpException(code = 401, message = "HTTP 401")
        syncRepository.setPendingEpisodesError(rejected)

        val thrown = shouldThrow<ApiHttpException> { interactor.executeSync() }

        thrown shouldBe rejected
        libraryRepository.syncPendingFollowedShowsInvocations() shouldBe 1
        rewatchRepository.hasSentPendingRewatches() shouldBe true
        listRepository.syncPendingListsCalls() shouldBe listOf("test-user")
        ratingsRepository.hasSentPendingRatings() shouldBe true
    }

    @Test
    fun `should upload nothing more given the episode upload fails with a network error`() = runTest {
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        val offline = ApiNetworkException(kind = ApiResponse.Error.NetworkFailure.Kind.Connectivity, message = "offline")
        syncRepository.setPendingEpisodesError(offline)

        val thrown = shouldThrow<ApiNetworkException> { interactor.executeSync() }

        thrown shouldBe offline
        libraryRepository.syncPendingFollowedShowsInvocations() shouldBe 0
        rewatchRepository.hasSentPendingRewatches() shouldBe false
        listRepository.syncPendingListsCalls().shouldBeEmpty()
        ratingsRepository.hasSentPendingRatings() shouldBe false
    }

    @Test
    fun `should upload nothing more given the follow upload times out`() = runTest {
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        val timeout = ApiNetworkException(kind = ApiResponse.Error.NetworkFailure.Kind.Timeout, message = "timeout")
        libraryRepository.setSyncPendingFollowedShowsError(timeout)

        val thrown = shouldThrow<ApiNetworkException> { interactor.executeSync() }

        thrown shouldBe timeout
        syncRepository.syncPendingCallCount() shouldBe 1
        rewatchRepository.hasSentPendingRewatches() shouldBe false
        listRepository.syncPendingListsCalls().shouldBeEmpty()
        ratingsRepository.hasSentPendingRatings() shouldBe false
    }

    @Test
    fun `should throw the first error given two uploads are rejected`() = runTest {
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        val episodeError = ApiHttpException(code = 401, message = "HTTP 401")
        syncRepository.setPendingEpisodesError(episodeError)
        libraryRepository.setSyncPendingFollowedShowsError(ApiHttpException(code = 420, message = "HTTP 420"))

        val thrown = shouldThrow<ApiHttpException> { interactor.executeSync() }

        thrown shouldBe episodeError
        ratingsRepository.hasSentPendingRatings() shouldBe true
    }

    @Test
    fun `should throw the network error given the episode upload is rejected and the follow upload times out`() = runTest {
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        syncRepository.setPendingEpisodesError(ApiHttpException(code = 401, message = "HTTP 401"))
        val timeout = ApiNetworkException(kind = ApiResponse.Error.NetworkFailure.Kind.Timeout, message = "timeout")
        libraryRepository.setSyncPendingFollowedShowsError(timeout)

        val thrown = shouldThrow<ApiNetworkException> { interactor.executeSync() }

        thrown shouldBe timeout
        rewatchRepository.hasSentPendingRewatches() shouldBe false
        ratingsRepository.hasSentPendingRatings() shouldBe false
    }

    @Test
    fun `should upload the lists and the ratings given the repeat viewing upload fails with a plain error`() = runTest {
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        rewatchRepository.setSyncException(IllegalStateException("repeat viewing upload failed"))

        shouldThrow<IllegalStateException> { interactor.executeSync() }

        listRepository.syncPendingListsCalls() shouldBe listOf("test-user")
        ratingsRepository.hasSentPendingRatings() shouldBe true
    }

    @Test
    fun `should upload the rating again at the next run given the rating upload failed`() = runTest {
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        ratingsRepository.setSyncPendingRatingsError(IllegalStateException("rating upload failed"))

        shouldThrow<IllegalStateException> { interactor.executeSync() }
        ratingsRepository.hasSentPendingRatings() shouldBe false
        ratingsRepository.setSyncPendingRatingsError(null)
        interactor.executeSync()

        ratingsRepository.hasSentPendingRatings() shouldBe true
    }

    @Test
    fun `should throw the cancellation given the run is cancelled`() = runTest {
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        syncRepository.setPendingEpisodesError(CancellationException("cancelled"))

        shouldThrow<CancellationException> { interactor.executeSync() }

        libraryRepository.syncPendingFollowedShowsInvocations() shouldBe 0
        ratingsRepository.hasSentPendingRatings() shouldBe false
    }
}
