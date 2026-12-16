package com.thomaskioko.tvmaniac.data.ratings.testing

import com.thomaskioko.tvmaniac.data.ratings.api.ProviderMetaDao
import com.thomaskioko.tvmaniac.data.ratings.api.ProviderRating
import com.thomaskioko.tvmaniac.db.Provider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

public class FakeProviderMetaDao : ProviderMetaDao {

    public var isCleared: Boolean = false
        private set

    override fun upsertProviderRating(showId: Long, provider: Provider, rating: Double, voteCount: Long, lastSyncedAt: Long) {
    }

    override fun observeProviderRating(showId: Long, provider: Provider): Flow<ProviderRating?> = flowOf(null)

    override fun clearAll() {
        isCleared = true
    }
}
