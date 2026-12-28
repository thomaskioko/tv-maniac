package com.thomaskioko.tvmaniac.domain.continuewatching

import com.thomaskioko.tvmaniac.accountmanager.api.AccountManager
import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.accountmanager.testing.FakeAccountManager
import com.thomaskioko.tvmaniac.accountmanager.testing.FakeProviderFeatures
import com.thomaskioko.tvmaniac.continuewatching.api.ContinueWatchingEntry
import com.thomaskioko.tvmaniac.continuewatching.testing.FakeContinueWatchingRepository
import com.thomaskioko.tvmaniac.continuewatching.testing.FakeContinueWatchingRepository.SyncInvocation
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeLogger
import com.thomaskioko.tvmaniac.data.showdetails.testing.FakeShowDetailsRepository
import com.thomaskioko.tvmaniac.data.watchproviders.testing.FakeWatchProviderRepository
import com.thomaskioko.tvmaniac.domain.showdetails.ShowMetadataSyncHelper
import com.thomaskioko.tvmaniac.domain.showdetails.SyncShowMetadataInteractor
import com.thomaskioko.tvmaniac.domain.syncactivity.SyncActivityInteractor
import com.thomaskioko.tvmaniac.episodes.api.model.ShowMetadataSyncInfo
import com.thomaskioko.tvmaniac.episodes.testing.FakeEpisodeRepository
import com.thomaskioko.tvmaniac.episodes.testing.FakeWatchedEpisodeSyncRepository
import com.thomaskioko.tvmaniac.requestmanager.testing.FakeRequestManagerRepository
import com.thomaskioko.tvmaniac.seasondetails.testing.FakeSeasonDetailsRepository
import com.thomaskioko.tvmaniac.syncactivity.testing.FakeTraktActivityRepository
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SyncContinueWatchingInteractorTest {

    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = AppCoroutineDispatchers(
        main = testDispatcher,
        io = testDispatcher,
        computation = testDispatcher,
        databaseWrite = testDispatcher,
        databaseRead = testDispatcher,
    )
    private val activityRepository = FakeTraktActivityRepository()
    private val continueWatchingRepository = FakeContinueWatchingRepository()
    private val showDetailsRepository = FakeShowDetailsRepository()
    private val seasonDetailsRepository = FakeSeasonDetailsRepository()
    private val watchedEpisodeSyncRepository = FakeWatchedEpisodeSyncRepository()
    private val watchProviderRepository = FakeWatchProviderRepository()
    private val requestManagerRepository = FakeRequestManagerRepository(initialRequestValid = false)
    private val episodeRepository = FakeEpisodeRepository()
    private val accountManager = FakeAccountManager().apply { setActiveProvider(SyncProviderSource.TRAKT) }

    private val syncActivityInteractor = SyncActivityInteractor(
        traktActivityRepository = activityRepository,
        dispatchers = dispatchers,
    )

    private val syncShowMetadataInteractor = SyncShowMetadataInteractor(
        showDetailsRepository = showDetailsRepository,
        seasonDetailsRepository = seasonDetailsRepository,
        watchProviderRepository = watchProviderRepository,
        dispatchers = dispatchers,
    )

    private fun buildInteractor(
        supportsContinueWatchingFetch: Boolean = true,
        accountManager: AccountManager = this.accountManager,
    ) = SyncContinueWatchingInteractor(
        accountManager = accountManager,
        syncActivityInteractor = syncActivityInteractor,
        continueWatchingRepository = continueWatchingRepository,
        syncShowMetadataInteractor = syncShowMetadataInteractor,
        showMetadataSyncHelper = ShowMetadataSyncHelper(episodeRepository),
        watchedEpisodeSyncRepository = watchedEpisodeSyncRepository,
        activeProviderFeatures = { FakeProviderFeatures(supportsContinueWatchingFetch = supportsContinueWatchingFetch) },
        requestManagerRepository = requestManagerRepository,
        dispatchers = dispatchers,
        logger = FakeLogger(),
    )

    private val interactor = buildInteractor()

    @Test
    fun `should skip when ttl valid and not force refresh`() = runTest(testDispatcher) {
        requestManagerRepository.requestValid = true

        interactor.executeSync(SyncContinueWatchingInteractor.Param(forceRefresh = false))

        activityRepository.fetchInvocations().shouldBeEmpty()
        continueWatchingRepository.syncInvocations().shouldBeEmpty()
        watchedEpisodeSyncRepository.syncAllInvocations().shouldBeEmpty()
    }

    @Test
    fun `should return at once given a sync for the same account is running`() = runTest(testDispatcher) {
        val gate = CompletableDeferred<Unit>()
        continueWatchingRepository.holdSyncUntil(gate)
        val running = launch { interactor.executeSync(SyncContinueWatchingInteractor.Param(forceRefresh = false)) }
        runCurrent()

        val second = async { interactor.executeSync(SyncContinueWatchingInteractor.Param(forceRefresh = true)) }
        runCurrent()

        second.isCompleted shouldBe true
        second.getCompletionExceptionOrNull() shouldBe null
        continueWatchingRepository.syncInvocations().size shouldBe 1

        gate.complete(Unit)
        running.join()
    }

    @Test
    fun `should cancel the running sync and sync the new account given the account switched`() = runTest(testDispatcher) {
        val gate = CompletableDeferred<Unit>()
        continueWatchingRepository.holdSyncUntil(gate)
        val running = async { interactor.executeSync(SyncContinueWatchingInteractor.Param(forceRefresh = false)) }
        runCurrent()

        accountManager.setActiveProvider(SyncProviderSource.SIMKL)
        val switched = async { interactor.executeSync(SyncContinueWatchingInteractor.Param(forceRefresh = true)) }
        runCurrent()

        running.isCancelled shouldBe false
        running.await()
        continueWatchingRepository.syncInvocations() shouldBe listOf(
            SyncInvocation(forceRefresh = false, useNitro = false),
            SyncInvocation(forceRefresh = true, useNitro = false),
        )

        gate.complete(Unit)
        switched.await()
    }

    @Test
    fun `should wait for the old sync to stop given the account switched`() = runTest(testDispatcher) {
        val cleanup = CompletableDeferred<Unit>()
        continueWatchingRepository.holdSyncUntil(CompletableDeferred())
        continueWatchingRepository.holdCancellationUntil(cleanup)
        val running = async { interactor.executeSync(SyncContinueWatchingInteractor.Param(forceRefresh = false)) }
        runCurrent()

        accountManager.setActiveProvider(SyncProviderSource.SIMKL)
        val switched = async { interactor.executeSync(SyncContinueWatchingInteractor.Param(forceRefresh = true)) }
        runCurrent()

        val syncsBeforeCleanup = continueWatchingRepository.syncInvocations().size
        cleanup.complete(Unit)
        continueWatchingRepository.holdSyncUntil(CompletableDeferred(Unit))
        running.await()
        switched.await()
        continueWatchingRepository.syncInvocations().size shouldBe 2
        syncsBeforeCleanup shouldBe 1
    }

    @Test
    fun `should wait for the first sync to stop given the account switched back during the switch`() = runTest(testDispatcher) {
        val cleanup = CompletableDeferred<Unit>()
        continueWatchingRepository.holdSyncUntil(CompletableDeferred())
        continueWatchingRepository.holdCancellationUntil(cleanup)
        val running = async { interactor.executeSync(SyncContinueWatchingInteractor.Param(forceRefresh = false)) }
        runCurrent()

        accountManager.setActiveProvider(SyncProviderSource.SIMKL)
        val switched = async { interactor.executeSync(SyncContinueWatchingInteractor.Param(forceRefresh = true)) }
        runCurrent()
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        val switchedBack = async { interactor.executeSync(SyncContinueWatchingInteractor.Param(forceRefresh = true)) }
        runCurrent()

        val syncsBeforeCleanup = continueWatchingRepository.syncInvocations().size
        cleanup.complete(Unit)
        continueWatchingRepository.holdSyncUntil(CompletableDeferred(Unit))
        running.await()
        switched.await()
        switchedBack.await()
        continueWatchingRepository.syncInvocations().size shouldBe 2
        syncsBeforeCleanup shouldBe 1
    }

    @Test
    fun `should wait for the cancelled sync to stop given its caller was cancelled`() = runTest(testDispatcher) {
        val cleanup = CompletableDeferred<Unit>()
        continueWatchingRepository.holdSyncUntil(CompletableDeferred())
        continueWatchingRepository.holdCancellationUntil(cleanup)
        val running = launch { interactor.executeSync(SyncContinueWatchingInteractor.Param(forceRefresh = false)) }
        runCurrent()

        running.cancel()
        val next = async { interactor.executeSync(SyncContinueWatchingInteractor.Param(forceRefresh = true)) }
        runCurrent()

        val syncsBeforeCleanup = continueWatchingRepository.syncInvocations().size
        cleanup.complete(Unit)
        continueWatchingRepository.holdSyncUntil(CompletableDeferred(Unit))
        next.await()
        continueWatchingRepository.syncInvocations().size shouldBe 2
        syncsBeforeCleanup shouldBe 1
    }

    @Test
    fun `should sync again given the earlier sync for the same account ended`() = runTest(testDispatcher) {
        interactor.executeSync(SyncContinueWatchingInteractor.Param(forceRefresh = true))
        interactor.executeSync(SyncContinueWatchingInteractor.Param(forceRefresh = true))

        continueWatchingRepository.syncInvocations().size shouldBe 2
    }

    @Test
    fun `should return at once given a sync for the new account already replaced the old one`() = runTest(testDispatcher) {
        val gate = CompletableDeferred<Unit>()
        continueWatchingRepository.holdSyncUntil(gate)
        val running = async { interactor.executeSync(SyncContinueWatchingInteractor.Param(forceRefresh = false)) }
        runCurrent()

        accountManager.setActiveProvider(SyncProviderSource.SIMKL)
        val switched = async { interactor.executeSync(SyncContinueWatchingInteractor.Param(forceRefresh = true)) }
        val refresh = async { interactor.executeSync(SyncContinueWatchingInteractor.Param(forceRefresh = true)) }
        runCurrent()

        refresh.isCompleted shouldBe true
        refresh.getCompletionExceptionOrNull() shouldBe null
        continueWatchingRepository.syncInvocations().size shouldBe 2

        gate.complete(Unit)
        running.await()
        switched.await()
    }

    @Test
    fun `should end with the sync of the new account given the account switches while an earlier call reads it`() =
        runTest(testDispatcher) {
            lateinit var syncInteractor: SyncContinueWatchingInteractor
            var switched = false
            val switchingAccountManager = object : AccountManager by accountManager {
                override fun getActiveProvider(): SyncProviderSource? {
                    val provider = accountManager.getActiveProvider()
                    if (!switched) {
                        switched = true
                        accountManager.setActiveProvider(SyncProviderSource.SIMKL)
                        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) {
                            syncInteractor.executeSync(SyncContinueWatchingInteractor.Param(forceRefresh = true, useNitro = true))
                        }
                    }
                    return provider
                }
            }
            syncInteractor = buildInteractor(accountManager = switchingAccountManager)

            syncInteractor.executeSync(SyncContinueWatchingInteractor.Param(forceRefresh = true, useNitro = false))
            runCurrent()

            continueWatchingRepository.syncInvocations().last() shouldBe SyncInvocation(forceRefresh = true, useNitro = true)
        }

    @Test
    fun `should send the cancellation to the caller given a show metadata fetch is cancelled`() = runTest(testDispatcher) {
        val cancellation = CancellationException("metadata cancelled")
        continueWatchingRepository.setEntries(listOf(watchedShow(showId = 7L)))
        showDetailsRepository.setFetchError(cancellation)

        val outcome = runCatching { interactor.executeSync(SyncContinueWatchingInteractor.Param(forceRefresh = true)) }

        outcome.exceptionOrNull()?.message shouldBe "metadata cancelled"
    }

    @Test
    fun `should skip sync given no active account`() = runTest(testDispatcher) {
        accountManager.setActiveProvider(null)
        continueWatchingRepository.setEntries(listOf(watchedShow(showId = 7L)))

        interactor.executeSync(SyncContinueWatchingInteractor.Param(forceRefresh = true))

        activityRepository.fetchInvocations().shouldBeEmpty()
        continueWatchingRepository.syncInvocations().shouldBeEmpty()
        watchedEpisodeSyncRepository.syncAllInvocations().shouldBeEmpty()
        showDetailsRepository.fetchInvocations().shouldBeEmpty()
    }

    @Test
    fun `should fetch activities and bulk watched episodes then sync continue watching`() =
        runTest(testDispatcher) {
            interactor.executeSync(SyncContinueWatchingInteractor.Param(forceRefresh = false))

            activityRepository.fetchInvocations() shouldBe listOf(false)
            watchedEpisodeSyncRepository.syncAllInvocations() shouldBe listOf(false)
            continueWatchingRepository.syncInvocations() shouldBe listOf(
                SyncInvocation(forceRefresh = false, useNitro = false),
            )
        }

    @Test
    fun `should propagate force refresh to bulk and continue watching syncs`() =
        runTest(testDispatcher) {
            requestManagerRepository.requestValid = true

            interactor.executeSync(SyncContinueWatchingInteractor.Param(forceRefresh = true))

            activityRepository.fetchInvocations() shouldBe listOf(true)
            watchedEpisodeSyncRepository.syncAllInvocations() shouldBe listOf(true)
            continueWatchingRepository.syncInvocations() shouldBe listOf(
                SyncInvocation(forceRefresh = true, useNitro = false),
            )
        }

    @Test
    fun `should propagate useNitro to continue watching sync`() = runTest(testDispatcher) {
        interactor.executeSync(SyncContinueWatchingInteractor.Param(forceRefresh = true, useNitro = true))

        continueWatchingRepository.syncInvocations() shouldBe listOf(
            SyncInvocation(forceRefresh = true, useNitro = true),
        )
    }

    @Test
    fun `should sync show and season details for every watched show without fetching providers`() = runTest(testDispatcher) {
        continueWatchingRepository.setEntries(
            listOf(
                watchedShow(showId = 42L),
                watchedShow(showId = 99L),
                watchedShow(showId = 101L),
            ),
        )

        interactor.executeSync(SyncContinueWatchingInteractor.Param(forceRefresh = false))

        showDetailsRepository.fetchInvocations().map { it.id } shouldContainExactlyInAnyOrder listOf(42L, 99L, 101L)
        seasonDetailsRepository.getSyncedShowIds() shouldContainExactlyInAnyOrder listOf(42L, 99L, 101L)
        watchProviderRepository.fetchInvocations().shouldBeEmpty()
    }

    @Test
    fun `should not force refresh per-show metadata even when the sync is forced`() = runTest(testDispatcher) {
        continueWatchingRepository.setEntries(listOf(watchedShow(showId = 7L)))

        interactor.executeSync(SyncContinueWatchingInteractor.Param(forceRefresh = true))

        showDetailsRepository.fetchInvocations().map { it.forceRefresh } shouldBe listOf(false)
        seasonDetailsRepository.getSyncedShowIds() shouldContainExactlyInAnyOrder listOf(7L)
        watchProviderRepository.fetchInvocations().shouldBeEmpty()
    }

    @Test
    fun `should skip metadata fan-out for ended show with complete episode data`() = runTest(testDispatcher) {
        continueWatchingRepository.setEntries(
            listOf(
                watchedShow(showId = 42L),
                watchedShow(showId = 99L),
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

        interactor.executeSync(SyncContinueWatchingInteractor.Param(forceRefresh = false))

        showDetailsRepository.fetchInvocations().map { it.id } shouldBe listOf(99L)
        seasonDetailsRepository.getSyncedShowIds() shouldBe listOf(99L)
    }

    @Test
    fun `should no-op metadata fan-out when no watched shows exist`() = runTest(testDispatcher) {
        interactor.executeSync(SyncContinueWatchingInteractor.Param(forceRefresh = false))

        showDetailsRepository.fetchInvocations().shouldBeEmpty()
        seasonDetailsRepository.getSyncedShowIds().shouldBeEmpty()
        watchProviderRepository.fetchInvocations().shouldBeEmpty()
    }

    @Test
    fun `should derive continue watching membership given continue watching fetch is unsupported`() = runTest(testDispatcher) {
        buildInteractor(supportsContinueWatchingFetch = false)
            .executeSync(SyncContinueWatchingInteractor.Param(forceRefresh = false))

        continueWatchingRepository.deriveMembershipInvocationCount() shouldBe 1
    }

    @Test
    fun `should not derive continue watching membership given continue watching fetch is supported`() = runTest(testDispatcher) {
        interactor.executeSync(SyncContinueWatchingInteractor.Param(forceRefresh = false))

        continueWatchingRepository.deriveMembershipInvocationCount() shouldBe 0
    }

    @Test
    fun `should skip continue watching sync given continue watching fetch is unsupported`() = runTest(testDispatcher) {
        buildInteractor(supportsContinueWatchingFetch = false)
            .executeSync(SyncContinueWatchingInteractor.Param(forceRefresh = false))

        continueWatchingRepository.syncInvocations().shouldBeEmpty()
        watchedEpisodeSyncRepository.syncAllInvocations() shouldBe listOf(false)
        continueWatchingRepository.deriveMembershipInvocationCount() shouldBe 1
    }

    @Test
    fun `should invoke continue watching sync given continue watching fetch is supported`() = runTest(testDispatcher) {
        interactor.executeSync(SyncContinueWatchingInteractor.Param(forceRefresh = false))

        continueWatchingRepository.syncInvocations() shouldBe listOf(
            SyncInvocation(forceRefresh = false, useNitro = false),
        )
        watchedEpisodeSyncRepository.syncAllInvocations() shouldBe listOf(false)
        continueWatchingRepository.deriveMembershipInvocationCount() shouldBe 0
    }

    private fun watchedShow(showId: Long): ContinueWatchingEntry = ContinueWatchingEntry(
        showId = showId,
        tmdbId = showId,
        airedEpisodes = 10L,
        completedCount = 1L,
        lastWatchedAt = NOW,
        lastUpdatedAt = NOW,
    )

    private companion object {
        private const val NOW = 1_750_000_000_000L
    }
}
