package com.thomaskioko.tvmaniac.i18n

import com.thomaskioko.tvmaniac.i18n.PluralsResourceKey.AccountSwitchDialogMessage
import com.thomaskioko.tvmaniac.i18n.StringResourceKey.ButtonErrorRetry
import com.thomaskioko.tvmaniac.i18n.StringResourceKey.LabelCalendarAirTimeOnNetwork
import com.thomaskioko.tvmaniac.i18n.util.BaseResourceTests
import dev.icerock.moko.resources.desc.StringDesc
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test

class LocalizedStringTest : BaseResourceTests() {

    @AfterTest
    fun resetLocale() {
        StringDesc.localeType = StringDesc.LocaleType.System
    }

    @Test
    fun should_return_english_string_for_default_locale() = runTest {
        StringDesc.localeType = StringDesc.LocaleType.Custom("en")

        val result = localizer.getString(ButtonErrorRetry)
        result shouldBe "Retry"
    }

    @Test
    fun should_name_the_unsaved_changes_in_each_language() = runTest {
        val expectedMessages = mapOf(
            "en" to listOf(
                "You have 1 unsaved change that will be discarded.",
                "You have 3 unsaved changes that will be discarded.",
            ),
            "de" to listOf(
                "Sie haben 1 nicht gespeicherte Änderung, die verworfen wird.",
                "Sie haben 3 nicht gespeicherte Änderungen, die verworfen werden.",
            ),
            "fr" to listOf(
                "Vous avez 1 modification non enregistrée qui sera ignorée.",
                "Vous avez 3 modifications non enregistrées qui seront ignorées.",
            ),
        )

        expectedMessages.forEach { (language, messages) ->
            StringDesc.localeType = StringDesc.LocaleType.Custom(language)

            listOf(1, 3).map { localizer.getPlural(AccountSwitchDialogMessage, it) } shouldBe messages
        }
    }

    @Test
    fun should_return_french_string_for_fr_locale() = runTest {
        StringDesc.localeType = StringDesc.LocaleType.Custom("fr")

        val result = localizer.getString(ButtonErrorRetry)
        result shouldBe "Réessayer"
    }

    @Test
    fun should_return_german_string_for_de_locale() = runTest {
        StringDesc.localeType = StringDesc.LocaleType.Custom("de")

        val result = localizer.getString(ButtonErrorRetry)
        result shouldBe "Wiederholen"
    }

    @Test
    fun should_return_correct_string_when_locale_is_changed() = runTest {
        StringDesc.localeType = StringDesc.LocaleType.Custom("en")

        var result = localizer.getString(ButtonErrorRetry)
        result shouldBe "Retry"

        StringDesc.localeType = StringDesc.LocaleType.Custom("fr")

        result = localizer.getString(ButtonErrorRetry)
        result shouldBe "Réessayer"

        StringDesc.localeType = StringDesc.LocaleType.Custom("de")

        result = localizer.getString(ButtonErrorRetry)
        result shouldBe "Wiederholen"
    }

    @Test
    fun should_name_the_time_and_network_in_each_language() = runTest {
        val expectedTexts = mapOf("en" to "21:00 on AMC", "de" to "21:00 auf AMC", "fr" to "21:00 sur AMC")

        expectedTexts.forEach { (language, text) ->
            StringDesc.localeType = StringDesc.LocaleType.Custom(language)

            localizer.getString(LabelCalendarAirTimeOnNetwork, "21:00", "AMC") shouldBe text
        }
    }
}
