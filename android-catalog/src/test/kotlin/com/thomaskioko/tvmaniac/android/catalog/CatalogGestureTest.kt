package com.thomaskioko.tvmaniac.android.catalog

import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.thomaskioko.tvmaniac.compose.theme.TvManiacMotion
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w411dp-h1640dp-420dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
internal class CatalogGestureTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `should move each sample for its duration given a tap on its row`() {
        composeTestRule.setContent { TvManiacTheme { CatalogPage.Motion.content() } }
        composeTestRule.mainClock.autoAdvance = false

        mapOf(
            "fast" to TvManiacMotion.fastMillis,
            "medium" to TvManiacMotion.mediumMillis,
            "slow" to TvManiacMotion.slowMillis,
        ).forEach { (name, millis) ->
            val start = sampleLeft(name)
            composeTestRule.onNodeWithText(name).performClick()

            composeTestRule.mainClock.advanceTimeBy(millis / 2L)
            val halfway = sampleLeft(name)
            composeTestRule.mainClock.advanceTimeBy(millis / 2L + SETTLE_MILLIS)
            val end = sampleLeft(name)
            composeTestRule.mainClock.advanceTimeBy(SETTLE_MILLIS)

            assertTrue(name, start < halfway && halfway < end)
            assertEquals(name, end, sampleLeft(name))
        }
    }

    @Test
    fun `should show and hide the library mark given a tap and a long press`() {
        composeTestRule.setContent { TvManiacTheme { CatalogPage.PosterCard.content() } }
        assertFalse(hasLibraryMark())

        composeTestRule.onNode(hasLongClick).performTouchInput { longClick() }
        assertTrue(hasLibraryMark())

        composeTestRule.onNode(hasLongClick).performClick()
        assertFalse(hasLibraryMark())
    }

    private fun sampleLeft(name: String): Int {
        val pixels = composeTestRule.onNodeWithText(name).captureToImage().toPixelMap()
        return (0 until pixels.width).first { x ->
            val color = pixels[x, pixels.height / 2]
            color.blue > 0.7f && color.red < 0.4f
        }
    }

    private fun hasLibraryMark(): Boolean {
        composeTestRule.waitForIdle()
        val pixels = composeTestRule.onNode(hasLongClick).captureToImage().toPixelMap()
        return (0 until pixels.width).any { x ->
            (0 until pixels.height).any { y -> pixels[x, y].let { minOf(it.red, it.green, it.blue) > 0.9f } }
        }
    }

    private companion object {
        const val SETTLE_MILLIS = 64L
        val hasLongClick = SemanticsMatcher.keyIsDefined(SemanticsActions.OnLongClick)
    }
}
