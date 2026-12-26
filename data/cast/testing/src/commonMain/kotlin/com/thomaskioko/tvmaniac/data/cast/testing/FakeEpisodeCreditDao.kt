package com.thomaskioko.tvmaniac.data.cast.testing

import com.thomaskioko.tvmaniac.data.cast.api.EpisodeCreditDao
import com.thomaskioko.tvmaniac.data.cast.api.model.EpisodeCredit
import com.thomaskioko.tvmaniac.db.EpisodeId
import com.thomaskioko.tvmaniac.db.Episode_credit
import com.thomaskioko.tvmaniac.db.Id
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

public class FakeEpisodeCreditDao : EpisodeCreditDao {

    private val episodeCredits = MutableStateFlow<List<EpisodeCredit>>(emptyList())

    public fun setEpisodeCredits(credits: List<EpisodeCredit>) {
        episodeCredits.value = credits
    }

    override fun insert(entity: Episode_credit) {
    }

    override fun deleteEpisodeCredits(episodeId: Id<EpisodeId>) {
    }

    override fun observeEpisodeCredits(episodeId: Long): Flow<List<EpisodeCredit>> = episodeCredits.asStateFlow()
}
