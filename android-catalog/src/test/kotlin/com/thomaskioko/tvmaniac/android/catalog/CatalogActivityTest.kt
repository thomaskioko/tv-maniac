package com.thomaskioko.tvmaniac.android.catalog

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
internal class CatalogActivityTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<CatalogActivity>()

    @Test
    fun `should open each page and return to the list given a tap on its row`() {
        CatalogPage.entries.forEach { page ->
            composeTestRule.onNodeWithText(page.title).performScrollTo().performClick()
            composeTestRule.onNodeWithText("Catalog").assertDoesNotExist()

            composeTestRule.onNodeWithContentDescription("Back").performClick()
            composeTestRule.onNodeWithText("Catalog").assertIsDisplayed()
        }
    }

    @Test
    fun `should show the accent color of each theme given a tap in the theme menu`() {
        composeTestRule.onNodeWithText(CatalogPage.Colors.title).performClick()

        mapOf(
            "Light" to "#0A4BFF",
            "Dark" to "#FDC704",
            "Terminal" to "#20C020",
            "Autumn" to "#D2691E",
            "Aqua" to "#3FD2E6",
            "Amber" to "#FF9500",
            "Snow" to "#FFFFFF",
            "Crimson" to "#FF6B8A",
        ).forEach { (theme, accent) ->
            composeTestRule.onNode(hasText("Theme") and hasClickAction()).performClick()
            composeTestRule.onNodeWithText(theme).performClick()
            composeTestRule.onAllNodesWithText(accent).onFirst().assertExists()
        }
    }
}
