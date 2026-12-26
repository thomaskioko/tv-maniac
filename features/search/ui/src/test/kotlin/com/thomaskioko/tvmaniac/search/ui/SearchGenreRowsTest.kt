package com.thomaskioko.tvmaniac.search.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToIndex
import com.thomaskioko.tvmaniac.search.presenter.SearchShowState
import com.thomaskioko.tvmaniac.search.presenter.model.GenreRowModel
import com.thomaskioko.tvmaniac.search.presenter.model.SearchGenreCategory
import com.thomaskioko.tvmaniac.search.presenter.model.ShowItem
import com.thomaskioko.tvmaniac.testtags.search.SearchTestTags
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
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
internal class SearchGenreRowsTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private var state by mutableStateOf(browsing(SearchGenreCategory.Popular, 4L, 5L, 6L, 7L, 8L, 9L))

    @Test
    fun `should start the row at the first card given the new category has the first show further back`() {
        showScreen()

        state = state.copy(selectedCategory = SearchGenreCategory.Trending)
        composeTestRule.waitForIdle()
        state = browsing(SearchGenreCategory.Trending, 1L, 2L, 3L, 4L, 5L, 6L)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Show 1").assertIsDisplayed()
    }

    @Test
    fun `should start the row at the first card given the user scrolled it in the old category`() {
        showScreen()
        composeTestRule.onNode(row()).performScrollToIndex(4)

        state = state.copy(selectedCategory = SearchGenreCategory.Trending)
        composeTestRule.waitForIdle()
        state = browsing(SearchGenreCategory.Trending, 1L, 2L, 3L, 8L, 9L, 10L)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Show 1").assertIsDisplayed()
    }

    private fun row() = hasScrollToIndexAction() and hasAnyDescendant(hasText("Show 4")) and
        hasTestTag(SearchTestTags.GENRE_ROWS_LIST_TEST_TAG).not()

    private fun showScreen() {
        composeTestRule.setContent { SearchScreen(state = state, onAction = {}) }
        composeTestRule.waitForIdle()
    }

    private fun browsing(category: SearchGenreCategory, vararg showIds: Long) = SearchShowState(
        isRefreshing = false,
        selectedCategory = category,
        genreRows = persistentListOf(
            GenreRowModel(slug = "comedy", name = "Comedy", subtitle = "Laughs", shows = shows(*showIds)),
        ),
    )

    private fun shows(vararg showIds: Long): ImmutableList<ShowItem> = showIds.map { showId ->
        ShowItem(showId = showId, tmdbId = showId, title = "Show $showId", posterImageUrl = null, inLibrary = false)
    }.toImmutableList()
}
