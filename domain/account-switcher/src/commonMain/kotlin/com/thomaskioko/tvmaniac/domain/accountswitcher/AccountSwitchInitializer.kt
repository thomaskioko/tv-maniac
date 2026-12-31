package com.thomaskioko.tvmaniac.domain.accountswitcher

import com.thomaskioko.tvmaniac.accountmanager.api.AccountManager
import com.thomaskioko.tvmaniac.core.base.IoCoroutineScope
import com.thomaskioko.tvmaniac.core.logger.Logger
import com.thomaskioko.tvmaniac.core.view.InvokeError
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.launch

@Inject
public class AccountSwitchInitializer(
    private val logger: Logger,
    @IoCoroutineScope private val coroutineScope: CoroutineScope,
    accountManagerLazy: Lazy<AccountManager>,
    switchAccountInteractorLazy: Lazy<SwitchAccountInteractor>,
) {

    private val accountManager by accountManagerLazy
    private val switchAccountInteractor by switchAccountInteractorLazy

    public fun init() {
        coroutineScope.launch {
            accountManager.awaitStoredLogins()
            accountManager.connectionEvents.collect { provider ->
                switchAccountInteractor(provider)
                    .filterIsInstance<InvokeError>()
                    .collect { logger.warning(TAG, "Account switch failed", it.throwable) }
            }
        }
    }

    private companion object {
        private const val TAG = "AccountSwitchInitializer"
    }
}
