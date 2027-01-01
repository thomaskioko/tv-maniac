package com.thomaskioko.tvmaniac.app.debug.launch

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.thomaskioko.tvmaniac.core.logger.Logger
import com.thomaskioko.tvmaniac.launcharguments.LaunchArguments
import com.thomaskioko.tvmaniac.testing.integration.Scenarios
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File

@RunWith(AndroidJUnit4::class)
@Config(sdk = [33], application = Application::class)
internal class DebugLaunchScenarioSwitcherTest {

    private val application = ApplicationProvider.getApplicationContext<Application>()
    private val storedScenario get() = StoredLaunchScenario(application)
    private val logger = RecordingLogger()

    @Test
    fun `should ask for one restart given a new scenario`() {
        val arguments = arguments(scenario = Scenarios.SEARCH)

        nextStart().storeRequestedScenario(arguments).shouldBeNull()

        nextStart().storeRequestedScenario(arguments) shouldBe arguments
        logger.messages.shouldBeEmpty()
    }

    @Test
    fun `should return every argument given the scenario of the last start`() {
        storedScenario.save(Scenarios.SEARCH)
        val arguments = arguments(scenario = Scenarios.SEARCH)

        nextStart().storeRequestedScenario(arguments) shouldBe arguments

        storedScenario.name shouldBe Scenarios.SEARCH
        logger.messages.shouldBeEmpty()
    }

    @Test
    fun `should ask for a restart given a different scenario`() {
        storedScenario.save(Scenarios.SEARCH)

        nextStart().storeRequestedScenario(arguments(scenario = Scenarios.UNAIRED_SEASON)).shouldBeNull()

        storedScenario.name shouldBe Scenarios.UNAIRED_SEASON
    }

    @Test
    fun `should ask for one restart and forget the scenario given none after a scenario`() {
        storedScenario.save(Scenarios.SEARCH)
        val arguments = arguments(scenario = "none")

        nextStart().storeRequestedScenario(arguments).shouldBeNull()

        storedScenario.name.shouldBeNull()
        nextStart().storeRequestedScenario(arguments) shouldBe arguments
        logger.messages.shouldBeEmpty()
    }

    @Test
    fun `should return every argument given none and no stored scenario`() {
        val arguments = arguments(scenario = "none")

        nextStart().storeRequestedScenario(arguments) shouldBe arguments

        storedScenario.name.shouldBeNull()
        logger.messages.shouldBeEmpty()
    }

    @Test
    fun `should return only the flag overrides given a scenario that needs a signed in account`() {
        storedScenario.save(Scenarios.SEARCH)

        val returned = nextStart().storeRequestedScenario(arguments(scenario = Scenarios.AUTHENTICATED_TRAKT))

        returned shouldBe mapOf(LaunchArguments.FLAG_OVERRIDES to FLAG_OVERRIDES_JSON)
        storedScenario.name shouldBe Scenarios.SEARCH
        logger.messages shouldContainExactly listOf("Launch arguments: ignored scenario authenticatedTrakt")
        logger.tags shouldContainExactly listOf(LaunchArguments.LOG_TAG)
    }

    @Test
    fun `should return only the flag overrides given an unknown scenario`() {
        val returned = nextStart().storeRequestedScenario(arguments(scenario = "noSuchScenario"))

        returned shouldBe mapOf(LaunchArguments.FLAG_OVERRIDES to FLAG_OVERRIDES_JSON)
        storedScenario.name.shouldBeNull()
        logger.messages shouldContainExactly listOf("Launch arguments: ignored scenario noSuchScenario")
    }

    @Test
    fun `should keep the stored scenario given flag overrides and no scenario`() {
        storedScenario.save(Scenarios.SEARCH)
        val arguments = mapOf(LaunchArguments.FLAG_OVERRIDES to FLAG_OVERRIDES_JSON)

        nextStart().storeRequestedScenario(arguments) shouldBe arguments

        storedScenario.name shouldBe Scenarios.SEARCH
        logger.messages.shouldBeEmpty()
    }

    @Test
    fun `should return nothing given no launch arguments`() {
        storedScenario.save(Scenarios.SEARCH)

        nextStart().storeRequestedScenario(emptyMap()) shouldBe emptyMap<String, String>()

        storedScenario.name shouldBe Scenarios.SEARCH
        logger.messages.shouldBeEmpty()
    }

    @Test
    fun `should return only the flag overrides given a new scenario that cannot be saved`() {
        val processScenario = StoredLaunchScenario(application)
        val switcher = DebugLaunchScenarioSwitcher(processScenario, logger)
        val arguments = arguments(scenario = Scenarios.SEARCH)

        val returned = whileSavingFails { switcher.storeRequestedScenario(arguments) }

        returned shouldBe mapOf(LaunchArguments.FLAG_OVERRIDES to FLAG_OVERRIDES_JSON)
        logger.messages shouldContainExactly listOf("Launch arguments: ignored scenario search")
        processScenario.name.shouldBeNull()
        DebugLaunchScenarioEngine(processScenario).engineOrNull().shouldBeNull()
        switcher.storeRequestedScenario(arguments).shouldBeNull()
    }

    @Test
    fun `should return only the flag overrides given none that cannot be saved`() {
        val processScenario = StoredLaunchScenario(application)
        processScenario.save(Scenarios.SEARCH)
        val switcher = DebugLaunchScenarioSwitcher(processScenario, logger)

        val returned = whileSavingFails { switcher.storeRequestedScenario(arguments(scenario = "none")) }

        returned shouldBe mapOf(LaunchArguments.FLAG_OVERRIDES to FLAG_OVERRIDES_JSON)
        logger.messages shouldContainExactly listOf("Launch arguments: ignored scenario none")
        processScenario.name shouldBe Scenarios.SEARCH
    }

    private fun nextStart() = DebugLaunchScenarioSwitcher(StoredLaunchScenario(application), logger)

    private fun <T> whileSavingFails(block: () -> T): T {
        val directory = File(application.dataDir, "shared_prefs").apply { mkdirs() }
        check(directory.setWritable(false))
        return try {
            block()
        } finally {
            directory.setWritable(true)
        }
    }

    private fun arguments(scenario: String): Map<String, String> = mapOf(
        LaunchArguments.FLAG_OVERRIDES to FLAG_OVERRIDES_JSON,
        LaunchArguments.STUB_SCENARIO to scenario,
    )

    private class RecordingLogger : Logger {
        private val recordedMessages = mutableListOf<String>()
        private val recordedTags = mutableListOf<String>()

        val messages: List<String> get() = recordedMessages.toList()
        val tags: List<String> get() = recordedTags.toList()

        override fun debug(tag: String, message: String) = record(tag, message)

        override fun info(tag: String, message: String) = record(tag, message)

        override fun warning(tag: String, message: String) = record(tag, message)

        override fun error(tag: String, message: String) = record(tag, message)

        override fun error(message: String, throwable: Throwable) = record(tag = "", message = message)

        private fun record(tag: String, message: String) {
            recordedTags += tag
            recordedMessages += message
        }
    }

    private companion object {
        const val FLAG_OVERRIDES_JSON = """{"enable_account_switch":true}"""
    }
}
