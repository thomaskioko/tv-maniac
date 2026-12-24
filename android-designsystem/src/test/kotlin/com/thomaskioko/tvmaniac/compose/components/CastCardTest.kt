package com.thomaskioko.tvmaniac.compose.components

import android.view.ViewConfiguration
import androidx.activity.ComponentActivity
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeLessThan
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

        nameWidth() shouldBe (restingWidth * 0.96f plusOrMinus 0.5f)

        composeTestRule.onNodeWithText("Tom Hiddleston", useUnmergedTree = true).performTouchInput { up() }

        nameWidth() shouldBe (restingWidth plusOrMinus 0.5f)
    }

    @Test
    fun `should return to full size given the press is cancelled`() {
        var clicks = 0
        composeTestRule.setContent {
            TvManiacTheme {
                LazyRow {
                    items(listOf("Owen Wilson", "Tom Hiddleston", "Sophia Di Martino", "Ke Huy Quan")) { name ->
                        CastCard(profileUrl = null, name = name, characterName = "Loki", onClick = { clicks++ })
                    }
                }
            }
        }
        val restingWidth = nameWidth()
        val restingLeft = nameLeft()

        composeTestRule.onNodeWithText("Tom Hiddleston", useUnmergedTree = true).performTouchInput { down(center) }
        composeTestRule.mainClock.advanceTimeBy(ViewConfiguration.getTapTimeout().toLong())

        nameWidth() shouldBe (restingWidth * 0.96f plusOrMinus 0.5f)

        composeTestRule.onNodeWithText("Tom Hiddleston", useUnmergedTree = true)
            .performTouchInput { moveBy(Offset(x = -3 * viewConfiguration.touchSlop, y = 0f)) }

        nameLeft() shouldBeLessThan restingLeft
        nameWidth() shouldBe (restingWidth plusOrMinus 0.5f)

        composeTestRule.onNodeWithText("Tom Hiddleston", useUnmergedTree = true).performTouchInput { up() }

        clicks shouldBe 0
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

    private fun nameWidth(): Float = nameBounds().width

    private fun nameLeft(): Float = nameBounds().left

    private fun nameBounds(): Rect = composeTestRule
        .onNodeWithText("Tom Hiddleston", useUnmergedTree = true)
        .fetchSemanticsNode()
        .boundsInRoot
}
