package com.thomaskioko.tvmaniac.domain.calendar

import com.thomaskioko.tvmaniac.util.api.FormatterUtil
import com.thomaskioko.tvmaniac.util.testing.FakeFormatterUtil
import io.kotest.matchers.shouldBe
import kotlinx.datetime.TimeZone
import kotlin.test.Test

internal class CalendarEpisodeFormatterTest {

    private val patternFormatter = object : FormatterUtil by FakeFormatterUtil() {
        override fun formatDateTime(epochMillis: Long, pattern: String, timeZone: TimeZone): String = pattern
    }
    private val formatter = CalendarEpisodeFormatter(patternFormatter)

    @Test
    fun `should leave the time out of the full date given only the day is known`() {
        formatter.formatFullAirDate(epochMillis = 0, hasAirTime = false, timeZone = TimeZone.UTC) shouldBe "EEEE, MMMM d, yyyy"
    }

    @Test
    fun `should put the time in the full date given the time is known`() {
        formatter.formatFullAirDate(epochMillis = 0, hasAirTime = true, timeZone = TimeZone.UTC) shouldBe "EEEE, MMMM d, yyyy 'at' HH:mm"
    }
}
