package com.thomaskioko.tvmaniac.data.watchproviders.implementation

import com.thomaskioko.tvmaniac.data.watchproviders.api.WatchProviderDao
import com.thomaskioko.tvmaniac.data.watchproviders.api.WatchProviderRepository
import com.thomaskioko.tvmaniac.db.WatchProvidersByShowId
import com.thomaskioko.tvmaniac.locale.api.LocaleProvider
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import org.mobilenativefoundation.store.store5.impl.extensions.fresh
import org.mobilenativefoundation.store.store5.impl.extensions.get

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
public class DefaultWatchProviderRepository(
    private val store: WatchProvidersStore,
    private val dao: WatchProviderDao,
    private val localeProvider: LocaleProvider,
) : WatchProviderRepository {

    override suspend fun fetchWatchProviders(showId: Long, forceRefresh: Boolean) {
        when {
            forceRefresh -> store.fresh(showId)
            else -> store.get(showId)
        }
    }

    override fun observeWatchProviders(showId: Long): Flow<List<WatchProvidersByShowId>> =
        dao.observeWatchProvidersByShowId(showId, localeProvider.watchCountry())
}
