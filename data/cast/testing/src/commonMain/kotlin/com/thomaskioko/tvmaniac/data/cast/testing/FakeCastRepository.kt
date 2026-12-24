package com.thomaskioko.tvmaniac.data.cast.testing

import com.thomaskioko.tvmaniac.data.cast.api.CastRepository
import com.thomaskioko.tvmaniac.db.SeasonCast
import com.thomaskioko.tvmaniac.db.ShowCast
import com.thomaskioko.tvmaniac.db.ShowCrew
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow

public class FakeCastRepository : CastRepository {

    private val seasonCastEntityList = MutableSharedFlow<List<SeasonCast>>(replay = Int.MAX_VALUE)
    private val showCastEntityList: Channel<List<ShowCast>> = Channel(Channel.UNLIMITED)
    private val showCrewEntityList = MutableStateFlow<List<ShowCrew>>(emptyList())

    public suspend fun setSeasonCast(result: List<SeasonCast>) {
        seasonCastEntityList.emit(result)
    }

    public suspend fun setShowCast(result: List<ShowCast>) {
        showCastEntityList.send(result)
    }

    public fun setShowCrew(result: List<ShowCrew>) {
        showCrewEntityList.value = result
    }

    override suspend fun fetchShowCast(showId: Long, forceRefresh: Boolean) {
    }

    override fun observeSeasonCast(seasonId: Long): Flow<List<SeasonCast>> =
        seasonCastEntityList.asSharedFlow()

    override fun observeShowCast(showId: Long): Flow<List<ShowCast>> =
        showCastEntityList.receiveAsFlow()

    override fun observeShowCrew(showId: Long): Flow<List<ShowCrew>> =
        showCrewEntityList.asStateFlow()
}
