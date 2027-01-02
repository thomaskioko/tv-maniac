package com.thomaskioko.tvmaniac.moreshows.roborrazi

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertTopPositionInRootIsEqualTo
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import com.thomaskioko.tvmaniac.compose.components.TvManiacBackground
import com.thomaskioko.tvmaniac.moreshows.presentation.MoreBackClicked
import com.thomaskioko.tvmaniac.moreshows.presentation.MoreShowsActions
import com.thomaskioko.tvmaniac.moreshows.presentation.MoreShowsState
import com.thomaskioko.tvmaniac.moreshows.presentation.RetryLoadMore
import com.thomaskioko.tvmaniac.moreshows.presentation.TvShow
import com.thomaskioko.tvmaniac.moreshows.ui.MoreShowsScreen
import com.thomaskioko.tvmaniac.moreshows.ui.monthShows
import com.thomaskioko.tvmaniac.moreshows.ui.showList
import com.thomaskioko.tvmaniac.screenshottests.captureMultiDevice
import com.thomaskioko.tvmaniac.testtags.moreshows.MoreShowsTestTags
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
class MoreShowsScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun moreShowsRefreshingState() {
        composeTestRule.captureMultiDevice("MoreShowsRefreshingState") {
            TvManiacBackground {
                MoreShowsScreen(
                    state = MoreShowsState(
                        categoryTitle = "Upcoming",
                        pagingDataFlow = flowOf(PagingData.from(showList)),
                        isRefreshLoading = true,
                    ),
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun moreShowsLoadedState() {
        composeTestRule.captureMultiDevice("MoreShowsLoadedState") {
            TvManiacBackground {
                MoreShowsScreen(
                    state = MoreShowsState(
                        categoryTitle = "Upcoming",
                        pagingDataFlow = flowOf(PagingData.from(showList)),
                    ),
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun moreShowsTrackedShowState() {
        composeTestRule.captureMultiDevice("MoreShowsTrackedShowState") {
            TvManiacBackground {
                MoreShowsScreen(
                    state = MoreShowsState(
                        categoryTitle = "Upcoming",
                        pagingDataFlow = flowOf(
                            PagingData.from(
                                listOf(
                                    TvShow(showId = 1, title = "Loki", inLibrary = true, year = "2021"),
                                    TvShow(showId = 2, title = "Arcane"),
                                ),
                            ),
                        ),
                    ),
                    onAction = {},
                )
            }
        }

        composeTestRule.onNodeWithTag(MoreShowsTestTags.showCard(1)).assertContentDescriptionEquals("Loki, 2021, In your library")
        composeTestRule.onNodeWithTag(MoreShowsTestTags.showCard(2)).assertContentDescriptionEquals("Arcane")
    }

    @Test
    fun upcomingMonthLoadedState() {
        composeTestRule.captureMultiDevice("UpcomingMonthLoadedState") {
            TvManiacBackground {
                MoreShowsScreen(
                    state = MoreShowsState(
                        categoryTitle = "January 2027",
                        pagingDataFlow = flowOf(PagingData.from(monthShows)),
                    ),
                    onAction = {},
                )
            }
        }

        composeTestRule.onNodeWithTag(MoreShowsTestTags.showCard(1))
            .assertContentDescriptionEquals("Lanterns, Starts Jan 15, In your library")
    }

    @Test
    fun upcomingMonthNextPageErrorState() {
        val actions = mutableListOf<MoreShowsActions>()
        val loaded = LoadState.NotLoading(endOfPaginationReached = false)
        composeTestRule.captureMultiDevice("UpcomingMonthNextPageErrorState") {
            TvManiacBackground {
                MoreShowsScreen(
                    state = MoreShowsState(
                        categoryTitle = "January 2027",
                        pagingDataFlow = flowOf(
                            PagingData.from(
                                data = monthShows,
                                sourceLoadStates = LoadStates(
                                    refresh = loaded,
                                    prepend = loaded,
                                    append = LoadState.Error(IllegalStateException("boom")),
                                ),
                            ),
                        ),
                        appendError = "Couldn't load shows.",
                    ),
                    onAction = actions::add,
                )
            }
        }

        composeTestRule.onNodeWithTag(MoreShowsTestTags.RETRY_TEST_TAG).performClick()

        actions.last() shouldBe RetryLoadMore
    }

    @Test
    fun moreShowsEmptyState() {
        composeTestRule.captureMultiDevice("MoreShowsEmptyState") {
            TvManiacBackground {
                MoreShowsScreen(
                    state = MoreShowsState(
                        categoryTitle = "Upcoming",
                        pagingDataFlow = flowOf(PagingData.empty()),
                    ),
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun moreShowsErrorState() {
        composeTestRule.captureMultiDevice("MoreShowsErrorState") {
            TvManiacBackground {
                MoreShowsScreen(
                    state = MoreShowsState(
                        categoryTitle = "Upcoming",
                        errorMessage = "Couldn't load shows. Can't reach TMDB. Check your connection and try again.",
                    ),
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun moreShowsScrolledState() {
        composeTestRule.captureMultiDevice(
            name = "MoreShowsScrolledState",
            beforeCapture = {
                composeTestRule.onNodeWithTag(MoreShowsTestTags.GRID_TEST_TAG).performTouchInput { swipeUp() }
                composeTestRule.waitForIdle()
            },
        ) {
            TvManiacBackground {
                MoreShowsScreen(
                    state = longListState,
                    onAction = {},
                )
            }
        }

        composeTestRule.onNodeWithTag(MoreShowsTestTags.GRID_TEST_TAG).assertTopPositionInRootIsEqualTo(64.dp)
    }

    @Config(qualifiers = "w411dp-h914dp")
    @Test
    fun moreShowsShowsThreeColumnsOnAPhone() {
        composeTestRule.setContent {
            TvManiacBackground {
                MoreShowsScreen(
                    state = longListState,
                    onAction = {},
                )
            }
        }

        val tops = (1L..4L).map { showId ->
            composeTestRule.onNodeWithTag(MoreShowsTestTags.showCard(showId)).getBoundsInRoot().top
        }
        tops.take(3).distinct().size shouldBe 1
        (tops.last() > tops.first()) shouldBe true
    }

    @Test
    fun moreShowsBackButtonGoesBack() {
        val actions = mutableListOf<Any>()
        composeTestRule.setContent {
            TvManiacBackground {
                MoreShowsScreen(
                    state = longListState,
                    onAction = { actions.add(it) },
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("Back").performClick()

        actions shouldBe listOf(MoreBackClicked)
    }

    private val longListState = MoreShowsState(
        categoryTitle = "Upcoming",
        pagingDataFlow = flowOf(
            PagingData.from((1L..30L).map { TvShow(showId = it, title = "Show $it", year = "2024") }),
        ),
    )
}
