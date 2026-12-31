package com.thomaskioko.tvmaniac.changelog.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.theme.LightTvManiacColorScheme
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.core.theme.api.Theme
import com.thomaskioko.tvmaniac.testtags.changelog.ChangeLogTestTags
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode

private val RailCenterFromEdge = 24.dp
private val DotRingRadius = 6.dp
private val BelowTheLastDot = 40.dp

private val Background = LightTvManiacColorScheme.material.background.toArgb()
private val Accent = LightTvManiacColorScheme.accent.toArgb()

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w411dp-h1200dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class ChangeLogTimelineTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `should join the versions with a line that ends at the last dot given three versions`() {
        show()

        val rail = rail()
        val (first, second, last) = dotCenters()
        rail.colorAt((first + second) / 2) shouldNotBe Background
        rail.colorAt((second + last) / 2) shouldNotBe Background
        rail.colorAt(last + px(BelowTheLastDot)) shouldBe Background
    }

    @Test
    fun `should fill the dot of the latest version only given three versions`() {
        show()

        val rail = rail()
        val (first, second, last) = dotCenters()
        rail.colorAt(first) shouldBe Accent
        listOf(second, last).forEach { older ->
            rail.colorAt(older, offset = DotRingRadius) shouldNotBe Background
            rail.colorAt(older) shouldBe Background
        }
    }

    @Test
    fun `should draw the line and the dots at the right given a right to left layout`() {
        show(LayoutDirection.Rtl)

        val rail = rail(LayoutDirection.Rtl)
        val (first, second, last) = dotCenters()
        rail.colorAt(first) shouldBe Accent
        rail.colorAt((first + second) / 2) shouldNotBe Background
        rail.colorAt((second + last) / 2) shouldNotBe Background
        rail.colorAt(last, offset = DotRingRadius) shouldNotBe Background
    }

    private fun dotCenters(): List<Float> {
        val listTop = bounds(ChangeLogTestTags.LIST_TEST_TAG).top
        return previewThreeVersionsState.releases.map { release ->
            composeTestRule.onNodeWithText(release.version, useUnmergedTree = true)
                .fetchSemanticsNode()
                .boundsInRoot
                .center
                .y - listTop
        }
    }

    private fun rail(direction: LayoutDirection = LayoutDirection.Ltr): Rail {
        val pixels = composeTestRule.onNodeWithTag(ChangeLogTestTags.LIST_TEST_TAG).captureToImage().toPixelMap()
        val fromEdge = px(RailCenterFromEdge)
        val x = if (direction == LayoutDirection.Rtl) pixels.width - fromEdge else fromEdge
        return Rail(pixels, x)
    }

    private fun Rail.colorAt(y: Float, offset: Dp = 0.dp): Int {
        val color: Color = pixels[(x + px(offset)).toInt(), y.toInt()]
        return color.toArgb()
    }

    private fun bounds(tag: String): Rect = composeTestRule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

    private fun px(value: Dp): Float = with(composeTestRule.density) { value.toPx() }

    private fun show(direction: LayoutDirection = LayoutDirection.Ltr) {
        composeTestRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                TvManiacTheme(appTheme = Theme.LIGHT_THEME) {
                    ChangeLogScreen(state = previewThreeVersionsState, onAction = {})
                }
            }
        }
    }

    private class Rail(val pixels: PixelMap, val x: Float)
}
