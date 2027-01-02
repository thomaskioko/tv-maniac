package com.thomaskioko.tvmaniac.data.upcomingshows.testing

import androidx.paging.PagingData
import com.thomaskioko.tvmaniac.data.upcomingshows.api.UpcomingList
import com.thomaskioko.tvmaniac.data.upcomingshows.api.UpcomingShowsRepository
import com.thomaskioko.tvmaniac.shows.api.model.ShowEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

public class FakeUpcomingShowsRepository : UpcomingShowsRepository {
    private val shows = MutableStateFlow<Map<UpcomingList, List<ShowEntity>>>(emptyMap())
    private val pagedShows = MutableStateFlow<PagingData<ShowEntity>>(PagingData.empty())

    public fun setUpcomingShows(result: List<ShowEntity>, list: UpcomingList = UpcomingList.Next) {
        shows.update { it + (list to result) }
    }

    override suspend fun fetchUpcomingShows(forceRefresh: Boolean, list: UpcomingList) {
    }

    override fun observeUpcomingShows(list: UpcomingList): Flow<List<ShowEntity>> = shows.map { it[list].orEmpty() }

    override fun getPagedUpcomingShows(list: UpcomingList, forceRefresh: Boolean): Flow<PagingData<ShowEntity>> =
        pagedShows.asStateFlow()
}
