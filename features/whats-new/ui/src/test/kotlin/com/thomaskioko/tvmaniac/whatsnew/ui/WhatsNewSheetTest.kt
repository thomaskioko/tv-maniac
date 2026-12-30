package com.thomaskioko.tvmaniac.whatsnew.ui

import androidx.activity.ComponentActivity
import androidx.activity.ComponentDialog
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.testtags.whatsnew.WhatsNewTestTags
import com.thomaskioko.tvmaniac.whatsnew.presenter.WhatsNewAction
import com.thomaskioko.tvmaniac.whatsnew.presenter.WhatsNewState
import io.kotest.matchers.comparables.shouldBeGreaterThanOrEqualTo
import io.kotest.matchers.shouldBe
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode
import org.robolectric.shadows.ShadowDialog

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w411dp-h891dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class WhatsNewSheetTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val actions = mutableListOf<WhatsNewAction>()

    @Test
    fun `should read the title as a heading above the version`() {
        show(previewFourHighlightsState)

        composeTestRule.onNodeWithText("What's New").assert(isHeading())
        composeTestRule.onNodeWithText("Version 0.2.0").assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Heading))

        val title = composeTestRule.onNodeWithText("What's New").getUnclippedBoundsInRoot()
        val version = composeTestRule.onNodeWithText("Version 0.2.0").getUnclippedBoundsInRoot()
        version.top shouldBeGreaterThanOrEqualTo title.bottom
    }

    @Test
    fun `should read each highlight as one item with no label for its icon`() {
        show(previewFourHighlightsState)

        composeTestRule.onAllNodes(isHighlight()).assertCountEquals(4)
        previewFourHighlightsState.highlights.forEachIndexed { index, highlight ->
            val row = composeTestRule.onNodeWithTag(WhatsNewTestTags.highlight(index))
                .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.ContentDescription))
                .fetchSemanticsNode()
            row.config[SemanticsProperties.Text].map { it.text } shouldBe listOf(highlight.title, highlight.subtitle)
        }
    }

    @Test
    fun `should show the hint below the button given a hint`() {
        show(previewFourHighlightsHintState)

        val button = composeTestRule.onNodeWithTag(WhatsNewTestTags.CONTINUE_BUTTON_TEST_TAG).getUnclippedBoundsInRoot()
        val hint = composeTestRule.onNodeWithText("You can turn this off in Settings > Behavior.").getUnclippedBoundsInRoot()

        hint.top shouldBeGreaterThanOrEqualTo button.bottom
    }

    @Test
    fun `should give the hint no space given no hint`() {
        show(previewFourHighlightsState)

        val button = composeTestRule.onNodeWithTag(WhatsNewTestTags.CONTINUE_BUTTON_TEST_TAG).getUnclippedBoundsInRoot()
        val sheet = composeTestRule.onNodeWithTag(WhatsNewTestTags.SHEET_TEST_TAG).getUnclippedBoundsInRoot()

        sheet.bottom - button.bottom shouldBe TvManiacSpacing.medium
    }

    @Test
    @Config(sdk = [33], qualifiers = "w320dp-h568dp")
    fun `should keep the button on screen given the largest text on a small phone`() {
        show(previewFourHighlightsHintState, fontScale = 2f)

        composeTestRule.onNodeWithTag(WhatsNewTestTags.CONTINUE_BUTTON_TEST_TAG)
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        composeTestRule.onNodeWithTag(WhatsNewTestTags.highlight(3))
            .assertIsNotDisplayed()
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag(WhatsNewTestTags.CONTINUE_BUTTON_TEST_TAG).assertIsDisplayed()
    }

    @Test
    fun `should ask to close once given continue is tapped and the sheet leaves`() {
        showBottomSheet()

        composeTestRule.onNodeWithTag(WhatsNewTestTags.CONTINUE_BUTTON_TEST_TAG).performClick()

        assertClosedOnce()
    }

    @Test
    fun `should ask to close once given the sheet is swiped down`() {
        showBottomSheet()

        composeTestRule.onNodeWithTag(WhatsNewTestTags.SHEET_TEST_TAG).performTouchInput { swipeDown() }

        assertClosedOnce()
    }

    @Test
    fun `should ask to close once given a tap outside the sheet`() {
        showBottomSheet()

        composeTestRule.onAllNodes(isRoot()).onLast().performTouchInput { click(Offset(x = centerX, y = 1f)) }

        assertClosedOnce()
    }

    @Test
    fun `should ask to close once given the back button`() {
        showBottomSheet()

        composeTestRule.runOnUiThread { (ShadowDialog.getLatestDialog() as ComponentDialog).onBackPressedDispatcher.onBackPressed() }

        assertClosedOnce()
    }

    @Test
    @Config(sdk = [33], qualifiers = "w320dp-h568dp")
    fun `should keep the button in the open sheet given the largest system text on a small phone`() {
        RuntimeEnvironment.setFontScale(2f)
        showBottomSheet()

        composeTestRule.onNodeWithText("What's New").assertHeightIsAtLeast(40.dp)
        composeTestRule.onNodeWithTag(WhatsNewTestTags.highlight(3)).assertIsNotDisplayed()
        composeTestRule.onNodeWithTag(WhatsNewTestTags.CONTINUE_BUTTON_TEST_TAG)
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun `should use the font size of the app given the open sheet`() {
        showBottomSheet(fontSizePercent = 200)

        composeTestRule.onNodeWithText("What's New").assertHeightIsAtLeast(40.dp)
    }

    private fun assertClosedOnce() {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag(WhatsNewTestTags.SHEET_TEST_TAG).assertDoesNotExist()
        actions shouldBe listOf(WhatsNewAction.Dismissed)
    }

    private fun showBottomSheet(fontSizePercent: Int = 100) {
        composeTestRule.setContent {
            var isShown by remember { mutableStateOf(true) }
            TvManiacTheme(fontSizePercent = fontSizePercent) {
                if (isShown) {
                    WhatsNewBottomSheet(
                        state = previewFourHighlightsState,
                        onAction = {
                            actions.add(it)
                            isShown = false
                        },
                    )
                }
            }
        }
        composeTestRule.onNodeWithTag(WhatsNewTestTags.SHEET_TEST_TAG).assertIsDisplayed()
    }

    private fun isHighlight(): SemanticsMatcher = SemanticsMatcher("is a highlight") { node ->
        node.config.getOrElseNullable(SemanticsProperties.TestTag) { null }
            ?.startsWith(WhatsNewTestTags.HIGHLIGHT_TAG_PREFIX) == true
    }

    private fun show(state: WhatsNewState, fontScale: Float = 1f) {
        composeTestRule.setContent {
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density = density, fontScale = fontScale)) {
                TvManiacTheme {
                    WhatsNewSheet(state = state, onAction = actions::add)
                }
            }
        }
    }
}
