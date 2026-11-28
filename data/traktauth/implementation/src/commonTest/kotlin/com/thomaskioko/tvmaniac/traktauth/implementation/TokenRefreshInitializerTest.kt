package com.thomaskioko.tvmaniac.traktauth.implementation

import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.accountmanager.testing.FakeAccountManager
import com.thomaskioko.tvmaniac.core.tasks.testing.FakeBackgroundTaskScheduler
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test

class TokenRefreshInitializerTest {

    private val testDispatcher = StandardTestDispatcher()
    private val initializerScope = CoroutineScope(testDispatcher + Job())
    private val scheduler = FakeBackgroundTaskScheduler()
    private val accountManager = FakeAccountManager()

    @AfterTest
    fun tearDown() {
        initializerScope.cancel()
    }

    private fun startInitializer() {
        TokenRefreshInitializer(
            scheduler = scheduler,
            accountManager = accountManager,
            scope = initializerScope,
        ).init()
    }

    @Test
    fun `should not cancel the token refresh given the stored login is read after the app starts`() = runTest(testDispatcher) {
        accountManager.setStoredLoginsRead(false)

        startInitializer()
        runCurrent()

        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        accountManager.setStoredLoginsRead(true)
        runCurrent()

        scheduler.getScheduledRequests().single().id shouldBe TokenRefreshWorker.WORKER_NAME
        scheduler.getCancelledIds() shouldBe emptyList()
    }

    @Test
    fun `should cancel the token refresh given no Trakt account is signed in`() = runTest(testDispatcher) {
        startInitializer()
        runCurrent()

        scheduler.getCancelledIds() shouldBe listOf(TokenRefreshWorker.WORKER_NAME)
        scheduler.getScheduledRequests() shouldBe emptyList()
    }
}
