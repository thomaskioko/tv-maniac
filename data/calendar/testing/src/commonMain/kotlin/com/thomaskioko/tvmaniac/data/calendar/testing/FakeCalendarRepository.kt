package com.thomaskioko.tvmaniac.data.calendar.testing

import com.thomaskioko.tvmaniac.data.calendar.CalendarEntry
import com.thomaskioko.tvmaniac.data.calendar.CalendarRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

public class FakeCalendarRepository : CalendarRepository {

    private val entriesFlow = MutableStateFlow<List<CalendarEntry>>(emptyList())

    public fun setCalendarEntries(entries: List<CalendarEntry>) {
        entriesFlow.value = entries
    }

    public fun setFetchError(error: Throwable?) {
    }

    public var observedWeek: Pair<Long, Long>? = null
        private set

    public var fetchedWeek: Pair<Long, Long>? = null
        private set

    override fun observeCalendarEntries(startDate: Long, endDate: Long): Flow<List<CalendarEntry>> {
        observedWeek = startDate to endDate
        return entriesFlow.asStateFlow()
    }

    public var fetchCalendarInvocations: Int = 0
        private set

    override suspend fun fetchCalendar(startDate: Long, endDate: Long, forceRefresh: Boolean) {
        fetchCalendarInvocations += 1
        fetchedWeek = startDate to endDate
    }
}
