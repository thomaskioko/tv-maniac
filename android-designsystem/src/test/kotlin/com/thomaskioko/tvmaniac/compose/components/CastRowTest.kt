package com.thomaskioko.tvmaniac.compose.components

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import io.kotest.matchers.comparables.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import kotlinx.collections.immutable.persistentListOf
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
internal class CastRowTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `should join the details on the second line given the row has two`() {
        composeTestRule.setContent {
            TvManiacTheme {
                CastRow(profileUrl = null, name = "Tom Hiddleston", details = persistentListOf("Loki", "12 Episodes"))
            }
        }

        composeTestRule.onNodeWithText("Loki · 12 Episodes", useUnmergedTree = true).assertIsDisplayed()
        textLines().assertCountEquals(2)
    }

    @Test
    fun `should leave out the second line given the row has only empty details`() {
        composeTestRule.setContent {
            TvManiacTheme {
                CastRow(profileUrl = null, name = "Tom Hiddleston", details = persistentListOf(""))
            }
        }

        composeTestRule.onNodeWithText("Tom Hiddleston", useUnmergedTree = true).assertIsDisplayed()
        textLines().assertCountEquals(1)
    }

    @Test
    fun `should be fifty six high and offer no tap given the row is shown`() {
        composeTestRule.setContent {
            TvManiacTheme {
                CastRow(
                    profileUrl = null,
                    name = "Tom Hiddleston",
                    details = persistentListOf("Loki"),
                    modifier = Modifier.testTag(ROW_TAG),
                )
            }
        }

        composeTestRule.onNodeWithTag(ROW_TAG)
            .assertHeightIsEqualTo(56.dp)
            .assertHasNoClickAction()
    }

    @Test
    fun `should be one button that takes the tap given the row has an action`() {
        var taps = 0
        composeTestRule.setContent {
            TvManiacTheme {
                CastRow(
                    profileUrl = null,
                    name = "Tom Hiddleston",
                    details = persistentListOf("Loki"),
                    onClick = { taps++ },
                    modifier = Modifier.testTag(ROW_TAG),
                )
            }
        }

        composeTestRule.onNodeWithTag(ROW_TAG)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .assert(hasText("Tom Hiddleston") and hasText("Loki"))
            .performClick()

        taps shouldBe 1
    }

    @Test
    fun `should wrap a long name and long details given a large font scale`() {
        showShortAndLongRows(fontSizePercent = 200)

        rowHeight(LONG_DETAILS_TAG) shouldBeGreaterThan rowHeight(ROW_TAG)
        rowHeight(LONG_NAME_TAG) shouldBeGreaterThan rowHeight(ROW_TAG)
    }

    @Test
    fun `should keep a long name and long details on one line each given a normal font scale`() {
        showShortAndLongRows(fontSizePercent = 130)

        rowHeight(LONG_DETAILS_TAG) shouldBe rowHeight(ROW_TAG)
        rowHeight(LONG_NAME_TAG) shouldBe rowHeight(ROW_TAG)
    }

    private fun showShortAndLongRows(fontSizePercent: Int) {
        composeTestRule.setContent {
            TvManiacTheme(fontSizePercent = fontSizePercent) {
                Column {
                    CastRow(
                        profileUrl = null,
                        name = "Tom Hiddleston",
                        details = persistentListOf("Loki", "12 Episodes"),
                        modifier = Modifier.testTag(ROW_TAG),
                    )
                    CastRow(
                        profileUrl = null,
                        name = "Tom Hiddleston",
                        details = persistentListOf(LONG_TEXT, "12 Episodes"),
                        modifier = Modifier.testTag(LONG_DETAILS_TAG),
                    )
                    CastRow(
                        profileUrl = null,
                        name = LONG_TEXT,
                        details = persistentListOf("Loki", "12 Episodes"),
                        modifier = Modifier.testTag(LONG_NAME_TAG),
                    )
                }
            }
        }
    }

    private fun rowHeight(tag: String) = composeTestRule.onNodeWithTag(tag).getUnclippedBoundsInRoot().height

    private fun textLines() = composeTestRule
        .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text), useUnmergedTree = true)

    private companion object {
        const val ROW_TAG = "cast_row"
        const val LONG_DETAILS_TAG = "cast_row_long_details"
        const val LONG_NAME_TAG = "cast_row_long_name"
        const val LONG_TEXT = "Loki Laufeyson, God of Mischief and Variant of Asgard"
    }
}
