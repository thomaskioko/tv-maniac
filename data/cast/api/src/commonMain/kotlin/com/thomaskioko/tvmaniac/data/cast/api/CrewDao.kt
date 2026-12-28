package com.thomaskioko.tvmaniac.data.cast.api

import com.thomaskioko.tvmaniac.db.Crew
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.ShowCrew
import com.thomaskioko.tvmaniac.db.ShowId
import kotlinx.coroutines.flow.Flow

public interface CrewDao {
    public fun upsert(entity: Crew)

    public fun deleteShowCrew(showId: Id<ShowId>)

    public fun observeShowCrew(showId: Long): Flow<List<ShowCrew>>
}
