package com.thomaskioko.tvmaniac.domain.episode

import com.thomaskioko.tvmaniac.util.api.DateTimeProvider
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.math.roundToInt
import kotlin.time.Instant

public fun runtimeLabel(minutes: Long): String? = minutes.takeIf { it > 0 }?.let { "${it}m" }

public fun roundedScore(voteAverage: Double): Double? = ((voteAverage * 10).roundToInt() / 10.0).takeIf { it > 0 }

public fun DateTimeProvider.formatAirDate(millis: Long): String {
    val instant = Instant.fromEpochMilliseconds(millis)
    val utc = instant.toLocalDateTime(TimeZone.UTC)
    val aired = if (utc.time == LocalTime(0, 0)) utc else instant.toLocalDateTime(getTimeZone())
    return formatDisplayDate(aired.date)
}
