package com.thomaskioko.tvmaniac.data.upcomingshows.implementation

import androidx.paging.ExperimentalPagingApi
import androidx.paging.Pager
import androidx.paging.PagingData
import com.thomaskioko.tvmaniac.core.logger.Logger
import com.thomaskioko.tvmaniac.core.paging.CommonPagingConfig.pagingConfig
import com.thomaskioko.tvmaniac.core.paging.FetchResult
import com.thomaskioko.tvmaniac.core.paging.PaginatedRemoteMediator
import com.thomaskioko.tvmaniac.data.upcomingshows.api.UpcomingList
import com.thomaskioko.tvmaniac.data.upcomingshows.api.UpcomingShowsDao
import com.thomaskioko.tvmaniac.data.upcomingshows.api.UpcomingShowsRepository
import com.thomaskioko.tvmaniac.data.upcomingshows.implementation.model.UpcomingShowsKey
import com.thomaskioko.tvmaniac.resourcemanager.api.RequestManagerRepository
import com.thomaskioko.tvmaniac.resourcemanager.api.RequestTypeConfig.UPCOMING_SHOWS
import com.thomaskioko.tvmaniac.shows.api.model.DEFAULT_API_PAGE
import com.thomaskioko.tvmaniac.shows.api.model.ShowEntity
import com.thomaskioko.tvmaniac.util.api.DateTimeProvider
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import org.mobilenativefoundation.store.store5.impl.extensions.fresh
import org.mobilenativefoundation.store.store5.impl.extensions.get

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
public class DefaultUpcomingShowsRepository(
    private val dateTimeProvider: DateTimeProvider,
    private val store: UpcomingShowsStore,
    private val dao: UpcomingShowsDao,
    private val requestManagerRepository: RequestManagerRepository,
    private val logger: Logger,
) : UpcomingShowsRepository {

    override suspend fun fetchUpcomingShows(forceRefresh: Boolean, list: UpcomingList) {
        val key = UpcomingShowsKey(list = list)
        when {
            forceRefresh || isExpired(key) -> store.fresh(key)
            else -> store.get(key)
        }
    }

    override fun observeUpcomingShows(list: UpcomingList): Flow<List<ShowEntity>> =
        dao.observeUpcomingShows(list = list, page = DEFAULT_API_PAGE, today = dateTimeProvider.todayAsIsoDate())

    @OptIn(ExperimentalPagingApi::class)
    override fun getPagedUpcomingShows(list: UpcomingList, forceRefresh: Boolean): Flow<PagingData<ShowEntity>> = Pager(
        config = pagingConfig,
        remoteMediator = PaginatedRemoteMediator(logger = logger, source = "UpcomingShows") { page ->
            fetchPage(key = UpcomingShowsKey(list = list, page = page), forceRefresh = forceRefresh)
        },
        pagingSourceFactory = { dao.getPagedUpcomingShows(list = list, today = dateTimeProvider.todayAsIsoDate()) },
    ).flow

    internal suspend fun fetchPage(key: UpcomingShowsKey, forceRefresh: Boolean): FetchResult {
        return if (forceRefresh || !dao.pageExists(list = key.list, page = key.page) || isExpired(key)) {
            try {
                FetchResult.Success(endOfPaginationReached = store.fresh(key).isEmpty())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logger.error("Error while fetching from UpcomingShows RemoteMediator", e)
                FetchResult.Error(e)
            }
        } else {
            FetchResult.NoFetch
        }
    }

    private fun isExpired(key: UpcomingShowsKey): Boolean = requestManagerRepository.isRequestExpired(
        entityId = upcomingShowsRequestId(list = key.list, page = key.page),
        requestType = UPCOMING_SHOWS.name,
        threshold = UPCOMING_SHOWS.duration,
    )
}
