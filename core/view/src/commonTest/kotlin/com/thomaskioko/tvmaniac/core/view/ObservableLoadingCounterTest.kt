package com.thomaskioko.tvmaniac.core.view

import com.thomaskioko.tvmaniac.core.logger.fixture.FakeLogger
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiNetworkException
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.core.networkutil.api.model.NoInternetException
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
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

    @Test
    fun `should warn instead of reporting an error given a screen request loses its connection`() = runTest {
        val lostConnection = ApiNetworkException(
            kind = ApiResponse.Error.NetworkFailure.Kind.Connectivity,
            message = "Unable to resolve host",
        )

        flowOf<InvokeStatus>(InvokeStarted, InvokeError(lostConnection)).onEachStatus(counter = counter, logger = logger).collect()

        logger.recordedWarnings.shouldHaveSize(1)
        val loggedWarning = logger.recordedWarnings.single()
        loggedWarning.tag shouldBe "@InvokeError"
        loggedWarning.message shouldBe "@InvokeError"
        loggedWarning.throwable shouldBe lostConnection
        logger.recordedErrors.shouldBeEmpty()
    }

    @Test
    fun `should warn instead of reporting an error given a screen request times out`() = runTest {
        val timeout = ApiNetworkException(
            kind = ApiResponse.Error.NetworkFailure.Kind.Timeout,
            message = "Request timed out",
        )

        flowOf<InvokeStatus>(InvokeStarted, InvokeError(timeout)).onEachStatus(counter = counter, logger = logger).collect()

        logger.recordedWarnings.shouldHaveSize(1)
        val loggedWarning = logger.recordedWarnings.single()
        loggedWarning.tag shouldBe "@InvokeError"
        loggedWarning.message shouldBe "@InvokeError"
        loggedWarning.throwable shouldBe timeout
        logger.recordedErrors.shouldBeEmpty()
    }

    @Test
    fun `should warn instead of reporting an error given the device is offline`() = runTest {
        flowOf<InvokeStatus>(InvokeStarted, InvokeError(NoInternetException)).onEachStatus(counter = counter, logger = logger).collect()

        logger.recordedWarnings.single().throwable shouldBe NoInternetException
        logger.recordedErrors.shouldBeEmpty()
    }
}
