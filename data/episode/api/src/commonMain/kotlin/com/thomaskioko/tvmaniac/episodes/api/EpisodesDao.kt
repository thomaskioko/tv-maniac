package com.thomaskioko.tvmaniac.episodes.api

import com.thomaskioko.tvmaniac.db.EpisodeById
import com.thomaskioko.tvmaniac.db.GetEpisodeByShowSeasonEpisodeNumber
import com.thomaskioko.tvmaniac.db.GetShowMetadataSyncInfo
import com.thomaskioko.tvmaniac.db.LatestSeasonForShow
import com.thomaskioko.tvmaniac.db.NextEpisodeForShow
import com.thomaskioko.tvmaniac.db.UpcomingEpisodesFromFollowedShows
import com.thomaskioko.tvmaniac.episodes.api.model.TrackedShowEpisode
import kotlinx.coroutines.flow.Flow
import kotlin.time.Duration
import com.thomaskioko.tvmaniac.db.Episode as EpisodeCache

public interface EpisodesDao {

    public fun insert(entity: EpisodeCache)

    public fun insert(list: List<EpisodeCache>)

    public fun delete(id: Long)

    public fun deleteAll()

    public fun observeEpisodeById(episodeId: Long): Flow<EpisodeById?>

    public suspend fun getEpisodeByShowSeasonEpisodeNumber(
        showId: Long,
        seasonNumber: Long,
        episodeNumber: Long,
    ): GetEpisodeByShowSeasonEpisodeNumber?

    public suspend fun updateFirstAired(
        showId: Long,
        seasonNumber: Long,
        episodeNumber: Long,
        firstAired: Long,
    )

    public fun observeUpcomingEpisodesFromFollowedShows(
        limit: Duration,
    ): Flow<List<UpcomingEpisodesFromFollowedShows>>

    public suspend fun getUpcomingEpisodesFromFollowedShows(
        limit: Duration,
    ): List<UpcomingEpisodesFromFollowedShows>

    public fun observeUpcomingEpisodesOfTrackedShows(): Flow<List<TrackedShowEpisode>>

    public fun observeNextEpisodeForShow(
        showId: Long,
        includeSpecials: Boolean,
    ): Flow<NextEpisodeForShow?>

    public suspend fun getNextEpisodeForShow(
        showId: Long,
        includeSpecials: Boolean,
    ): NextEpisodeForShow?

    public fun observeLatestSeasonForShow(
        showId: Long,
        includeSpecials: Boolean,
    ): Flow<LatestSeasonForShow?>

    public suspend fun getShowMetadataSyncInfo(showId: Long): GetShowMetadataSyncInfo?
}
