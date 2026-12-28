package com.thomaskioko.tvmaniac.moreshows.roborrazi

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.paging.PagingData
import com.thomaskioko.tvmaniac.compose.components.TvManiacBackground
import com.thomaskioko.tvmaniac.moreshows.presentation.MoreShowsState
import com.thomaskioko.tvmaniac.moreshows.presentation.TvShow
import com.thomaskioko.tvmaniac.moreshows.ui.MoreShowsScreen
import com.thomaskioko.tvmaniac.moreshows.ui.showList
import com.thomaskioko.tvmaniac.screenshottests.captureMultiDevice
import com.thomaskioko.tvmaniac.testtags.component.DesignComponentTestTags
import com.thomaskioko.tvmaniac.testtags.moreshows.MoreShowsTestTags
import kotlinx.coroutines.flow.flowOf
import org.junit.Ignore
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

    @Ignore("Flaky test")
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
                                    TvShow(showId = 1, title = "Loki", inLibrary = true),
                                    TvShow(showId = 2, title = "Arcane"),
                                ),
                            ),
                        ),
                    ),
                    onAction = {},
                )
            }
        }

        composeTestRule.onNodeWithTag(MoreShowsTestTags.showCard(1), useUnmergedTree = true)
            .assert(hasAnyDescendant(hasTestTag(DesignComponentTestTags.POSTER_LIBRARY_MARK_TEST_TAG)))
        composeTestRule.onNodeWithTag(MoreShowsTestTags.showCard(2), useUnmergedTree = true)
            .assert(hasAnyDescendant(hasTestTag(DesignComponentTestTags.POSTER_LIBRARY_MARK_TEST_TAG)).not())
    }
}
