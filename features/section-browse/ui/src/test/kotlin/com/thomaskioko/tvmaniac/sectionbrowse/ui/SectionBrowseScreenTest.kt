package com.thomaskioko.tvmaniac.sectionbrowse.ui

import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import com.thomaskioko.tvmaniac.sectionbrowse.presenter.RetrySection
import com.thomaskioko.tvmaniac.sectionbrowse.presenter.RowRetryClicked
import com.thomaskioko.tvmaniac.sectionbrowse.presenter.RowSeeAllClicked
import com.thomaskioko.tvmaniac.sectionbrowse.presenter.SectionBackClicked
import com.thomaskioko.tvmaniac.sectionbrowse.presenter.SectionBrowseAction
import com.thomaskioko.tvmaniac.sectionbrowse.presenter.SectionBrowseState
import com.thomaskioko.tvmaniac.sectionbrowse.presenter.SectionShowClicked
import com.thomaskioko.tvmaniac.sectionbrowse.presenter.VisibleRowsChanged
import com.thomaskioko.tvmaniac.testtags.sectionbrowse.SectionBrowseTestTags
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.shouldBe
import kotlinx.collections.immutable.toImmutableList
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w411dp-h914dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class SectionBrowseScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val actions = mutableListOf<SectionBrowseAction>()
    private val manyRows = sectionBrowseContentState.copy(
        rows = (listOf("all") + List(10) { "genre:$it" })
            .map { id -> sectionBrowseContentState.rows.first().copy(id = id, title = "Row $id") }
            .toImmutableList(),
    )

    @Test
    fun `should show the row and keep its chip selected given the chip of the last genre is tapped`() {
        showScreen(manyRows)

        tapChip("genre:9")

        row("genre:9").assertIsDisplayed()
        chip("genre:9").assertIsSelected().assertIsDisplayed()
    }

    @Test
    fun `should put the row directly below the chips given a chip is tapped`() {
        showScreen(manyRows)

        tapChip("genre:2")

        rowIsBelowChips("genre:2")
        chip("genre:2").assertIsSelected()
    }

    @Test
    fun `should put the row directly below the chips given animations are off`() {
        Settings.Global.putFloat(composeTestRule.activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        showScreen(manyRows)

        tapChip("genre:4")

        rowIsBelowChips("genre:4")
    }

    @Test
    fun `should select the chip of the top row and show it given the page scrolls`() {
        showScreen(manyRows)
        tapChip("genre:9")

        composeTestRule.onNodeWithTag(SectionBrowseTestTags.LIST_TEST_TAG).performTouchInput {
            swipeDown(startY = height * 0.4f, endY = height * 0.9f)
        }
        composeTestRule.waitForIdle()

        val chips = composeTestRule.onNodeWithTag(SectionBrowseTestTags.CHIPS_TEST_TAG).getUnclippedBoundsInRoot()
        val topRow = manyRows.rows.map { it.id }.first { id ->
            val node = composeTestRule.onAllNodes(hasTestTag(SectionBrowseTestTags.row(id))).fetchSemanticsNodes().singleOrNull()
            node != null && row(id).getUnclippedBoundsInRoot().bottom > chips.bottom
        }
        (topRow == "genre:9") shouldBe false
        chip(topRow).assertIsSelected().assertIsDisplayed()
    }

    @Test
    fun `should send the id of the row given Retry or See All is tapped`() {
        showScreen(sectionBrowseRowErrorState)

        composeTestRule.onNodeWithTag(SectionBrowseTestTags.LIST_TEST_TAG)
            .performScrollToNode(hasTestTag(SectionBrowseTestTags.row("genre:action")))
        composeTestRule.onNodeWithTag(SectionBrowseTestTags.rowRetry("genre:action")).performClick()
        composeTestRule.onNodeWithTag(SectionBrowseTestTags.seeAll("genre:action")).performClick()

        actions.filter { it is RowRetryClicked || it is RowSeeAllClicked } shouldBe
            listOf(RowRetryClicked("genre:action"), RowSeeAllClicked("genre:action"))
    }

    @Test
    fun `should load the page again given Retry of a failed page is tapped`() {
        showScreen(sectionBrowsePageErrorState)

        composeTestRule.onNodeWithTag(SectionBrowseTestTags.PAGE_RETRY_TEST_TAG).performClick()

        actions shouldContain RetrySection
    }

    @Test
    fun `should read a card as one button and open its show given a tap`() {
        showScreen(sectionBrowseContentState)

        composeTestRule.onNodeWithTag(SectionBrowseTestTags.showCard("all", 1L))
            .assertContentDescriptionEquals("Loki, Score 8.2")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .performClick()
        composeTestRule.onAllNodesWithText("Loki").assertCountEquals(0)

        actions shouldContain SectionShowClicked(1L)
    }

    @Test
    fun `should send the visible rows and go back given the page opens and Back is tapped`() {
        showScreen(manyRows)
        composeTestRule.onNodeWithTag(SectionBrowseTestTags.BACK_BUTTON_TEST_TAG).performClick()

        actions shouldBe listOf(VisibleRowsChanged(listOf("all", "genre:0")), SectionBackClicked)
    }

    private fun tapChip(id: String) {
        composeTestRule.onNodeWithTag(SectionBrowseTestTags.CHIPS_TEST_TAG)
            .performScrollToNode(hasTestTag(SectionBrowseTestTags.chip(id)))
        chip(id).performClick()
        composeTestRule.waitForIdle()
    }

    private fun rowIsBelowChips(id: String) {
        val chips = composeTestRule.onNodeWithTag(SectionBrowseTestTags.CHIPS_TEST_TAG).getUnclippedBoundsInRoot()
        val distance = row(id).getUnclippedBoundsInRoot().top - chips.bottom
        (distance.value in -1f..1f) shouldBe true
    }

    private fun chip(id: String) = composeTestRule.onNodeWithTag(SectionBrowseTestTags.chip(id))

    private fun row(id: String) = composeTestRule.onNodeWithTag(SectionBrowseTestTags.row(id))

    private fun showScreen(state: SectionBrowseState) {
        composeTestRule.setContent {
            SectionBrowseScreen(state = state, onAction = { actions += it })
        }
        composeTestRule.waitForIdle()
    }
}
