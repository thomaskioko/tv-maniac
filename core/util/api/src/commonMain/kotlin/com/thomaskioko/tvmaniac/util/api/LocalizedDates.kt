package com.thomaskioko.tvmaniac.util.api

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn

private const val DAY_SKELETON = "MMMd"
private const val MONTH_SKELETON = "MMMM"
private const val MONTH_AND_YEAR_SKELETON = "yMMMM"

public fun FormatterUtil.formatDay(isoDate: String, languageTag: String): String? =
    LocalDate.Formats.ISO.parseOrNull(isoDate)?.let { formatDate(date = it, skeleton = DAY_SKELETON, languageTag = languageTag) }

public fun FormatterUtil.formatMonth(isoMonth: String, today: String, languageTag: String): String = formatDate(
    date = LocalDate.parse("$isoMonth-01"),
    skeleton = if (isoMonth.substringBefore('-') == today.substringBefore('-')) MONTH_SKELETON else MONTH_AND_YEAR_SKELETON,
    languageTag = languageTag,
).replaceFirstChar { it.uppercase() }

private fun FormatterUtil.formatDate(date: LocalDate, skeleton: String, languageTag: String): String = formatLocalizedDate(
    epochMillis = date.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds(),
    skeleton = skeleton,
    languageTag = languageTag,
)
