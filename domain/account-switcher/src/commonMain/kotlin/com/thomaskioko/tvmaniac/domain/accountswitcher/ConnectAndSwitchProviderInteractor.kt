package com.thomaskioko.tvmaniac.domain.accountswitcher

import com.thomaskioko.tvmaniac.accountmanager.api.AccountManager
import com.thomaskioko.tvmaniac.accountmanager.api.AccountSwitchFailedException
import com.thomaskioko.tvmaniac.accountmanager.api.AuthError
import com.thomaskioko.tvmaniac.accountmanager.api.AuthManager
import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.core.base.IoCoroutineScope
import com.thomaskioko.tvmaniac.core.base.interactor.Interactor
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.minutes

@Inject
@SingleIn(AppScope::class)
public class ConnectAndSwitchProviderInteractor(
    private val authManagers: Map<SyncProviderSource, AuthManager>,
    private val accountManager: AccountManager,
    @IoCoroutineScope private val appScope: CoroutineScope,
    private val switchAccountInteractor: SwitchAccountInteractor,
) : Interactor<ConnectAndSwitchProviderInteractor.Params>() {

    private val pendingSignIn = MutableStateFlow<Job?>(null)

    public data class Params(val target: SyncProviderSource)

    override suspend fun doWork(params: Params) {
        val target = params.target
        pendingSignIn.value?.cancel()
        accountManager.setAuthError(null)
        authManagers[target]?.launchWebView()

        val signIn = appScope.async { awaitSignIn(target) }
        pendingSignIn.value = signIn
        val switch = appScope.async { finishSwitch(target, signIn.await()) }

        withTimeoutOrNull(OAUTH_TIMEOUT) { signIn.await() } ?: throw AccountSwitchFailedException(target)
        switch.await()
    }

    private suspend fun awaitSignIn(target: SyncProviderSource): SignInOutcome =
        combine(accountManager.accounts, accountManager.authError(target)) { accounts, error ->
            when {
                accounts.any { it.provider == target && it.isConnected } -> SignInOutcome.Connected
                error == AuthError.OAuthCancelled -> SignInOutcome.Cancelled
                error != null -> SignInOutcome.Failed
                else -> null
            }
        }.filterNotNull().first()

    private suspend fun finishSwitch(target: SyncProviderSource, outcome: SignInOutcome) {
        when (outcome) {
            SignInOutcome.Connected -> switchAccountInteractor.executeSync(target)
            SignInOutcome.Cancelled -> Unit
            SignInOutcome.Failed -> {
                accountManager.setAuthError(null)
                throw AccountSwitchFailedException(target)
            }
        }
    }

    private enum class SignInOutcome { Connected, Cancelled, Failed }

    private companion object {
        private val OAUTH_TIMEOUT = 2.minutes
    }
}
