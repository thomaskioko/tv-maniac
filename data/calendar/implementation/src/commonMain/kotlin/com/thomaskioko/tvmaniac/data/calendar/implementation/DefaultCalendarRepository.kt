package com.thomaskioko.tvmaniac.data.calendar.implementation

import com.thomaskioko.tvmaniac.accountmanager.api.AccountManager
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.networkutil.api.extensions.fresh
import com.thomaskioko.tvmaniac.data.calendar.CalendarDao
import com.thomaskioko.tvmaniac.data.calendar.CalendarEntry
import com.thomaskioko.tvmaniac.data.calendar.CalendarRepository
import com.thomaskioko.tvmaniac.followedshows.api.FollowedShowsDao
import com.thomaskioko.tvmaniac.resourcemanager.api.RequestManagerRepository
import com.thomaskioko.tvmaniac.resourcemanager.api.RequestTypeConfig.CALENDAR_SHOWS
import com.thomaskioko.tvmaniac.syncstate.api.SyncError
import com.thomaskioko.tvmaniac.syncstate.api.SyncObserver
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
public class DefaultCalendarRepository(
    private val store: CalendarStore,
    private val calendarDao: CalendarDao,
    private val followedShowsDao: FollowedShowsDao,
    private val accountManager: AccountManager,
    private val requestManagerRepository: RequestManagerRepository,
    private val syncObserver: SyncObserver,
    private val dispatchers: AppCoroutineDispatchers,
) : CalendarRepository {

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeCalendarEntries(startDate: Long, endDate: Long): Flow<List<CalendarEntry>> =
        followedShowsDao.observeSyncedTmdbIds()
            .distinctUntilChanged()
            .flatMapLatest { syncedShowIds ->
                channelFlow {
                    launch {
                        refreshIfPossible(
                            CalendarParams(startEpoch = startDate, endEpoch = endDate, syncedShowIds = syncedShowIds),
                        )
                    }
                    calendarDao.observeEntriesBetweenDates(startDate, endDate)
                        .collect { send(it) }
                }
            }

    override suspend fun fetchCalendar(startDate: Long, endDate: Long, forceRefresh: Boolean) {
        var calendarWeek = CalendarParams(startEpoch = startDate, endEpoch = endDate, syncedShowIds = syncedShowIds())
        if (!forceRefresh && !needsFetch(calendarWeek)) return

        store.fresh(calendarWeek)
        while (calendarWeek.syncedShowIds != syncedShowIds()) {
            calendarWeek = calendarWeek.copy(syncedShowIds = syncedShowIds())
            store.fresh(calendarWeek)
        }
    }

    private suspend fun syncedShowIds(): Set<Long> = withContext(dispatchers.databaseRead) {
        followedShowsDao.syncedTmdbIds()
    }

    private suspend fun refreshIfPossible(params: CalendarParams) {
        if (accountManager.getActiveProvider() == null) return
        try {
            if (needsFetch(params)) store.fresh(params)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (throwable: Throwable) {
            syncObserver.log(SyncError.BackgroundSyncFailed(operationId = TAG, cause = throwable))
        }
    }

    private suspend fun needsFetch(params: CalendarParams): Boolean = withContext(dispatchers.databaseRead) {
        calendarDao.observeEntriesBetweenDates(params.startEpoch, params.endEpoch).first().isEmpty() ||
            requestManagerRepository.isRequestExpired(
                entityId = params.requestId,
                requestType = CALENDAR_SHOWS.name,
                threshold = CALENDAR_SHOWS.duration,
            )
    }

    private companion object {
        private const val TAG = "Calendar"
    }
}
