package com.thomaskioko.tvmaniac.changelog.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import com.thomaskioko.tvmaniac.changelog.presenter.ChangeLogKind
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.core.theme.api.Theme
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val MINIMUM_CONTRAST = 4.5f

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class ChangeLogLabelContrastTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `should give each label a readable text given any theme of the app`() {
        val ratios = mutableMapOf<String, Float>()
        composeTestRule.setContent {
            Theme.entries.forEach { theme ->
                TvManiacTheme(appTheme = theme) {
                    ChangeLogKind.entries.forEach { kind ->
                        val (container, content) = kind.labelColors()
                        ratios["$theme $kind"] = contrast(container, content)
                    }
                    val (container, content) = latestLabelColors()
                    ratios["$theme Latest"] = contrast(container, content)
                }
            }
        }
        composeTestRule.waitForIdle()

        ratios.size shouldBe Theme.entries.size * (ChangeLogKind.entries.size + 1)
        ratios.filterValues { it < MINIMUM_CONTRAST }.entries.shouldBeEmpty()
    }

    private fun contrast(first: Color, second: Color): Float {
        val (lighter, darker) = listOf(first.luminance(), second.luminance()).sortedDescending()
        return (lighter + 0.05f) / (darker + 0.05f)
    }
}
