package com.thomaskioko.tvmaniac.compose.components

import androidx.activity.ComponentActivity
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.text.TextRange
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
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

    private fun showField() {
        composeTestRule.setContent {
            TvManiacTheme {
                SearchTextContainer(
                    query = query,
                    hint = "Search",
                    scrollableState = remember { LazyListState() },
                    onQueryChanged = { query = it },
                    onClearQuery = { query = "" },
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
