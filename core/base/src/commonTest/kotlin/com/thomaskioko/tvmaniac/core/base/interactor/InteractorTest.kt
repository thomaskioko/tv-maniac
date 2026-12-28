package com.thomaskioko.tvmaniac.core.base.interactor

import app.cash.turbine.test
import com.thomaskioko.tvmaniac.core.view.InvokeError
import com.thomaskioko.tvmaniac.core.view.InvokeStarted
import com.thomaskioko.tvmaniac.core.view.InvokeStatus
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.seconds

internal class InteractorTest {

    @Test
    fun `should emit no error given another job cancels the work`() = runTest {
        val work = CompletableDeferred<Unit>()
        val statuses = mutableListOf<InvokeStatus>()

        val call = launch { interactor { work.await() }(Unit).toList(statuses) }
        runCurrent()
        work.cancel()
        call.join()

        statuses shouldContainExactly listOf(InvokeStarted)
        call.isCancelled shouldBe true
    }

    @Test
    fun `should emit an error given the work takes too long`() = runTest {
        interactor { awaitCancellation() }(Unit, timeoutMs = 1.seconds).test {
            awaitItem() shouldBe InvokeStarted
            awaitItem().shouldBeInstanceOf<InvokeError>().throwable.shouldBeInstanceOf<TimeoutCancellationException>()
            awaitComplete()
        }
    }

    @Test
    fun `should emit an error given the work fails`() = runTest {
        val failure = IllegalStateException("boom")

        interactor { throw failure }(Unit).test {
            awaitItem() shouldBe InvokeStarted
            awaitItem().shouldBeInstanceOf<InvokeError>().throwable shouldBe failure
            awaitComplete()
        }
    }

    private fun interactor(work: suspend () -> Unit) = object : Interactor<Unit>() {
        override suspend fun doWork(params: Unit) = work()
    }
}
