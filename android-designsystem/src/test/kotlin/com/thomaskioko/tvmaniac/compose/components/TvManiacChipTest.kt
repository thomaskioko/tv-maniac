package com.thomaskioko.tvmaniac.compose.components

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.thomaskioko.tvmaniac.compose.theme.LocalTvManiacColorScheme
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
internal class TvManiacChipTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private var themeSecondary = Color.Unspecified

    @Test
    fun `should say if it is selected given a chip with a click action`() {
        composeTestRule.setContent {
            TvManiacTheme {
                TvManiacChip(text = "Season 1", selected = true, onClick = {})
                TvManiacChip(text = "Season 2", selected = false, onClick = {})
            }
        }

        composeTestRule.onNodeWithText("Season 1").assertIsSelected().assertHasClickAction()
        composeTestRule.onNodeWithText("Season 2").assertIsNotSelected().assertHasClickAction()
    }

    @Test
    fun `should not announce a chip as something that acts given no click action`() {
        composeTestRule.setContent {
            TvManiacTheme {
                TvManiacChip(text = "Drama", selected = false, onClick = null)
            }
        }

        composeTestRule.onNodeWithText("Drama")
            .assertHasNoClickAction()
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Role))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Selected))
    }

    @Test
    fun `should fill a chip with the pill color given a tinted page`() {
        showTintedChips()

        pixelAt("Season 1", x = FILL) shouldBe Color.Red
        pixelAt("Season 2", x = FILL) shouldBe Color.Red
        pixelAt("Drama", x = FILL) shouldBe Color.Red
    }

    @Test
    fun `should outline only the selected chip given a tinted page`() {
        showTintedChips()

        pixelAt("Season 1", x = EDGE) shouldBe Color.Green
        pixelAt("Season 2", x = EDGE) shouldBe Color.Red
        pixelAt("Drama", x = EDGE) shouldBe Color.Red
    }

    @Test
    fun `should fill a chip with the accent color given a page with no tint`() {
        composeTestRule.setContent {
            TvManiacTheme {
                themeSecondary = MaterialTheme.colorScheme.secondary
                Box(modifier = Modifier.background(Color.White)) {
                    TvManiacChip(text = "Drama", selected = false, onClick = null)
                }
            }
        }

        val faint = themeSecondary.copy(alpha = 0.08f).compositeOver(Color.White)
        pixelAt("Drama", x = EDGE).red shouldBe (faint.red plusOrMinus 0.01f)
    }

    private fun showTintedChips() {
        composeTestRule.setContent {
            TvManiacTheme {
                CompositionLocalProvider(
                    LocalTvManiacColorScheme provides TvManiacTheme.colorScheme.copy(pill = Color.Red, onPill = Color.Green),
                ) {
                    Column {
                        TvManiacChip(text = "Season 1", selected = true, onClick = {})
                        TvManiacChip(text = "Season 2", selected = false, onClick = {})
                        TvManiacChip(text = "Drama", selected = false, onClick = null)
                    }
                }
            }
        }
    }

    private fun pixelAt(text: String, x: Int): Color {
        val bitmap = composeTestRule.onNodeWithText(text).captureToImage().asAndroidBitmap()
        return Color(bitmap.getPixel(x, bitmap.height / 2))
    }

    private companion object {
        private const val EDGE = 0
        private const val FILL = 3
    }
}
