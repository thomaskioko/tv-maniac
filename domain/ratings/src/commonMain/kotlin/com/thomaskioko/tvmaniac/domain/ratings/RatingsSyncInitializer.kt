package com.thomaskioko.tvmaniac.domain.ratings

import com.thomaskioko.tvmaniac.core.base.IoCoroutineScope
import com.thomaskioko.tvmaniac.data.ratings.api.RatingsRepository
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch

/**
 * Pushes pending rating writes to the active provider whenever an unsynced rating appears in the
 * local rating state. Keeps rate/remove interactors single-responsibility: they only mutate local
 * state. A rating that failed to upload goes again at the next reconnect or run of the pending uploads.
 *
 * Also reads the ratings already held by the active provider once per launch, so statistics and show
 * details show what was rated elsewhere without waiting for each show to be opened.
 */
@Inject
public class RatingsSyncInitializer(
    @IoCoroutineScope private val coroutineScope: CoroutineScope,
    ratingsRepositoryLazy: Lazy<RatingsRepository>,
) {

    private val ratingsRepository by ratingsRepositoryLazy

    public fun init() {
        coroutineScope.launch {
            ratingsRepository.syncUserRatings()
        }

        coroutineScope.launch {
            ratingsRepository.observePendingRatings()
                .filter { it }
                .collect { ratingsRepository.syncPendingRatings() }
        }
    }
}
