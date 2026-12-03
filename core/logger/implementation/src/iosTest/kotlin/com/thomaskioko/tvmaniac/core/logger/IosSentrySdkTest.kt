package com.thomaskioko.tvmaniac.core.logger

import com.thomaskioko.tvmaniac.appconfig.DebugConfig
import com.thomaskioko.tvmaniac.appconfig.SentryConfig
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeSentryCocoaBridge
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeSentryCocoaBridge.Call
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlin.test.Test

private class FakeUnhandledExceptionHooks(
    private val previousHook: ((Throwable) -> Unit)? = null,
) : UnhandledExceptionHooks {
    private var installedHook: ((Throwable) -> Unit)? = null
    private var installCount: Int = 0
    private val terminatedList: MutableList<Throwable> = mutableListOf()

    val installs: Int get() = installCount
    val terminated: List<Throwable> get() = terminatedList.toList()

    override fun install(hook: (Throwable) -> Unit): ((Throwable) -> Unit)? {
        installedHook = hook
        installCount++
        return previousHook
    }

    override fun terminate(throwable: Throwable) {
        terminatedList += throwable
    }

    fun raiseUnhandled(throwable: Throwable) {
        installedHook?.invoke(throwable)
    }
}

class IosSentrySdkTest {

    private val bridge = FakeSentryCocoaBridge()
    private val previousHookCalls: MutableList<Throwable> = mutableListOf()
    private val hooks = FakeUnhandledExceptionHooks(previousHook = { previousHookCalls += it })

    @Test
    fun `should start Sentry with the DSN and the debug environment given a debug build`() {
        sdk(isDebug = true).start()

        bridge.calls shouldBe listOf(Call.Start(dsn = DSN, environment = "debug"))
    }

    @Test
    fun `should start Sentry with the release environment given a release build`() {
        sdk(isDebug = false).start()

        bridge.calls shouldBe listOf(Call.Start(dsn = DSN, environment = "release"))
    }

    @Test
    fun `should send the error type and message and stack addresses and tags given a handled error`() {
        val throwable = IllegalStateException("boom")

        sdk().captureException(throwable, mapOf(CrashReportKeys.TAG to "Network"))

        val sent = bridge.calls.single().shouldBeInstanceOf<Call.CaptureException>()
        sent.type shouldBe "kotlin.IllegalStateException"
        sent.message shouldBe "boom"
        sent.stackAddresses.shouldNotBeEmpty()
        sent.tags shouldBe mapOf(CrashReportKeys.TAG to "Network")
        sent.isCrash shouldBe false
    }

    @Test
    fun `should send the breadcrumb and the tag and close Sentry given Sentry runs`() {
        val sdk = sdk()

        sdk.addBreadcrumb("navigated to Home")
        sdk.setTag(CrashReportKeys.PROVIDER, "trakt")
        sdk.close()

        bridge.calls shouldBe listOf(
            Call.AddBreadcrumb("navigated to Home"),
            Call.SetTag(CrashReportKeys.PROVIDER, "trakt"),
            Call.Close,
        )
    }

    @Test
    fun `should send a crash given an unhandled error while Sentry runs`() {
        val throwable = IllegalStateException("crash")
        sdk().start()

        hooks.raiseUnhandled(throwable)

        val sent = bridge.calls.last().shouldBeInstanceOf<Call.CaptureException>()
        sent.type shouldBe "kotlin.IllegalStateException"
        sent.message shouldBe "crash"
        sent.stackAddresses.shouldNotBeEmpty()
        sent.tags shouldBe emptyMap()
        sent.isCrash shouldBe true
    }

    @Test
    fun `should send no crash given an unhandled error after Sentry closed`() {
        val sdk = sdk()
        sdk.start()
        sdk.close()

        hooks.raiseUnhandled(IllegalStateException("crash"))

        bridge.calls.filterIsInstance<Call.CaptureException>() shouldBe emptyList()
    }

    @Test
    fun `should send a crash given an unhandled error after Sentry started again`() {
        val sdk = sdk()
        sdk.start()
        sdk.close()
        sdk.start()

        hooks.raiseUnhandled(IllegalStateException("crash"))

        bridge.calls.filterIsInstance<Call.CaptureException>().map { it.isCrash } shouldBe listOf(true)
    }

    @Test
    fun `should call the previous hook and end the program given an unhandled error while Sentry runs`() {
        val throwable = IllegalStateException("crash")
        sdk().start()

        hooks.raiseUnhandled(throwable)

        previousHookCalls shouldBe listOf(throwable)
        hooks.terminated shouldBe listOf(throwable)
    }

    @Test
    fun `should call the previous hook and end the program given an unhandled error after Sentry closed`() {
        val throwable = IllegalStateException("crash")
        val sdk = sdk()
        sdk.start()
        sdk.close()

        hooks.raiseUnhandled(throwable)

        previousHookCalls shouldBe listOf(throwable)
        hooks.terminated shouldBe listOf(throwable)
    }

    @Test
    fun `should end the program given an unhandled error and no previous hook`() {
        val throwable = IllegalStateException("crash")
        val hooksWithoutPrevious = FakeUnhandledExceptionHooks()
        IosSentrySdk(FakeSentryConfig(DSN), FakeDebugConfig(isDebug = true), bridge, hooksWithoutPrevious).start()

        hooksWithoutPrevious.raiseUnhandled(throwable)

        hooksWithoutPrevious.terminated shouldBe listOf(throwable)
    }

    @Test
    fun `should wrap the hook once given Sentry started twice`() {
        val sdk = sdk()

        sdk.start()
        sdk.close()
        sdk.start()

        hooks.installs shouldBe 1
    }

    @Test
    fun `should not wrap the hook given Sentry never started`() {
        sdk()

        hooks.installs shouldBe 0
    }

    private fun sdk(isDebug: Boolean = true): IosSentrySdk =
        IosSentrySdk(FakeSentryConfig(DSN), FakeDebugConfig(isDebug), bridge, hooks)

    private class FakeSentryConfig(override val dsn: String) : SentryConfig

    private class FakeDebugConfig(override val isDebug: Boolean) : DebugConfig

    private companion object {
        const val DSN = "https://key@sentry.io/1"
    }
}
