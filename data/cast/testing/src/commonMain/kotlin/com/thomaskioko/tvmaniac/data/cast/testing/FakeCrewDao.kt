package com.thomaskioko.tvmaniac.data.cast.testing

import com.thomaskioko.tvmaniac.data.cast.api.CrewDao
import com.thomaskioko.tvmaniac.db.Crew
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.ShowCrew
import com.thomaskioko.tvmaniac.db.ShowId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

public class FakeCrewDao : CrewDao {

    private val showCrew = MutableStateFlow<List<ShowCrew>>(emptyList())

    public fun setShowCrew(crew: List<ShowCrew>) {
        showCrew.value = crew
    }

    override fun upsert(entity: Crew) {
    }

    override fun deleteShowCrew(showId: Id<ShowId>) {
    }

    override fun observeShowCrew(showId: Long): Flow<List<ShowCrew>> = showCrew.asStateFlow()
}
