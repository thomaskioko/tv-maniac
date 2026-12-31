package com.thomaskioko.tvmaniac.showdetails.ui.section

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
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
internal class ShowMetadataTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `should end with the language given no rating`() {
        setContent(language = "en", rating = null)

        composeTestRule.onNodeWithText(" Returning   •  2022  •  en").assertIsDisplayed()
    }

    @Test
    fun `should end with the year given no language and no rating`() {
        setContent(language = null, rating = null)

        composeTestRule.onNodeWithText(" Returning   •  2022").assertIsDisplayed()
    }

    @Test
    fun `should keep the divider before the rating given a rating`() {
        setContent(language = "en", rating = 8.5)

        composeTestRule.onNodeWithText(" Returning   •  2022  •  en  •  ").assertIsDisplayed()
        composeTestRule.onNodeWithText("8.5").assertIsDisplayed()
    }

    @Test
    fun `should have no divider around an empty year given no language and no rating`() {
        setContent(language = null, rating = null, year = "")

        composeTestRule.onNodeWithText(" Returning ").assertIsDisplayed()
    }

    @Test
    fun `should have one divider before the language given an empty year`() {
        setContent(language = "en", rating = null, year = "")

        composeTestRule.onNodeWithText(" Returning   •  en").assertIsDisplayed()
    }

    @Test
    fun `should have no divider before the rating given no other details`() {
        setContent(language = null, rating = 8.5, year = "", status = null)

        composeTestRule.onNodeWithText("8.5").assertIsDisplayed()
        composeTestRule.onNodeWithText("•", substring = true).assertDoesNotExist()
    }

    private fun setContent(language: String?, rating: Double?, year: String = "2022", status: String? = "Returning") {
        composeTestRule.setContent {
            TvManiacTheme {
                ShowMetadata(
                    releaseYear = year,
                    status = status,
                    language = language,
                    communityRating = rating,
                    communityVotes = null,
                )
            }
        }
    }
}
