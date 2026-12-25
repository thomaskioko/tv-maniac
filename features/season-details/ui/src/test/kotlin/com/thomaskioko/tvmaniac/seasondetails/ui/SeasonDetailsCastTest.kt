package com.thomaskioko.tvmaniac.seasondetails.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.seasondetails.presenter.SeasonDetailsAction
import com.thomaskioko.tvmaniac.seasondetails.presenter.SeasonDetailsCastClicked
import io.kotest.matchers.shouldBe
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w411dp-h2000dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class SeasonDetailsCastTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val actions = mutableListOf<SeasonDetailsAction>()

    @Test
    fun `should ask for the person given a cast card is tapped`() {
        composeTestRule.setContent {
            TvManiacTheme {
                SeasonDetailsScreen(state = seasonDetailsWithCast, onAction = actions::add)
            }
        }
        composeTestRule.waitForIdle()
        actions.clear()

        composeTestRule.onNodeWithText("Sophia Di Martino").assertIsDisplayed().performClick()

        actions shouldBe listOf(SeasonDetailsCastClicked(2L))
    }
}
