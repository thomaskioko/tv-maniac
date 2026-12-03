@file:OptIn(ExperimentalNativeApi::class)

package com.thomaskioko.tvmaniac.core.logger

import com.thomaskioko.tvmaniac.appconfig.DebugConfig
import com.thomaskioko.tvmaniac.appconfig.SentryConfig
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeSentryCocoaBridge
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeSentryCocoaBridge.Call
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.getStackTraceAddresses
import kotlin.test.Test

private sealed interface Event {
    data class Captured(val isCrash: Boolean) : Event
    data class PreviousHookCalled(val throwable: Throwable) : Event
    data class ProgramEnded(val throwable: Throwable) : Event
}

private class FakeUnhandledExceptionHooks(
    private var hook: ((Throwable) -> Unit)?,
    private val errorDuringInstall: Throwable? = null,
    private val onTerminate: (Throwable) -> Unit = {},
) : UnhandledExceptionHooks {

    override fun current(): ((Throwable) -> Unit)? = hook

    override fun install(hook: (Throwable) -> Unit) {
        this.hook = hook
        errorDuringInstall?.let(hook)
    }

    override fun terminate(throwable: Throwable) {
        onTerminate(throwable)
    }

    fun raiseUnhandled(throwable: Throwable) {
        hook?.invoke(throwable)
    }
}

private class OrderedSentryCocoaBridge(
    private val events: MutableList<Event>,
    private val bridge: FakeSentryCocoaBridge,
) : SentryCocoaBridge by bridge {

    override fun captureException(
        type: String,
        message: String?,
        stackAddresses: List<Long>,
        tags: Map<String, String>,
        isCrash: Boolean,
    ) {
        events += Event.Captured(isCrash)
        bridge.captureException(
            type = type,
            message = message,
            stackAddresses = stackAddresses,
            tags = tags,
            isCrash = isCrash,
        )
    }
}

class IosSentrySdkTest {

    private val bridge = FakeSentryCocoaBridge()
    private val events: MutableList<Event> = mutableListOf()
    private val hooks = FakeUnhandledExceptionHooks(
        hook = { events += Event.PreviousHookCalled(it) },
        onTerminate = { events += Event.ProgramEnded(it) },
    )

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
        sent.stackAddresses shouldBe throwable.getStackTraceAddresses()
        sent.tags shouldBe mapOf(CrashReportKeys.TAG to "Network")
        sent.isCrash shouldBe false
    }

    @Test
    fun `should send the breadcrumb and the tag and close Sentry given Sentry runs`() {
        val sdk = sdk()
        sdk.start()

        sdk.addBreadcrumb("navigated to Home")
        sdk.setTag(CrashReportKeys.PROVIDER, "trakt")
        sdk.close()

        bridge.calls shouldBe listOf(
            Call.Start(dsn = DSN, environment = "debug"),
            Call.AddBreadcrumb("navigated to Home"),
            Call.SetTag(key = CrashReportKeys.PROVIDER, value = "trakt"),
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
        sent.stackAddresses shouldBe throwable.getStackTraceAddresses()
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
    fun `should send one crash and call the previous hook once given an unhandled error after Sentry started again`() {
        val crash = IllegalStateException("crash")
        val sdk = sdk()
        sdk.start()
        sdk.close()
        sdk.start()

        hooks.raiseUnhandled(crash)

        events shouldBe listOf(Event.Captured(isCrash = true), Event.PreviousHookCalled(crash), Event.ProgramEnded(crash))
    }

    @Test
    fun `should send the crash then call the previous hook then end the program given an unhandled error while Sentry runs`() {
        val crash = IllegalStateException("crash")
        sdk().start()

        hooks.raiseUnhandled(crash)

        events shouldBe listOf(Event.Captured(isCrash = true), Event.PreviousHookCalled(crash), Event.ProgramEnded(crash))
    }

    @Test
    fun `should call the previous hook and end the program given an unhandled error after Sentry closed`() {
        val crash = IllegalStateException("crash")
        val sdk = sdk()
        sdk.start()
        sdk.close()

        hooks.raiseUnhandled(crash)

        events shouldBe listOf(Event.PreviousHookCalled(crash), Event.ProgramEnded(crash))
    }

    @Test
    fun `should reach only the previous hook given an unhandled error before Sentry started`() {
        val crash = IllegalStateException("crash")
        sdk()

        hooks.raiseUnhandled(crash)

        events shouldBe listOf(Event.PreviousHookCalled(crash))
        bridge.calls shouldBe emptyList()
    }

    @Test
    fun `should call the previous hook given an unhandled error while the hook is being replaced`() {
        val crash = IllegalStateException("crash")
        val hooksWithErrorDuringInstall = FakeUnhandledExceptionHooks(
            hook = { events += Event.PreviousHookCalled(it) },
            errorDuringInstall = crash,
            onTerminate = { events += Event.ProgramEnded(it) },
        )

        sdk(hooks = hooksWithErrorDuringInstall).start()

        events shouldBe listOf(Event.Captured(isCrash = true), Event.PreviousHookCalled(crash), Event.ProgramEnded(crash))
    }

    @Test
    fun `should end the program given an unhandled error and no previous hook`() {
        val crash = IllegalStateException("crash")
        val hooksWithoutPrevious = FakeUnhandledExceptionHooks(hook = null, onTerminate = { events += Event.ProgramEnded(it) })
        sdk(hooks = hooksWithoutPrevious).start()

        hooksWithoutPrevious.raiseUnhandled(crash)

        events shouldBe listOf(Event.Captured(isCrash = true), Event.ProgramEnded(crash))
    }

    private fun sdk(
        isDebug: Boolean = true,
        hooks: UnhandledExceptionHooks = this.hooks,
    ): IosSentrySdk = IosSentrySdk(
        sentryConfig = FakeSentryConfig(DSN),
        debugConfig = FakeDebugConfig(isDebug),
        bridge = OrderedSentryCocoaBridge(events, bridge),
        unhandledExceptionHooks = hooks,
    )

    private class FakeSentryConfig(override val dsn: String) : SentryConfig

    private class FakeDebugConfig(override val isDebug: Boolean) : DebugConfig

    private companion object {
        const val DSN = "https://key@sentry.io/1"
    }
}
