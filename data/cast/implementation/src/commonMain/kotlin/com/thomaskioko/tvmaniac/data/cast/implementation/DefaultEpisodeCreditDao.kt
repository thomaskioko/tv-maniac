package com.thomaskioko.tvmaniac.data.cast.implementation

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.data.cast.api.EpisodeCreditDao
import com.thomaskioko.tvmaniac.data.cast.api.model.EpisodeCredit
import com.thomaskioko.tvmaniac.db.EpisodeId
import com.thomaskioko.tvmaniac.db.Episode_credit
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.TvManiacDatabase
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
public class DefaultEpisodeCreditDao(
    private val database: TvManiacDatabase,
    private val dispatcher: AppCoroutineDispatchers,
) : EpisodeCreditDao {
    override fun insert(entity: Episode_credit) {
        database.episodeCreditQueries.insert(
            episode_id = entity.episode_id,
            person_id = entity.person_id,
            kind = entity.kind,
            name = entity.name,
            role = entity.role,
            profile_path = entity.profile_path,
            display_order = entity.display_order,
        )
    }

    override fun deleteEpisodeCredits(episodeId: Id<EpisodeId>) {
        database.episodeCreditQueries.deleteEpisodeCredits(episodeId)
    }

    override fun observeEpisodeCredits(episodeId: Long): Flow<List<EpisodeCredit>> =
        database.episodeCreditQueries
            .episodeCredits(Id(episodeId)) { personId, kind, name, role, profilePath ->
                EpisodeCredit(personId = personId.id, name = name, role = role, kind = kind, profilePath = profilePath)
            }
            .asFlow()
            .mapToList(dispatcher.io)
}
