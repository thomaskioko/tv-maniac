package com.thomaskioko.tvmaniac.app.test.compose.flows.discover

import com.thomaskioko.tvmaniac.app.test.BaseAppFlowTest
import org.junit.Test

internal class DiscoverUpNextFlowTest : BaseAppFlowTest() {

    private val breakingBadTmdbId = 1396L
    private val secondEpisodeTraktId = 73641L
    private val thirdEpisodeTraktId = 73484L

    @Test
    fun givenUpNextOnDiscover_whenTheCheckIsTapped_thenTheNextEpisodeTakesItsPlace() = runAppFlowTest {
        scenarios.stubAuthenticatedSync()

        rootRobot
            .dismissNotificationRationale()

        discoverRobot
            .assertFeaturedPagerDisplayed()
            .assertUpNextCardAtStart(breakingBadTmdbId, secondEpisodeTraktId)
            .clickUpNextCheck(secondEpisodeTraktId)
            .assertUpNextCardAtStart(breakingBadTmdbId, thirdEpisodeTraktId)
    }

    @Test
    fun givenUpNextOnDiscover_whenTheCardStyleChanges_thenShowDetailsShowsTheSameStyle() = runAppFlowTest {
        scenarios.stubAuthenticatedSync()

        rootRobot
            .dismissNotificationRationale()

        discoverRobot
            .assertFeaturedPagerDisplayed()
            .assertUpNextCardAtStart(breakingBadTmdbId, secondEpisodeTraktId)
            .clickUpNextCardStyle()
            .assertUpNextCompactCard(secondEpisodeTraktId)
            .clickShowCard(breakingBadTmdbId)

        showDetailsRobot
            .assertShowDetailsDisplayed()
            .assertContinueTrackingSectionDisplayed()
            .assertContinueTrackingCompactCard(secondEpisodeTraktId)
    }
}
