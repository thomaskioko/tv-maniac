package com.thomaskioko.tvmaniac.featureflags.implementation

import app.cash.turbine.test
import com.thomaskioko.tvmaniac.featureflags.model.FeatureFlagSource
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class RemoteConfigStateTest {

    @Test
    fun `should emit provided default given no update has occurred`() = runTest {
        val state = RemoteConfigState()

        state.observeBoolean("enable_account_switch", default = false).test {
            awaitItem() shouldBe false
        }
    }

    @Test
    fun `should emit new value after update`() = runTest {
        val state = RemoteConfigState()

        state.observeBoolean("enable_account_switch", default = false).test {
            awaitItem() shouldBe false

            state.update(mapOf("enable_account_switch" to true))

            awaitItem() shouldBe true
        }
    }

    @Test
    fun `should not emit duplicate values given same value written`() = runTest {
        val state = RemoteConfigState()

        state.observeBoolean("enable_account_switch", default = false).test {
            awaitItem() shouldBe false

            state.update(mapOf("enable_account_switch" to false))

            expectNoEvents()
        }
    }

    @Test
    fun `should emit Firebase source for any key`() = runTest {
        val state = RemoteConfigState()

        state.observeSource("enable_account_switch").test {
            awaitItem() shouldBe FeatureFlagSource.Firebase
            awaitComplete()
        }
    }

    @Test
    fun `should keep prior values when partial update applied`() = runTest {
        val state = RemoteConfigState()
        state.update(mapOf("first" to true, "second" to false))

        state.update(mapOf("first" to false))

        state.observeBoolean("first", default = true).test {
            awaitItem() shouldBe false
            cancelAndIgnoreRemainingEvents()
        }
        state.observeBoolean("second", default = true).test {
            awaitItem() shouldBe false
            cancelAndIgnoreRemainingEvents()
        }
    }
}
