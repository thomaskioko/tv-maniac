package com.thomaskioko.tvmaniac.data.ratings.testing

import com.thomaskioko.tvmaniac.data.ratings.api.EpisodeRatingEntry
import com.thomaskioko.tvmaniac.data.ratings.api.HighestRatedShow
import com.thomaskioko.tvmaniac.data.ratings.api.RatingsDao
import com.thomaskioko.tvmaniac.data.ratings.api.SeasonRatingEntry
import com.thomaskioko.tvmaniac.data.ratings.api.ShowRatingEntry
import com.thomaskioko.tvmaniac.followedshows.api.PendingAction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

public class FakeRatingsDao : RatingsDao {

    public var isCleared: Boolean = false
        private set

    private val pendingRatingsCountFlow = MutableStateFlow(0L)
    private val userRatingDistributionFlow = MutableStateFlow<Map<Int, Long>>(emptyMap())
    private val highestRatedShowsFlow = MutableStateFlow<List<HighestRatedShow>>(emptyList())
    private val showRatingFlow = MutableStateFlow<ShowRatingEntry?>(null)
    private val seasonRatingFlow = MutableStateFlow<SeasonRatingEntry?>(null)
    private val episodeRatingFlow = MutableStateFlow<EpisodeRatingEntry?>(null)
    private var showRatingsWithUploadPendingAction: List<ShowRatingEntry> = emptyList()

    public fun setPendingRatingsCount(count: Long) {
        pendingRatingsCountFlow.value = count
    }

    public fun setUserRatingDistribution(distribution: Map<Int, Long>) {
        userRatingDistributionFlow.value = distribution
    }

    public fun setHighestRatedShows(shows: List<HighestRatedShow>) {
        highestRatedShowsFlow.value = shows
    }

    public fun setShowRating(entry: ShowRatingEntry?) {
        showRatingFlow.value = entry
    }

    public fun setSeasonRating(entry: SeasonRatingEntry?) {
        seasonRatingFlow.value = entry
    }

    public fun setEpisodeRating(entry: EpisodeRatingEntry?) {
        episodeRatingFlow.value = entry
    }

    public fun setShowRatingsWithUploadPendingAction(entries: List<ShowRatingEntry>) {
        showRatingsWithUploadPendingAction = entries
    }

    override fun observePendingRatingsCount(): Flow<Long> = pendingRatingsCountFlow.asStateFlow()

    override fun observeUserRatingDistribution(): Flow<Map<Int, Long>> = userRatingDistributionFlow.asStateFlow()

    override fun observeHighestRatedShows(limit: Long): Flow<List<HighestRatedShow>> = highestRatedShowsFlow.asStateFlow()

    override fun upsertShowUserRating(showId: Long, userRating: Long, ratedAt: Long, pendingAction: PendingAction) {
    }

    override fun saveRemoteShowRating(showId: Long, userRating: Long, ratedAt: Long) {
    }

    override fun observeShowRating(showId: Long): Flow<ShowRatingEntry?> = showRatingFlow.asStateFlow()

    override fun clearShowUserRating(showId: Long) {
    }

    override fun showRatingsWithUploadPendingAction(): List<ShowRatingEntry> = showRatingsWithUploadPendingAction

    override fun showRatingsWithDeletePendingAction(): List<ShowRatingEntry> = emptyList()

    override fun updateShowRatingPendingAction(showId: Long, action: PendingAction) {
    }

    override fun deleteShowRating(showId: Long) {
    }

    override fun upsertSeasonUserRating(seasonId: Long, userRating: Long, ratedAt: Long, pendingAction: PendingAction) {
    }

    override fun observeSeasonRating(seasonId: Long): Flow<SeasonRatingEntry?> = seasonRatingFlow.asStateFlow()

    override fun clearSeasonUserRating(seasonId: Long) {
    }

    override fun seasonRatingsWithUploadPendingAction(): List<SeasonRatingEntry> = emptyList()

    override fun seasonRatingsWithDeletePendingAction(): List<SeasonRatingEntry> = emptyList()

    override fun updateSeasonRatingPendingAction(seasonId: Long, action: PendingAction) {
    }

    override fun deleteSeasonRating(seasonId: Long) {
    }

    override fun upsertEpisodeUserRating(episodeId: Long, userRating: Long, ratedAt: Long, pendingAction: PendingAction) {
    }

    override fun observeEpisodeRating(episodeId: Long): Flow<EpisodeRatingEntry?> = episodeRatingFlow.asStateFlow()

    override fun clearEpisodeUserRating(episodeId: Long) {
    }

    override fun episodeRatingsWithUploadPendingAction(): List<EpisodeRatingEntry> = emptyList()

    override fun episodeRatingsWithDeletePendingAction(): List<EpisodeRatingEntry> = emptyList()

    override fun updateEpisodeRatingPendingAction(episodeId: Long, action: PendingAction) {
    }

    override fun deleteEpisodeRating(episodeId: Long) {
    }

    override fun clearAll() {
        pendingRatingsCountFlow.value = 0L
        userRatingDistributionFlow.value = emptyMap()
        highestRatedShowsFlow.value = emptyList()
        showRatingFlow.value = null
        seasonRatingFlow.value = null
        episodeRatingFlow.value = null
        showRatingsWithUploadPendingAction = emptyList()
        isCleared = true
    }
}
