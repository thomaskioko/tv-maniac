package com.thomaskioko.tvmaniac.core.view

import com.thomaskioko.tvmaniac.core.logger.fixture.FakeLogger
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class ObservableLoadingCounterTest {

    private val logger = FakeLogger()
    private val counter = ObservableLoadingCounter()

    @Test
    fun `should leave the error message out of the logged text given a screen request fails`() = runTest {
        val error = IllegalStateException("boom")

        flowOf<InvokeStatus>(InvokeStarted, InvokeError(error)).onEachStatus(counter = counter, logger = logger).collect()

        val loggedError = logger.recordedErrors.single()
        loggedError.tag shouldBe "@InvokeError"
        loggedError.message shouldBe "@InvokeError"
        loggedError.throwable shouldBe error
    }

    @Test
    fun `should leave the error message out of the logged text given a screen request with its own log tag fails`() = runTest {
        val error = IllegalStateException("boom")

        flowOf<InvokeStatus>(InvokeStarted, InvokeError(error, source = "ShowDetails"))
            .onEachStatus(counter = counter, logger = logger)
            .collect()

        val loggedError = logger.recordedErrors.single()
        loggedError.tag shouldBe "ShowDetails"
        loggedError.message shouldBe "@InvokeError"
        loggedError.throwable shouldBe error
    }
}
