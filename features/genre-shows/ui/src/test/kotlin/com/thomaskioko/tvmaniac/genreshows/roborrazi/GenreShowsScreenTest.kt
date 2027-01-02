package com.thomaskioko.tvmaniac.genreshows.roborrazi

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertTopPositionInRootIsEqualTo
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import androidx.paging.PagingData
import com.thomaskioko.tvmaniac.compose.components.TvManiacBackground
import com.thomaskioko.tvmaniac.genreshows.presentation.GenreShow
import com.thomaskioko.tvmaniac.genreshows.presentation.GenreShowsBackClicked
import com.thomaskioko.tvmaniac.genreshows.presentation.GenreShowsState
import com.thomaskioko.tvmaniac.genreshows.ui.GenreShowsScreen
import com.thomaskioko.tvmaniac.genreshows.ui.genreShowsAppendErrorState
import com.thomaskioko.tvmaniac.genreshows.ui.genreShowsAppendLoadingState
import com.thomaskioko.tvmaniac.genreshows.ui.genreShowsEmptyState
import com.thomaskioko.tvmaniac.genreshows.ui.genreShowsLoadedState
import com.thomaskioko.tvmaniac.screenshottests.captureMultiDevice
import com.thomaskioko.tvmaniac.testtags.genreshows.GenreShowsTestTags
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.flowOf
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
class GenreShowsScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun genreShowsLoadedState() {
        composeTestRule.captureMultiDevice("GenreShowsLoadedState") {
            TvManiacBackground {
                GenreShowsScreen(
                    state = genreShowsLoadedState,
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun genreShowsAppendLoadingState() {
        composeTestRule.captureMultiDevice("GenreShowsAppendLoadingState") {
            TvManiacBackground {
                GenreShowsScreen(
                    state = genreShowsAppendLoadingState,
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun genreShowsRefreshingState() {
        composeTestRule.captureMultiDevice("GenreShowsRefreshingState") {
            TvManiacBackground {
                GenreShowsScreen(
                    state = genreShowsLoadedState.copy(isRefreshLoading = true),
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun genreShowsAppendErrorState() {
        composeTestRule.captureMultiDevice("GenreShowsAppendErrorState") {
            TvManiacBackground {
                GenreShowsScreen(
                    state = genreShowsAppendErrorState,
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun genreShowsEmptyState() {
        composeTestRule.captureMultiDevice("GenreShowsEmptyState") {
            TvManiacBackground {
                GenreShowsScreen(
                    state = genreShowsEmptyState,
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun genreShowsScrolledState() {
        composeTestRule.captureMultiDevice(
            name = "GenreShowsScrolledState",
            beforeCapture = {
                composeTestRule.onNodeWithTag(GenreShowsTestTags.GRID_TEST_TAG).performTouchInput { swipeUp() }
                composeTestRule.waitForIdle()
            },
        ) {
            TvManiacBackground {
                GenreShowsScreen(
                    state = longListState,
                    onAction = {},
                )
            }
        }

        composeTestRule.onNodeWithTag(GenreShowsTestTags.GRID_TEST_TAG).assertTopPositionInRootIsEqualTo(64.dp)
    }

    @Config(qualifiers = "w411dp-h914dp")
    @Test
    fun genreShowsShowsThreeColumnsOnAPhone() {
        composeTestRule.setContent {
            TvManiacBackground {
                GenreShowsScreen(
                    state = longListState,
                    onAction = {},
                )
            }
        }

        val tops = (1L..4L).map { showId ->
            composeTestRule.onNodeWithTag(GenreShowsTestTags.showCard(showId)).getBoundsInRoot().top
        }
        tops.take(3).distinct().size shouldBe 1
        (tops.last() > tops.first()) shouldBe true
    }

    @Test
    fun genreShowsBackButtonGoesBack() {
        val actions = mutableListOf<Any>()
        composeTestRule.setContent {
            TvManiacBackground {
                GenreShowsScreen(
                    state = longListState,
                    onAction = { actions.add(it) },
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("Back").performClick()

        actions shouldBe listOf(GenreShowsBackClicked)
    }

    private val longListState = GenreShowsState(
        title = "Drama",
        pagingDataFlow = flowOf(
            PagingData.from(
                (1L..30L).map {
                    GenreShow(tmdbId = it, showId = it, title = "Show $it", posterImageUrl = null, inLibrary = false, year = "2024")
                },
            ),
        ),
    )
}
