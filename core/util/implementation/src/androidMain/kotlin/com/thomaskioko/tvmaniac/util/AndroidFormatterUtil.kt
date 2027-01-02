package com.thomaskioko.tvmaniac.util

import android.icu.text.CompactDecimalFormat
import android.text.format.DateFormat
import com.thomaskioko.tvmaniac.util.api.FormatterUtil
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toJavaZoneId
import java.math.RoundingMode
import java.text.DecimalFormat
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

public const val POSTER_PATH: String = "https://image.tmdb.org/t/p/original%s"
private const val COMPACT_NUMBER_THRESHOLD = 10_000L

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
public class AndroidFormatterUtil : FormatterUtil {

    override fun formatTmdbPosterPath(imageUrl: String): String = String.format(POSTER_PATH, imageUrl)

    override fun formatDouble(number: Double?, scale: Int): Double {
        return number?.toBigDecimal()?.setScale(scale, RoundingMode.UP)?.toDouble() ?: 0.0
    }

    override fun formatDuration(number: Int): String {
        // TODO:: Use Localization
        val suffix = charArrayOf(' ', 'k', 'M', 'B', 'T', 'P', 'E')
        val numValue = number.toLong()
        val value = floor(log10(numValue.toDouble())).toInt()
        val base = value / 3
        return when {
            value >= 3 && base < suffix.size -> {
                DecimalFormat("#0.0").format(numValue / 10.0.pow((base * 3).toDouble())) + suffix[base]
            }
            else -> {
                DecimalFormat("#,##0").format(numValue)
            }
        }
    }

    override fun formatCompactNumber(number: Long): String = when {
        number < COMPACT_NUMBER_THRESHOLD -> DecimalFormat("#,##0").format(number)
        else ->
            CompactDecimalFormat
                .getInstance(Locale.getDefault(), CompactDecimalFormat.CompactStyle.SHORT)
                .apply { maximumFractionDigits = 1 }
                .format(number)
    }

    override fun formatDateTime(epochMillis: Long, pattern: String, timeZone: TimeZone): String =
        DateTimeFormatter.ofPattern(pattern, Locale.US)
            .withZone(timeZone.toJavaZoneId())
            .format(Instant.ofEpochMilli(epochMillis))

    override fun formatLocalizedDate(epochMillis: Long, skeleton: String, languageTag: String): String {
        val locale = Locale.forLanguageTag(languageTag)
        return DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale)
            .withZone(ZoneOffset.UTC)
            .format(Instant.ofEpochMilli(epochMillis))
    }
}
