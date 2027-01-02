package com.thomaskioko.tvmaniac.data.upcomingshows.api

import androidx.paging.PagingData
import com.thomaskioko.tvmaniac.shows.api.model.ShowEntity
import kotlinx.coroutines.flow.Flow

public interface UpcomingShowsRepository {
    public suspend fun fetchUpcomingShows(forceRefresh: Boolean, list: UpcomingList = UpcomingList.Next)

    public fun observeUpcomingShows(list: UpcomingList = UpcomingList.Next): Flow<List<ShowEntity>>

    public fun getPagedUpcomingShows(list: UpcomingList, forceRefresh: Boolean = false): Flow<PagingData<ShowEntity>>
}
