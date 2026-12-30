package com.thomaskioko.tvmaniac.domain.accountswitcher

import com.thomaskioko.tvmaniac.accountmanager.api.ConnectedAccount
import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.accountmanager.testing.FakeAccountManager
import com.thomaskioko.tvmaniac.core.base.coroutines.FakeAppScopeLauncher
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeLogger
import com.thomaskioko.tvmaniac.data.logout.api.LogoutHandler
import com.thomaskioko.tvmaniac.data.logout.testing.FakeLogoutHandler
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

internal class AccountSwitchInitializerTest {

    private val accountManager = FakeAccountManager()
    private val logoutHandler = FakeLogoutHandler()
    private val logger = FakeLogger()

    private fun TestScope.startInitializer(handler: LogoutHandler = logoutHandler) {
        AccountSwitchInitializer(
            logger = logger,
            coroutineScope = backgroundScope,
            accountManagerLazy = lazyOf(accountManager),
            switchAccountInteractorLazy = lazyOf(
                SwitchAccountInteractor(
                    logoutHandler = handler,
                    accountManager = accountManager,
                    resyncProfile = { },
                    resyncLibrary = { },
                    resyncContinueWatching = { },
                    appScopeLauncher = FakeAppScopeLauncher(backgroundScope),
                ),
            ),
        ).init()
        runCurrent()
    }

    private fun TestScope.signIn(provider: SyncProviderSource, vararg connected: SyncProviderSource) {
        accountManager.setAccounts(
            (connected.toSet() + provider).map { ConnectedAccount(provider = it, isConnected = true, isActive = it == provider) },
        )
        accountManager.emitConnection(provider)
        runCurrent()
    }

    @Test
    fun `should sign out the old provider given a sign-in that no switch waits for`() = runTest {
        startInitializer()

        signIn(SyncProviderSource.SIMKL, SyncProviderSource.TRAKT)

        accountManager.lastLogoutProvider shouldBe SyncProviderSource.TRAKT
        logoutHandler.accountAndTrackingDataCleared shouldBe true
        accountManager.getActiveProvider() shouldBe SyncProviderSource.SIMKL
    }

    @Test
    fun `should keep the data given a sign-in while signed out`() = runTest {
        startInitializer()

        signIn(SyncProviderSource.SIMKL)

        accountManager.lastLogoutProvider shouldBe null
        logoutHandler.accountAndTrackingDataCleared shouldBe false
    }

    @Test
    fun `should wait for the stored sign-ins given a sign-in while the app starts`() = runTest {
        accountManager.setStoredLoginsRead(false)
        startInitializer()

        signIn(SyncProviderSource.SIMKL, SyncProviderSource.TRAKT)
        accountManager.lastLogoutProvider shouldBe null

        accountManager.setStoredLoginsRead(true)
        runCurrent()
        accountManager.lastLogoutProvider shouldBe SyncProviderSource.TRAKT
    }

    @Test
    fun `should finish the next switch given an earlier one fails`() = runTest {
        val clears = MutableStateFlow(0)
        startInitializer(
            object : LogoutHandler {
                override suspend fun clearAccountData() = Unit

                override suspend fun clearAccountAndTrackingData() {
                    check(clears.updateAndGet { it + 1 } > 1) { "The database is locked" }
                }
            },
        )

        signIn(SyncProviderSource.SIMKL, SyncProviderSource.TRAKT)
        logger.recordedWarnings.size shouldBe 1

        signIn(SyncProviderSource.TRAKT, SyncProviderSource.SIMKL)
        clears.value shouldBe 2
        logger.recordedWarnings.size shouldBe 1
        accountManager.getActiveProvider() shouldBe SyncProviderSource.TRAKT
    }
}
