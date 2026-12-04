package com.thomaskioko.tvmaniac.core.logger

import com.thomaskioko.tvmaniac.core.logger.FakeCrashlyticsSdk.Call
import io.kotest.matchers.shouldBe
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread
import kotlin.test.Test

private class RecordingHeldCrashlyticsSdk(
    private val delegate: FakeCrashlyticsSdk,
) : CrashlyticsSdk by delegate {

    val recordStarted = CountDownLatch(1)
    val recordMayFinish = CountDownLatch(1)

    override fun recordException(throwable: Throwable, keys: Map<String, String>) {
        recordStarted.countDown()
        recordMayFinish.await(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        delegate.recordException(throwable, keys)
    }

    override fun log(message: String) {
        recordStarted.countDown()
        recordMayFinish.await(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        delegate.log(message)
    }
}

private const val TIMEOUT_SECONDS = 10L

class ConsentGatedCrashReporterConcurrencyTest {

    private val fakeSdk = FakeCrashlyticsSdk()
    private val sdk = RecordingHeldCrashlyticsSdk(fakeSdk)
    private val reporter = ConsentGatedCrashReporter(sdk).apply { setCollectionEnabled(true) }
    private val throwable = IllegalStateException("boom")

    @Test
    fun `should finish the exception in flight before deleting unsent reports given crash reporting is turned off meanwhile`() {
        val recording = thread { reporter.recordException(throwable, emptyMap()) }
        sdk.recordStarted.await(TIMEOUT_SECONDS, TimeUnit.SECONDS)

        val turningOff = thread { reporter.setCollectionEnabled(false) }
        awaitBlocked(turningOff)
        sdk.recordMayFinish.countDown()
        recording.join()
        turningOff.join()

        fakeSdk.calls shouldBe listOf(
            Call.SetCollectionEnabled(true),
            Call.RecordException(throwable, emptyMap()),
            Call.SetCollectionEnabled(false),
            Call.DeleteUnsentReports,
        )
    }

    @Test
    fun `should finish the breadcrumb in flight before deleting unsent reports given crash reporting is turned off meanwhile`() {
        val logging = thread { reporter.log("navigated to Home") }
        sdk.recordStarted.await(TIMEOUT_SECONDS, TimeUnit.SECONDS)

        val turningOff = thread { reporter.setCollectionEnabled(false) }
        awaitBlocked(turningOff)
        sdk.recordMayFinish.countDown()
        logging.join()
        turningOff.join()

        fakeSdk.calls shouldBe listOf(
            Call.SetCollectionEnabled(true),
            Call.Log("navigated to Home"),
            Call.SetCollectionEnabled(false),
            Call.DeleteUnsentReports,
        )
    }

    private fun awaitBlocked(blocked: Thread) {
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(TIMEOUT_SECONDS)
        while (blocked.state == Thread.State.RUNNABLE && blocked.isAlive && System.nanoTime() < deadline) Thread.sleep(5)
    }
}
