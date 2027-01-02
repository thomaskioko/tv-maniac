package com.thomaskioko.tvmaniac.compose.theme

import androidx.activity.ComponentActivity
import androidx.compose.material3.Typography
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.text.TextStyle
import io.kotest.matchers.shouldBe
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
internal class SizeTokensTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `should keep the size line height spacing and weight given each text style`() {
        lateinit var typography: Typography
        composeTestRule.setContent { typography = tvManiacTypography() }

        typography.displayLarge.values() shouldBe listOf(57f, 64f, -0.25f, 500)
        typography.displayMedium.values() shouldBe listOf(45f, 52f, 0f, 500)
        typography.displaySmall.values() shouldBe listOf(36f, 44f, 0f, 800)
        typography.headlineLarge.values() shouldBe listOf(32f, 40f, 0f, 700)
        typography.headlineMedium.values() shouldBe listOf(28f, 36f, 0f, 700)
        typography.headlineSmall.values() shouldBe listOf(24f, 32f, 0f, 700)
        typography.titleLarge.values() shouldBe listOf(22f, 28f, 0f, 700)
        typography.titleMedium.values() shouldBe listOf(16f, 24f, 0.15f, 700)
        typography.titleSmall.values() shouldBe listOf(14f, 20f, 0.1f, 800)
        typography.bodyLarge.values() shouldBe listOf(16f, 24f, 0.15f, 500)
        typography.bodyMedium.values() shouldBe listOf(14f, 20f, 0.25f, 500)
        typography.bodySmall.values() shouldBe listOf(12f, 16f, 0.4f, 500)
        typography.labelLarge.values() shouldBe listOf(14f, 20f, 0.1f, 600)
        typography.labelMedium.values() shouldBe listOf(12f, 16f, 0.5f, 600)
        typography.labelSmall.values() shouldBe listOf(11f, 16f, 0.5f, 600)
    }

    @Test
    fun `should keep the layout sizes given each window width and poster scale`() {
        val sizes = mutableMapOf<WindowWidthSizeClass, List<Number>>()
        composeTestRule.setContent {
            listOf(WindowWidthSizeClass.Compact, WindowWidthSizeClass.Medium, WindowWidthSizeClass.Expanded).forEach { width ->
                CompositionLocalProvider(
                    LocalWindowWidthSizeClass provides width,
                    LocalPosterWidthScale provides 0.5f,
                ) {
                    sizes[width] = layoutSizes()
                }
            }
        }

        sizes[WindowWidthSizeClass.Compact] shouldBe listOf(16f, 8f, 6, 112f, 56f, 240f, 112f, 104f)
        sizes[WindowWidthSizeClass.Medium] shouldBe listOf(24f, 12f, 10, 140f, 70f, 300f, 128f, 120f)
        sizes[WindowWidthSizeClass.Expanded] shouldBe listOf(32f, 16f, 14, 160f, 80f, 360f, 144f, 136f)
    }

    private fun TextStyle.values(): List<Number?> =
        listOf(fontSize.value, lineHeight.value, letterSpacing.value, fontWeight?.weight)

    @Composable
    private fun layoutSizes(): List<Number> = listOf(
        Layout.bodyMargin.value,
        Layout.gutter.value,
        Layout.posterColumns,
        Layout.posterWidthFixed.value,
        Layout.posterWidth.value,
        Layout.backdropCardWidth.value,
        Layout.castCardWidth.value,
        Layout.compactThumbnailWidth.value,
    )
}
