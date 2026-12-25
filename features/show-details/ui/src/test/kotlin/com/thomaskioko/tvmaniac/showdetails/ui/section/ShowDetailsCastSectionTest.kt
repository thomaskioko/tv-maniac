package com.thomaskioko.tvmaniac.showdetails.ui.section

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.presenter.showdetails.cast.ShowDetailsCastAction
import com.thomaskioko.tvmaniac.presenter.showdetails.cast.ShowDetailsCastListStyleToggled
import com.thomaskioko.tvmaniac.presenter.showdetails.cast.ShowDetailsCastPersonClicked
import com.thomaskioko.tvmaniac.presenter.showdetails.cast.ShowDetailsCastSeeAllClicked
import com.thomaskioko.tvmaniac.presenter.showdetails.cast.ShowDetailsCastState
import com.thomaskioko.tvmaniac.presenter.showdetails.cast.ShowDetailsCastTabSelected
import com.thomaskioko.tvmaniac.presenter.showdetails.model.CastModel
import com.thomaskioko.tvmaniac.presenter.showdetails.model.CastTab
import com.thomaskioko.tvmaniac.presenter.showdetails.model.CrewDepartmentModel
import com.thomaskioko.tvmaniac.presenter.showdetails.model.CrewMemberModel
import com.thomaskioko.tvmaniac.testtags.showdetails.ShowDetailsTestTags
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
class ShowDetailsCastSectionTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val actions = mutableListOf<ShowDetailsCastAction>()

    private val cast = persistentListOf(
        CastModel(id = 1L, name = "Tom Hiddleston", characterName = "Loki", episodeCount = "12 Episodes"),
        CastModel(id = 3L, name = "Owen Wilson", characterName = "Mobius", episodeCount = "6 Episodes"),
    )

    private val crew = persistentListOf(
        CrewDepartmentModel(
            title = "Directing",
            members = persistentListOf(
                CrewMemberModel(id = 2L, name = "Kate Herron", profileUrl = null, job = "Director"),
                CrewMemberModel(id = 4L, name = "Dan DeLeeuw", profileUrl = null, job = "Second Unit Director"),
            ),
        ),
    )

    private val state = ShowDetailsCastState(
        castsList = cast,
        crew = crew,
        title = "Cast & crew",
        castLabel = "Cast",
        crewLabel = "Crew",
        listStyleLabel = "Toggle list style",
        seeAllLabel = "See all",
    )

    @Test
    fun `should ask for the crew tab given the crew chip is tapped`() {
        show(state)

        composeTestRule.onNodeWithTag(ShowDetailsTestTags.CAST_TAB_CHIP_TEST_TAG).assertIsSelected()
        composeTestRule.onNodeWithTag(ShowDetailsTestTags.CREW_TAB_CHIP_TEST_TAG).assertIsNotSelected().performClick()

        actions shouldBe listOf(ShowDetailsCastTabSelected(CastTab.CREW))
    }

    @Test
    fun `should ask for the cast tab given the cast chip is tapped on the crew`() {
        show(state.copy(selectedTab = CastTab.CREW))

        composeTestRule.onNodeWithTag(ShowDetailsTestTags.CAST_TAB_CHIP_TEST_TAG).performClick()

        actions shouldBe listOf(ShowDetailsCastTabSelected(CastTab.CAST))
    }

    @Test
    fun `should ask for the other list style given the list button is tapped`() {
        show(state)

        composeTestRule.onNodeWithTag(ShowDetailsTestTags.CAST_LIST_STYLE_BUTTON_TEST_TAG)
            .assertContentDescriptionEquals("Toggle list style")
            .performClick()

        actions shouldBe listOf(ShowDetailsCastListStyleToggled)
    }

    @Test
    fun `should ask for the full list given see all is tapped on the cast`() {
        show(state)

        composeTestRule.onNodeWithTag(ShowDetailsTestTags.CAST_SEE_ALL_BUTTON_TEST_TAG)
            .assertTextEquals("See all")
            .assertHasClickAction()
            .assertTouchHeightIsEqualTo(48.dp)
            .performClick()

        actions shouldBe listOf(ShowDetailsCastSeeAllClicked)
    }

    @Test
    fun `should ask for the full list given see all is tapped on the crew`() {
        show(state.copy(selectedTab = CastTab.CREW))

        composeTestRule.onNodeWithTag(ShowDetailsTestTags.CAST_SEE_ALL_BUTTON_TEST_TAG).performClick()

        actions shouldBe listOf(ShowDetailsCastSeeAllClicked)
    }

    @Test
    fun `should show the crew under its department given the crew tab is selected`() {
        show(state.copy(selectedTab = CastTab.CREW))

        composeTestRule.onNodeWithText("Directing").assertIsDisplayed()
        composeTestRule.onNodeWithText("Kate Herron").assertIsDisplayed()
        composeTestRule.onNodeWithText("Director").assertIsDisplayed()
        composeTestRule.onNodeWithText("Tom Hiddleston").assertDoesNotExist()
    }

    @Test
    fun `should mark the title and the departments as headings given the crew tab is selected`() {
        show(state.copy(selectedTab = CastTab.CREW))

        composeTestRule.onNodeWithText("Cast & crew").assert(isHeading())
        composeTestRule.onNodeWithText("Directing").assert(isHeading())
    }

    @Test
    fun `should read the name and the job as one item given a crew member`() {
        show(state.copy(selectedTab = CastTab.CREW))

        composeTestRule.onNode(hasText("Kate Herron") and hasText("Director")).assertIsDisplayed()
    }

    @Test
    fun `should offer no list button given the crew tab is selected`() {
        show(state.copy(selectedTab = CastTab.CREW))

        composeTestRule.onNodeWithText("Cast & crew").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Toggle list style").assertDoesNotExist()
    }

    @Test
    fun `should join the character and the episode count given the cast is a list`() {
        show(state.copy(isListStyle = true))

        composeTestRule.onNodeWithText("Loki · 12 Episodes").assertIsDisplayed()
    }

    @Test
    fun `should show no chips given the show has no crew`() {
        show(state.copy(crew = persistentListOf(), selectedTab = CastTab.CREW))

        composeTestRule.onNodeWithText("Tom Hiddleston", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag(ShowDetailsTestTags.CAST_TAB_CHIP_TEST_TAG).assertDoesNotExist()
        composeTestRule.onNodeWithTag(ShowDetailsTestTags.CREW_TAB_CHIP_TEST_TAG).assertDoesNotExist()
    }

    @Test
    fun `should show the crew without chips given the show has no cast`() {
        show(state.copy(castsList = persistentListOf()))

        composeTestRule.onNodeWithText("Kate Herron").assertIsDisplayed()
        composeTestRule.onNodeWithTag(ShowDetailsTestTags.CAST_TAB_CHIP_TEST_TAG).assertDoesNotExist()
        composeTestRule.onNodeWithTag(ShowDetailsTestTags.CAST_LIST_STYLE_BUTTON_TEST_TAG).assertDoesNotExist()
    }

    @Test
    fun `should show nothing given the show has no cast and no crew`() {
        show(state.copy(castsList = persistentListOf(), crew = persistentListOf()))

        composeTestRule.onNodeWithText("Cast & crew").assertDoesNotExist()
        composeTestRule.onNodeWithTag(ShowDetailsTestTags.CAST_LIST_TEST_TAG).assertDoesNotExist()
    }

    @Test
    fun `should ask for the person given a cast card is tapped`() {
        show(state)

        composeTestRule.onNodeWithText("Owen Wilson").performClick()

        actions shouldBe listOf(ShowDetailsCastPersonClicked(3L))
    }

    @Test
    fun `should ask for the person given a cast row is tapped`() {
        show(state.copy(isListStyle = true))

        composeTestRule.onNodeWithText("Owen Wilson").performClick()

        actions shouldBe listOf(ShowDetailsCastPersonClicked(3L))
    }

    @Test
    fun `should ask for the person given a crew row is tapped`() {
        show(state.copy(selectedTab = CastTab.CREW))

        composeTestRule.onNodeWithText("Dan DeLeeuw").performClick()

        actions shouldBe listOf(ShowDetailsCastPersonClicked(4L))
    }

    private fun show(state: ShowDetailsCastState) {
        composeTestRule.setContent {
            TvManiacTheme {
                Column {
                    ShowDetailsCastSection(state = state, onAction = actions::add)
                }
            }
        }
    }
}
