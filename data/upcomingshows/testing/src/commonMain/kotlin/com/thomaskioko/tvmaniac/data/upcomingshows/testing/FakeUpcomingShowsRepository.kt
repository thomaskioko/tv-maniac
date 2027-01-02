package com.thomaskioko.tvmaniac.data.upcomingshows.testing

import androidx.paging.PagingData
import com.thomaskioko.tvmaniac.data.upcomingshows.api.UpcomingList
import com.thomaskioko.tvmaniac.data.upcomingshows.api.UpcomingShowsRepository
import com.thomaskioko.tvmaniac.shows.api.model.ShowEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.update

public class FakeUpcomingShowsRepository : UpcomingShowsRepository {
    private val shows = MutableStateFlow<Map<UpcomingList, List<ShowEntity>>>(emptyMap())
    private val pagedShows = MutableStateFlow<Map<UpcomingList, PagingData<ShowEntity>>>(emptyMap())
    private val refreshedShows = MutableStateFlow<Map<UpcomingList, PagingData<ShowEntity>>>(emptyMap())
    private val showsOnFetch = mutableMapOf<UpcomingList, List<ShowEntity>>()
    private val fetchErrors = mutableMapOf<UpcomingList, Throwable>()
    private val fetchedLists = mutableListOf<UpcomingList>()
    private val refreshedLists = mutableListOf<UpcomingList>()

    public fun setUpcomingShows(result: List<ShowEntity>, list: UpcomingList = UpcomingList.Next) {
        shows.update { it + (list to result) }
    }

    public fun setUpcomingShowsOnFetch(result: List<ShowEntity>, list: UpcomingList) {
        showsOnFetch[list] = result
    }

    public fun setFetchError(error: Throwable, list: UpcomingList) {
        fetchErrors[list] = error
    }

    public fun refreshedLists(): List<UpcomingList> = refreshedLists.toList()

    public fun fetchedLists(): List<UpcomingList> = fetchedLists.toList()

    public fun setPagedShows(result: PagingData<ShowEntity>, list: UpcomingList) {
        pagedShows.update { it + (list to result) }
    }

    public fun setRefreshedShows(result: PagingData<ShowEntity>, list: UpcomingList) {
        refreshedShows.update { it + (list to result) }
    }

    override suspend fun fetchUpcomingShows(forceRefresh: Boolean, list: UpcomingList) {
        fetchedLists += list
        if (forceRefresh) refreshedLists += list
        fetchErrors[list]?.let { throw it }
        showsOnFetch[list]?.let { setUpcomingShows(result = it, list = list) }
    }

    override fun observeUpcomingShows(list: UpcomingList): Flow<List<ShowEntity>> = shows.map { it[list].orEmpty() }

    override fun getPagedUpcomingShows(list: UpcomingList, forceRefresh: Boolean): Flow<PagingData<ShowEntity>> =
        (if (forceRefresh) refreshedShows else pagedShows).mapNotNull { it[list] }
}
