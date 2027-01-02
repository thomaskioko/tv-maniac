package com.thomaskioko.tvmaniac.app.test.compose.flows.discover

import com.thomaskioko.tvmaniac.app.test.BaseAppFlowTest
import org.junit.Test

internal class AppStartFlowTest : BaseAppFlowTest() {

    @Test
    fun givenNoStubsInTheTest_whenAppStarts_thenDiscoverShowsTheCatalog() = runAppFlowTest {
        discoverRobot.assertFeaturedPagerDisplayed()
    }

    @Test
    fun givenShowThatStartsToday_whenAppStarts_thenUpcomingRowShowsIt() = runAppFlowTest {
        discoverRobot.assertUpcomingShowDisplayed(showId = 60059L)
            .assertUpcomingShowStartDateDisplayed(showId = 60059L)
            .assertTextDisplayed("Coming Soon")
    }
}
