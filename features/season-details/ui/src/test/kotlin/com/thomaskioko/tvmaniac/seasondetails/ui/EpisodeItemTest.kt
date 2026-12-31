package com.thomaskioko.tvmaniac.seasondetails.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.seasondetails.ui.components.EpisodeItem
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class EpisodeItemTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    @Config(qualifiers = "fr")
    fun `should show the French text for an unknown air date given the app is in French`() {
        composeTestRule.setContent {
            TvManiacTheme {
                EpisodeItem(
                    title = "E02 • Episode",
                    episodeOverview = "Overview",
                    imageUrl = null,
                    isWatched = false,
                    isProcessing = false,
                    hasAired = false,
                    onWatchedToggle = {},
                    onMenuItemClick = {},
                )
            }
        }

        composeTestRule.onNodeWithText("À déterminer", useUnmergedTree = true).assertIsDisplayed()
    }
}
