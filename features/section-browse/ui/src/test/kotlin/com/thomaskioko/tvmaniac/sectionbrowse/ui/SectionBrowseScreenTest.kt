package com.thomaskioko.tvmaniac.sectionbrowse.ui

import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onChildren
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import com.thomaskioko.tvmaniac.core.view.UiMessage
import com.thomaskioko.tvmaniac.sectionbrowse.presenter.RefreshSection
import com.thomaskioko.tvmaniac.sectionbrowse.presenter.RetrySection
import com.thomaskioko.tvmaniac.sectionbrowse.presenter.RowRetryClicked
import com.thomaskioko.tvmaniac.sectionbrowse.presenter.RowSeeAllClicked
import com.thomaskioko.tvmaniac.sectionbrowse.presenter.SectionBackClicked
import com.thomaskioko.tvmaniac.sectionbrowse.presenter.SectionBrowseAction
import com.thomaskioko.tvmaniac.sectionbrowse.presenter.SectionBrowseState
import com.thomaskioko.tvmaniac.sectionbrowse.presenter.SectionMessageShown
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
    fun `should move to the row at once given animations are off`() {
        Settings.Global.putFloat(composeTestRule.activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        showScreen(manyRows)
        scrollToChip("genre:4")
        composeTestRule.mainClock.autoAdvance = false

        chip("genre:4").performClick()
        repeat(FRAMES) { composeTestRule.mainClock.advanceTimeByFrame() }

        rowIsBelowChips("genre:4")
    }

    @Test
    fun `should keep the chips below the top bar and take a touch given the page is scrolled`() {
        showScreen(manyRows)
        tapChip("genre:2")

        chips().getUnclippedBoundsInRoot().top.value shouldBe TOP_BAR_HEIGHT
        chip("genre:1").performTouchInput { click() }
        composeTestRule.waitForIdle()

        chip("genre:1").assertIsSelected()
        rowIsBelowChips("genre:1")
    }

    @Test
    fun `should keep the last tapped chip selected given a second tap during the scroll`() {
        showScreen(manyRows)
        scrollToChip("genre:9")
        composeTestRule.mainClock.autoAdvance = false

        chip("genre:8").performSemanticsAction(SemanticsActions.OnClick)
        repeat(FRAMES) { composeTestRule.mainClock.advanceTimeByFrame() }
        chip("genre:9").performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.mainClock.autoAdvance = true
        composeTestRule.waitForIdle()

        row("genre:9").assertIsDisplayed()
        chip("genre:9").assertIsSelected()
    }

    @Test
    fun `should stop at the tapped row given a row above it is removed during the scroll`() {
        val state = mutableStateOf(manyRows)
        showScreen(state)
        scrollToChip("genre:5")
        composeTestRule.mainClock.autoAdvance = false

        chip("genre:5").performClick()
        repeat(FRAMES) { composeTestRule.mainClock.advanceTimeByFrame() }
        state.value = manyRows.without("genre:1")
        composeTestRule.mainClock.autoAdvance = true
        composeTestRule.waitForIdle()

        chip("genre:5").assertIsSelected()
        rowIsBelowChips("genre:5")
    }

    @Test
    fun `should stop the scroll given the tapped row is removed during it`() {
        val state = mutableStateOf(manyRows)
        showScreen(state)
        scrollToChip("genre:8")
        composeTestRule.mainClock.autoAdvance = false

        chip("genre:8").performClick()
        repeat(FRAMES) { composeTestRule.mainClock.advanceTimeByFrame() }
        state.value = manyRows.without("genre:8")
        composeTestRule.mainClock.autoAdvance = true
        composeTestRule.waitForIdle()

        row("genre:9").assertDoesNotExist()
        row("genre:7").assertDoesNotExist()
    }

    @Test
    fun `should select the chip of the top row given the tapped row is removed`() {
        val state = mutableStateOf(manyRows)
        showScreen(state)
        tapChip("genre:4")

        state.value = manyRows.without("genre:4")
        composeTestRule.waitForIdle()

        chip(topRow()).assertIsSelected()
        chip("all").assertDoesNotExist()
    }

    @Test
    fun `should leave out the row behind the chips given a chip is tapped`() {
        showScreen(manyRows)
        tapChip("genre:4")

        actions.filterIsInstance<VisibleRowsChanged>().last().ids.first() shouldBe "genre:4"
    }

    @Test
    fun `should refresh the page given a pull down`() {
        showScreen(manyRows)
        composeTestRule.onNodeWithTag(SectionBrowseTestTags.LIST_TEST_TAG).performTouchInput { swipeDown(startY = height * 0.3f) }
        composeTestRule.waitForIdle()

        actions shouldContain RefreshSection
    }

    @Test
    fun `should send the id of the message given its time ends`() {
        val message = UiMessage(message = "Couldn't refresh shows.")
        showScreen(manyRows.copy(message = message))
        composeTestRule.mainClock.advanceTimeBy(MESSAGE_MILLIS)
        composeTestRule.waitForIdle()

        actions shouldContain SectionMessageShown(message.id)
    }

    @Test
    fun `should select the chip of the top row and show it given the page scrolls`() {
        showScreen(manyRows)
        tapChip("genre:9")

        composeTestRule.onNodeWithTag(SectionBrowseTestTags.LIST_TEST_TAG).performTouchInput {
            swipeDown(startY = height * 0.4f, endY = height * 0.9f)
        }
        composeTestRule.waitForIdle()

        val topRow = topRow()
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

        val cards = mapOf(1L to "Loki, Score 8.2", 2L to "Star Wars: Maul - Shadow Lord, Score 7.5, In your library")
        cards.forEach { (showId, text) ->
            val card = composeTestRule.onNodeWithTag(SectionBrowseTestTags.showCard("all", showId))
            card.assertContentDescriptionEquals(text)
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
                .performClick()
            card.onChildren().assertCountEquals(0)
        }

        actions.filterIsInstance<SectionShowClicked>() shouldBe listOf(SectionShowClicked(1L), SectionShowClicked(2L))
    }

    @Test
    fun `should send the visible rows and go back given the page opens and Back is tapped`() {
        showScreen(manyRows)
        composeTestRule.onNodeWithTag(SectionBrowseTestTags.BACK_BUTTON_TEST_TAG).performClick()

        actions shouldBe listOf(VisibleRowsChanged(listOf("all", "genre:0")), SectionBackClicked)
    }

    private fun SectionBrowseState.without(id: String) = copy(rows = rows.filterNot { it.id == id }.toImmutableList())

    private fun topRow(): String {
        val chipsBottom = chips().getUnclippedBoundsInRoot().bottom
        return manyRows.rows.map { it.id }.first { id ->
            val isComposed = composeTestRule.onAllNodes(hasTestTag(SectionBrowseTestTags.row(id))).fetchSemanticsNodes().isNotEmpty()
            isComposed && row(id).getUnclippedBoundsInRoot().bottom > chipsBottom
        }
    }

    private fun scrollToChip(id: String) {
        chips().performScrollToNode(hasTestTag(SectionBrowseTestTags.chip(id)))
    }

    private fun tapChip(id: String) {
        scrollToChip(id)
        chip(id).performClick()
        composeTestRule.waitForIdle()
    }

    private fun rowIsBelowChips(id: String) {
        val distance = row(id).getUnclippedBoundsInRoot().top - chips().getUnclippedBoundsInRoot().bottom
        (distance.value in -1f..1f) shouldBe true
    }

    private fun chips() = composeTestRule.onNodeWithTag(SectionBrowseTestTags.CHIPS_TEST_TAG)

    private fun chip(id: String) = composeTestRule.onNodeWithTag(SectionBrowseTestTags.chip(id))

    private fun row(id: String) = composeTestRule.onNodeWithTag(SectionBrowseTestTags.row(id))

    private fun showScreen(state: SectionBrowseState) = showScreen(mutableStateOf(state))

    private fun showScreen(state: State<SectionBrowseState>) {
        composeTestRule.setContent {
            SectionBrowseScreen(state = state.value, onAction = { actions += it })
        }
        composeTestRule.waitForIdle()
    }

    private companion object {
        private const val FRAMES = 4
        private const val TOP_BAR_HEIGHT = 64f
        private const val MESSAGE_MILLIS = 12_000L
    }
}
