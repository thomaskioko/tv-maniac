package com.thomaskioko.tvmaniac.compose.components

import android.view.inputmethod.EditorInfo
import androidx.activity.ComponentActivity
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.text.TextRange
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import io.kotest.matchers.shouldBe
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
internal class SearchTextFieldTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private var query by mutableStateOf("Harris")

    @Test
    fun `should keep the cursor in place given letters are typed at the start`() {
        showField()

        composeTestRule.onNodeWithTag(FIELD_TAG).performTextInputSelection(TextRange(0))
        "Jo".forEach { letter ->
            composeTestRule.onNodeWithTag(FIELD_TAG).performTextInput(letter.toString())
            composeTestRule.waitForIdle()
        }

        composeTestRule.onNodeWithTag(FIELD_TAG).assertTextContains("JoHarris")
    }

    @Test
    fun `should show the new query given it changes outside the field`() {
        showField()

        composeTestRule.runOnIdle { query = "Loki" }

        composeTestRule.onNodeWithTag(FIELD_TAG).assertTextContains("Loki")
    }

    @Test
    fun `should keep the newer text given an older query comes back late`() {
        query = ""
        showField(onQueryChanged = {})
        type("a")
        type("b")

        reply("a")
        type("c")

        composeTestRule.onNodeWithTag(FIELD_TAG).assertTextContains("abc")
    }

    @Test
    fun `should keep the cursor in the middle given an older query comes back late`() {
        showField(onQueryChanged = {})
        composeTestRule.onNodeWithTag(FIELD_TAG).performTextInputSelection(TextRange(0))
        type("J")
        type("o")

        reply("JHarris")
        type("n")

        composeTestRule.onNodeWithTag(FIELD_TAG).assertTextContains("JonHarris")
    }

    @Test
    fun `should keep the new text given the reply to a clear comes back late`() {
        query = ""
        showField(onQueryChanged = {}, onClearQuery = {})
        type("a")
        composeTestRule.onNodeWithContentDescription("Clear Text").performClick()
        type("b")

        reply("a")
        reply("")

        composeTestRule.onNodeWithTag(FIELD_TAG).assertTextContains("b")
    }

    @Test
    fun `should show the outside query given it arrives after typing`() {
        query = ""
        showField(onQueryChanged = {})
        type("a")
        type("b")
        reply("a")
        reply("ab")

        reply("Loki")
        type("!")

        composeTestRule.onNodeWithTag(FIELD_TAG).assertTextContains("Loki!")
    }

    @Test
    fun `should show each outside query given an older one was never sent back`() {
        query = ""
        showField(onQueryChanged = {})
        type("a")
        type("b")

        reply("Loki")
        reply("a")

        composeTestRule.onNodeWithTag(FIELD_TAG).assertTextContains("a")
    }

    @Test
    fun `should clear the text on the first tap given the keyboard is still composing the word`() {
        query = ""
        showField()
        composeTestRule.onNodeWithTag(FIELD_TAG).performClick()
        composeTestRule.onNodeWithTag(FIELD_TAG).assertIsFocused()
        composeWithKeyboard("Loki")

        composeTestRule.onNodeWithContentDescription("Clear Text").performClick()

        composeTestRule.runOnIdle { query shouldBe "" }
        composeTestRule.onNodeWithTag(FIELD_TAG).assertTextContains("")
    }

    private fun composeWithKeyboard(text: String) {
        composeTestRule.runOnIdle {
            val field = checkNotNull(composeTestRule.activity.window.decorView.findFocus())
            checkNotNull(field.onCreateInputConnection(EditorInfo())).setComposingText(text, 1)
        }
        composeTestRule.onNodeWithTag(FIELD_TAG).assertTextContains(text)
    }

    private fun type(text: String) {
        composeTestRule.onNodeWithTag(FIELD_TAG).performTextInput(text)
        composeTestRule.waitForIdle()
    }

    private fun reply(text: String) {
        composeTestRule.runOnIdle { query = text }
        composeTestRule.waitForIdle()
    }

    private fun showField(
        onQueryChanged: (String) -> Unit = { query = it },
        onClearQuery: () -> Unit = { query = "" },
    ) {
        composeTestRule.setContent {
            TvManiacTheme {
                SearchTextContainer(
                    query = query,
                    hint = "Search",
                    scrollableState = remember { LazyListState() },
                    onQueryChanged = onQueryChanged,
                    onClearQuery = onClearQuery,
                    textFieldModifier = Modifier.testTag(FIELD_TAG),
                    content = {},
                )
            }
        }
    }

    private companion object {
        const val FIELD_TAG = "search_field"
    }
}
