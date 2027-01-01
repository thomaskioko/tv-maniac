package com.thomaskioko.tvmaniac.data.recommendedshows.api

import com.thomaskioko.tvmaniac.db.RecommendedShows
import kotlinx.coroutines.flow.Flow

public interface RecommendedShowsDao {
    public fun upsert(parentTmdbId: Long, tmdbId: Long, pageOrder: Int)

    public fun observeRecommendedShows(parentTmdbId: Long): Flow<List<RecommendedShows>>

    public fun delete(parentTmdbId: Long)

    public fun deleteAll()
}
