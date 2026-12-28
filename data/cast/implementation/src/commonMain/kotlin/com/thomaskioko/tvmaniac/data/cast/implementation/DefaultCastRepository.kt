package com.thomaskioko.tvmaniac.data.cast.implementation

import com.thomaskioko.tvmaniac.data.cast.api.CastDao
import com.thomaskioko.tvmaniac.data.cast.api.CastRepository
import com.thomaskioko.tvmaniac.data.cast.api.CrewDao
import com.thomaskioko.tvmaniac.data.cast.api.EpisodeCreditDao
import com.thomaskioko.tvmaniac.data.cast.api.model.EpisodeCredit
import com.thomaskioko.tvmaniac.db.SeasonCast
import com.thomaskioko.tvmaniac.db.ShowCast
import com.thomaskioko.tvmaniac.db.ShowCrew
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import org.mobilenativefoundation.store.store5.impl.extensions.fresh
import org.mobilenativefoundation.store.store5.impl.extensions.get

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
public class DefaultCastRepository(
    private val dao: CastDao,
    private val crewDao: CrewDao,
    private val episodeCreditDao: EpisodeCreditDao,
    private val showCastStore: ShowCastStore,
) : CastRepository {

    override suspend fun fetchShowCast(showId: Long, forceRefresh: Boolean) {
        val isEmpty = dao.getShowCast(showId).isEmpty()
        when {
            forceRefresh || isEmpty -> showCastStore.fresh(showId)
            else -> showCastStore.get(showId)
        }
    }

    override fun observeSeasonCast(seasonId: Long): Flow<List<SeasonCast>> =
        dao.observeSeasonCast(seasonId)

    override fun observeShowCast(showId: Long): Flow<List<ShowCast>> =
        dao.observeShowCast(showId)

    override fun observeShowCrew(showId: Long): Flow<List<ShowCrew>> =
        crewDao.observeShowCrew(showId)

    override fun observeEpisodeCredits(episodeId: Long): Flow<List<EpisodeCredit>> =
        episodeCreditDao.observeEpisodeCredits(episodeId)
}
