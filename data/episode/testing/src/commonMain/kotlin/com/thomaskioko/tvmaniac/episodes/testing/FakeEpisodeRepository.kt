package com.thomaskioko.tvmaniac.episodes.testing

import com.thomaskioko.tvmaniac.db.EpisodeById
import com.thomaskioko.tvmaniac.episodes.api.EpisodeRepository
import com.thomaskioko.tvmaniac.episodes.api.WatchedDateTarget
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
import com.thomaskioko.tvmaniac.upnext.api.model.NextEpisodeWithShow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlin.time.Duration

public data class MarkEpisodeWatchedCall(
    val showId: Long,
    val episodeId: Long,
    val seasonNumber: Long,
    val episodeNumber: Long,
    val markPreviousEpisodes: Boolean = false,
    val watchedAt: Long? = null,
    val useReleaseDate: Boolean = false,
)

public data class UpdateWatchedDateCall(
    val showId: Long,
    val seasonNumber: Long,
    val episodeNumber: Long,
    val watchedAt: Long? = null,
    val useReleaseDate: Boolean = false,
)

public data class MarkSeasonWatchedCall(
    val showId: Long,
    val seasonNumber: Long,
    val markPreviousSeasons: Boolean,
    val watchedAt: Long? = null,
    val useReleaseDate: Boolean = false,
)

public data class MarkShowWatchedCall(
    val showId: Long,
    val watchedAt: Long? = null,
    val useReleaseDate: Boolean = false,
)

public data class MarkEpisodeUnwatchedCall(
    val showId: Long,
    val episodeId: Long,
)

public data class ObserveUnwatchedCountCall(
    val showId: Long,
    val seasonNumber: Long,
)

public data class CountEpisodesToMarkCall(
    val target: WatchedDateTarget,
    val showId: Long,
    val seasonNumber: Long = 0,
    val episodeNumber: Long = 0,
    val markPrevious: Boolean = false,
)

public data class SyncParams(
    val startDate: String,
    val days: Int,
    val forceRefresh: Boolean,
)

public class FakeEpisodeRepository : EpisodeRepository {
    private val trackedShowEpisodes = MutableStateFlow<List<TrackedShowEpisode>>(emptyList())

    private val watchedEpisodeRuntimesFlow = MutableStateFlow<List<WatchedEpisodeRuntime>>(emptyList())
    private val mostWatchedShowsFlow = MutableStateFlow<List<MostWatchedShow>>(emptyList())
    private val watchedShowCompositionFlow = MutableStateFlow<List<WatchedShowComposition>>(emptyList())

    public fun setWatchedEpisodeRuntimes(runtimes: List<WatchedEpisodeRuntime>) {
        watchedEpisodeRuntimesFlow.value = runtimes
    }

    public fun setWatchedShowComposition(composition: List<WatchedShowComposition>) {
        watchedShowCompositionFlow.value = composition
    }

    public fun setMostWatchedShows(shows: List<MostWatchedShow>) {
        mostWatchedShowsFlow.value = shows
    }
    private val nextEpisodesForWatchlist = MutableStateFlow<List<NextEpisodeWithShow>>(emptyList())
    private val episodeByIdFlow = MutableStateFlow<EpisodeById?>(null)
    private val episodeFlowsById = mutableMapOf<Long, MutableStateFlow<EpisodeById?>>()
    private val episodeWatchesFlow = MutableStateFlow<Map<Long, List<EpisodeWatch>>>(emptyMap())
    private val seasonWatchProgressFlow = MutableStateFlow(SeasonWatchProgress(0, 0, 0, 0))
    private val showWatchProgressFlow = MutableStateFlow(ShowWatchProgress(0, 0, 0))
    private val allSeasonsWatchProgressFlow = MutableStateFlow<List<SeasonWatchProgress>>(emptyList())
    private val unwatchedCountInPreviousSeasonsFlow = MutableStateFlow(0L)
    private val upcomingEpisodesFlow = MutableStateFlow<List<UpcomingEpisode>>(emptyList())
    private val recentlyWatchedFlow = MutableStateFlow<List<RecentlyWatchedEpisode>>(emptyList())
    private val showMetadataSyncInfo = mutableMapOf<Long, ShowMetadataSyncInfo?>()
    private val episodeIds = mutableMapOf<Triple<Long, Long, Long>, Long?>()
    private val previousEpisodeWatches = mutableMapOf<Triple<Long, Long, Long>, PreviousEpisodeWatch?>()
    private val episodesToMarkCounts = mutableMapOf<CountEpisodesToMarkCall, Int>()

    public var lastMarkEpisodeWatchedCall: MarkEpisodeWatchedCall? = null
        private set

    public var lastObserveUnwatchedCountCall: ObserveUnwatchedCountCall? = null
        private set

    public var lastUpdateWatchedDateCall: UpdateWatchedDateCall? = null
        private set

    public var lastMarkSeasonWatchedCall: MarkSeasonWatchedCall? = null
        private set

    public var lastMarkShowWatchedCall: MarkShowWatchedCall? = null
        private set

    public var lastMarkEpisodeUnwatchedCall: MarkEpisodeUnwatchedCall? = null
        private set

    public var lastUpcomingEpisodesLimit: Duration? = null
        private set

    private var syncUpcomingEpisodesBehavior: (suspend () -> Unit)? = null
    private var markEpisodeWatchedBehavior: (suspend () -> Unit)? = null
    private var markSeasonWatchedError: Throwable? = null

    public fun setSyncUpcomingEpisodesBehavior(behavior: suspend () -> Unit) {
        syncUpcomingEpisodesBehavior = behavior
    }

    public fun setMarkEpisodeWatchedBehavior(behavior: suspend () -> Unit) {
        markEpisodeWatchedBehavior = behavior
    }

    public fun setMarkSeasonWatchedError(error: Throwable?) {
        markSeasonWatchedError = error
    }

    public fun setEpisodeWatches(episodeId: Long, watches: List<EpisodeWatch>) {
        episodeWatchesFlow.value += episodeId to watches
    }

    public fun setEpisodeById(episode: EpisodeById?) {
        episodeByIdFlow.value = episode
    }

    public fun setEpisodeById(episodeId: Long, episode: EpisodeById) {
        episodeFlowsById.getOrPut(episodeId) { MutableStateFlow(episode) }.value = episode
    }

    public fun setSeasonWatchProgress(progress: SeasonWatchProgress) {
        seasonWatchProgressFlow.value = progress
    }

    public fun setShowWatchProgress(progress: ShowWatchProgress) {
        showWatchProgressFlow.value = progress
    }

    public fun setAllSeasonsWatchProgress(progressList: List<SeasonWatchProgress>) {
        allSeasonsWatchProgressFlow.value = progressList
    }

    public fun setUnwatchedCountInPreviousSeasons(count: Long) {
        unwatchedCountInPreviousSeasonsFlow.value = count
    }

    public fun setUpcomingEpisodes(episodes: List<UpcomingEpisode>) {
        upcomingEpisodesFlow.value = episodes
    }

    public fun setRecentlyWatched(episodes: List<RecentlyWatchedEpisode>) {
        recentlyWatchedFlow.value = episodes
    }

    public fun setShowMetadataSyncInfo(showId: Long, info: ShowMetadataSyncInfo?) {
        showMetadataSyncInfo[showId] = info
    }

    public fun setEpisodeId(
        showId: Long,
        seasonNumber: Long,
        episodeNumber: Long,
        episodeId: Long?,
    ) {
        episodeIds[Triple(showId, seasonNumber, episodeNumber)] = episodeId
    }

    public fun setPreviousEpisodeWatch(
        showId: Long,
        seasonNumber: Long,
        episodeNumber: Long,
        watch: PreviousEpisodeWatch?,
    ) {
        previousEpisodeWatches[Triple(showId, seasonNumber, episodeNumber)] = watch
    }

    public fun setEpisodesToMarkCount(call: CountEpisodesToMarkCall, count: Int) {
        episodesToMarkCounts[call] = count
    }

    override fun observeEpisodeById(episodeId: Long): Flow<EpisodeById?> =
        (episodeFlowsById[episodeId] ?: episodeByIdFlow).asStateFlow()

    override fun observeEpisodeWatches(episodeId: Long): Flow<List<EpisodeWatch>> =
        episodeWatchesFlow.map { watches -> watches[episodeId].orEmpty() }

    override fun observeRecentlyWatched(limit: Long): Flow<List<RecentlyWatchedEpisode>> =
        recentlyWatchedFlow.asStateFlow()

    override fun observeWatchedEpisodeRuntimes(): Flow<List<WatchedEpisodeRuntime>> =
        watchedEpisodeRuntimesFlow.asStateFlow()

    override fun observeWatchedShowComposition(): Flow<List<WatchedShowComposition>> =
        watchedShowCompositionFlow.asStateFlow()

    override fun observeMostWatchedShows(limit: Long): Flow<List<MostWatchedShow>> =
        mostWatchedShowsFlow.asStateFlow()

    override suspend fun markEpisodeAsWatched(
        showId: Long,
        episodeId: Long,
        seasonNumber: Long,
        episodeNumber: Long,
        watchedAt: Long?,
        useReleaseDate: Boolean,
    ) {
        markEpisodeWatchedBehavior?.invoke()
        lastMarkEpisodeWatchedCall = MarkEpisodeWatchedCall(
            showId = showId,
            episodeId = episodeId,
            seasonNumber = seasonNumber,
            episodeNumber = episodeNumber,
            watchedAt = watchedAt,
            useReleaseDate = useReleaseDate,
        )
    }

    override suspend fun updateWatchedDate(
        showId: Long,
        seasonNumber: Long,
        episodeNumber: Long,
        watchedAt: Long?,
        useReleaseDate: Boolean,
    ) {
        lastUpdateWatchedDateCall = UpdateWatchedDateCall(
            showId = showId,
            seasonNumber = seasonNumber,
            episodeNumber = episodeNumber,
            watchedAt = watchedAt,
            useReleaseDate = useReleaseDate,
        )
    }

    override suspend fun markEpisodeAsUnwatched(showId: Long, episodeId: Long) {
        lastMarkEpisodeUnwatchedCall = MarkEpisodeUnwatchedCall(showId, episodeId)
    }

    override fun observeSeasonWatchProgress(showId: Long, seasonNumber: Long): Flow<SeasonWatchProgress> =
        seasonWatchProgressFlow.asStateFlow()

    override fun observeShowWatchProgress(showId: Long): Flow<ShowWatchProgress> =
        showWatchProgressFlow.asStateFlow()

    override fun observeAllSeasonsWatchProgress(showId: Long): Flow<List<SeasonWatchProgress>> =
        allSeasonsWatchProgressFlow.asStateFlow()

    override suspend fun markSeasonWatched(
        showId: Long,
        seasonNumber: Long,
        watchedAt: Long?,
        useReleaseDate: Boolean,
    ) {
        markSeasonWatchedError?.let { throw it }
        lastMarkSeasonWatchedCall = MarkSeasonWatchedCall(
            showId = showId,
            seasonNumber = seasonNumber,
            markPreviousSeasons = false,
            watchedAt = watchedAt,
            useReleaseDate = useReleaseDate,
        )
    }

    override suspend fun markEpisodeAndPreviousEpisodesWatched(
        showId: Long,
        episodeId: Long,
        seasonNumber: Long,
        episodeNumber: Long,
        watchedAt: Long?,
        useReleaseDate: Boolean,
    ) {
        markEpisodeWatchedBehavior?.invoke()
        lastMarkEpisodeWatchedCall = MarkEpisodeWatchedCall(
            showId = showId,
            episodeId = episodeId,
            seasonNumber = seasonNumber,
            episodeNumber = episodeNumber,
            markPreviousEpisodes = true,
            watchedAt = watchedAt,
            useReleaseDate = useReleaseDate,
        )
    }

    override suspend fun markSeasonAndPreviousSeasonsWatched(
        showId: Long,
        seasonNumber: Long,
        watchedAt: Long?,
        useReleaseDate: Boolean,
    ) {
        lastMarkSeasonWatchedCall = MarkSeasonWatchedCall(
            showId = showId,
            seasonNumber = seasonNumber,
            markPreviousSeasons = true,
            watchedAt = watchedAt,
            useReleaseDate = useReleaseDate,
        )
    }

    override suspend fun markShowWatched(showId: Long, watchedAt: Long?, useReleaseDate: Boolean) {
        lastMarkShowWatchedCall = MarkShowWatchedCall(
            showId = showId,
            watchedAt = watchedAt,
            useReleaseDate = useReleaseDate,
        )
    }

    override suspend fun markSeasonUnwatched(showId: Long, seasonNumber: Long) {}

    override fun observeUnwatchedCountInPreviousSeasons(
        showId: Long,
        seasonNumber: Long,
    ): Flow<Long> {
        lastObserveUnwatchedCountCall = ObserveUnwatchedCountCall(showId = showId, seasonNumber = seasonNumber)
        return unwatchedCountInPreviousSeasonsFlow.asStateFlow()
    }

    override suspend fun getUpcomingEpisodesFromFollowedShows(limit: Duration): List<UpcomingEpisode> {
        lastUpcomingEpisodesLimit = limit
        return upcomingEpisodesFlow.value
    }

    public fun setTrackedShowEpisodes(episodes: List<TrackedShowEpisode>) {
        trackedShowEpisodes.value = episodes
    }

    override fun observeUpcomingEpisodesOfTrackedShows(): Flow<List<TrackedShowEpisode>> = trackedShowEpisodes.asStateFlow()

    override suspend fun syncUpcomingEpisodes(startDate: String, days: Int, forceRefresh: Boolean) {
        syncUpcomingEpisodesBehavior?.invoke()
    }

    override suspend fun getShowMetadataSyncInfo(showId: Long): ShowMetadataSyncInfo? =
        showMetadataSyncInfo[showId]

    override suspend fun getEpisodeId(
        showId: Long,
        seasonNumber: Long,
        episodeNumber: Long,
    ): Long? = episodeIds[Triple(showId, seasonNumber, episodeNumber)]

    override suspend fun getPreviousEpisodeWatch(
        showId: Long,
        seasonNumber: Long,
        episodeNumber: Long,
    ): PreviousEpisodeWatch? = previousEpisodeWatches[Triple(showId, seasonNumber, episodeNumber)]

    override suspend fun countEpisodesToMark(
        target: WatchedDateTarget,
        showId: Long,
        seasonNumber: Long,
        episodeNumber: Long,
        markPrevious: Boolean,
    ): Int = episodesToMarkCounts[CountEpisodesToMarkCall(target, showId, seasonNumber, episodeNumber, markPrevious)] ?: 0
}
