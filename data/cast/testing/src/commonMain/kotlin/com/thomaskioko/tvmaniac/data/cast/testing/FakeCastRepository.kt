package com.thomaskioko.tvmaniac.data.cast.testing

import com.thomaskioko.tvmaniac.data.cast.api.CastRepository
import com.thomaskioko.tvmaniac.data.cast.api.model.EpisodeCredit
import com.thomaskioko.tvmaniac.db.SeasonCast
import com.thomaskioko.tvmaniac.db.ShowCast
import com.thomaskioko.tvmaniac.db.ShowCrew
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map

public class FakeCastRepository : CastRepository {
    private val fetchInvocations = mutableListOf<FetchInvocation>()

    private val seasonCastEntityList = MutableSharedFlow<List<SeasonCast>>(replay = Int.MAX_VALUE)
    private val showCastEntityList = MutableStateFlow<List<ShowCast>>(emptyList())
    private val showCrewEntityList = MutableStateFlow<List<ShowCrew>>(emptyList())
    private val episodeCredits = MutableStateFlow<Map<Long, List<EpisodeCredit>>>(emptyMap())

    public suspend fun setSeasonCast(result: List<SeasonCast>) {
        seasonCastEntityList.emit(result)
    }

    public fun setShowCast(result: List<ShowCast>) {
        showCastEntityList.value = result
    }

    public fun setShowCrew(result: List<ShowCrew>) {
        showCrewEntityList.value = result
    }

    public fun setEpisodeCredits(episodeId: Long, credits: List<EpisodeCredit>) {
        episodeCredits.value += episodeId to credits
    }

    public fun fetchInvocations(): List<FetchInvocation> = fetchInvocations.toList()

    override suspend fun fetchShowCast(showId: Long, forceRefresh: Boolean) {
        fetchInvocations.add(FetchInvocation(showId, forceRefresh))
    }

    override fun observeSeasonCast(seasonId: Long): Flow<List<SeasonCast>> =
        seasonCastEntityList.asSharedFlow()

    override fun observeShowCast(showId: Long): Flow<List<ShowCast>> =
        showCastEntityList.map { cast -> cast.filter { it.show_id.id == showId } }

    override fun observeShowCrew(showId: Long): Flow<List<ShowCrew>> =
        showCrewEntityList.asStateFlow()

    override fun observeEpisodeCredits(episodeId: Long): Flow<List<EpisodeCredit>> =
        episodeCredits.map { credits -> credits[episodeId].orEmpty() }

    public data class FetchInvocation(val showId: Long, val forceRefresh: Boolean)
}
