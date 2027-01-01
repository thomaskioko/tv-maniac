package com.thomaskioko.tvmaniac.launcharguments.implementation

import io.kotest.matchers.nulls.shouldBeNull
import kotlin.test.Test

class DefaultLaunchScenarioEngineTest {

    @Test
    fun `should return no engine given the default binding`() {
        DefaultLaunchScenarioEngine().engineOrNull().shouldBeNull()
    }
}
