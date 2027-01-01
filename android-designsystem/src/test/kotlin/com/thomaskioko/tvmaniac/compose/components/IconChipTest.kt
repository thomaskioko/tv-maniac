package com.thomaskioko.tvmaniac.compose.components

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.thomaskioko.tvmaniac.compose.theme.LocalTvManiacColorScheme
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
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
internal class IconChipTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `should move the selection given the other chip is tapped`() {
        var selected by mutableStateOf("Cast")
        composeTestRule.setContent {
            TvManiacTheme {
                Row {
                    IconChip(icon = Icons.Filled.People, text = "Cast", selected = selected == "Cast", onClick = { selected = "Cast" })
                    IconChip(icon = Icons.Filled.Videocam, text = "Crew", selected = selected == "Crew", onClick = { selected = "Crew" })
                }
            }
        }
        composeTestRule.onNodeWithText("Cast").assertIsSelected()

        composeTestRule.onNodeWithText("Crew").performClick()

        composeTestRule.onNodeWithText("Crew").assertIsSelected()
        composeTestRule.onNodeWithText("Cast").assertIsNotSelected()
    }

    @Test
    fun `should use the pill colors only on the selected chip given a tinted page`() {
        var surfaceVariant = Color.Unspecified
        composeTestRule.setContent {
            TvManiacTheme {
                surfaceVariant = MaterialTheme.colorScheme.surfaceVariant
                CompositionLocalProvider(
                    LocalTvManiacColorScheme provides TvManiacTheme.colorScheme.copy(pill = Color.Red, onPill = Color.Green),
                ) {
                    Row(modifier = Modifier.background(Color.White)) {
                        IconChip(icon = Icons.Filled.People, text = "Cast", selected = true, onClick = {})
                        IconChip(icon = Icons.Filled.Videocam, text = "Crew", selected = false, onClick = {})
                    }
                }
            }
        }

        pixelAt("Cast", x = EDGE).green shouldBeGreaterThan 0.8f
        pixelAt("Cast", x = FILL) shouldBe Color.Red
        val faint = surfaceVariant.copy(alpha = 0.5f).compositeOver(Color.White)
        pixelAt("Crew", x = FILL).red shouldBe (faint.red plusOrMinus 0.01f)
        pixelAt("Crew", x = FILL).green shouldBe (faint.green plusOrMinus 0.01f)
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
