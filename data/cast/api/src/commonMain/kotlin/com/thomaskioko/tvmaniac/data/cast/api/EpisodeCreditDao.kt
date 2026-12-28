package com.thomaskioko.tvmaniac.data.cast.api

import com.thomaskioko.tvmaniac.data.cast.api.model.EpisodeCredit
import com.thomaskioko.tvmaniac.db.EpisodeId
import com.thomaskioko.tvmaniac.db.Episode_credit
import com.thomaskioko.tvmaniac.db.Id
import kotlinx.coroutines.flow.Flow

public interface EpisodeCreditDao {
    public fun insert(entity: Episode_credit)

    public fun deleteEpisodeCredits(episodeId: Id<EpisodeId>)

    public fun observeEpisodeCredits(episodeId: Long): Flow<List<EpisodeCredit>>
}
