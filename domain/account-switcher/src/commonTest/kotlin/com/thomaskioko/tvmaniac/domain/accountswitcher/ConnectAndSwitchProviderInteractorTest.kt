package com.thomaskioko.tvmaniac.domain.accountswitcher

import com.thomaskioko.tvmaniac.accountmanager.api.AccountSwitchFailedException
import com.thomaskioko.tvmaniac.accountmanager.api.AuthError
import com.thomaskioko.tvmaniac.accountmanager.api.ConnectedAccount
import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.accountmanager.testing.FakeAccountManager
import com.thomaskioko.tvmaniac.accountmanager.testing.FakeAuthManager
import com.thomaskioko.tvmaniac.core.base.coroutines.FakeAppScopeLauncher
import com.thomaskioko.tvmaniac.data.logout.testing.FakeLogoutHandler
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.minutes

internal class ConnectAndSwitchProviderInteractorTest {

    private val target = SyncProviderSource.SIMKL
    private val accountManager = FakeAccountManager()
    private val authManager = FakeAuthManager(target)
    private val logoutHandler = FakeLogoutHandler()
    private val resyncs = MutableStateFlow(0)

    private fun buildInteractor(scope: CoroutineScope): ConnectAndSwitchProviderInteractor =
        ConnectAndSwitchProviderInteractor(
            authManagers = mapOf(target to authManager),
            accountManager = accountManager,
            appScope = CoroutineScope(scope.coroutineContext + SupervisorJob(scope.coroutineContext.job)),
            switchAccountInteractor = SwitchAccountInteractor(
                logoutHandler = logoutHandler,
                accountManager = accountManager,
                resyncProfile = ResyncProfile { resyncs.update { it + 1 } },
                resyncLibrary = ResyncLibrary { },
                resyncContinueWatching = ResyncContinueWatching { },
                appScopeLauncher = FakeAppScopeLauncher(scope),
            ),
        )

    private fun connectTarget() {
        accountManager.setAccounts(
            listOf(
                ConnectedAccount(provider = SyncProviderSource.TRAKT, isConnected = true, isActive = true),
                ConnectedAccount(provider = target, isConnected = true, isActive = false),
            ),
        )
    }

    private fun TestScope.switchWasSkipped() {
        logoutHandler.accountAndTrackingDataCleared shouldBe false
        accountManager.getActiveProvider() shouldBe SyncProviderSource.TRAKT
        currentTime shouldBe 0
    }

    @Test
    fun `should switch to the target given its account connects`() = runTest {
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        authManager.setOnLaunchWebView { connectTarget() }

        buildInteractor(backgroundScope).executeSync(ConnectAndSwitchProviderInteractor.Params(target))

        accountManager.getActiveProvider() shouldBe target
        logoutHandler.accountAndTrackingDataCleared shouldBe true
    }

    @Test
    fun `should switch given the caller stops waiting while the sign-in page is open`() = runTest {
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        val interactor = buildInteractor(backgroundScope)

        val caller = launch { interactor.executeSync(ConnectAndSwitchProviderInteractor.Params(target)) }
        runCurrent()
        caller.cancel()
        connectTarget()
        runCurrent()

        logoutHandler.accountAndTrackingDataCleared shouldBe true
        accountManager.getActiveProvider() shouldBe target
    }

    @Test
    fun `should end at once without switching given the user leaves the sign-in page`() = runTest {
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        authManager.setOnLaunchWebView { accountManager.setAuthErrorValue(target, AuthError.OAuthCancelled) }

        buildInteractor(backgroundScope).executeSync(ConnectAndSwitchProviderInteractor.Params(target))

        switchWasSkipped()
    }

    @Test
    fun `should fail at once without switching given the sign-in fails`() = runTest {
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        authManager.setOnLaunchWebView { accountManager.setAuthErrorValue(target, AuthError.OAuthFailed) }

        val failure = shouldThrow<AccountSwitchFailedException> {
            buildInteractor(backgroundScope).executeSync(ConnectAndSwitchProviderInteractor.Params(target))
        }

        failure.target shouldBe target
        accountManager.authError(target).first() shouldBe null
        switchWasSkipped()
    }

    @Test
    fun `should fail at once given the sign-in fails after the page opened`() = runTest {
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        val switching = async {
            runCatching { buildInteractor(backgroundScope).executeSync(ConnectAndSwitchProviderInteractor.Params(target)) }
        }
        runCurrent()
        switching.isCompleted shouldBe false

        accountManager.setAuthErrorValue(target, AuthError.TokenExchangeFailed)
        runCurrent()

        switching.isCompleted shouldBe true
        switching.await().exceptionOrNull() shouldNotBe null
        switchWasSkipped()
    }

    @Test
    fun `should switch given the account connects and an error is also present`() = runTest {
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        authManager.setOnLaunchWebView {
            connectTarget()
            accountManager.setAuthErrorValue(target, AuthError.OAuthFailed)
        }

        buildInteractor(backgroundScope).executeSync(ConnectAndSwitchProviderInteractor.Params(target))

        accountManager.getActiveProvider() shouldBe target
    }

    @Test
    fun `should keep waiting given an error from before the switch`() = runTest {
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        accountManager.setAuthErrorValue(target, AuthError.OAuthFailed)
        val switching = async {
            buildInteractor(backgroundScope).executeSync(ConnectAndSwitchProviderInteractor.Params(target))
        }
        runCurrent()
        switching.isCompleted shouldBe false

        connectTarget()
        runCurrent()

        switching.isCompleted shouldBe true
        accountManager.getActiveProvider() shouldBe target
    }

    @Test
    fun `should keep waiting given the other provider reports an error`() = runTest {
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        val switching = async {
            buildInteractor(backgroundScope).executeSync(ConnectAndSwitchProviderInteractor.Params(target))
        }
        runCurrent()

        accountManager.setAuthErrorValue(SyncProviderSource.TRAKT, AuthError.OAuthFailed)
        runCurrent()
        switching.isCompleted shouldBe false

        connectTarget()
        runCurrent()

        switching.isCompleted shouldBe true
        accountManager.getActiveProvider() shouldBe target
    }

    @Test
    fun `should fail after two minutes given nothing happens`() = runTest {
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)

        val failure = shouldThrow<AccountSwitchFailedException> {
            buildInteractor(backgroundScope).executeSync(ConnectAndSwitchProviderInteractor.Params(target))
        }

        failure.target shouldBe target
        currentTime shouldBe 2.minutes.inWholeMilliseconds
        logoutHandler.accountAndTrackingDataCleared shouldBe false
    }

    @Test
    fun `should keep the error of the other provider given the switch times out`() = runTest {
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        authManager.setOnLaunchWebView { accountManager.setAuthErrorValue(SyncProviderSource.TRAKT, AuthError.TokenExpired) }

        shouldThrow<AccountSwitchFailedException> {
            buildInteractor(backgroundScope).executeSync(ConnectAndSwitchProviderInteractor.Params(target))
        }

        accountManager.authError(SyncProviderSource.TRAKT).first() shouldBe AuthError.TokenExpired
    }

    @Test
    fun `should sign out the old provider given the sign-in finishes after the switch times out`() = runTest {
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        shouldThrow<AccountSwitchFailedException> {
            buildInteractor(backgroundScope).executeSync(ConnectAndSwitchProviderInteractor.Params(target))
        }

        connectTarget()
        runCurrent()

        accountManager.lastLogoutProvider shouldBe SyncProviderSource.TRAKT
        accountManager.getActiveProvider() shouldBe target
        logoutHandler.accountAndTrackingDataCleared shouldBe true
    }

    @Test
    fun `should switch once given a second attempt after the first one times out`() = runTest {
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        val interactor = buildInteractor(backgroundScope)
        shouldThrow<AccountSwitchFailedException> {
            interactor.executeSync(ConnectAndSwitchProviderInteractor.Params(target))
        }
        authManager.setOnLaunchWebView { connectTarget() }

        interactor.executeSync(ConnectAndSwitchProviderInteractor.Params(target))
        runCurrent()

        resyncs.value shouldBe 1
        accountManager.getActiveProvider() shouldBe target
    }
}
