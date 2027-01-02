package com.thomaskioko.tvmaniac.data.popularshows.testing

import androidx.paging.PagingData
import com.thomaskioko.tvmaniac.data.popularshows.api.PopularShowsRepository
import com.thomaskioko.tvmaniac.shows.api.model.ShowEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull

public class FakePopularShowsRepository : PopularShowsRepository {
    private val _shows = MutableStateFlow<List<ShowEntity>>(emptyList())
    private val refreshedShows = MutableStateFlow<PagingData<ShowEntity>?>(null)
    private val _pagedShows = MutableStateFlow<PagingData<ShowEntity>>(PagingData.empty())
    private val fetches = mutableListOf<Boolean>()

    public fun fetches(): List<Boolean> = fetches.toList()

    public fun setPopularShows(result: List<ShowEntity>) {
        _shows.value = result
    }

    public fun setPagedShows(pagingData: PagingData<ShowEntity>) {
        _pagedShows.value = pagingData
    }

    public fun setRefreshedShows(pagingData: PagingData<ShowEntity>) {
        refreshedShows.value = pagingData
    }

    override suspend fun fetchPopularShows(forceRefresh: Boolean, page: Long) {
        fetches.add(forceRefresh)
    }

    override fun observePopularShows(page: Long): Flow<List<ShowEntity>> {
        return _shows.asStateFlow()
    }

    override fun getPagedPopularShows(forceRefresh: Boolean): Flow<PagingData<ShowEntity>> {
        return when {
            forceRefresh && refreshedShows.value != null -> refreshedShows.filterNotNull()
            else -> _pagedShows.asStateFlow()
        }
    }
}
