package com.thomaskioko.tvmaniac.search.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.thomaskioko.tvmaniac.core.view.UiMessage
import com.thomaskioko.tvmaniac.search.presenter.CategoryChanged
import com.thomaskioko.tvmaniac.search.presenter.SearchShowAction
import com.thomaskioko.tvmaniac.search.presenter.SearchShowState
import com.thomaskioko.tvmaniac.search.presenter.model.SearchGenreCategory
import org.junit.Assert.assertEquals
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
internal class SearchFilterButtonTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `should change the category given the error of a category is on screen`() {
        val actions = mutableListOf<SearchShowAction>()
        showError(query = "", actions = actions)

        composeTestRule.onNodeWithContentDescription("Filter").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithText("Popular").performClick()

        assertEquals(listOf(CategoryChanged(SearchGenreCategory.Popular)), actions)
    }

    @Test
    fun `should hide the filter button given the error of a search is on screen`() {
        showError(query = "loki", actions = mutableListOf())

        composeTestRule.onNodeWithContentDescription("Filter").assertDoesNotExist()
    }

    private fun showError(query: String, actions: MutableList<SearchShowAction>) {
        composeTestRule.setContent {
            SearchScreen(
                state = SearchShowState(
                    query = query,
                    isRefreshing = false,
                    message = UiMessage(message = "No connection"),
                    selectedCategory = SearchGenreCategory.TopRated,
                    categoryTitle = "Category",
                    categories = previewCategories(),
                ),
                onAction = { actions += it },
            )
        }
        composeTestRule.waitForIdle()
    }
}
