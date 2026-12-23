package com.thomaskioko.tvmaniac.i18n.api

import dev.icerock.moko.resources.desc.StringDesc
import io.kotest.matchers.shouldBe
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

class IosStringsTest {

    private var previousLocaleType: StringDesc.LocaleType = StringDesc.LocaleType.System

    @BeforeTest
    fun useEnglish() {
        previousLocaleType = StringDesc.localeType
        StringDesc.localeType = StringDesc.LocaleType.Custom("en")
    }

    @AfterTest
    fun restoreLocale() {
        StringDesc.localeType = previousLocaleType
    }

    @Test
    fun `should return the English text given a string key`() {
        IosStrings.string("button_error_retry") shouldBe "Retry"
    }

    @Test
    fun `should fill in the title given a string key with a parameter`() {
        IosStrings.string("cd_show_poster_image", "Breaking Bad") shouldBe "Poster image for Breaking Bad"
    }

    @Test
    fun `should use the quantity as the argument given a plural without arguments`() {
        IosStrings.plural("episode_count", 2, emptyList()) shouldBe "2 Episodes"
    }

    @Test
    fun `should pick the singular text given a quantity of one`() {
        IosStrings.plural("episode_count", 1, emptyList()) shouldBe "1 Episode"
    }

    @Test
    fun `should fill in every argument given a plural with two arguments`() {
        IosStrings.plural("sync_follow_rejected", 2, listOf("Trakt", 2)) shouldBe "Trakt couldn't add 2 shows to your watchlist."
    }

    @Test
    fun `should return the German votes given the phone uses German`() {
        StringDesc.localeType = StringDesc.LocaleType.Custom("de")

        IosStrings.plural("rating_votes_count", 1, emptyList()) shouldBe "1 Stimme"
        IosStrings.plural("rating_votes_count", 12500, emptyList()) shouldBe "12500 Stimmen"
    }

    @Test
    fun `should return the French votes given the phone uses French`() {
        StringDesc.localeType = StringDesc.LocaleType.Custom("fr")

        IosStrings.plural("rating_votes_count", 0, emptyList()) shouldBe "0 vote"
        IosStrings.plural("rating_votes_count", 12500, emptyList()) shouldBe "12500 votes"
    }

    @Test
    fun `should return the English votes given the phone uses English`() {
        IosStrings.plural("rating_votes_count", 1, emptyList()) shouldBe "1 vote"
        IosStrings.plural("rating_votes_count", 0, emptyList()) shouldBe "0 votes"
    }
}
