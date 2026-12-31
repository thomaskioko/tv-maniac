package com.thomaskioko.tvmaniac.appconfig

import io.kotest.matchers.shouldBe
import kotlinx.cinterop.ExperimentalForeignApi
import platform.posix.setenv
import platform.posix.unsetenv
import kotlin.test.AfterTest
import kotlin.test.Test

@OptIn(ExperimentalForeignApi::class)
class IosWhatsNewConfigTest {

    @AfterTest
    fun tearDown() {
        unsetenv(WHATS_NEW_ENV)
        unsetenv(CHANGE_LOG_ENV)
    }

    @Test
    fun `should use the text of the variable given the variable is set`() {
        setenv(WHATS_NEW_ENV, HIGHLIGHT, 1)

        config().highlights shouldBe HIGHLIGHT
    }

    @Test
    fun `should use the text of the build given the variable is not set`() {
        unsetenv(WHATS_NEW_ENV)

        IosAppConfigBindingContainer.provideWhatsNewTextOverride() shouldBe null
        config().highlights shouldBe BuildConfig.WHATS_NEW
    }

    @Test
    fun `should use the change log of the variable given the variable is set`() {
        setenv(CHANGE_LOG_ENV, CHANGE_LOG, 1)

        config().changeLog shouldBe CHANGE_LOG
    }

    @Test
    fun `should use the change log of the build given the variable is not set`() {
        unsetenv(CHANGE_LOG_ENV)

        IosAppConfigBindingContainer.provideChangeLogTextOverride() shouldBe null
        config().changeLog shouldBe BuildConfig.CHANGE_LOG
    }

    private fun config() = DefaultWhatsNewConfig(
        textOverride = IosAppConfigBindingContainer.provideWhatsNewTextOverride(),
        changeLogOverride = IosAppConfigBindingContainer.provideChangeLogTextOverride(),
    )

    private companion object {
        const val WHATS_NEW_ENV = "TVMANIAC_WHATS_NEW"
        const val HIGHLIGHT = "Meet the cast | Tap a person to see their other shows."
        const val CHANGE_LOG_ENV = "TVMANIAC_CHANGE_LOG"
        const val CHANGE_LOG = "# 0.2.0 | 2026-12-30\nNew | Meet the cast | Tap a person to see their other shows."
    }
}
