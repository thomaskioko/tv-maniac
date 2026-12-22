package com.thomaskioko.tvmaniac.accountmanager.implementation

import app.cash.turbine.test
import com.thomaskioko.tvmaniac.accountmanager.api.AccountAuthState
import com.thomaskioko.tvmaniac.accountmanager.api.AuthError
import com.thomaskioko.tvmaniac.accountmanager.api.AuthState
import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.accountmanager.api.TokenRefreshResult
import com.thomaskioko.tvmaniac.accountmanager.testing.FakeAccountAuthRepository
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.oauth.testing.FakeAuthStateHolder
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class DefaultAccountManagerTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val dispatchers = AppCoroutineDispatchers(
        io = dispatcher,
        computation = dispatcher,
        databaseWrite = dispatcher,
        databaseRead = dispatcher,
        main = dispatcher,
    )

    private val traktRepository = FakeAccountAuthRepository(SyncProviderSource.TRAKT)
    private val authStateHolder = FakeAuthStateHolder()
    private val accountManager = DefaultAccountManager(
        repositories = mapOf(SyncProviderSource.TRAKT to traktRepository),
        authStateHolder = authStateHolder,
        dispatchers = dispatchers,
    )

    @Test
    fun `should expose TRAKT as the active provider when logged in`() = runTest {
        accountManager.activeProvider.test {
            awaitItem().shouldBeNull()

            traktRepository.setState(AccountAuthState.LOGGED_IN)
            awaitItem() shouldBe SyncProviderSource.TRAKT

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should report connected only while logged in`() = runTest {
        accountManager.isConnected.test {
            awaitItem() shouldBe false

            traktRepository.setState(AccountAuthState.LOGGED_IN)
            awaitItem() shouldBe true

            traktRepository.setState(AccountAuthState.LOGGED_OUT)
            awaitItem() shouldBe false

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should resolve the active provider synchronously from login state`() = runTest {
        accountManager.getActiveProvider().shouldBeNull()

        traktRepository.setState(AccountAuthState.LOGGED_IN)

        accountManager.getActiveProvider() shouldBe SyncProviderSource.TRAKT
    }

    @Test
    fun `should keep the last signed-in provider active given two providers are logged in`() = runTest {
        val simklRepository = FakeAccountAuthRepository(SyncProviderSource.SIMKL)
        val manager = DefaultAccountManager(
            repositories = mapOf(
                SyncProviderSource.SIMKL to simklRepository,
                SyncProviderSource.TRAKT to traktRepository,
            ),
            authStateHolder = authStateHolder,
            dispatchers = dispatchers,
        )

        traktRepository.setState(AccountAuthState.LOGGED_IN)
        traktRepository.triggerLogin()
        simklRepository.setState(AccountAuthState.LOGGED_IN)
        simklRepository.triggerLogin()

        manager.getActiveProvider() shouldBe SyncProviderSource.SIMKL
    }

    @Test
    fun `should emit a TRAKT connection event on sign in`() = runTest {
        accountManager.connectionEvents.test {
            traktRepository.triggerLogin()
            awaitItem() shouldBe SyncProviderSource.TRAKT

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should clear the active provider after logging out`() = runTest {
        traktRepository.setState(AccountAuthState.LOGGED_IN)
        accountManager.getActiveProvider() shouldBe SyncProviderSource.TRAKT

        accountManager.logout(SyncProviderSource.TRAKT)

        accountManager.getActiveProvider().shouldBeNull()
    }

    @Test
    fun `should refresh tokens for the active provider`() = runTest {
        traktRepository.setState(AccountAuthState.LOGGED_IN)
        traktRepository.setRefreshOutcome(TokenRefreshResult.TokenRevoked)

        accountManager.refreshActiveTokens() shouldBe TokenRefreshResult.TokenRevoked
    }

    @Test
    fun `should return NotLoggedIn when refreshing without an active provider`() = runTest {
        accountManager.refreshActiveTokens() shouldBe TokenRefreshResult.NotLoggedIn
    }

    @Test
    fun `should expose the active account when logged in`() = runTest {
        accountManager.activeAccount.test {
            awaitItem().shouldBeNull()

            traktRepository.setState(AccountAuthState.LOGGED_IN)
            val account = awaitItem()
            account?.provider shouldBe SyncProviderSource.TRAKT
            account?.isConnected shouldBe true
            account?.isActive shouldBe true

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should expose the active provider token state when logged in`() = runTest {
        val authState = AuthState(
            accessToken = "token",
            refreshToken = "refresh",
            isAuthorized = true,
        )

        accountManager.activeAuthState.test {
            awaitItem().shouldBeNull()

            traktRepository.setAuthState(authState)
            traktRepository.setState(AccountAuthState.LOGGED_IN)
            awaitItem() shouldBe authState

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should wait for the stored logins given they are not read yet`() = runTest {
        authStateHolder.setStoredLoginsRead(false)

        val waiting = async { accountManager.awaitStoredLogins() }
        runCurrent()
        waiting.isCompleted shouldBe false

        authStateHolder.setStoredLoginsRead(true)
        runCurrent()
        waiting.isCompleted shouldBe true
    }

    @Test
    fun `should expose only the error of the given provider given two providers`() = runTest {
        val simklRepository = FakeAccountAuthRepository(SyncProviderSource.SIMKL)
        val manager = DefaultAccountManager(
            repositories = mapOf(
                SyncProviderSource.TRAKT to traktRepository,
                SyncProviderSource.SIMKL to simklRepository,
            ),
            authStateHolder = authStateHolder,
            dispatchers = dispatchers,
        )

        traktRepository.setAuthErrorValue(AuthError.OAuthFailed)

        manager.authError(SyncProviderSource.TRAKT).first() shouldBe AuthError.OAuthFailed
        manager.authError(SyncProviderSource.SIMKL).first().shouldBeNull()
    }

    @Test
    fun `should follow the error of the given provider given it changes`() = runTest {
        accountManager.authError(SyncProviderSource.TRAKT).test {
            awaitItem().shouldBeNull()

            traktRepository.setAuthErrorValue(AuthError.OAuthCancelled)
            awaitItem() shouldBe AuthError.OAuthCancelled

            traktRepository.setAuthErrorValue(null)
            awaitItem().shouldBeNull()
        }
    }

    @Test
    fun `should expose no error given the provider has no repository`() = runTest {
        accountManager.authError(SyncProviderSource.SIMKL).first().shouldBeNull()
    }

    @Test
    fun `should keep the sign-in error given the other provider has none and the screen opens later`() = runTest {
        SyncProviderSource.entries.forEach { failed ->
            val manager = managerWithErrors(mapOf(failed to AuthError.OAuthFailed))

            manager.authError.test {
                expectMostRecentItem() shouldBe AuthError.OAuthFailed
            }
        }
    }

    @Test
    fun `should show the error that needs the user most given both providers have one`() = runTest {
        SyncProviderSource.entries.forEach { first ->
            val other = SyncProviderSource.entries.first { it != first }

            managerWithErrors(mapOf(first to AuthError.OAuthFailed, other to AuthError.OAuthCancelled)).authError.test {
                expectMostRecentItem() shouldBe AuthError.OAuthFailed
            }
            managerWithErrors(mapOf(first to AuthError.OAuthFailed, other to AuthError.TokenExpired)).authError.test {
                expectMostRecentItem() shouldBe AuthError.TokenExpired
            }
        }
    }

    private suspend fun managerWithErrors(errors: Map<SyncProviderSource, AuthError>): DefaultAccountManager =
        DefaultAccountManager(
            repositories = SyncProviderSource.entries.associateWith { provider ->
                FakeAccountAuthRepository(provider).also { it.setAuthError(errors[provider]) }
            },
            authStateHolder = authStateHolder,
            dispatchers = dispatchers,
        )
}
