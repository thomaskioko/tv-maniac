package com.thomaskioko.tvmaniac.util.testing

import com.thomaskioko.tvmaniac.util.api.DateTimeProvider
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

public class FakeDateTimeProvider(
    private var currentTime: Instant = Clock.System.now(),
    private val isoDateToEpochResult: Long? = null,
) : DateTimeProvider {
    private var epochToIsoDateResult: String = "2024-01-01"
    private var epochToDisplayDateTimeResult: String = "2024-01-01 12:00"
    private var extractYearResult: String = "2024"
    private var fakeToday: LocalDate? = null
    private var currentYearResult: Int = 2024
    private var formatDisplayDateResult: String = ""
    private var formatDayOfWeekResult: String = ""

    private var timeZone: TimeZone = TimeZone.UTC

    public var lastFormattedDate: LocalDate? = null
        private set

    override fun getTimeZone(): TimeZone = timeZone

    override fun now(): Instant = currentTime

    private fun today(timeZone: TimeZone): LocalDate = fakeToday ?: currentTime.toLocalDateTime(timeZone).date

    override fun startOfDay(timeZone: TimeZone): Instant =
        currentTime.toLocalDateTime(timeZone).date.atStartOfDayIn(timeZone)

    override fun epochToIsoDate(epochMillis: Long, timeZone: TimeZone): String = epochToIsoDateResult
    override fun epochToDisplayDateTime(epochMillis: Long, timeZone: TimeZone): String = epochToDisplayDateTimeResult
    override fun extractYear(dateString: String): String = extractYearResult
    override fun todayAsIsoDate(timeZone: TimeZone): String = today(timeZone).toString()

    override fun isoDateToEpoch(dateStr: String?): Long? = isoDateToEpochResult

    override fun currentYear(timeZone: TimeZone): Int = currentYearResult

    override fun formatDisplayDate(date: LocalDate, timeZone: TimeZone): String {
        lastFormattedDate = date
        return formatDisplayDateResult
    }

    override fun formatDayOfWeek(date: LocalDate, timeZone: TimeZone): String = formatDayOfWeekResult

    override fun formatShortMonth(month: Month): String = month.name

    override fun formatShortDayOfWeek(dayOfWeek: DayOfWeek): String = dayOfWeek.name

    public fun setCurrentTime(instant: Instant) {
        currentTime = instant
    }

    public fun setCurrentTimeMillis(millis: Long) {
        currentTime = Instant.fromEpochMilliseconds(millis)
    }

    public fun setFakeToday(year: Int, month: Int, day: Int) {
        fakeToday = LocalDate(year, month, day)
    }

    public fun setEpochToIsoDateResult(result: String) {
        epochToIsoDateResult = result
    }

    public fun setEpochToDisplayDateTimeResult(result: String) {
        epochToDisplayDateTimeResult = result
    }

    public fun setExtractYearResult(result: String) {
        extractYearResult = result
    }

    public fun setCurrentYear(year: Int) {
        currentYearResult = year
    }

    public fun setFormatDisplayDateResult(result: String) {
        formatDisplayDateResult = result
    }

    public fun setFormatDayOfWeekResult(result: String) {
        formatDayOfWeekResult = result
    }

    public fun setTimeZone(zone: TimeZone) {
        timeZone = zone
    }
}
