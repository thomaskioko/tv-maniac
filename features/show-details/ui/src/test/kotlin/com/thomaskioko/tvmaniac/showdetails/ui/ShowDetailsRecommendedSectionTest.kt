package com.thomaskioko.tvmaniac.showdetails.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.presenter.showdetails.recommended.ShowDetailsRecommendedState
import com.thomaskioko.tvmaniac.showdetails.ui.section.ShowDetailsRecommendedSection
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
class ShowDetailsRecommendedSectionTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `should show the title given there are recommended shows`() {
        showSection(previewRecommendedState)

        composeTestRule.onNodeWithText(TITLE).assertIsDisplayed()
    }

    @Test
    fun `should hide the title given there are no recommended shows`() {
        showSection(ShowDetailsRecommendedState())

        composeTestRule.onNodeWithText(TITLE).assertDoesNotExist()
    }

    private fun showSection(state: ShowDetailsRecommendedState) {
        composeTestRule.setContent {
            TvManiacTheme {
                ShowDetailsRecommendedSection(state = state, onAction = {})
            }
        }
    }

    private companion object {
        private const val TITLE = "Recommendations"
    }
}
