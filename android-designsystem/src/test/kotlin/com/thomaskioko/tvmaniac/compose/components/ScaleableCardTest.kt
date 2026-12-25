package com.thomaskioko.tvmaniac.compose.components

import android.view.ViewConfiguration
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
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
internal class ScaleableCardTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `should shrink while pressed and return to full size given the press is released`() {
        composeTestRule.setContent {
            TvManiacTheme {
                ScaleableCard {
                    PlainContent(label = "Second")
                }
            }
        }
        val restingWidth = labelWidth()

        composeTestRule.onNodeWithText("Second", useUnmergedTree = true).performTouchInput { down(center) }

        labelWidth() shouldBe (restingWidth * 0.96f plusOrMinus 0.5f)

        composeTestRule.onNodeWithText("Second", useUnmergedTree = true).performTouchInput { up() }

        labelWidth() shouldBe (restingWidth plusOrMinus 0.5f)
    }

    @Test
    fun `should return to full size given the press is cancelled`() {
        var clicks = 0
        composeTestRule.setContent {
            TvManiacTheme {
                LazyRow {
                    items(listOf("First", "Second", "Third", "Fourth")) { label ->
                        ScaleableCard(onClick = { clicks++ }) {
                            PlainContent(label = label)
                        }
                    }
                }
            }
        }
        val restingWidth = labelWidth()
        val restingLeft = labelLeft()

        composeTestRule.onNodeWithText("Second", useUnmergedTree = true).performTouchInput { down(center) }
        composeTestRule.mainClock.advanceTimeBy(ViewConfiguration.getTapTimeout().toLong())

        labelWidth() shouldBe (restingWidth * 0.96f plusOrMinus 0.5f)

        composeTestRule.onNodeWithText("Second", useUnmergedTree = true)
            .performTouchInput { moveBy(Offset(x = -3 * viewConfiguration.touchSlop, y = 0f)) }

        labelLeft() shouldBeLessThan restingLeft
        labelWidth() shouldBe (restingWidth plusOrMinus 0.5f)

        composeTestRule.onNodeWithText("Second", useUnmergedTree = true).performTouchInput { up() }

        clicks shouldBe 0
    }

    @Test
    fun `should call the click handler given the card is tapped`() {
        var clicks = 0
        composeTestRule.setContent {
            TvManiacTheme {
                ScaleableCard(onClick = { clicks++ }) {
                    PlainContent(label = "Second")
                }
            }
        }

        composeTestRule.onNodeWithText("Second").performClick()

        clicks shouldBe 1
    }

    @Test
    fun `should shrink the content and the footer together given the footer is pressed`() {
        composeTestRule.setContent {
            TvManiacTheme {
                ScaleableCard(footer = { Text(text = "Footer") }) {
                    PlainContent(label = "Second")
                }
            }
        }
        val restingContentWidth = labelWidth()
        val restingFooterWidth = footerWidth()

        composeTestRule.onNodeWithText("Footer", useUnmergedTree = true).performTouchInput { down(center) }

        labelWidth() shouldBe (restingContentWidth * 0.96f plusOrMinus 0.5f)
        footerWidth() shouldBe (restingFooterWidth * 0.96f plusOrMinus 0.5f)

        composeTestRule.onNodeWithText("Footer", useUnmergedTree = true).performTouchInput { up() }

        labelWidth() shouldBe (restingContentWidth plusOrMinus 0.5f)
        footerWidth() shouldBe (restingFooterWidth plusOrMinus 0.5f)
    }

    @Test
    fun `should call the click handler given the footer is tapped`() {
        var clicks = 0
        composeTestRule.setContent {
            TvManiacTheme {
                ScaleableCard(onClick = { clicks++ }, footer = { Text(text = "Footer") }) {
                    PlainContent(label = "Second")
                }
            }
        }

        composeTestRule.onNodeWithText("Footer", useUnmergedTree = true).performClick()

        clicks shouldBe 1
    }

    @Composable
    private fun PlainContent(label: String) {
        Box(modifier = Modifier.size(width = 150.dp, height = 100.dp)) {
            Text(text = label, modifier = Modifier.fillMaxSize())
        }
    }

    private fun labelWidth(): Float = labelBounds().width

    private fun footerWidth(): Float = composeTestRule
        .onNodeWithText("Footer", useUnmergedTree = true)
        .fetchSemanticsNode()
        .boundsInRoot
        .width

    private fun labelLeft(): Float = labelBounds().left

    private fun labelBounds(): Rect = composeTestRule
        .onNodeWithText("Second", useUnmergedTree = true)
        .fetchSemanticsNode()
        .boundsInRoot
}
