package com.thomaskioko.tvmaniac.compose.components

import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import coil.Coil
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.compose.util.LocalBlurUnwatchedEnabled
import io.kotest.matchers.floats.shouldBeLessThan
import org.junit.After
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

    @After
    fun tearDown() {
        Coil.reset()
    }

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

    @Config(sdk = [29])
    @Test
    fun `should darken only the image of an unwatched episode given Hide Spoilers is on`() {
        showAsEveryImage(composeTestRule.activity) { Color.WHITE }
        var isWatched by mutableStateOf(true)
        composeTestRule.setContent {
            TvManiacTheme {
                CompositionLocalProvider(LocalBlurUnwatchedEnabled provides true) { Card(isWatched = isWatched, imageUrl = "/still.jpg") }
            }
        }
        val watched = imageBrightness()

        isWatched = false
        composeTestRule.waitForIdle()

        imageBrightness() shouldBeLessThan watched / 2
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
            TvManiacTheme { Card(isWatched = isWatched, hasAired = hasAired, daysUntilAir = daysUntilAir) }
        }
    }

    private fun imageBrightness(): Float {
        val pixels = composeTestRule.onNodeWithTag("card").captureToImage().toPixelMap()
        return pixels[pixels.width / 2, pixels.height / 10].luminance()
    }

    @Composable
    private fun Card(
        isWatched: Boolean = false,
        hasAired: Boolean = true,
        daysUntilAir: Int? = null,
        imageUrl: String? = null,
    ) {
        PosterEpisodeCard(
            title = "Solitude",
            episodeNumber = "S01 | E05",
            imageUrl = imageUrl,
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
