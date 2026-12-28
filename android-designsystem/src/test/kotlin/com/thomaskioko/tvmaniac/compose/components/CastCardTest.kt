package com.thomaskioko.tvmaniac.compose.components

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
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
internal class CastCardTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `should shrink while pressed and return to full size given the press is released`() {
        composeTestRule.setContent {
            TvManiacTheme {
                CastCard(profileUrl = null, name = "Tom Hiddleston", characterName = "Loki")
            }
        }
        val restingWidth = nameWidth()

        composeTestRule.onNodeWithText("Tom Hiddleston", useUnmergedTree = true).performTouchInput { down(center) }

        nameWidth() shouldBe (restingWidth * 0.94f plusOrMinus 0.5f)

        composeTestRule.onNodeWithText("Tom Hiddleston", useUnmergedTree = true).performTouchInput { up() }

        nameWidth() shouldBe (restingWidth plusOrMinus 0.5f)
    }

    @Test
    fun `should call the click handler given the card is tapped`() {
        var clicks = 0
        composeTestRule.setContent {
            TvManiacTheme {
                CastCard(profileUrl = null, name = "Tom Hiddleston", characterName = "Loki", onClick = { clicks++ })
            }
        }

        composeTestRule.onNodeWithText("Tom Hiddleston").performClick()

        clicks shouldBe 1
    }

    @Test
    fun `should show the episode count given the card has one`() {
        composeTestRule.setContent {
            TvManiacTheme {
                CastCard(profileUrl = null, name = "Tom Hiddleston", characterName = "Loki", episodeCount = "12 Episodes")
            }
        }

        composeTestRule.onNodeWithText("12 Episodes", useUnmergedTree = true).assertIsDisplayed()
        textLines().assertCountEquals(3)
    }

    @Test
    fun `should leave out the episode line given the card has no episode count`() {
        composeTestRule.setContent {
            TvManiacTheme {
                CastCard(profileUrl = null, name = "Tom Hiddleston", characterName = "Loki", episodeCount = null)
            }
        }

        textLines().assertCountEquals(2)
    }

    @Test
    fun `should leave the name to its text line given the card is read aloud`() {
        composeTestRule.setContent {
            TvManiacTheme {
                CastCard(profileUrl = null, name = "Tom Hiddleston", characterName = "Loki")
            }
        }

        composeTestRule.onNodeWithText("Tom Hiddleston")
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.ContentDescription))
    }

    private fun textLines() = composeTestRule
        .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text), useUnmergedTree = true)

    private fun nameWidth(): Float = composeTestRule
        .onNodeWithText("Tom Hiddleston", useUnmergedTree = true)
        .fetchSemanticsNode()
        .boundsInRoot
        .width
}
