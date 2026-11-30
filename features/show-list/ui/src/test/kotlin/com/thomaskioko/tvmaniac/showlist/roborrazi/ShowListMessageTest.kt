package com.thomaskioko.tvmaniac.showlist.roborrazi

import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.core.view.UiMessage
import com.thomaskioko.tvmaniac.showlist.ui.ShowListContent
import com.thomaskioko.tvmaniac.showlist.ui.withMessage
import com.thomaskioko.tvmaniac.testtags.component.DesignComponentTestTags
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
class ShowListMessageTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val closedMessageIds = mutableListOf<Long>()
    private val state = mutableStateOf(withMessage)

    @Test
    fun `should show the message given a message in the state`() {
        composeTestRule.mainClock.autoAdvance = false
        showSheet()

        composeTestRule.mainClock.advanceTimeBy(1_000)

        composeTestRule.onNodeWithTag(DesignComponentTestTags.SNACKBAR_TEST_TAG)
            .assertIsDisplayed()
            .assert(hasAnyDescendant(hasText(withMessage.message!!.message)))
        closedMessageIds.shouldBeEmpty()
    }

    @Test
    fun `should report the message id given the message closes`() {
        composeTestRule.mainClock.autoAdvance = false
        showSheet()

        composeTestRule.mainClock.advanceTimeBy(10_500)

        closedMessageIds.shouldContainExactly(withMessage.message!!.id)
    }

    @Test
    fun `should show the next message given it has the same text as the closed message`() {
        composeTestRule.mainClock.autoAdvance = false
        showSheet()
        composeTestRule.mainClock.advanceTimeBy(10_500)
        val nextMessage = UiMessage(message = withMessage.message!!.message, id = 2L)

        state.value = withMessage.copy(message = nextMessage)
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(1_000)

        composeTestRule.onNodeWithTag(DesignComponentTestTags.SNACKBAR_TEST_TAG)
            .assertIsDisplayed()
            .assert(hasAnyDescendant(hasText(nextMessage.message)))

        composeTestRule.mainClock.advanceTimeBy(10_500)

        closedMessageIds.shouldContainExactly(withMessage.message!!.id, nextMessage.id)
    }

    private fun showSheet() {
        composeTestRule.setContent {
            TvManiacTheme {
                ShowListContent(
                    state = state.value,
                    onAction = {},
                    onMessageShown = { closedMessageIds.add(it) },
                )
            }
        }
    }
}
