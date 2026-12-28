package com.thomaskioko.tvmaniac.core.logger

import com.thomaskioko.tvmaniac.core.logger.fixture.FakeCrashReporter
import io.kotest.matchers.shouldBe
import kotlin.test.Test

internal class CompositeCrashReporterCauseCycleTest {

    @Test
    fun `should record the exception given two causes that point to each other`() {
        val first = FakeCrashReporter()
        val inner = IllegalStateException("inner")
        val outer = IllegalStateException("outer", inner)
        inner.initCause(outer)

        CompositeCrashReporter(setOf(first)).recordException(outer)

        first.recordedExceptions.single().throwable shouldBe outer
    }
}
