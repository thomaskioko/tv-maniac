package com.thomaskioko.tvmaniac.compose.components

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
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
internal class PosterEpisodeCardTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `should show a check mark given the episode is watched`() {
        show(isWatched = true)

        composeTestRule.onNodeWithContentDescription("Watched", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `should show no check mark given the episode is not watched`() {
        show()

        composeTestRule.onNodeWithContentDescription("Watched", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `should show the days in place of the runtime given the episode has not aired`() {
        show(hasAired = false, daysUntilAir = 7)

        composeTestRule.onNodeWithText("7 days", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("45 min", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `should show TBD in place of the runtime given the air date is unknown`() {
        show(hasAired = false)

        composeTestRule.onNodeWithText("TBD", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("45 min", useUnmergedTree = true).assertDoesNotExist()
    }

    private fun show(isWatched: Boolean = false, hasAired: Boolean = true, daysUntilAir: Int? = null) {
        composeTestRule.setContent {
            TvManiacTheme {
                PosterEpisodeCard(
                    title = "Solitude",
                    episodeNumber = "S01 | E05",
                    imageUrl = null,
                    runtime = "45 min",
                    testTag = "card",
                    onClick = {},
                    onLongClick = {},
                    isWatched = isWatched,
                    hasAired = hasAired,
                    daysUntilAir = daysUntilAir,
                )
            }
        }
    }
}
