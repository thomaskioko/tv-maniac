package com.thomaskioko.tvmaniac.app.test.compose.flows.whatsnew

import com.thomaskioko.tvmaniac.app.test.AppFlowScope
import com.thomaskioko.tvmaniac.app.test.BaseAppFlowTest
import org.junit.Test

private const val SEEN_HIGHLIGHT = "Meet the cast | Tap a person to see their other shows."
private const val NEW_HIGHLIGHT = "Episode shortcuts | Hold an episode to see what you can do."
private const val LONGER_THAN_LAUNCH_CHECK_MILLIS = 2_000L
private const val SETTINGS_HINT = "You can turn this off in Settings > Behavior."

internal class WhatsNewFlowTest : BaseAppFlowTest() {

    private val breakingBadTmdbId = 1396L

    @Test
    fun givenUpdateWithNewHighlight_whenAppStarts_thenWhatsNewOpensOnce() = runAppFlowTest(
        beforeLaunch = { fakeWhatsNewConfig.setHighlights(SEEN_HIGHLIGHT) },
    ) {
        scenarios.discover.stubBrowseGraph()

        updateAppWithNewHighlight()

        relaunchApp()

        whatsNewRobot
            .assertScreenDisplayed()
            .assertHighlight(index = 0, title = "Episode shortcuts")
            .assertHighlightDoesNotExist(index = 1)
            .assertSettingsHint(SETTINGS_HINT)
            .clickContinue()
            .assertScreenDoesNotExist()

        relaunchApp()

        discoverRobot
            .assertDiscoverScreenDisplayed()

        whatsNewRobot
            .advanceTime(LONGER_THAN_LAUNCH_CHECK_MILLIS)
            .assertScreenDoesNotExist()
    }

    @Test
    fun givenWhatsNewOpen_whenCloseIconClicked_thenScreenCloses() = runAppFlowTest(
        beforeLaunch = { fakeWhatsNewConfig.setHighlights(SEEN_HIGHLIGHT) },
    ) {
        scenarios.discover.stubBrowseGraph()

        updateAppWithNewHighlight()

        relaunchApp()

        whatsNewRobot
            .assertScreenDisplayed()
            .clickClose()
            .assertScreenDoesNotExist()

        discoverRobot
            .assertDiscoverScreenDisplayed()
    }

    @Test
    fun givenWhatsNewOpen_whenBackPressed_thenScreenCloses() = runAppFlowTest(
        beforeLaunch = { fakeWhatsNewConfig.setHighlights(SEEN_HIGHLIGHT) },
    ) {
        scenarios.discover.stubBrowseGraph()

        updateAppWithNewHighlight()

        relaunchApp()

        whatsNewRobot
            .assertScreenDisplayed()
            .pressBackOnDialog()
            .assertScreenDoesNotExist()

        discoverRobot
            .assertDiscoverScreenDisplayed()
    }

    @Test
    fun givenUpdateWithNewHighlight_whenAppStartsFromShowLink_thenWhatsNewWaitsForNextStart() = runAppFlowTest(
        beforeLaunch = { fakeWhatsNewConfig.setHighlights(SEEN_HIGHLIGHT) },
    ) {
        scenarios.discover.stubBrowseGraph()

        updateAppWithNewHighlight()

        relaunchApp()

        composeUi.runOnUiThread { activityGraph.rootPresenter.onDeepLinkUrl("tvmaniac://show/$breakingBadTmdbId") }

        showDetailsRobot
            .assertShowDetailsDisplayed()

        whatsNewRobot
            .advanceTime(LONGER_THAN_LAUNCH_CHECK_MILLIS)
            .assertScreenDoesNotExist()

        relaunchApp()

        whatsNewRobot
            .assertScreenDisplayed()
    }

    private fun AppFlowScope.updateAppWithNewHighlight() {
        discoverRobot
            .assertDiscoverScreenDisplayed()

        whatsNewRobot
            .advanceTime(LONGER_THAN_LAUNCH_CHECK_MILLIS)
            .assertScreenDoesNotExist()

        graph.fakeWhatsNewConfig.setHighlights("$SEEN_HIGHLIGHT\n$NEW_HIGHLIGHT")
    }
}
