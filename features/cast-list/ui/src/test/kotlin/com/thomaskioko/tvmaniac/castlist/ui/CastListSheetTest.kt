package com.thomaskioko.tvmaniac.castlist.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.thomaskioko.tvmaniac.castlist.presenter.CastListAction
import com.thomaskioko.tvmaniac.castlist.presenter.CastListState
import com.thomaskioko.tvmaniac.castlist.presenter.model.CastListCastModel
import com.thomaskioko.tvmaniac.castlist.presenter.model.CastListCrewModel
import com.thomaskioko.tvmaniac.castlist.presenter.model.CastListDepartmentModel
import com.thomaskioko.tvmaniac.castlist.presenter.model.CastListTab
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.testtags.castlist.CastListTestTags
import io.kotest.matchers.shouldBe
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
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
class CastListSheetTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val actions = mutableListOf<CastListAction>()

    private val longCast = (1L..LAST_ID).map {
        CastListCastModel(id = it, name = "Actor $it", profileUrl = null, characterName = "Role $it", episodeCount = null)
    }.toImmutableList()

    private val director = CastListCrewModel(id = 1L, name = "Kate Herron", profileUrl = null, job = "Director")

    private val state = MutableStateFlow(
        CastListState(
            showTitle = "Loki",
            isShowingTabs = true,
            cast = longCast,
            crew = persistentListOf(
                CastListDepartmentModel(title = "Directing", members = persistentListOf(director)),
                CastListDepartmentModel(
                    title = "Production",
                    members = persistentListOf(director.copy(job = "Executive Producer")),
                ),
            ),
            title = "Cast & crew",
            castLabel = "Cast",
            crewLabel = "Crew",
            closeLabel = "Dismiss",
            searchHint = "Actor or character",
            clearLabel = "Clear search",
        ),
    )

    @Test
    fun `should send the whole name as the query given it is typed letter by letter`() {
        show()

        "Herron".forEach {
            composeTestRule.onNodeWithTag(CastListTestTags.SEARCH_FIELD_TEST_TAG).performTextInput(it.toString())
        }

        composeTestRule.onNodeWithTag(CastListTestTags.SEARCH_FIELD_TEST_TAG).assertTextContains("Herron")
        state.value.query shouldBe "Herron"
    }

    @Test
    fun `should ask for every row given the clear button is tapped`() {
        state.update { it.copy(query = "Herron") }
        show()

        composeTestRule.onNodeWithContentDescription("Clear search").performClick()

        actions shouldBe listOf(CastListAction.QueryChanged(""))
    }

    @Test
    fun `should ask to close given the close button is tapped`() {
        show()

        composeTestRule.onNodeWithContentDescription("Dismiss").performClick()

        actions shouldBe listOf(CastListAction.Dismissed)
    }

    @Test
    fun `should ask for the crew tab given the crew chip is tapped`() {
        show()

        composeTestRule.onNodeWithTag(CastListTestTags.CAST_TAB_CHIP_TEST_TAG).assertIsSelected()
        composeTestRule.onNodeWithTag(CastListTestTags.CREW_TAB_CHIP_TEST_TAG).assertIsNotSelected().performClick()

        actions shouldBe listOf(CastListAction.TabSelected(CastListTab.Crew))
    }

    @Test
    fun `should show no chips given the show has one list`() {
        state.update { it.copy(isShowingTabs = false) }

        show()

        composeTestRule.onNodeWithText("Actor 1", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag(CastListTestTags.CAST_TAB_CHIP_TEST_TAG).assertDoesNotExist()
        composeTestRule.onNodeWithTag(CastListTestTags.CREW_TAB_CHIP_TEST_TAG).assertDoesNotExist()
    }

    @Test
    fun `should show a person in each department given they work in two`() {
        state.update { it.copy(selectedTab = CastListTab.Crew) }

        show()

        composeTestRule.onNodeWithText("Directing").assert(isHeading())
        composeTestRule.onNodeWithText("Production").assert(isHeading())
        composeTestRule.onAllNodesWithTag(CastListTestTags.row(1L)).assertCountEquals(2)
    }

    @Test
    fun `should ask for the person given a cast row is tapped`() {
        show()

        composeTestRule.onNodeWithTag(CastListTestTags.row(2L)).assert(hasClickAction()).performClick()

        actions shouldBe listOf(CastListAction.PersonClicked(2L))
    }

    @Test
    fun `should ask for the person given a crew row is tapped`() {
        state.update {
            it.copy(
                selectedTab = CastListTab.Crew,
                crew = persistentListOf(
                    CastListDepartmentModel(
                        title = "Directing",
                        members = persistentListOf(director, director.copy(id = 2L, name = "Dan DeLeeuw")),
                    ),
                ),
            )
        }
        show()

        composeTestRule.onNodeWithTag(CastListTestTags.row(2L)).performClick()

        actions shouldBe listOf(CastListAction.PersonClicked(2L))
    }

    @Test
    fun `should close the keyboard given a row is tapped while searching`() {
        show()
        composeTestRule.onNodeWithTag(CastListTestTags.SEARCH_FIELD_TEST_TAG).performTextInput("Actor")
        composeTestRule.onNodeWithTag(CastListTestTags.SEARCH_FIELD_TEST_TAG).assertIsFocused()

        composeTestRule.onNodeWithTag(CastListTestTags.row(1L)).performClick()

        composeTestRule.onNodeWithTag(CastListTestTags.SEARCH_FIELD_TEST_TAG).assertIsNotFocused()
    }

    @Test
    fun `should show the empty label given a search with no match`() {
        state.update { it.copy(query = "zzz", cast = persistentListOf(), emptyLabel = "No results found") }

        show()

        composeTestRule.onNodeWithText("No results found").assertIsDisplayed()
    }

    @Test
    fun `should start at the top again given the query changes`() {
        show()
        scrollToLastRow()

        state.update { it.copy(query = "Actor") }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag(CastListTestTags.row(1L)).assertIsDisplayed()
    }

    @Test
    fun `should start at the top again given the tab changes`() {
        val longCrew = (LAST_ID + 1..LAST_ID * 2).map { director.copy(id = it) }.toImmutableList()
        state.update { it.copy(crew = persistentListOf(CastListDepartmentModel(title = "Directing", members = longCrew))) }
        show()
        scrollToLastRow()

        state.update { it.copy(selectedTab = CastListTab.Crew) }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag(CastListTestTags.row(LAST_ID + 1)).assertIsDisplayed()

        composeTestRule.onNodeWithTag(CastListTestTags.LIST_TEST_TAG)
            .performScrollToNode(hasTestTag(CastListTestTags.row(LAST_ID * 2)))
        state.update { it.copy(selectedTab = CastListTab.Cast) }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag(CastListTestTags.row(1L)).assertIsDisplayed()
    }

    private fun scrollToLastRow() {
        composeTestRule.onNodeWithTag(CastListTestTags.LIST_TEST_TAG)
            .performScrollToNode(hasTestTag(CastListTestTags.row(LAST_ID)))
        composeTestRule.onNodeWithTag(CastListTestTags.row(1L)).assertDoesNotExist()
    }

    private fun show() {
        composeTestRule.setContent {
            val current by state.collectAsState()
            TvManiacTheme {
                CastListSheet(
                    state = current,
                    onAction = { action ->
                        actions.add(action)
                        if (action is CastListAction.QueryChanged) state.update { it.copy(query = action.text) }
                    },
                )
            }
        }
    }

    private companion object {
        private const val LAST_ID = 60L
    }
}
