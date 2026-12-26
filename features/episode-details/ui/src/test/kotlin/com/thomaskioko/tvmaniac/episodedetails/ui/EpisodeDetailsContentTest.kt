package com.thomaskioko.tvmaniac.episodedetails.ui

import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.ComponentDialog
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertLeftPositionInRootIsEqualTo
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.core.view.UiMessage
import com.thomaskioko.tvmaniac.episodedetails.presenter.EpisodeDetailsAction
import com.thomaskioko.tvmaniac.episodedetails.presenter.EpisodeDetailsState
import com.thomaskioko.tvmaniac.episodedetails.presenter.EpisodePageModel
import com.thomaskioko.tvmaniac.episodedetails.presenter.RemoveWatchConfirmation
import com.thomaskioko.tvmaniac.testtags.episodedetails.EpisodeDetailsTestTags
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.floats.shouldBeGreaterThanOrEqual
import io.kotest.matchers.shouldBe
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode
import org.robolectric.shadows.ShadowDialog

private const val SCREEN = "w412dp-h2000dp-420dpi"

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = SCREEN)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class EpisodeDetailsContentTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val actions = mutableListOf<EpisodeDetailsAction>()
    private var state by mutableStateOf(EpisodeDetailsState())

    @Test
    fun `should select the next episode once given the image row is swiped`() {
        show(previewState)

        pager().performTouchInput { swipeLeft() }
        composeTestRule.waitForIdle()

        actions.shouldContainExactly(EpisodeDetailsAction.EpisodeSelected(3))
    }

    @Test
    fun `should select the previous episode once given the image row is swiped back`() {
        show(previewState)

        pager().performTouchInput { swipeRight() }
        composeTestRule.waitForIdle()

        actions.shouldContainExactly(EpisodeDetailsAction.EpisodeSelected(1))
    }

    @Test
    fun `should send one selection given the screen follows each swipe`() {
        show(previewState, followSelection = true)

        pager().performTouchInput { swipeLeft() }
        composeTestRule.waitForIdle()

        actions.shouldContainExactly(EpisodeDetailsAction.EpisodeSelected(3))
        assertCentered(3)
    }

    @Test
    fun `should select only the last page given two quick swipes`() {
        show(previewState.copy(selectedEpisodeId = 1), followSelection = true)

        composeTestRule.mainClock.autoAdvance = false
        pager().performTouchInput { swipeLeft(durationMillis = 100) }
        composeTestRule.mainClock.advanceTimeBy(32)
        pager().performTouchInput { swipeLeft(durationMillis = 100) }
        composeTestRule.mainClock.autoAdvance = true
        composeTestRule.waitForIdle()

        actions.shouldContainExactly(EpisodeDetailsAction.EpisodeSelected(3))
        assertCentered(3)
    }

    @Test
    fun `should show the selected page and send nothing given it is not the first`() {
        show(previewState.copy(selectedEpisodeId = 3))

        composeTestRule.waitForIdle()

        assertCentered(3)
        actions.shouldBeEmpty()
    }

    @Test
    fun `should move to the episode and send nothing given the selection changes outside`() {
        show(previewState)

        state = state.copy(selectedEpisodeId = 1)
        composeTestRule.waitForIdle()

        assertCentered(1)
        actions.shouldBeEmpty()
    }

    @Test
    fun `should follow the episode and send nothing given the season changes`() {
        show(previewState.copy(selectedEpisodeId = 3))

        state = state.copy(selectedEpisodeId = 101, episodes = pages(100, 101, 102))
        composeTestRule.waitForIdle()

        assertCentered(101)
        actions.shouldBeEmpty()
    }

    @Test
    fun `should show the episode and send nothing given the next season loads first`() {
        show(previewState.copy(selectedEpisodeId = 3))

        state = state.copy(selectedEpisodeId = 101, episodes = persistentListOf(), episode = null, isLoading = true)
        composeTestRule.waitForIdle()
        state = previewState.copy(selectedEpisodeId = 101, episodes = pages(100, 101))
        composeTestRule.waitForIdle()

        assertCentered(101)
        actions.shouldBeEmpty()
    }

    @Test
    fun `should stay on the episode and send nothing given an episode is added before it`() {
        show(previewState)

        state = state.copy(episodes = pages(9, 1, 2, 3))
        composeTestRule.waitForIdle()

        assertCentered(2)
        actions.shouldBeEmpty()
    }

    @Test
    fun `should show no image row and send nothing given there are no episodes`() {
        show(previewState.copy(episodes = persistentListOf()))

        composeTestRule.waitForIdle()

        pager().assertDoesNotExist()
        actions.shouldBeEmpty()
    }

    @Test
    fun `should offer the next and the previous episode to a screen reader`() {
        show(previewState)

        customActions().shouldContainExactly("Next episode", "Previous episode")
        runCustomAction("Next episode")
        runCustomAction("Previous episode")

        actions.shouldContainExactly(EpisodeDetailsAction.EpisodeSelected(3), EpisodeDetailsAction.EpisodeSelected(1))
    }

    @Test
    fun `should offer only the next episode given the first one is selected`() {
        show(previewState.copy(selectedEpisodeId = 1))

        customActions().shouldContainExactly("Next episode")
    }

    @Test
    fun `should offer only the previous episode given the last one is selected`() {
        show(previewState.copy(selectedEpisodeId = 3))

        customActions().shouldContainExactly("Previous episode")
    }

    @Test
    fun `should mark the section titles as headings`() {
        show(previewWatchedState)

        listOf("Watch history", "About this episode", "Cast", "Crew").forEach { title ->
            composeTestRule.onNodeWithText(title).assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        }
    }

    @Test
    fun `should give each control a touch target of 48dp`() {
        show(previewWatchedState.copy(adjacentSeason = previewLastEpisodeState.adjacentSeason, loadError = "Offline"))

        listOf(
            EpisodeDetailsTestTags.BACK_BUTTON_TEST_TAG,
            EpisodeDetailsTestTags.SHOW_TITLE_TEST_TAG,
            EpisodeDetailsTestTags.RETRY_BUTTON_TEST_TAG,
            EpisodeDetailsTestTags.CHECK_BUTTON_TEST_TAG,
            EpisodeDetailsTestTags.RATE_BUTTON_TEST_TAG,
            EpisodeDetailsTestTags.watchMenuButton("first"),
            EpisodeDetailsTestTags.WATCH_AGAIN_BUTTON_TEST_TAG,
            EpisodeDetailsTestTags.SEASON_LINK_TEST_TAG,
            EpisodeDetailsTestTags.ADJACENT_SEASON_TEST_TAG,
        ).forEach { tag ->
            val node = composeTestRule.onNodeWithTag(tag).fetchSemanticsNode()
            val minimum = with(node.layoutInfo.density) { 47.5.dp.toPx() }

            node.touchBoundsInRoot.height shouldBeGreaterThanOrEqual minimum
        }
    }

    @Test
    fun `should send back given the back button is tapped`() {
        show(previewState)

        tap(EpisodeDetailsTestTags.BACK_BUTTON_TEST_TAG)

        actions.shouldContainExactly(EpisodeDetailsAction.BackClicked)
    }

    @Test
    fun `should open the show given its name is tapped`() {
        show(previewState)

        tap(EpisodeDetailsTestTags.SHOW_TITLE_TEST_TAG)

        actions.shouldContainExactly(EpisodeDetailsAction.ShowClicked)
    }

    @Test
    fun `should toggle the watch given the check button is tapped`() {
        show(previewState)

        tap(EpisodeDetailsTestTags.CHECK_BUTTON_TEST_TAG)

        actions.shouldContainExactly(EpisodeDetailsAction.CheckClicked)
    }

    @Test
    fun `should ask for a date given the check button is held`() {
        show(previewState)

        composeTestRule.onNodeWithTag(EpisodeDetailsTestTags.CHECK_BUTTON_TEST_TAG).performTouchInput { longClick() }

        actions.shouldContainExactly(EpisodeDetailsAction.CheckHeld)
    }

    @Test
    fun `should disable the check button given the episode is saving`() {
        show(previewState.copy(episode = previewEpisode.copy(isUpdating = true)))

        composeTestRule.onNodeWithTag(EpisodeDetailsTestTags.CHECK_BUTTON_TEST_TAG).assertIsNotEnabled()
    }

    @Test
    fun `should open the rating given rate is tapped`() {
        show(previewState)

        tap(EpisodeDetailsTestTags.RATE_BUTTON_TEST_TAG)

        actions.shouldContainExactly(EpisodeDetailsAction.RatingClicked)
    }

    @Test
    fun `should show the rating of the viewer given the episode is rated`() {
        show(previewWatchedState)

        composeTestRule.onNodeWithText("Rate · 8").assertIsDisplayed()
    }

    @Test
    fun `should change the date given the menu item is tapped for a single watch`() {
        show(singleWatchState())

        tap(EpisodeDetailsTestTags.watchMenuButton("first"))
        tap(EpisodeDetailsTestTags.CHANGE_DATE_MENU_ITEM_TEST_TAG)

        actions.shouldContainExactly(EpisodeDetailsAction.ChangeDateClicked)
    }

    @Test
    fun `should remove the watch given remove from history is tapped`() {
        show(singleWatchState())

        tap(EpisodeDetailsTestTags.watchMenuButton("first"))
        tap(EpisodeDetailsTestTags.REMOVE_WATCH_MENU_ITEM_TEST_TAG)

        actions.shouldContainExactly(EpisodeDetailsAction.RemoveWatchClicked)
    }

    @Test
    fun `should not offer a date change given the episode has two watches`() {
        show(previewWatchedState)

        tap(EpisodeDetailsTestTags.watchMenuButton("first"))

        composeTestRule.onNodeWithTag(EpisodeDetailsTestTags.REMOVE_WATCH_MENU_ITEM_TEST_TAG).assertIsDisplayed()
        composeTestRule.onNodeWithTag(EpisodeDetailsTestTags.CHANGE_DATE_MENU_ITEM_TEST_TAG).assertDoesNotExist()
    }

    @Test
    fun `should add a watch given watch again is tapped`() {
        show(previewWatchedState)

        tap(EpisodeDetailsTestTags.WATCH_AGAIN_BUTTON_TEST_TAG)

        actions.shouldContainExactly(EpisodeDetailsAction.WatchAgainClicked)
    }

    @Test
    fun `should show no watch history given there is nothing in it`() {
        show(previewState)

        composeTestRule.onNodeWithText("Watch history").assertDoesNotExist()
        composeTestRule.onNodeWithTag(EpisodeDetailsTestTags.WATCH_AGAIN_BUTTON_TEST_TAG).assertDoesNotExist()
    }

    @Test
    fun `should confirm the removal given yes is tapped`() {
        show(previewWatchedState.copy(removeWatchConfirmation = confirmation))

        tap(EpisodeDetailsTestTags.REMOVE_WATCH_CONFIRM_BUTTON_TEST_TAG)

        actions.shouldContainExactly(EpisodeDetailsAction.RemoveWatchConfirmed)
    }

    @Test
    fun `should keep the watch given no is tapped`() {
        show(previewWatchedState.copy(removeWatchConfirmation = confirmation))

        tap(EpisodeDetailsTestTags.REMOVE_WATCH_DISMISS_BUTTON_TEST_TAG)

        actions.shouldContainExactly(EpisodeDetailsAction.RemoveWatchDismissed)
    }

    @Test
    fun `should keep the watch given the dialog is closed with back`() {
        show(previewWatchedState.copy(removeWatchConfirmation = confirmation))

        composeTestRule.runOnUiThread { (ShadowDialog.getLatestDialog() as ComponentDialog).onBackPressedDispatcher.onBackPressed() }
        composeTestRule.waitForIdle()

        actions.shouldContainExactly(EpisodeDetailsAction.RemoveWatchDismissed)
    }

    @Test
    fun `should open the person given a cast card is tapped`() {
        show(previewState)

        composeTestRule.onNodeWithText("Hailee Steinfeld").performClick()

        actions.shouldContainExactly(EpisodeDetailsAction.PersonClicked(10))
    }

    @Test
    fun `should list the names of each job on one line given one person has two jobs`() {
        show(previewState)

        composeTestRule.onNodeWithText("Director: Arnaud Delord, Pascal Charrue").assertIsDisplayed()
        composeTestRule.onNodeWithText("Writer: Amanda Overton, Pascal Charrue").assertIsDisplayed()
    }

    @Test
    fun `should open the season given the season link is tapped`() {
        show(previewState)

        tap(EpisodeDetailsTestTags.SEASON_LINK_TEST_TAG)

        actions.shouldContainExactly(EpisodeDetailsAction.SeasonClicked)
    }

    @Test
    fun `should go to the next season given its card is tapped`() {
        show(previewLastEpisodeState)

        tap(EpisodeDetailsTestTags.ADJACENT_SEASON_TEST_TAG)

        actions.shouldContainExactly(EpisodeDetailsAction.AdjacentSeasonClicked)
    }

    @Test
    fun `should load again given retry is tapped and nothing is saved`() {
        show(previewErrorState)

        composeTestRule.onNodeWithText("Retry").performClick()

        actions.shouldContainExactly(EpisodeDetailsAction.RetryClicked)
    }

    @Test
    fun `should keep the image row and offer a retry given a load fails over saved data`() {
        show(previewInlineErrorState)

        pager().assertIsDisplayed()
        composeTestRule.onNodeWithText("Watch It All Burn").assertIsDisplayed()
        tap(EpisodeDetailsTestTags.RETRY_BUTTON_TEST_TAG)

        actions.shouldContainExactly(EpisodeDetailsAction.RetryClicked)
    }

    @Test
    fun `should show the loading indicator given nothing is loaded yet`() {
        show(previewLoadingState)

        composeTestRule.onNodeWithTag(EpisodeDetailsTestTags.LOADING_TEST_TAG).assertIsDisplayed()
    }

    @Test
    fun `should report the message as shown given it times out`() {
        show(previewState.copy(message = UiMessage(message = "Couldn't mark it watched.", id = 7)))

        composeTestRule.mainClock.advanceTimeBy(11_000)

        actions.shouldContainExactly(EpisodeDetailsAction.MessageShown(7))
    }

    @Test
    fun `should remove the old text and keep its place given the next episode is loading`() {
        show(previewState)
        val top = seasonLinkTop()

        state = state.copy(selectedEpisodeId = 3, episode = null, cast = persistentListOf(), crew = persistentListOf())
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Watch It All Burn").assertDoesNotExist()
        pager().assertIsDisplayed()
        seasonLinkTop() shouldBe top
    }

    @Test
    fun `should fade the text given another episode is shown`() {
        show(previewState)

        changeEpisodeWithoutAdvancing()

        titles().assertCountEquals(2)
        composeTestRule.onNodeWithText("Next title").assertExists()
    }

    @Test
    fun `should change the text at once given reduced motion is on`() {
        Settings.Global.putFloat(composeTestRule.activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        show(previewState)

        changeEpisodeWithoutAdvancing()

        titles().assertCountEquals(1)
        composeTestRule.onNodeWithText("Next title").assertExists()
    }

    @Test
    fun `should not fade the text given only the save state changes`() {
        show(previewState)

        changeWithoutFinishingAnimations { it.copy(episode = previewEpisode.copy(isUpdating = true)) }

        composeTestRule.onNodeWithTag(EpisodeDetailsTestTags.CHECK_BUTTON_TEST_TAG).assertIsNotEnabled()
        titles().assertCountEquals(1)
    }

    @Test
    fun `should show the score with the separator of the device`() {
        show(previewState.copy(episode = previewEpisode.copy(rating = 8.4)))

        composeTestRule.onNodeWithText("8.4 (37780 votes)").assertIsDisplayed()
    }

    @Config(qualifiers = "de-$SCREEN")
    @Test
    fun `should show the score with a comma given a German device`() {
        show(previewState.copy(episode = previewEpisode.copy(rating = 8.4)))

        composeTestRule.onNodeWithText("8,4 (37780 votes)").assertIsDisplayed()
    }

    @Test
    fun `should show no score row given the episode has no score`() {
        show(previewNoCreditsState)

        composeTestRule.onNodeWithTag(EpisodeDetailsTestTags.SCORE_TEST_TAG).assertDoesNotExist()
    }

    @Test
    fun `should describe the check icon given the episode is watched`() {
        show(previewWatchedState)

        composeTestRule.onNodeWithContentDescription("Watched S02E02").assertIsDisplayed()
    }

    @Test
    fun `should show no check icon given the episode is not watched`() {
        show(previewState)

        composeTestRule.onNodeWithContentDescription("Watched S02E02").assertDoesNotExist()
    }

    private val confirmation = RemoveWatchConfirmation(
        title = "Remove watch?",
        message = "This removes every watch.",
        confirmLabel = "Yes",
        dismissLabel = "No",
    )

    private fun show(initial: EpisodeDetailsState, followSelection: Boolean = false) {
        state = initial
        composeTestRule.setContent {
            TvManiacTheme {
                EpisodeDetailsContent(
                    state = state,
                    onAction = { action ->
                        actions.add(action)
                        if (followSelection && action is EpisodeDetailsAction.EpisodeSelected) {
                            state = state.copy(selectedEpisodeId = action.id)
                        }
                    },
                )
            }
        }
    }

    private fun singleWatchState() = previewWatchedState.copy(
        watchHistory = persistentListOf(previewWatchedState.watchHistory.last().copy(canChangeDate = true)),
    )

    private fun pages(vararg ids: Long) = ids.map { EpisodePageModel(id = it, imageUrl = null) }.toImmutableList()

    private fun pager() = composeTestRule.onNodeWithTag(EpisodeDetailsTestTags.IMAGE_PAGER_TEST_TAG)

    private fun tap(tag: String) = composeTestRule.onNodeWithTag(tag).performClick()

    private fun assertCentered(episodeId: Long) {
        composeTestRule.onNodeWithTag(EpisodeDetailsTestTags.episodePage(episodeId), useUnmergedTree = true)
            .assertLeftPositionInRootIsEqualTo(32.dp)
    }

    private fun customActions(): List<String> = pager().fetchSemanticsNode().config
        .getOrNull(SemanticsActions.CustomActions)
        .orEmpty()
        .map { it.label }

    private fun runCustomAction(label: String) {
        val action = pager().fetchSemanticsNode().config[SemanticsActions.CustomActions].first { it.label == label }
        composeTestRule.runOnUiThread { action.action() }
    }

    private fun seasonLinkTop(): Float = composeTestRule.onNodeWithTag(EpisodeDetailsTestTags.SEASON_LINK_TEST_TAG)
        .fetchSemanticsNode()
        .positionInRoot
        .y

    private fun changeEpisodeWithoutAdvancing() {
        changeWithoutFinishingAnimations {
            it.copy(selectedEpisodeId = 3, episode = previewEpisode.copy(code = "S02E03", title = "Next title"))
        }
    }

    private fun changeWithoutFinishingAnimations(change: (EpisodeDetailsState) -> EpisodeDetailsState) {
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.runOnUiThread {
            state = change(state)
            Snapshot.sendApplyNotifications()
        }
        repeat(3) { composeTestRule.mainClock.advanceTimeByFrame() }
        composeTestRule.waitForIdle()
    }

    private fun titles() = composeTestRule.onAllNodesWithTag(EpisodeDetailsTestTags.TITLE_TEST_TAG)
}
