package com.thomaskioko.tvmaniac.changelog.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.assertTouchWidthIsEqualTo
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.changelog.presenter.ChangeLogAction
import com.thomaskioko.tvmaniac.changelog.presenter.ChangeLogState
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.testtags.changelog.ChangeLogTestTags
import io.kotest.matchers.comparables.shouldBeGreaterThanOrEqualTo
import io.kotest.matchers.comparables.shouldBeLessThanOrEqualTo
import io.kotest.matchers.shouldBe
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w411dp-h2000dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class ChangeLogScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val actions = mutableListOf<ChangeLogAction>()

    @Test
    fun `should read each version as a heading with its date given three versions`() {
        show(previewThreeVersionsState)

        composeTestRule.onAllNodes(isHeading()).assertCountEquals(3)
        texts(ChangeLogTestTags.release(0)) shouldBe listOf("0.3.0", "Latest", "December 30, 2026")
        texts(ChangeLogTestTags.release(1)) shouldBe listOf("0.2.0", "November 12, 2026")
        texts(ChangeLogTestTags.release(2)) shouldBe listOf("0.1.2", "October 3, 2026")
        (0..2).forEach { composeTestRule.onNodeWithTag(ChangeLogTestTags.release(it)).assert(isHeading()) }
    }

    @Test
    fun `should read each change as one item with its label first given three versions`() {
        show(previewThreeVersionsState)

        composeTestRule.onAllNodes(isChange()).assertCountEquals(6)
        previewThreeVersionsState.releases.forEachIndexed { releaseIndex, release ->
            release.changes.forEachIndexed { index, change ->
                texts(ChangeLogTestTags.change(releaseIndex, index)) shouldBe listOf(change.kindLabel, change.title, change.subtitle)
            }
        }
    }

    @Test
    fun `should give the line and the dots no label given three versions`() {
        show(previewThreeVersionsState)

        val inList = hasAnyAncestor(hasTestTag(ChangeLogTestTags.LIST_TEST_TAG))
        composeTestRule.onAllNodes(inList.and(SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription)))
            .assertCountEquals(0)
        composeTestRule.onAllNodes(inList).assertCountEquals(9)
    }

    @Test
    fun `should show the title and request to go back given the back button is tapped`() {
        show(previewOneVersionState)

        composeTestRule.onNodeWithText("Change log").assertIsDisplayed()
        composeTestRule.onNodeWithTag(ChangeLogTestTags.BACK_BUTTON_TEST_TAG)
            .assert(hasContentDescription("Back"))
            .assertTouchWidthIsEqualTo(48.dp)
            .assertTouchHeightIsEqualTo(48.dp)
            .performClick()

        actions shouldBe listOf(ChangeLogAction.BackClicked)
    }

    @Test
    @Config(sdk = [33], qualifiers = "w320dp-h568dp")
    fun `should wrap every text given German and the largest text on a small phone`() {
        show(previewGermanState, fontScale = 2f)

        assertNoClippedText("Änderungsprotokoll")
        val title = composeTestRule.onNodeWithText("Änderungsprotokoll").getUnclippedBoundsInRoot()
        val list = composeTestRule.onNodeWithTag(ChangeLogTestTags.LIST_TEST_TAG).getUnclippedBoundsInRoot()
        list.top shouldBeGreaterThanOrEqualTo title.bottom
        previewGermanState.releases.forEachIndexed { releaseIndex, release ->
            val releaseTag = ChangeLogTestTags.release(releaseIndex)
            scrollTo(releaseTag)
            assertNoClippedText(release.version, releaseTag)
            assertNoClippedText(release.date, releaseTag)
            release.latestLabel?.let { assertNoClippedText(it, releaseTag) }
            release.changes.forEachIndexed { index, change ->
                val changeTag = ChangeLogTestTags.change(releaseIndex, index)
                scrollTo(changeTag)
                assertNoClippedText(change.kindLabel, changeTag)
                assertNoClippedText(change.title, changeTag)
                assertNoClippedText(change.subtitle, changeTag)
            }
        }
    }

    @Test
    @Config(sdk = [33], qualifiers = "w800dp-h1280dp")
    fun `should keep the content narrow and centered given a wide window`() {
        show(previewOneVersionState)

        val list = composeTestRule.onNodeWithTag(ChangeLogTestTags.LIST_TEST_TAG).getUnclippedBoundsInRoot()
        list.right - list.left shouldBe 500.dp
        list.left shouldBe 800.dp - list.right
        val change = composeTestRule.onNodeWithTag(ChangeLogTestTags.change(0, 0)).getUnclippedBoundsInRoot()
        list.right - change.right shouldBe TvManiacSpacing.medium
    }

    private fun assertNoClippedText(text: String, containerTag: String? = null) {
        val layouts = mutableListOf<TextLayoutResult>()
        val inContainer = containerTag?.let { hasAnyAncestor(hasTestTag(it)) } ?: SemanticsMatcher("is anywhere") { true }
        composeTestRule.onNode(hasText(text).and(inContainer), useUnmergedTree = true)
            .fetchSemanticsNode()
            .config[SemanticsActions.GetTextLayoutResult]
            .action
            ?.invoke(layouts) shouldBe true
        val layout = layouts.single()
        val widestLine = (0 until layout.lineCount).maxOf { layout.getLineRight(it) }
        widestLine shouldBeLessThanOrEqualTo layout.size.width.toFloat()
        layout.didOverflowHeight shouldBe false
        layout.isLineEllipsized(layout.lineCount - 1) shouldBe false
    }

    private fun scrollTo(tag: String) {
        composeTestRule.onNodeWithTag(ChangeLogTestTags.LIST_TEST_TAG).performScrollToNode(hasTestTag(tag))
    }

    private fun texts(tag: String): List<String>? = composeTestRule.onNodeWithTag(tag)
        .fetchSemanticsNode()
        .config
        .getOrNull(SemanticsProperties.Text)
        ?.map { it.text }

    private fun isChange(): SemanticsMatcher = SemanticsMatcher("is a change") { node ->
        node.config.getOrNull(SemanticsProperties.TestTag)?.startsWith(ChangeLogTestTags.CHANGE_TAG_PREFIX) == true
    }

    private fun show(state: ChangeLogState, fontScale: Float = 1f) {
        composeTestRule.setContent {
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density = density, fontScale = fontScale)) {
                TvManiacTheme {
                    ChangeLogScreen(state = state, onAction = actions::add)
                }
            }
        }
    }
}
