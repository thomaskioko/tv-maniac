package com.thomaskioko.tvmaniac.i18n

import com.thomaskioko.tvmaniac.i18n.PluralsResourceKey.EpisodeCount
import com.thomaskioko.tvmaniac.i18n.PluralsResourceKey.SyncFollowRejected
import com.thomaskioko.tvmaniac.i18n.PluralsResourceKey.SyncListShowRejected
import com.thomaskioko.tvmaniac.i18n.PluralsResourceKey.WatchedEpisodesCount
import com.thomaskioko.tvmaniac.i18n.StringResourceKey.CdShowPosterImage
import com.thomaskioko.tvmaniac.i18n.util.BaseResourceTests
import dev.icerock.moko.resources.desc.StringDesc
import io.kotest.matchers.shouldBe
import kotlin.test.BeforeTest
import kotlin.test.Test

class MokoLocalizerTest : BaseResourceTests() {

    @BeforeTest
    fun resetLocale() {
        StringDesc.localeType = StringDesc.LocaleType.Custom("en")
    }

    @Test
    fun `should return localized string for valid key`() {
        val result = localizer.getString(StringResourceKey.ButtonErrorRetry)

        result shouldBe "Retry"
    }

    @Test
    fun `should return formatted string when arguments are provided`() {
        val result = localizer.getString(CdShowPosterImage, "Breaking Bad")

        result shouldBe "Poster image for Breaking Bad"
    }

    @Test
    fun `should return localized string for plurals`() {
        val quantities = listOf(1, 2, 5)
        val expectedResults = listOf("1 Episode", "2 Episodes", "5 Episodes")

        quantities.zip(expectedResults).forEach { (quantity, expected) ->
            val result = localizer.getPlural(EpisodeCount, quantity)

            result shouldBe expected
        }
    }

    @Test
    fun `should return localized plural string with multiple arguments`() {
        val showName = "Breaking Bad"
        val quantities = listOf(1, 2, 5)
        val expectedResults = listOf(
            "1 episode of Breaking Bad left.",
            "2 episodes of Breaking Bad left.",
            "5 episodes of Breaking Bad left.",
        )

        quantities.zip(expectedResults).forEach { (quantity, expected) ->
            val result = localizer.getPlural(WatchedEpisodesCount, quantity, quantity, showName)

            result shouldBe expected
        }
    }

    @Test
    fun `should return the rejected follow message given one and many shows`() {
        val quantities = listOf(1, 2)
        val expectedResults = listOf(
            "Trakt couldn't add 1 show to your watchlist.",
            "Trakt couldn't add 2 shows to your watchlist.",
        )

        quantities.zip(expectedResults).forEach { (quantity, expected) ->
            val message = localizer.getPlural(key = SyncFollowRejected, quantity = quantity, "Trakt", quantity)

            message shouldBe expected
        }
    }

    @Test
    fun `should return the rejected list show message given one and many shows`() {
        val quantities = listOf(1, 2)
        val expectedResults = listOf(
            "Trakt couldn't add 1 show to your list.",
            "Trakt couldn't add 2 shows to your lists.",
        )

        quantities.zip(expectedResults).forEach { (quantity, expected) ->
            val message = localizer.getPlural(key = SyncListShowRejected, quantity = quantity, "Trakt", quantity)

            message shouldBe expected
        }
    }
}
