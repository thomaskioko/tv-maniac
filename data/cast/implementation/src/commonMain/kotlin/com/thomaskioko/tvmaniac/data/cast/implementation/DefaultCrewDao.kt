package com.thomaskioko.tvmaniac.data.cast.implementation

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.data.cast.api.CrewDao
import com.thomaskioko.tvmaniac.db.Crew
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.ShowCrew
import com.thomaskioko.tvmaniac.db.ShowId
import com.thomaskioko.tvmaniac.db.ShowIdResolver
import com.thomaskioko.tvmaniac.db.TvManiacDatabase
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
public class DefaultCrewDao(
    private val database: TvManiacDatabase,
    private val showIdResolver: ShowIdResolver,
    private val dispatcher: AppCoroutineDispatchers,
) : CrewDao {
    override fun upsert(entity: Crew) {
        database.crewQueries.upsert(
            person_id = entity.person_id,
            show_id = entity.show_id,
            department = entity.department,
            name = entity.name,
            job = entity.job,
            profile_path = entity.profile_path,
            episode_count = entity.episode_count,
            display_order = entity.display_order,
        )
    }

    override fun deleteShowCrew(showId: Id<ShowId>) {
        database.crewQueries.deleteShowCrew(showId)
    }

    override fun observeShowCrew(showId: Long): Flow<List<ShowCrew>> {
        val internalShowId = showIdResolver.showIdForTmdbId(showId) ?: return flowOf(emptyList())
        return database.crewQueries.showCrew(internalShowId).asFlow().mapToList(dispatcher.io)
    }
}
