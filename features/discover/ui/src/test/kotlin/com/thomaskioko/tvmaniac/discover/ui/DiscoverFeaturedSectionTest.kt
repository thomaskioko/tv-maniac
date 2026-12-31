package com.thomaskioko.tvmaniac.discover.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.compose.util.LocalAutoAdvanceEnabled
import com.thomaskioko.tvmaniac.discover.presenter.featured.DiscoverFeaturedState
import com.thomaskioko.tvmaniac.discover.ui.section.DiscoverFeaturedSection
import com.thomaskioko.tvmaniac.testtags.discover.DiscoverTestTags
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
class DiscoverFeaturedSectionTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private var state by mutableStateOf(featured(count = 5))

    @Test
    fun `should show the new shows given the list grows while the banner moves`() {
        showBanner()

        changeWhileTheBannerMoves(featured(count = 8))

        assertShowsPage(index = 7)
    }

    @Test
    fun `should show the last show given the list shrinks while the banner moves`() {
        showBanner()
        pager().performScrollToIndex(4)

        changeWhileTheBannerMoves(featured(count = 2))

        assertShowsPage(index = 1)
    }

    private fun showBanner() {
        composeTestRule.setContent {
            TvManiacTheme {
                CompositionLocalProvider(LocalAutoAdvanceEnabled provides false) {
                    DiscoverFeaturedSection(
                        state = state,
                        onAction = {},
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
    }

    private fun changeWhileTheBannerMoves(newState: DiscoverFeaturedState) {
        composeTestRule.mainClock.autoAdvance = false
        pager().performTouchInput {
            down(center)
            moveBy(Offset(-viewConfiguration.touchSlop * 2, 0f))
        }

        composeTestRule.runOnUiThread { state = newState }
        pager().performTouchInput { moveBy(Offset(-20f, 0f)) }

        composeTestRule.mainClock.autoAdvance = true
        pager().performTouchInput { up() }
        composeTestRule.waitForIdle()
    }

    private fun assertShowsPage(index: Int) {
        pager().performScrollToIndex(index)
        composeTestRule.onNodeWithTag(DiscoverTestTags.featuredShowItem(state.featuredShows[index].showId)).assertIsDisplayed()
    }

    private fun pager() = composeTestRule.onNodeWithTag(DiscoverTestTags.FEATURED_PAGER_TEST_TAG)

    private fun featured(count: Int): DiscoverFeaturedState {
        val show = discoverFeaturedContentSuccess.featuredShows.first()
        return discoverFeaturedContentSuccess.copy(featuredShows = List(count) { show.copy(showId = it + 1L) }.toImmutableList())
    }
}
