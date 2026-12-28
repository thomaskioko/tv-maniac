package com.thomaskioko.tvmaniac.app.test.compose.flows.discover

import com.thomaskioko.tvmaniac.app.test.BaseAppFlowTest
import org.junit.Test

internal class AppStartFlowTest : BaseAppFlowTest() {

    @Test
    fun givenNoStubsInTheTest_whenAppStarts_thenDiscoverShowsTheCatalog() = runAppFlowTest {
        discoverRobot.assertFeaturedPagerDisplayed()
    }
}
