package com.thomaskioko.tvmaniac.data.cast.api

import com.thomaskioko.tvmaniac.db.Casts
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.SeasonCast
import com.thomaskioko.tvmaniac.db.SeasonId
import com.thomaskioko.tvmaniac.db.ShowCast
import com.thomaskioko.tvmaniac.db.ShowId
import kotlinx.coroutines.flow.Flow

public interface CastDao {
    public fun upsert(entity: Casts)

    public fun deleteShowCast(showId: Id<ShowId>)

    public fun deleteSeasonCast(seasonId: Id<SeasonId>)

    public suspend fun getShowCast(showId: Long): List<ShowCast>

    public fun observeShowCast(showId: Long): Flow<List<ShowCast>>

    public fun observeSeasonCast(seasonId: Long): Flow<List<SeasonCast>>
}
