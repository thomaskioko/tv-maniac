package com.thomaskioko.tvmaniac.domain.accountswitcher

import com.thomaskioko.tvmaniac.accountmanager.api.AccountManager
import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.core.base.coroutines.AppScopeLauncher
import com.thomaskioko.tvmaniac.core.base.interactor.Interactor
import com.thomaskioko.tvmaniac.data.logout.api.LogoutHandler
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Inject
@SingleIn(AppScope::class)
public class SwitchAccountInteractor(
    private val logoutHandler: LogoutHandler,
    private val accountManager: AccountManager,
    private val resyncProfile: ResyncProfile,
    private val resyncLibrary: ResyncLibrary,
    private val resyncContinueWatching: ResyncContinueWatching,
    private val appScopeLauncher: AppScopeLauncher,
) : Interactor<SyncProviderSource>() {

    private val switchMutex = Mutex()

    override suspend fun doWork(params: SyncProviderSource) {
        switchMutex.withLock {
            val (targetAccounts, previousAccounts) = accountManager.accounts.first()
                .filter { it.isConnected }
                .partition { it.provider == params }
            if (targetAccounts.isEmpty() || previousAccounts.isEmpty()) return@withLock

            previousAccounts.forEach { accountManager.logout(it.provider) }
            logoutHandler.clearAccountAndTrackingData()
            accountManager.setActive(params)
            appScopeLauncher.launch(RESYNC_TAG) {
                resyncProfile()
                resyncLibrary()
                resyncContinueWatching()
            }
        }
    }

    private companion object {
        private const val RESYNC_TAG = "SwitchAccountResync"
    }
}
