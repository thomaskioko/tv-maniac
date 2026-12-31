package com.thomaskioko.tvmaniac.settings.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.settings.presenter.ChangeLogClicked
import com.thomaskioko.tvmaniac.settings.presenter.SettingsActions
import com.thomaskioko.tvmaniac.settings.presenter.SettingsState
import com.thomaskioko.tvmaniac.settings.presenter.WhatsNewToggled
import com.thomaskioko.tvmaniac.testtags.settings.SettingsTestTags
import io.kotest.matchers.shouldBe
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w411dp-h891dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class SettingsScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val actions = mutableListOf<SettingsActions>()

    @Test
    fun `should show the What's New switch turned on given What's New is enabled`() {
        show(behaviorState)

        whatsNewSwitch()
            .assertIsOn()
            .assertTextContains("Show What's New")
            .assertTextContains("See the main changes once after an update")
    }

    @Test
    fun `should show the What's New switch turned off given What's New is disabled`() {
        show(behaviorState.copy(whatsNewEnabled = false))

        whatsNewSwitch().assertIsOff()
    }

    @Test
    fun `should turn What's New off given the switch is tapped while on`() {
        show(behaviorState)

        whatsNewSwitch().performClick()

        actions shouldBe listOf(WhatsNewToggled(enabled = false))
    }

    @Test
    fun `should turn What's New on given the switch is tapped while off`() {
        show(behaviorState.copy(whatsNewEnabled = false))

        whatsNewSwitch().performClick()

        actions shouldBe listOf(WhatsNewToggled(enabled = true))
    }

    @Test
    fun `should request the change log given its row is tapped on the Info page`() {
        show(infoChangeLogState)

        composeTestRule.onNodeWithTag(SettingsTestTags.INFO_CHANGE_LOG_ROW_TEST_TAG)
            .assertTextContains("Change log")
            .performScrollTo()
            .performClick()

        actions shouldBe listOf(ChangeLogClicked)
    }

    @Test
    fun `should not show the change log row given the build has no change log`() {
        show(infoState)

        composeTestRule.onNodeWithTag(SettingsTestTags.INFO_CHANGE_LOG_ROW_TEST_TAG).assertDoesNotExist()
    }

    private fun whatsNewSwitch(): SemanticsNodeInteraction {
        composeTestRule.onNodeWithTag(SettingsTestTags.LIST_TEST_TAG)
            .performScrollToNode(hasTestTag(SettingsTestTags.WHATS_NEW_TOGGLE_TEST_TAG))
        return composeTestRule.onNodeWithTag(SettingsTestTags.WHATS_NEW_TOGGLE_TEST_TAG)
    }

    private fun show(state: SettingsState) {
        composeTestRule.setContent {
            TvManiacTheme {
                SettingsScreen(state = state, onAction = actions::add)
            }
        }
    }
}
