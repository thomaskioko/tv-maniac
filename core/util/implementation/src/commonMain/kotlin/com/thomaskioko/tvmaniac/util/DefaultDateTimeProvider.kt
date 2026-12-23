package com.thomaskioko.tvmaniac.util

import co.touchlab.kermit.Logger
import com.thomaskioko.tvmaniac.util.api.DateTimeProvider
import com.thomaskioko.tvmaniac.util.api.FormatterUtil
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.todayIn
import kotlin.time.Clock
import kotlin.time.Instant

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
public class DefaultDateTimeProvider(
    private val formatterUtil: FormatterUtil,
    private val clock: Clock,
) : DateTimeProvider {
    override fun now(): Instant = clock.now()

    private fun today(timeZone: TimeZone): LocalDate = clock.todayIn(timeZone)

    override fun startOfDay(timeZone: TimeZone): Instant = now()
        .toLocalDateTime(timeZone)
        .date
        .atStartOfDayIn(timeZone)

    override fun epochToIsoDate(epochMillis: Long, timeZone: TimeZone): String {
        val instant = Instant.fromEpochMilliseconds(epochMillis)
        val localDate = instant.toLocalDateTime(timeZone).date
        return localDate.toString()
    }

    override fun epochToDisplayDateTime(epochMillis: Long, timeZone: TimeZone): String {
        return formatterUtil.formatDateTime(epochMillis = epochMillis, pattern = DISPLAY_DATE_TIME_PATTERN, timeZone = timeZone)
    }

    override fun extractYear(dateString: String): String {
        if (dateString.isEmpty()) return "--"
        return runCatching { LocalDate.parse(dateString).year }
            .recoverCatching { Instant.parse(dateString).toLocalDateTime(TimeZone.UTC).year }
            .map { it.toString() }
            .getOrElse { exception ->
                Logger.e("extractYear:: $dateString ${exception.message}", exception)
                "TBA"
            }
    }

    override fun todayAsIsoDate(timeZone: TimeZone): String = today(timeZone).toString()

    override fun isoDateToEpoch(dateStr: String?): Long? {
        if (dateStr.isNullOrBlank()) return null
        return runCatching { Instant.parse(dateStr).toEpochMilliseconds() }
            .recoverCatching { LocalDate.parse(dateStr).atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds() }
            .getOrNull()
    }

    override fun currentYear(timeZone: TimeZone): Int = today(timeZone).year

    override fun formatDisplayDate(date: LocalDate, timeZone: TimeZone): String =
        formatterUtil.formatDateTime(
            epochMillis = date.atStartOfDayIn(timeZone).toEpochMilliseconds(),
            pattern = DISPLAY_DATE_PATTERN,
            timeZone = timeZone,
        )

    override fun formatDayOfWeek(date: LocalDate, timeZone: TimeZone): String =
        formatterUtil.formatDateTime(
            epochMillis = date.atStartOfDayIn(timeZone).toEpochMilliseconds(),
            pattern = DAY_OF_WEEK_PATTERN,
            timeZone = timeZone,
        )

    override fun formatShortMonth(month: Month): String =
        formatterUtil.formatDateTime(
            LocalDate(REFERENCE_YEAR, month, 1).atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds(),
            SHORT_MONTH_PATTERN,
        )

    override fun formatShortDayOfWeek(dayOfWeek: DayOfWeek): String =
        formatterUtil.formatDateTime(
            REFERENCE_WEEK_START.plus(dayOfWeek.isoDayNumber - 1, DateTimeUnit.DAY)
                .atStartOfDayIn(TimeZone.UTC)
                .toEpochMilliseconds(),
            SHORT_DAY_OF_WEEK_PATTERN,
        )

    private companion object {
        private const val DISPLAY_DATE_TIME_PATTERN = "MMM d, yyyy 'at' HH:mm"
        private const val DISPLAY_DATE_PATTERN = "MMM d, yyyy"
        private const val DAY_OF_WEEK_PATTERN = "EEEE"
        private const val SHORT_MONTH_PATTERN = "MMM"
        private const val SHORT_DAY_OF_WEEK_PATTERN = "EEE"
        private const val REFERENCE_YEAR = 2024

        // 2024-01-01 is a Monday, so an ISO day number maps onto this week by its offset.
        private val REFERENCE_WEEK_START = LocalDate(2024, 1, 1)
    }
}
