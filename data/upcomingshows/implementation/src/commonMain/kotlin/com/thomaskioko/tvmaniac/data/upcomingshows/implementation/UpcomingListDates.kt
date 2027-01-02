package com.thomaskioko.tvmaniac.data.upcomingshows.implementation

import com.thomaskioko.tvmaniac.data.upcomingshows.api.UpcomingList
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

private const val NEXT_LIST_KEY = "NEXT"
private const val MONTHS_AFTER_THIS_ONE = 4

internal val UpcomingList.key: String
    get() = when (this) {
        UpcomingList.Next -> NEXT_LIST_KEY
        is UpcomingList.Month -> isoMonth
    }

internal fun UpcomingList.dates(today: String): ClosedRange<String> = when (this) {
    UpcomingList.Next -> {
        val lastMonth = LocalDate.parse(today).firstDayOfMonth().plus(MONTHS_AFTER_THIS_ONE, DateTimeUnit.MONTH)
        today..lastMonth.lastDayOfMonth().toString()
    }
    is UpcomingList.Month -> {
        val firstDay = LocalDate.parse("$isoMonth-01")
        maxOf(firstDay.toString(), today)..firstDay.lastDayOfMonth().toString()
    }
}

internal fun upcomingShowsRequestId(list: UpcomingList, page: Long): Long = "${list.key}_$page".hashCode().toLong()

private fun LocalDate.firstDayOfMonth(): LocalDate = LocalDate(year, month, 1)

private fun LocalDate.lastDayOfMonth(): LocalDate = firstDayOfMonth().plus(1, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY)
