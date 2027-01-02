package com.thomaskioko.tvmaniac.domain.episode

import com.thomaskioko.tvmaniac.i18n.testing.FakeLocalizer
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class RuntimeLabelTest {

    @Test
    fun `should write hours given the runtime is one hour or more`() {
        listOf(0L, 59L, 60L, 76L).map(::runtimeLabel) shouldBe listOf(null, "59m", "1h", "1h 16m")
    }

    @Test
    fun `should write full words given the runtime is spoken`() {
        val localizer = FakeLocalizer()

        listOf(0L, 1L, 60L, 136L).map(localizer::spokenRuntime) shouldBe listOf(null, "1 minute", "1 hour", "2 hours 16 minutes")
    }
}
