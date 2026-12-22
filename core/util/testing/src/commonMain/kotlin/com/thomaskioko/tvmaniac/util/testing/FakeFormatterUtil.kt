package com.thomaskioko.tvmaniac.util.testing

import com.thomaskioko.tvmaniac.util.api.FormatterUtil
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

public class FakeFormatterUtil : FormatterUtil {
    private var formattedDateTime: String? = null

    public fun setFormattedDateTime(value: String) {
        formattedDateTime = value
    }

    override fun formatTmdbPosterPath(imageUrl: String): String = ""

    override fun formatDouble(number: Double?, scale: Int): Double {
        return number ?: 0.0
    }

    override fun formatDuration(number: Int): String = ""

    override fun formatCompactNumber(number: Long): String = number.toString()

    override fun formatDateTime(epochMillis: Long, pattern: String, timeZone: TimeZone): String =
        formattedDateTime ?: Instant.fromEpochMilliseconds(epochMillis).toLocalDateTime(timeZone).toString()
}
