package com.thomaskioko.tvmaniac.episodes.api

import com.thomaskioko.tvmaniac.db.EpisodeById
import com.thomaskioko.tvmaniac.episodes.api.model.EpisodeWatch
import com.thomaskioko.tvmaniac.episodes.api.model.MostWatchedShow
import com.thomaskioko.tvmaniac.episodes.api.model.PreviousEpisodeWatch
import com.thomaskioko.tvmaniac.episodes.api.model.RecentlyWatchedEpisode
import com.thomaskioko.tvmaniac.episodes.api.model.SeasonWatchProgress
import com.thomaskioko.tvmaniac.episodes.api.model.ShowMetadataSyncInfo
import com.thomaskioko.tvmaniac.episodes.api.model.ShowWatchProgress
import com.thomaskioko.tvmaniac.episodes.api.model.TrackedShowEpisode
import com.thomaskioko.tvmaniac.episodes.api.model.UpcomingEpisode
import com.thomaskioko.tvmaniac.episodes.api.model.WatchedEpisodeRuntime
import com.thomaskioko.tvmaniac.episodes.api.model.WatchedShowComposition
import kotlinx.coroutines.flow.Flow
import kotlin.time.Duration

public interface EpisodeRepository {

    public fun observeEpisodeById(episodeId: Long): Flow<EpisodeById?>

    public fun observeEpisodeWatches(episodeId: Long): Flow<List<EpisodeWatch>>

    /** Observes the most-recently watched episodes across all shows, newest first. */
    public fun observeRecentlyWatched(limit: Long): Flow<List<RecentlyWatchedEpisode>>

    public fun observeWatchedEpisodeRuntimes(): Flow<List<WatchedEpisodeRuntime>>

    public fun observeWatchedShowComposition(): Flow<List<WatchedShowComposition>>

    public fun observeMostWatchedShows(limit: Long): Flow<List<MostWatchedShow>>

    public suspend fun markEpisodeAsWatched(
        showId: Long,
        episodeId: Long,
        seasonNumber: Long,
        episodeNumber: Long,
        watchedAt: Long? = null,
        useReleaseDate: Boolean = false,
    )

    public suspend fun updateWatchedDate(
        showId: Long,
        seasonNumber: Long,
        episodeNumber: Long,
        watchedAt: Long? = null,
        useReleaseDate: Boolean = false,
    )

    /**
     * Mark an episode as watched along with all previous unwatched episodes.
     * Automatically adds the show to the library if not already there.
     */
    public suspend fun markEpisodeAndPreviousEpisodesWatched(
        showId: Long,
        episodeId: Long,
        seasonNumber: Long,
        episodeNumber: Long,
        watchedAt: Long? = null,
        useReleaseDate: Boolean = false,
    )

    /**
     * Mark an episode as unwatched. The SQL view automatically updates next episode calculations.
     */
    public suspend fun markEpisodeAsUnwatched(showId: Long, episodeId: Long)

    /**
     * Observe watch progress for a specific season.
     */
    public fun observeSeasonWatchProgress(showId: Long, seasonNumber: Long): Flow<SeasonWatchProgress>

    /**
     * Observe watch progress for an entire show (across all seasons).
     */
    public fun observeShowWatchProgress(showId: Long): Flow<ShowWatchProgress>

    /**
     * Observe watch progress for all seasons of a show.
     * Returns a list of SeasonWatchProgress, one per season.
     */
    public fun observeAllSeasonsWatchProgress(showId: Long): Flow<List<SeasonWatchProgress>>

    /**
     * Mark all episodes in a season as watched.
     * Automatically adds the show to the library if not already there.
     */
    public suspend fun markSeasonWatched(
        showId: Long,
        seasonNumber: Long,
        watchedAt: Long? = null,
        useReleaseDate: Boolean = false,
    )

    /**
     * Mark all episodes in a season as watched along with all previous seasons.
     * Automatically adds the show to the library if not already there.
     */
    public suspend fun markSeasonAndPreviousSeasonsWatched(
        showId: Long,
        seasonNumber: Long,
        watchedAt: Long? = null,
        useReleaseDate: Boolean = false,
    )

    public suspend fun markShowWatched(
        showId: Long,
        watchedAt: Long? = null,
        useReleaseDate: Boolean = false,
    )

    /**
     * Mark all episodes in a season as unwatched.
     */
    public suspend fun markSeasonUnwatched(showId: Long, seasonNumber: Long)

    /**
     * Observe count of unwatched episodes in seasons before the specified season number.
     * Used for reactive UI to determine if previous seasons dialog should be shown.
     */
    public fun observeUnwatchedCountInPreviousSeasons(
        showId: Long,
        seasonNumber: Long,
    ): Flow<Long>

    /**
     * Get upcoming episodes from followed shows within the specified time window.
     * Only returns episodes that have first_aired set and are not yet watched.
     * Time filtering (from current time to now + limit) is handled internally.
     * @param limit Duration from now to search for upcoming episodes
     * @return List of upcoming episodes ordered by air time
     */
    public suspend fun getUpcomingEpisodesFromFollowedShows(limit: Duration): List<UpcomingEpisode>

    /**
     * Observes the unwatched episodes of every tracked show that can still air, with or without an account.
     * The list starts two days before now, because an episode with only a day has no time zone.
     * The day and the time of the calendar win over the first air date of the episode. Only the calendar knows if the
     * time is exact. In all other cases [TrackedShowEpisode.hasAirTime] is false, and the UTC date is the air day.
     */
    public fun observeUpcomingEpisodesOfTrackedShows(): Flow<List<TrackedShowEpisode>>

    public suspend fun syncUpcomingEpisodes(
        startDate: String,
        days: Int,
        forceRefresh: Boolean = false,
    )

    public suspend fun getShowMetadataSyncInfo(showId: Long): ShowMetadataSyncInfo?

    public suspend fun getEpisodeId(
        showId: Long,
        seasonNumber: Long,
        episodeNumber: Long,
    ): Long?

    /**
     * Get the watch of the episode directly before this one. Returns null when that episode is not watched or its date is unknown.
     */
    public suspend fun getPreviousEpisodeWatch(
        showId: Long,
        seasonNumber: Long,
        episodeNumber: Long,
    ): PreviousEpisodeWatch?

    /**
     * Count the aired, unwatched episodes that a mark of this target changes. A single episode always counts as 1.
     * [markPrevious] adds the episodes before an episode, or the seasons before a season.
     */
    public suspend fun countEpisodesToMark(
        target: WatchedDateTarget,
        showId: Long,
        seasonNumber: Long = 0,
        episodeNumber: Long = 0,
        markPrevious: Boolean = false,
    ): Int

    public companion object {
        public const val ALL_SEASONS: Long = Long.MAX_VALUE
    }
}
