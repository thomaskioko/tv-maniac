package com.thomaskioko.tvmaniac.startwatching.implementation

import com.thomaskioko.tvmaniac.accountmanager.api.AccountManager
import com.thomaskioko.tvmaniac.core.base.IoCoroutineScope
import com.thomaskioko.tvmaniac.core.networkutil.api.extensions.fresh
import com.thomaskioko.tvmaniac.core.networkutil.api.extensions.get
import com.thomaskioko.tvmaniac.followedshows.api.FollowedShowsSyncLock
import com.thomaskioko.tvmaniac.startwatching.api.StartWatchingDao
import com.thomaskioko.tvmaniac.startwatching.api.StartWatchingRepository
import com.thomaskioko.tvmaniac.startwatching.api.StartWatchingShow
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
public class DefaultStartWatchingRepository(
    private val startWatchingStore: StartWatchingWatchlistStore,
    private val accountManager: AccountManager,
    private val dao: StartWatchingDao,
    @IoCoroutineScope scope: CoroutineScope,
    @FollowedShowsSyncLock private val syncLock: Mutex,
) : StartWatchingRepository {

    private val startWatchingShows: Flow<List<StartWatchingShow>> =
        dao.observeStartWatchingShows()
            .shareIn(scope, SharingStarted.WhileSubscribed(SHARING_STOP_TIMEOUT_MS), replay = 1)

    override fun observeStartWatching(): Flow<List<StartWatchingShow>> = startWatchingShows

    override suspend fun getStartWatching(): List<StartWatchingShow> = dao.getStartWatchingShows()

    override suspend fun syncWatchlist(forceRefresh: Boolean) {
        if (accountManager.getActiveProvider() == null) return

        syncLock.withLock {
            when {
                forceRefresh -> startWatchingStore.fresh(Unit)
                else -> startWatchingStore.get(Unit)
            }
        }
    }

    private companion object {
        private const val SHARING_STOP_TIMEOUT_MS = 5_000L
    }
}
