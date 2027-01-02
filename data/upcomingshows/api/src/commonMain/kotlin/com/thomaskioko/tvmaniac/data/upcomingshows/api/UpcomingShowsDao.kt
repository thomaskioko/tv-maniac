package com.thomaskioko.tvmaniac.data.upcomingshows.api

import androidx.paging.PagingSource
import com.thomaskioko.tvmaniac.db.Upcoming_shows
import com.thomaskioko.tvmaniac.shows.api.model.ShowEntity
import kotlinx.coroutines.flow.Flow

public interface UpcomingShowsDao {
    public fun upsert(show: Upcoming_shows)

    public fun observeUpcomingShows(list: UpcomingList, page: Long, today: String): Flow<List<ShowEntity>>

    public fun getPagedUpcomingShows(list: UpcomingList, today: String): PagingSource<Int, ShowEntity>

    public fun pageExists(list: UpcomingList, page: Long): Boolean

    public fun deleteUpcomingShows(list: UpcomingList, fromPage: Long)
}
