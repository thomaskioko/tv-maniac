package com.thomaskioko.tvmaniac.data.recommendedshows.implementation

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.data.recommendedshows.api.RecommendedShowsDao
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.RecommendedShows
import com.thomaskioko.tvmaniac.db.ShowIdResolver
import com.thomaskioko.tvmaniac.db.TvManiacDatabase
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
public class DefaultRecommendedShowsDao(
    private val database: TvManiacDatabase,
    private val showIdResolver: ShowIdResolver,
    private val dispatchers: AppCoroutineDispatchers,
) : RecommendedShowsDao {
    override fun upsert(parentTmdbId: Long, tmdbId: Long, pageOrder: Int) {
        val showId = showIdResolver.showIdForTmdbId(tmdbId) ?: return
        database.recommendedShowsQueries.upsert(
            parent_tmdb_id = Id(parentTmdbId),
            show_id = showId,
            page_order = pageOrder.toLong(),
        )
    }

    override fun observeRecommendedShows(parentTmdbId: Long): Flow<List<RecommendedShows>> {
        return database.recommendedShowsQueries
            .recommendedShows(Id(parentTmdbId))
            .asFlow()
            .mapToList(dispatchers.io)
    }

    override fun delete(parentTmdbId: Long) {
        database.recommendedShowsQueries.delete(Id(parentTmdbId))
    }

    override fun deleteAll() {
        database.transaction { database.recommendedShowsQueries.deleteAll() }
    }
}
