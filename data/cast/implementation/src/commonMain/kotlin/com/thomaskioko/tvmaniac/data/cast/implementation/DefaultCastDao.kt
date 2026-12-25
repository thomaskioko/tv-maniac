package com.thomaskioko.tvmaniac.data.cast.implementation

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.data.cast.api.CastDao
import com.thomaskioko.tvmaniac.db.Casts
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.SeasonCast
import com.thomaskioko.tvmaniac.db.SeasonId
import com.thomaskioko.tvmaniac.db.ShowCast
import com.thomaskioko.tvmaniac.db.ShowId
import com.thomaskioko.tvmaniac.db.ShowIdResolver
import com.thomaskioko.tvmaniac.db.TvManiacDatabase
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.withContext

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
public class DefaultCastDao(
    private val database: TvManiacDatabase,
    private val showIdResolver: ShowIdResolver,
    private val dispatcher: AppCoroutineDispatchers,
) : CastDao {
    override fun upsert(entity: Casts) {
        database.castQueries.upsert(
            id = entity.id,
            trakt_id = entity.trakt_id,
            show_id = entity.show_id,
            season_id = entity.season_id,
            name = entity.name,
            character_name = entity.character_name,
            profile_path = entity.profile_path,
            popularity = entity.popularity,
            episode_count = entity.episode_count,
            display_order = entity.display_order,
        )
    }

    override fun deleteShowCast(showId: Id<ShowId>) {
        database.castQueries.deleteShowCast(showId)
    }

    override fun deleteSeasonCast(seasonId: Id<SeasonId>) {
        database.castQueries.deleteSeasonCast(seasonId)
    }

    override suspend fun getShowCast(showId: Long): List<ShowCast> =
        withContext(dispatcher.io) {
            val internalShowId = showIdResolver.showIdForTmdbId(showId) ?: return@withContext emptyList()
            database.castQueries.showCast(internalShowId).executeAsList()
        }

    override fun observeShowCast(showId: Long): Flow<List<ShowCast>> {
        val internalShowId = showIdResolver.showIdForTmdbId(showId) ?: return flowOf(emptyList())
        return database.castQueries.showCast(internalShowId).asFlow().mapToList(dispatcher.io)
    }

    override fun observeSeasonCast(seasonId: Long): Flow<List<SeasonCast>> =
        database.castQueries.seasonCast(Id(seasonId)).asFlow().mapToList(dispatcher.io)
}
