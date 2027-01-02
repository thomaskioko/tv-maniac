package com.thomaskioko.tvmaniac.util

import io.kotest.matchers.equals.shouldBeEqual
import io.kotest.matchers.shouldBe
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toNSTimeZone
import platform.Foundation.NSTimeZone
import platform.Foundation.defaultTimeZone
import platform.Foundation.setDefaultTimeZone
import kotlin.test.Test

class IosFormatterUtilTest {

    private val formatterUtil = IosFormatterUtil()

    @Test
    fun `should return formatted poster path`() {
        val imageUrl = "/path/to/image.jpg"
        val expected = "https://image.tmdb.org/t/p/original/path/to/image.jpg"

        val result = formatterUtil.formatTmdbPosterPath(imageUrl)

        result shouldBeEqual expected
    }

    @Test
    fun `should round double to two decimal places`() {
        val number = 3.14159
        val scale = 2
        val expected = 3.15 // Rounds up due to RoundingMode.UP

        val result = formatterUtil.formatDouble(number, scale)

        result shouldBeEqual expected
    }

    @Test
    fun `should round double to one decimal places`() {
        val number = 3.14159
        val expected = 3.2 // Rounds up due to RoundingMode.UP

        val result = formatterUtil.formatDouble(number, 1)

        result shouldBeEqual expected
    }

    @Test
    fun `should round negative double away from zero`() {
        val number = -3.14159
        val expected = -3.2

        val result = formatterUtil.formatDouble(number, 1)

        result shouldBeEqual expected
    }

    @Test
    fun formatDouble_withNull_returnsZero() {
        val number: Double? = null
        val scale = 2
        val expected = 0.0

        val result = formatterUtil.formatDouble(number, scale)

        result shouldBeEqual expected
    }

    @Test
    fun formatDuration_lessThanThousand_returnsPlainNumber() {
        val number = 999
        val expected = "999"

        val result = formatterUtil.formatDuration(number)

        result shouldBeEqual expected
    }

    @Test
    fun formatDuration_thousands_returnsKSuffix() {
        val number = 1500
        val expected = "1.5k"

        val result = formatterUtil.formatDuration(number)

        result shouldBeEqual expected
    }

    @Test
    fun formatDuration_millions_returnsMSuffix() {
        val number = 1500000
        val expected = "1.5M"

        val result = formatterUtil.formatDuration(number)

        result shouldBeEqual expected
    }

    @Test
    fun formatCompactNumber_belowThreshold_returnsGroupedNumber() {
        formatterUtil.formatCompactNumber(1250L) shouldBeEqual "1,250"
    }

    @Test
    fun formatCompactNumber_atThreshold_returnsCompactKSuffix() {
        formatterUtil.formatCompactNumber(10800L) shouldBeEqual "10.8K"
    }

    @Test
    fun formatCompactNumber_millions_returnsCompactMSuffix() {
        formatterUtil.formatCompactNumber(1500000L) shouldBeEqual "1.5M"
    }

    @Test
    fun `should return formatted date time given epoch millis and pattern`() {
        val dateTime = LocalDateTime(2025, 1, 23, 11, 24, 0)
        val epochMillis = dateTime.toInstant(TimeZone.UTC).toEpochMilliseconds()
        val pattern = "MMM d, yyyy 'at' HH:mm"

        val result = formatterUtil.formatDateTime(epochMillis, pattern)

        result shouldBeEqual "Jan 23, 2025 at 11:24"
    }

    @Test
    fun `should return the local time given a time zone outside UTC`() {
        formatInTimeZone("Europe/Berlin") shouldBeEqual "Apr 19, 2026 at 05:00"
        formatInTimeZone("America/New_York") shouldBeEqual "Apr 18, 2026 at 23:00"
        formatInTimeZone("+05:30") shouldBeEqual "Apr 19, 2026 at 08:30"
    }

    @Test
    fun `should return formatted date given different pattern`() {
        val dateTime = LocalDateTime(2023, 12, 12, 0, 0, 0)
        val epochMillis = dateTime.toInstant(TimeZone.UTC).toEpochMilliseconds()
        val pattern = "yyyy-MM-dd"

        val result = formatterUtil.formatDateTime(epochMillis, pattern)

        result shouldBeEqual "2023-12-12"
    }

    private fun formatInTimeZone(id: String): String = formatterUtil.formatDateTime(
        epochMillis = LocalDateTime(2026, 4, 19, 3, 0, 0).toInstant(TimeZone.UTC).toEpochMilliseconds(),
        pattern = "MMM d, yyyy 'at' HH:mm",
        timeZone = TimeZone.of(id),
    )

    @Test
    fun `should return the stored day given the time zone of New York`() {
        val deviceTimeZone = NSTimeZone.defaultTimeZone
        NSTimeZone.setDefaultTimeZone(TimeZone.of("America/New_York").toNSTimeZone())
        try {
            localizedDates("en").first() shouldBe "Jan 15"
        } finally {
            NSTimeZone.setDefaultTimeZone(deviceTimeZone)
        }
    }

    @Test
    fun `should return a day and a month name in the language given a language tag`() {
        localizedDates("en") shouldBe listOf("Jan 15", "January", "January 2027")
        localizedDates("de") shouldBe listOf("15. Jan.", "Januar", "Januar 2027")
        localizedDates("fr") shouldBe listOf("15 janv.", "janvier", "janvier 2027")
    }

    private fun localizedDates(languageTag: String): List<String> = listOf("MMMd", "MMMM", "yMMMM").map { skeleton ->
        formatterUtil.formatLocalizedDate(
            epochMillis = LocalDateTime(2027, 1, 15, 0, 0).toInstant(TimeZone.UTC).toEpochMilliseconds(),
            skeleton = skeleton,
            languageTag = languageTag,
        )
    }
}
