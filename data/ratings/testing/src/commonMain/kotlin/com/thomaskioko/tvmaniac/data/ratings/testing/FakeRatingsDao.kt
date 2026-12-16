package com.thomaskioko.tvmaniac.data.ratings.testing

import com.thomaskioko.tvmaniac.data.ratings.api.EpisodeRatingEntry
import com.thomaskioko.tvmaniac.data.ratings.api.HighestRatedShow
import com.thomaskioko.tvmaniac.data.ratings.api.RatingsDao
import com.thomaskioko.tvmaniac.data.ratings.api.SeasonRatingEntry
import com.thomaskioko.tvmaniac.data.ratings.api.ShowRatingEntry
import com.thomaskioko.tvmaniac.followedshows.api.PendingAction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

public class FakeRatingsDao : RatingsDao {

    public var isCleared: Boolean = false
        private set

    override fun observePendingRatingsCount(): Flow<Long> = flowOf(0L)

    override fun observeUserRatingDistribution(): Flow<Map<Int, Long>> = flowOf(emptyMap())

    override fun observeHighestRatedShows(limit: Long): Flow<List<HighestRatedShow>> = flowOf(emptyList())

    override fun upsertShowUserRating(showId: Long, userRating: Long, ratedAt: Long, pendingAction: PendingAction) {
    }

    override fun saveRemoteShowRating(showId: Long, userRating: Long, ratedAt: Long) {
    }

    override fun observeShowRating(showId: Long): Flow<ShowRatingEntry?> = flowOf(null)

    override fun clearShowUserRating(showId: Long) {
    }

    override fun showRatingsWithUploadPendingAction(): List<ShowRatingEntry> = emptyList()

    override fun showRatingsWithDeletePendingAction(): List<ShowRatingEntry> = emptyList()

    override fun updateShowRatingPendingAction(showId: Long, action: PendingAction) {
    }

    override fun deleteShowRating(showId: Long) {
    }

    override fun upsertSeasonUserRating(seasonId: Long, userRating: Long, ratedAt: Long, pendingAction: PendingAction) {
    }

    override fun observeSeasonRating(seasonId: Long): Flow<SeasonRatingEntry?> = flowOf(null)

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

    override fun observeEpisodeRating(episodeId: Long): Flow<EpisodeRatingEntry?> = flowOf(null)

    override fun clearEpisodeUserRating(episodeId: Long) {
    }

    override fun episodeRatingsWithUploadPendingAction(): List<EpisodeRatingEntry> = emptyList()

    override fun episodeRatingsWithDeletePendingAction(): List<EpisodeRatingEntry> = emptyList()

    override fun updateEpisodeRatingPendingAction(episodeId: Long, action: PendingAction) {
    }

    override fun deleteEpisodeRating(episodeId: Long) {
    }

    override fun clearAll() {
        isCleared = true
    }
}
