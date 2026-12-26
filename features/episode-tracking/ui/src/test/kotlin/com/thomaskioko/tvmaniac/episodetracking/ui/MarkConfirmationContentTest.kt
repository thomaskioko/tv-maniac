package com.thomaskioko.tvmaniac.episodetracking.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsPropertiesAndroid
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.episodetracking.presenter.MarkConfirmationAction
import com.thomaskioko.tvmaniac.testtags.component.DesignComponentTestTags
import com.thomaskioko.tvmaniac.testtags.episodetracking.EpisodeActionsTestTags
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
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
class MarkConfirmationContentTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val actions = mutableListOf<MarkConfirmationAction>()
    private val state = mutableStateOf(countState)

    @Test
    fun `should show the title and the count given episodes are left to mark`() {
        showSheet()

        node(EpisodeActionsTestTags.CONFIRMATION_TITLE).assertTextEquals(countState.title)
        node(EpisodeActionsTestTags.CONFIRMATION_MESSAGE).assertTextEquals(countState.message)
        node(EpisodeActionsTestTags.CONFIRMATION_CONFIRM).assertTextEquals(countState.confirmLabel).assertIsEnabled()
        node(EpisodeActionsTestTags.CONFIRMATION_CANCEL).assertTextEquals(countState.cancelLabel)
        node(EpisodeActionsTestTags.CONFIRMATION_LOADING).assertDoesNotExist()
    }

    @Test
    fun `should report confirm and dismiss given the buttons are tapped`() {
        showSheet()

        node(EpisodeActionsTestTags.CONFIRMATION_CONFIRM).performClick()
        node(EpisodeActionsTestTags.CONFIRMATION_CANCEL).performClick()

        actions.shouldContainExactly(MarkConfirmationAction.Confirmed, MarkConfirmationAction.Dismissed)
    }

    @Test
    fun `should disable the confirm button given no episode is left to mark`() {
        state.value = zeroCountState
        showSheet()

        node(EpisodeActionsTestTags.CONFIRMATION_CONFIRM).assertIsNotEnabled().performClick()

        actions.shouldBeEmpty()
    }

    @Test
    fun `should show the loading indicator given the count is loading`() {
        state.value = loadingState
        showSheet()

        node(EpisodeActionsTestTags.CONFIRMATION_LOADING).assertIsDisplayed()
        node(EpisodeActionsTestTags.CONFIRMATION_CONFIRM).assertIsNotEnabled()
    }

    @Test
    fun `should show the error in the sheet given the mark failed`() {
        composeTestRule.mainClock.autoAdvance = false
        state.value = errorState
        showSheet()

        composeTestRule.mainClock.advanceTimeBy(1_000)

        node(DesignComponentTestTags.SNACKBAR_TEST_TAG)
            .assertIsDisplayed()
            .assert(hasAnyDescendant(hasText(errorState.error!!.message)))
        node(EpisodeActionsTestTags.CONFIRMATION_SHEET).assertIsDisplayed()
        actions.shouldBeEmpty()
    }

    @Test
    fun `should report the message id given the error closes`() {
        composeTestRule.mainClock.autoAdvance = false
        state.value = errorState
        showSheet()

        composeTestRule.mainClock.advanceTimeBy(10_500)

        actions.shouldContainExactly(MarkConfirmationAction.MessageShown(errorState.error!!.id))
    }

    @Test
    fun `should give the test tags to device tests as resource ids`() {
        showSheet()

        node(EpisodeActionsTestTags.CONFIRMATION_SHEET)
            .assert(SemanticsMatcher.expectValue(SemanticsPropertiesAndroid.TestTagsAsResourceId, true))
    }

    private fun node(tag: String) = composeTestRule.onNodeWithTag(tag)

    private fun showSheet() {
        composeTestRule.setContent {
            TvManiacTheme {
                MarkConfirmationContent(state = state.value, onAction = { actions.add(it) })
            }
        }
    }
}
