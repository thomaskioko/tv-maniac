package com.thomaskioko.tvmaniac.data.cast.api

import com.thomaskioko.tvmaniac.data.cast.api.model.EpisodeCredit
import com.thomaskioko.tvmaniac.db.SeasonCast
import com.thomaskioko.tvmaniac.db.ShowCast
import com.thomaskioko.tvmaniac.db.ShowCrew
import kotlinx.coroutines.flow.Flow

public interface CastRepository {
    public suspend fun fetchShowCast(showId: Long, forceRefresh: Boolean = false)

    public fun observeSeasonCast(seasonId: Long): Flow<List<SeasonCast>>

    public fun observeShowCast(showId: Long): Flow<List<ShowCast>>

    public fun observeShowCrew(showId: Long): Flow<List<ShowCrew>>

    public fun observeEpisodeCredits(episodeId: Long): Flow<List<EpisodeCredit>>
}
