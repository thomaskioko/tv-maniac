package com.thomaskioko.tvmaniac.compose.components

import androidx.activity.ComponentActivity
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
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

    private fun textLines() = composeTestRule
        .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text), useUnmergedTree = true)

    private companion object {
        const val ROW_TAG = "cast_row"
    }
}
