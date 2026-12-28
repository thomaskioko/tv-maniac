package com.thomaskioko.tvmaniac.data.ratings.testing

import com.thomaskioko.tvmaniac.data.ratings.api.EpisodeRating
import com.thomaskioko.tvmaniac.data.ratings.api.HighestRatedShow
import com.thomaskioko.tvmaniac.data.ratings.api.RatingsRepository
import com.thomaskioko.tvmaniac.data.ratings.api.SeasonRating
import com.thomaskioko.tvmaniac.data.ratings.api.ShowRating
import com.thomaskioko.tvmaniac.followedshows.api.PendingAction
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine

public class FakeRatingsRepository : RatingsRepository {

    private var syncPendingRatingsError: Throwable? = null
    private var communityRatingGate: CompletableDeferred<Unit>? = null
    public var syncUserRatingsCount: Int = 0
        private set
    private val refreshedCommunityRatings = mutableListOf<Long>()
    private var pendingRatingsSent: Boolean = false
    private val showRatingFlow = MutableStateFlow(
        ShowRating(userRating = null, communityRating = null, communityVotes = null, pendingAction = PendingAction.NOTHING),
    )
    private val seasonRatingFlow = MutableStateFlow(
        SeasonRating(userRating = null, pendingAction = PendingAction.NOTHING),
    )
    private val episodeRatingFlow = MutableStateFlow(
        EpisodeRating(userRating = null, pendingAction = PendingAction.NOTHING),
    )
    private val episodeRatingOverrides = MutableStateFlow<Map<Long, EpisodeRating>>(emptyMap())
    private val pendingRatingsFlow = MutableStateFlow(false)
    private val userRatingDistribution = MutableStateFlow<Map<Int, Long>>(emptyMap())

    public fun setUserRatingDistribution(distribution: Map<Int, Long>) {
        userRatingDistribution.value = distribution
    }

    override fun observeUserRatingDistribution(): Flow<Map<Int, Long>> = userRatingDistribution.asStateFlow()

    private val highestRatedShows = MutableStateFlow<List<HighestRatedShow>>(emptyList())

    public fun setHighestRatedShows(shows: List<HighestRatedShow>) {
        highestRatedShows.value = shows
    }

    override fun observeHighestRatedShows(limit: Long): Flow<List<HighestRatedShow>> = highestRatedShows.asStateFlow()

    public fun setSyncPendingRatingsError(error: Throwable?) {
        syncPendingRatingsError = error
    }

    public fun setCommunityRatingGate(gate: CompletableDeferred<Unit>?) {
        communityRatingGate = gate
    }

    public fun hasSentPendingRatings(): Boolean = pendingRatingsSent

    public fun setPendingRatings(hasPending: Boolean) {
        pendingRatingsFlow.value = hasPending
    }

    override fun observePendingRatings(): Flow<Boolean> = pendingRatingsFlow.asStateFlow()

    public fun setShowRating(rating: ShowRating) {
        showRatingFlow.value = rating
    }

    public fun setSeasonRating(rating: SeasonRating) {
        seasonRatingFlow.value = rating
    }

    public fun setEpisodeRating(rating: EpisodeRating) {
        episodeRatingFlow.value = rating
    }

    public fun setEpisodeRating(episodeId: Long, rating: EpisodeRating) {
        episodeRatingOverrides.value += (episodeId to rating)
    }

    override suspend fun rateShow(showId: Long, rating: Int) {
    }

    override suspend fun removeShowRating(showId: Long) {
    }

    override suspend fun syncPendingRatings() {
        syncPendingRatingsError?.let { throw it }
        pendingRatingsSent = true
    }

    override suspend fun syncUserRatings() {
        syncUserRatingsCount++
    }

    public fun refreshedCommunityRatings(): List<Long> = refreshedCommunityRatings.toList()

    override suspend fun refreshCommunityRating(showId: Long, forceRefresh: Boolean) {
        refreshedCommunityRatings += showId
        communityRatingGate?.await()
    }

    override fun observeShowRating(showId: Long): Flow<ShowRating> = showRatingFlow.asStateFlow()

    override suspend fun rateSeason(seasonId: Long, rating: Int) {
    }

    override suspend fun removeSeasonRating(seasonId: Long) {
    }

    override fun observeSeasonRating(seasonId: Long): Flow<SeasonRating> = seasonRatingFlow.asStateFlow()

    override suspend fun rateEpisode(episodeId: Long, rating: Int) {
    }

    override suspend fun removeEpisodeRating(episodeId: Long) {
    }

    override fun observeEpisodeRating(episodeId: Long): Flow<EpisodeRating> =
        combine(episodeRatingFlow, episodeRatingOverrides) { fallback, overrides ->
            overrides[episodeId] ?: fallback
        }
}
