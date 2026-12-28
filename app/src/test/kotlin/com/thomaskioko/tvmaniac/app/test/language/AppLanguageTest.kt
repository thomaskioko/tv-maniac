package com.thomaskioko.tvmaniac.app.test.language

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import com.thomaskioko.tvmaniac.app.test.AppFlowScope
import com.thomaskioko.tvmaniac.app.test.BaseAppFlowTest
import org.junit.Test
import org.robolectric.annotation.Config

@OptIn(ExperimentalTestApi::class)
internal class AppLanguageTest : BaseAppFlowTest() {

    @Test
    @Config(qualifiers = "de")
    fun `should show German texts given the phone uses German`() = runAppFlowTest {
        assertProfileReads("Verfolgen")
    }

    @Test
    @Config(qualifiers = "fr")
    fun `should show French texts given the phone uses French`() = runAppFlowTest {
        assertProfileReads("Suivre")
    }

    @Test
    @Config(qualifiers = "es")
    fun `should show English texts given the app has no translation for the phone language`() = runAppFlowTest {
        assertProfileReads("Track")
    }

    private fun AppFlowScope.assertProfileReads(text: String) {
        scenarios.discover.stubBrowseGraph()
        graph.initializers.initialize()
        rootRobot.dismissNotificationRationale()
        homeRobot.clickProfileTab()

        composeUi.onNodeWithText(text).performScrollTo().assertIsDisplayed()
    }
}
