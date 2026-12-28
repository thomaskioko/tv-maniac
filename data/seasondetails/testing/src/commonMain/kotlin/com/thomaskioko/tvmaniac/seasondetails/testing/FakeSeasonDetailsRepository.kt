package com.thomaskioko.tvmaniac.seasondetails.testing

import com.thomaskioko.tvmaniac.db.SeasonImages
import com.thomaskioko.tvmaniac.seasondetails.api.SeasonDetailsParam
import com.thomaskioko.tvmaniac.seasondetails.api.SeasonDetailsRepository
import com.thomaskioko.tvmaniac.seasondetails.api.model.ContinueTrackingResult
import com.thomaskioko.tvmaniac.seasondetails.api.model.SeasonDetailsWithEpisodes
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf

public class FakeSeasonDetailsRepository : SeasonDetailsRepository {

    private val seasonsResult = MutableStateFlow(
        SeasonDetailsWithEpisodes(
            seasonId = 0,
            showId = 0,
            name = "",
            showTitle = "",
            seasonOverview = "",
            imageUrl = "",
            seasonNumber = 0,
            episodeCount = 0,
            episodes = emptyList(),
        ),
    )

    private val seasonsResultByNumber = mutableMapOf<Long, MutableStateFlow<SeasonDetailsWithEpisodes>>()

    private val continueTrackingResult = MutableStateFlow<ContinueTrackingResult?>(null)

    private val fetchedSeasons = mutableListOf<SeasonDetailsParam>()
    private val syncedShowIds = mutableListOf<Long>()
    private val latestSeasonRefreshShowIds = mutableListOf<Long>()
    private var fetchError: Throwable? = null
    private var previousSeasonsError: Throwable? = null
    private var resultAfterFetch: SeasonDetailsWithEpisodes? = null
    private var lastFetchForced: Boolean = false
    private var lastSyncForced = false
    private var syncBehavior: (suspend () -> Unit)? = null
    private val fetchErrorsByShowId = mutableMapOf<Long, Throwable>()
    private var showSeasonSyncExpired: Boolean = false

    public fun setSeasonsResult(result: SeasonDetailsWithEpisodes) {
        seasonsResult.value = result
    }

    public fun setSeasonsResult(seasonNumber: Long, result: SeasonDetailsWithEpisodes) {
        seasonsResultByNumber.getOrPut(seasonNumber) { MutableStateFlow(result) }.value = result
    }

    public fun setFetchError(error: Throwable?) {
        fetchError = error
    }

    public fun setFetchError(showId: Long, error: Throwable) {
        fetchErrorsByShowId[showId] = error
    }

    public fun setPreviousSeasonsError(error: Throwable?) {
        previousSeasonsError = error
    }

    public fun setResultAfterFetch(result: SeasonDetailsWithEpisodes?) {
        resultAfterFetch = result
    }

    public fun getFetchedSeasons(): List<SeasonDetailsParam> = fetchedSeasons.toList()

    public fun isLastFetchForced(): Boolean = lastFetchForced

    public fun clearFetchedSeasons() {
        fetchedSeasons.clear()
    }

    public fun getSyncedShowIds(): List<Long> = syncedShowIds.toList()

    public fun setSyncBehavior(behavior: suspend () -> Unit) {
        syncBehavior = behavior
    }

    public fun isLastSyncForced(): Boolean = lastSyncForced

    public fun clearSyncedShowIds() {
        syncedShowIds.clear()
    }

    public fun setContinueTrackingResult(result: ContinueTrackingResult?) {
        continueTrackingResult.value = result
    }

    public fun setShowSeasonSyncExpired(expired: Boolean) {
        showSeasonSyncExpired = expired
    }

    public fun getLatestSeasonRefreshShowIds(): List<Long> = latestSeasonRefreshShowIds.toList()

    override suspend fun fetchSeasonDetails(
        param: SeasonDetailsParam,
        forceRefresh: Boolean,
    ) {
        lastFetchForced = forceRefresh
        fetchError?.let { throw it }
        fetchErrorsByShowId[param.showId]?.let { throw it }
        fetchedSeasons.add(param)
        resultAfterFetch?.let { seasonsResult.value = it }
    }

    override suspend fun syncShowSeasonDetails(
        showId: Long,
        forceRefresh: Boolean,
        refreshLatestSeason: Boolean,
    ) {
        syncBehavior?.invoke()
        lastSyncForced = forceRefresh
        syncedShowIds.add(showId)
        if (refreshLatestSeason) {
            latestSeasonRefreshShowIds.add(showId)
        }
    }

    override suspend fun isShowSeasonSyncExpired(showId: Long): Boolean = showSeasonSyncExpired

    override suspend fun syncPreviousSeasonsEpisodes(
        showId: Long,
        beforeSeasonNumber: Long,
        forceRefresh: Boolean,
    ) {
        previousSeasonsError?.let { throw it }
    }

    override fun observeSeasonDetails(param: SeasonDetailsParam): Flow<SeasonDetailsWithEpisodes> =
        (seasonsResultByNumber[param.seasonNumber] ?: seasonsResult).asStateFlow()

    override fun observeSeasonImages(id: Long): Flow<List<SeasonImages>> = flowOf(emptyList())

    override fun observeContinueTrackingEpisodes(showId: Long): Flow<ContinueTrackingResult?> =
        continueTrackingResult.asStateFlow()
}
