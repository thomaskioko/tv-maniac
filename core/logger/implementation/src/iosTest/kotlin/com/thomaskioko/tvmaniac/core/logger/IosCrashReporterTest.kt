package com.thomaskioko.tvmaniac.core.logger

import com.thomaskioko.tvmaniac.core.logger.fixture.FakeCrashlyticsConfiguration
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import kotlin.test.Test

private class FakeCrashlytics : Crashlytics {
    private val customValuesMap: MutableMap<String, String> = mutableMapOf()
    private val messagesList: MutableList<String> = mutableListOf()
    var recordedException: Throwable? = null
        private set
    var valuesAtSend: Map<String, String> = emptyMap()
        private set
    var recordedUserId: String? = null
        private set

    val customValues: Map<String, String> get() = customValuesMap.toMap()
    val messages: List<String> get() = messagesList.toList()

    override fun setCustomValue(key: String, value: String) {
        customValuesMap[key] = value
    }

    override fun sendHandledException(throwable: Throwable) {
        recordedException = throwable
        valuesAtSend = customValuesMap.toMap()
    }

    override fun setUserId(userId: String) {
        recordedUserId = userId
    }

    override fun logMessage(message: String) {
        messagesList += message
    }
}

class IosCrashReporterTest {

    private val fakeCrashlytics = FakeCrashlytics()
    private val configuration = FakeCrashlyticsConfiguration()
    private val reporter = IosCrashReporter(fakeCrashlytics, configuration).apply { setCollectionEnabled(true) }

    @Test
    fun `should send handled exception without setting custom values given keys`() {
        val throwable = IllegalStateException("boom")

        reporter.recordException(
            throwable,
            mapOf(CrashReportKeys.TAG to "Network", CrashReportKeys.SCREEN to "Home"),
        )

        fakeCrashlytics.recordedException shouldBe throwable
        fakeCrashlytics.customValues shouldBe emptyMap()
    }

    @Test
    fun `should log a breadcrumb given a message`() {
        reporter.log("navigated to Home")

        fakeCrashlytics.messages shouldBe listOf("navigated to Home")
    }

    @Test
    fun `should forward the collection toggle to Firebase given Firebase is configured`() {
        reporter.setCollectionEnabled(false)

        configuration.enabled shouldBe false
    }

    @Test
    fun `should not touch Firebase given it is not configured`() {
        val unconfigured = FakeCrashlyticsConfiguration(isConfigured = false)
        val unconfiguredReporter = IosCrashReporter(fakeCrashlytics, unconfigured)

        unconfiguredReporter.setCollectionEnabled(false)

        unconfigured.enabled shouldBe null
    }

    @Test
    fun `should keep the launch value given an event key with the same name`() {
        reporter.setCustomKey("provider", "trakt")

        reporter.recordException(IllegalStateException("boom"), mapOf("provider" to "tmdb", "endpoint" to "shows/{id}"))

        fakeCrashlytics.valuesAtSend shouldBe mapOf("provider" to "trakt")
        fakeCrashlytics.customValues shouldBe mapOf("provider" to "trakt")
    }

    @Test
    fun `should record no exception given crash reporting is off`() {
        reporter.setCollectionEnabled(false)

        reporter.recordException(IllegalStateException("boom"), mapOf(CrashReportKeys.TAG to "Network"))

        fakeCrashlytics.recordedException shouldBe null
        fakeCrashlytics.customValues shouldBe emptyMap()
    }

    @Test
    fun `should write no breadcrumb given crash reporting is off`() {
        reporter.setCollectionEnabled(false)

        reporter.log("navigated to Home")

        fakeCrashlytics.messages.shouldBeEmpty()
    }

    @Test
    fun `should record nothing given the crash reporting setting is not known yet`() {
        val freshReporter = IosCrashReporter(fakeCrashlytics, configuration)

        freshReporter.recordException(IllegalStateException("boom"), emptyMap())
        freshReporter.log("navigated to Home")

        fakeCrashlytics.recordedException shouldBe null
        fakeCrashlytics.messages.shouldBeEmpty()
    }

    @Test
    fun `should record exceptions and breadcrumbs again given crash reporting is turned back on`() {
        val throwable = IllegalStateException("boom")
        reporter.setCollectionEnabled(false)
        reporter.setCollectionEnabled(true)

        reporter.recordException(throwable, emptyMap())
        reporter.log("navigated to Home")

        fakeCrashlytics.recordedException shouldBe throwable
        fakeCrashlytics.messages shouldBe listOf("navigated to Home")
    }

    @Test
    fun `should keep setting custom keys given crash reporting is off`() {
        reporter.setCollectionEnabled(false)

        reporter.setCustomKey("provider", "trakt")

        fakeCrashlytics.customValues shouldBe mapOf("provider" to "trakt")
    }

    @Test
    fun `should delete unsent reports given crash reporting is turned off`() {
        reporter.setCollectionEnabled(false)

        configuration.unsentReportsDeleted shouldBe true
    }

    @Test
    fun `should keep unsent reports given crash reporting is turned on`() {
        reporter.setCollectionEnabled(true)

        configuration.unsentReportsDeleted shouldBe false
    }

    @Test
    fun `should not delete unsent reports given Firebase is not configured`() {
        val unconfigured = FakeCrashlyticsConfiguration(isConfigured = false)

        IosCrashReporter(fakeCrashlytics, unconfigured).setCollectionEnabled(false)

        unconfigured.unsentReportsDeleted shouldBe false
    }
}
