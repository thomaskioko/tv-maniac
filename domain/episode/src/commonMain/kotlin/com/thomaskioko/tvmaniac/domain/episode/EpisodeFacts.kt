package com.thomaskioko.tvmaniac.domain.episode

import com.thomaskioko.tvmaniac.i18n.PluralsResourceKey
import com.thomaskioko.tvmaniac.i18n.api.Localizer
import com.thomaskioko.tvmaniac.util.api.DateTimeProvider
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.math.roundToInt
import kotlin.time.Instant

public fun runtimeLabel(minutes: Long): String? = runtimeText(minutes, hours = { "${it}h" }, minutes = { "${it}m" })

public fun Localizer.spokenRuntime(minutes: Long): String? = runtimeText(
    minutes,
    hours = { getPlural(PluralsResourceKey.HourCount, it, it) },
    minutes = { getPlural(PluralsResourceKey.MinuteCount, it, it) },
)

private fun runtimeText(total: Long, hours: (Int) -> String, minutes: (Int) -> String): String? = listOfNotNull(
    (total / MINUTES_PER_HOUR).toInt().takeIf { it > 0 }?.let(hours),
    (total % MINUTES_PER_HOUR).toInt().takeIf { it > 0 }?.let(minutes),
).joinToString(" ").ifEmpty { null }

public fun roundedScore(voteAverage: Double): Double? = ((voteAverage * 10).roundToInt() / 10.0).takeIf { it > 0 }

public fun DateTimeProvider.formatAirDate(millis: Long): String {
    val instant = Instant.fromEpochMilliseconds(millis)
    val utc = instant.toLocalDateTime(TimeZone.UTC)
    val aired = if (utc.time == LocalTime(0, 0)) utc else instant.toLocalDateTime(getTimeZone())
    return formatDisplayDate(aired.date)
}

private const val MINUTES_PER_HOUR = 60
