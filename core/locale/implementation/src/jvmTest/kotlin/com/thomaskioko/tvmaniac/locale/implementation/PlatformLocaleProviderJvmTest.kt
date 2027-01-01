package com.thomaskioko.tvmaniac.locale.implementation

import io.kotest.matchers.shouldBe
import java.util.Locale
import kotlin.test.BeforeTest
import kotlin.test.Test

internal class PlatformLocaleProviderJvmTest : PlatformLocaleProviderTest() {

    override lateinit var localeProvider: PlatformLocaleProvider

    @BeforeTest
    fun setup() {
        localeProvider = PlatformLocaleProvider()
    }

    @Test
    fun `should return the country given a device locale with a country`() = withDeviceLocale("de-DE") {
        localeProvider.getCountryCode() shouldBe "DE"
    }

    @Test
    fun `should return no country given a device locale without a country`() = withDeviceLocale("fr") {
        localeProvider.getCountryCode() shouldBe null
    }

    @Test
    fun `should return no country given a device locale of a world area`() = withDeviceLocale("es-419") {
        localeProvider.getCountryCode() shouldBe null
    }

    private fun withDeviceLocale(languageTag: String, block: () -> Unit) {
        val previous = Locale.getDefault()
        Locale.setDefault(Locale.forLanguageTag(languageTag))
        try {
            block()
        } finally {
            Locale.setDefault(previous)
        }
    }
}
