package com.thomaskioko.tvmaniac.data.cast.testing

import com.thomaskioko.tvmaniac.data.cast.api.CastRepository
import com.thomaskioko.tvmaniac.db.SeasonCast
import com.thomaskioko.tvmaniac.db.ShowCast
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.receiveAsFlow

public class FakeCastRepository : CastRepository {

    private val seasonCastEntityList = MutableSharedFlow<List<SeasonCast>>(replay = Int.MAX_VALUE)
    private val showCastEntityList: Channel<List<ShowCast>> = Channel(Channel.UNLIMITED)

    public suspend fun setSeasonCast(result: List<SeasonCast>) {
        seasonCastEntityList.emit(result)
    }

    public suspend fun setShowCast(result: List<ShowCast>) {
        showCastEntityList.send(result)
    }

    override suspend fun fetchShowCast(showId: Long, forceRefresh: Boolean) {
    }

    override fun observeSeasonCast(seasonId: Long): Flow<List<SeasonCast>> =
        seasonCastEntityList.asSharedFlow()

    override fun observeShowCast(showId: Long): Flow<List<ShowCast>> =
        showCastEntityList.receiveAsFlow()
}
