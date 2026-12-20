package com.thomaskioko.tvmaniac.data.ratings.testing

import com.thomaskioko.tvmaniac.data.ratings.api.ProviderMetaDao
import com.thomaskioko.tvmaniac.data.ratings.api.ProviderRating
import com.thomaskioko.tvmaniac.db.Provider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

public class FakeProviderMetaDao : ProviderMetaDao {

    private val providerRatingFlow = MutableStateFlow<ProviderRating?>(null)

    public fun setProviderRating(rating: ProviderRating?) {
        providerRatingFlow.value = rating
    }

    override fun upsertProviderRating(showId: Long, provider: Provider, rating: Double, voteCount: Long, lastSyncedAt: Long) {
    }

    override fun observeProviderRating(showId: Long, provider: Provider): Flow<ProviderRating?> = providerRatingFlow.asStateFlow()

    override fun clearAll() {
        providerRatingFlow.value = null
    }
}
