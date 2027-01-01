package com.thomaskioko.tvmaniac.launcharguments.implementation

import com.thomaskioko.tvmaniac.appconfig.DebugConfig
import com.thomaskioko.tvmaniac.core.logger.Logger
import com.thomaskioko.tvmaniac.featureflags.testing.FakeFeatureFlag
import com.thomaskioko.tvmaniac.featureflags.testing.FakeFeatureFlagLocalStore
import com.thomaskioko.tvmaniac.launcharguments.LaunchArguments
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.maps.shouldBeEmpty
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldStartWith
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class DefaultLaunchArgumentsApplierTest {

    private val localStore = FakeFeatureFlagLocalStore()
    private val logger = RecordingLogger()

    @Test
    fun `should write each override given known flag keys`() = runTest {
        applier().apply(overrides("""{"enable_account_switch":true,"second_flag":false}"""))

        storedValues() shouldBe mapOf("enable_account_switch" to true, "second_flag" to false)
        logger.messages shouldContainExactly listOf(
            "Launch arguments: applied flag overrides enable_account_switch, second_flag",
        )
        logger.tags shouldContainExactly listOf(LaunchArguments.LOG_TAG)
    }

    @Test
    fun `should not write a key given no flag has it`() = runTest {
        applier().apply(overrides("""{"enable_account_switch":true,"no_such_flag":true}"""))

        storedValues() shouldBe mapOf("enable_account_switch" to true)
        logger.messages shouldContainExactly listOf(
            "Launch arguments: ignored flag no_such_flag",
            "Launch arguments: applied flag overrides enable_account_switch",
        )
    }

    @Test
    fun `should not write a value given it is not a boolean`() = runTest {
        applier().apply(overrides("""{"enable_account_switch":"true","second_flag":1}"""))

        storedValues().shouldBeEmpty()
        logger.messages shouldContainExactly listOf(
            "Launch arguments: ignored flag enable_account_switch",
            "Launch arguments: ignored flag second_flag",
        )
    }

    @Test
    fun `should not write a value given a boolean is not in lower case`() = runTest {
        applier().apply(overrides("""{"enable_account_switch":TRUE,"second_flag":False}"""))

        storedValues().shouldBeEmpty()
        logger.messages shouldContainExactly listOf(
            "Launch arguments: ignored flag enable_account_switch",
            "Launch arguments: ignored flag second_flag",
        )
    }

    @Test
    fun `should log an ignored line given broken json`() = runTest {
        applier().apply(overrides("""{"enable_account_switch":tr"""))

        storedValues().shouldBeEmpty()
        logger.messages.single() shouldStartWith "Launch arguments: ignored"
    }

    @Test
    fun `should log an ignored line given json that is not an object`() = runTest {
        applier().apply(overrides("""["enable_account_switch"]"""))

        storedValues().shouldBeEmpty()
        logger.messages.single() shouldStartWith "Launch arguments: ignored"
    }

    @Test
    fun `should write and log nothing given no launch arguments`() = runTest {
        applier().apply(emptyMap())

        storedValues().shouldBeEmpty()
        logger.messages.shouldBeEmpty()
    }

    @Test
    fun `should log the scenario name given a stub scenario`() = runTest {
        applier().apply(mapOf(LaunchArguments.STUB_SCENARIO to "search"))

        logger.messages shouldContainExactly listOf("Launch arguments: scenario search")
    }

    @Test
    fun `should write and log nothing given a release build`() = runTest {
        applier(isDebug = false).apply(
            mapOf(
                LaunchArguments.FLAG_OVERRIDES to """{"enable_account_switch":true,"no_such_flag":true}""",
                LaunchArguments.STUB_SCENARIO to "search",
            ),
        )

        storedValues().shouldBeEmpty()
        logger.messages.shouldBeEmpty()
    }

    private fun applier(isDebug: Boolean = true) = DefaultLaunchArgumentsApplier(
        flags = setOf(
            FakeFeatureFlag(initial = false, key = "enable_account_switch"),
            FakeFeatureFlag(initial = false, key = "second_flag"),
        ),
        localStore = localStore,
        debugConfig = object : DebugConfig {
            override val isDebug: Boolean = isDebug
        },
        logger = logger,
    )

    private fun overrides(json: String): Map<String, String> = mapOf(LaunchArguments.FLAG_OVERRIDES to json)

    private suspend fun storedValues(): Map<String, Any> = localStore.observeAll().first()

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
}
