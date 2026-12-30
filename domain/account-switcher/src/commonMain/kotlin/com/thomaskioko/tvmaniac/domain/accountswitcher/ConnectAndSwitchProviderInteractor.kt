package com.thomaskioko.tvmaniac.domain.accountswitcher

import com.thomaskioko.tvmaniac.accountmanager.api.AccountManager
import com.thomaskioko.tvmaniac.accountmanager.api.AccountSwitchFailedException
import com.thomaskioko.tvmaniac.accountmanager.api.AuthError
import com.thomaskioko.tvmaniac.accountmanager.api.AuthManager
import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.core.base.IoCoroutineScope
import com.thomaskioko.tvmaniac.core.base.interactor.Interactor
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.minutes

@Inject
public class ConnectAndSwitchProviderInteractor(
    private val authManagers: Map<SyncProviderSource, AuthManager>,
    private val accountManager: AccountManager,
    @IoCoroutineScope private val appScope: CoroutineScope,
    private val switchAccountInteractor: SwitchAccountInteractor,
) : Interactor<ConnectAndSwitchProviderInteractor.Params>() {

    public data class Params(val target: SyncProviderSource)

    override suspend fun doWork(params: Params) {
        val target = params.target
        accountManager.setAuthError(null)
        authManagers[target]?.launchWebView()

        appScope.async { awaitSignInAndSwitch(target) }.await()
    }

    private suspend fun awaitSignInAndSwitch(target: SyncProviderSource) {
        val outcome = withTimeoutOrNull(OAUTH_TIMEOUT) {
            combine(accountManager.accounts, accountManager.authError(target)) { accounts, error ->
                when {
                    accounts.any { it.provider == target && it.isConnected } -> SignInOutcome.Connected
                    error == AuthError.OAuthCancelled -> SignInOutcome.Cancelled
                    error != null -> SignInOutcome.Failed
                    else -> null
                }
            }.filterNotNull().first()
        }

        when (outcome) {
            SignInOutcome.Connected -> switchAccountInteractor.executeSync(target)
            SignInOutcome.Cancelled -> Unit
            SignInOutcome.Failed -> {
                accountManager.setAuthError(null)
                throw AccountSwitchFailedException(target)
            }
            null -> throw AccountSwitchFailedException(target)
        }
    }

    private enum class SignInOutcome { Connected, Cancelled, Failed }

    private companion object {
        private val OAUTH_TIMEOUT = 2.minutes
    }
}
