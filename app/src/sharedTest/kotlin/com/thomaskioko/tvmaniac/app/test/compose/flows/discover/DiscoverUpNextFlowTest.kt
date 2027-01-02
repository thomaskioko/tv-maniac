package com.thomaskioko.tvmaniac.app.test.compose.flows.discover

import com.thomaskioko.tvmaniac.app.test.BaseAppFlowTest
import com.thomaskioko.tvmaniac.settings.presenter.model.SettingsEpisodeCardStyle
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
    fun givenUpNextOnDiscover_whenTheCardStyleChangesInSettings_thenDiscoverAndShowDetailsShowIt() = runAppFlowTest {
        scenarios.stubAuthenticatedSync()

        rootRobot
            .dismissNotificationRationale()

        discoverRobot
            .assertFeaturedPagerDisplayed()
            .assertUpNextCardAtStart(breakingBadTmdbId, secondEpisodeTraktId)

        homeRobot.clickProfileTab()

        profileRobot.clickSettingsButton()

        settingsRobot
            .assertSettingsScreenDisplayed()
            .openEpisodeCardStylePage()
            .clickEpisodeCardStyleChip(SettingsEpisodeCardStyle.COMPACT)
            .assertEpisodeCardStyleSelected(SettingsEpisodeCardStyle.COMPACT)
            .clickBackButton()
            .clickBackButton()
            .clickBackButton()

        homeRobot.clickDiscoverTab()

        discoverRobot
            .assertUpNextCompactCard(secondEpisodeTraktId)
            .clickShowCard(breakingBadTmdbId)

        showDetailsRobot
            .assertShowDetailsDisplayed()
            .assertContinueTrackingSectionDisplayed()
            .assertContinueTrackingCompactCard(secondEpisodeTraktId)
    }
}
