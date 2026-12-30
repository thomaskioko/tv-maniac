package com.thomaskioko.tvmaniac.episodedetail.roborrazi

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.thomaskioko.tvmaniac.compose.components.TvManiacBackground
import com.thomaskioko.tvmaniac.core.view.UiMessage
import com.thomaskioko.tvmaniac.episodedetail.ui.EpisodeDetailContent
import com.thomaskioko.tvmaniac.episodedetail.ui.EpisodeDetailSheetLoadingUi
import com.thomaskioko.tvmaniac.presentation.episodedetail.EpisodeDetailSheetState
import com.thomaskioko.tvmaniac.presentation.episodedetail.EpisodeSheetAction
import com.thomaskioko.tvmaniac.presentation.episodedetail.EpisodeSheetActionItem
import com.thomaskioko.tvmaniac.presentation.episodedetail.EpisodeSheetActionUi
import com.thomaskioko.tvmaniac.screenshottests.captureMultiDevice
import kotlinx.collections.immutable.persistentListOf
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
class EpisodeSheetScreenshotTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val errorState = EpisodeDetailSheetState(
        isLoading = false,
        episodeTitle = "Severance",
        showName = "Severance",
        seasonEpisodeNumber = "S02E05",
        availableActions = persistentListOf(
            EpisodeSheetActionUi(EpisodeSheetActionItem.MARK_WATCHED, "Mark watched"),
        ),
        message = UiMessage(message = "Couldn't mark it.", id = 1),
    )

    @Test
    fun episodeDetailAllActions() {
        composeTestRule.captureMultiDevice("EpisodeDetailAllActions") {
            TvManiacBackground {
                EpisodeDetailContent(
                    state = EpisodeDetailSheetState(
                        isLoading = false,
                        episodeTitle = "The Walking Dead: Daryl Dixon",
                        showName = "The Walking Dead",
                        seasonEpisodeNumber = "S02E01",
                        overview = "Daryl washes ashore in France and struggles to piece together how he got there and why.",
                        rating = 8.5,
                        voteCount = 1234,
                        isWatched = false,
                        availableActions = persistentListOf(
                            EpisodeSheetActionUi(EpisodeSheetActionItem.MARK_WATCHED, "Mark watched"),
                            EpisodeSheetActionUi(EpisodeSheetActionItem.OPEN_SHOW, "Open show"),
                            EpisodeSheetActionUi(EpisodeSheetActionItem.OPEN_SEASON, "Open season"),
                            EpisodeSheetActionUi(EpisodeSheetActionItem.UNFOLLOW, "Unfollow show"),
                        ),
                    ),
                )
            }
        }
    }

    @Test
    fun episodeDetailRated() {
        composeTestRule.captureMultiDevice("EpisodeDetailRated") {
            TvManiacBackground {
                EpisodeDetailContent(
                    state = EpisodeDetailSheetState(
                        isLoading = false,
                        episodeTitle = "The Walking Dead: Daryl Dixon",
                        showName = "The Walking Dead",
                        seasonEpisodeNumber = "S02E01",
                        overview = "Daryl washes ashore in France and struggles to piece together how he got there and why.",
                        rating = 8.5,
                        voteCount = 1234,
                        isWatched = true,
                        userRating = 9,
                        availableActions = persistentListOf(
                            EpisodeSheetActionUi(EpisodeSheetActionItem.MARK_WATCHED, "Mark unwatched"),
                            EpisodeSheetActionUi(EpisodeSheetActionItem.OPEN_SHOW, "Open show"),
                            EpisodeSheetActionUi(EpisodeSheetActionItem.OPEN_SEASON, "Open season"),
                            EpisodeSheetActionUi(EpisodeSheetActionItem.UNFOLLOW, "Unfollow show"),
                        ),
                    ),
                )
            }
        }
    }

    @Test
    fun episodeDetailWatched() {
        composeTestRule.captureMultiDevice("EpisodeDetailWatched") {
            TvManiacBackground {
                EpisodeDetailContent(
                    state = EpisodeDetailSheetState(
                        isLoading = false,
                        episodeTitle = "Wednesday",
                        showName = "Wednesday",
                        seasonEpisodeNumber = "S02E03",
                        overview = "Wednesday arrives at Nevermore Academy and begins investigating a series of mysterious events.",
                        rating = 7.9,
                        voteCount = 856,
                        isWatched = true,
                        availableActions = persistentListOf(
                            EpisodeSheetActionUi(EpisodeSheetActionItem.MARK_WATCHED, "Mark unwatched"),
                            EpisodeSheetActionUi(EpisodeSheetActionItem.OPEN_SHOW, "Open show"),
                            EpisodeSheetActionUi(EpisodeSheetActionItem.OPEN_SEASON, "Open season"),
                            EpisodeSheetActionUi(EpisodeSheetActionItem.UNFOLLOW, "Unfollow show"),
                        ),
                    ),
                )
            }
        }
    }

    @Test
    fun episodeDetailNoOverview() {
        composeTestRule.captureMultiDevice("EpisodeDetailNoOverview") {
            TvManiacBackground {
                EpisodeDetailContent(
                    state = EpisodeDetailSheetState(
                        isLoading = false,
                        episodeTitle = "Severance",
                        showName = "Severance",
                        seasonEpisodeNumber = "S02E05",
                        rating = 9.1,
                        voteCount = 2500,
                        isWatched = false,
                        availableActions = persistentListOf(
                            EpisodeSheetActionUi(EpisodeSheetActionItem.MARK_WATCHED, "Mark watched"),
                            EpisodeSheetActionUi(EpisodeSheetActionItem.OPEN_SHOW, "Open show"),
                            EpisodeSheetActionUi(EpisodeSheetActionItem.OPEN_SEASON, "Open season"),
                            EpisodeSheetActionUi(EpisodeSheetActionItem.UNFOLLOW, "Unfollow show"),
                        ),
                    ),
                )
            }
        }
    }

    @Test
    fun episodeDetailLoading() {
        composeTestRule.captureMultiDevice("EpisodeDetailLoading") {
            TvManiacBackground {
                EpisodeDetailSheetLoadingUi()
            }
        }
    }

    @Test
    fun episodeDetailWatchedAgain() {
        composeTestRule.captureMultiDevice("EpisodeDetailWatchedAgain") {
            TvManiacBackground {
                EpisodeDetailContent(
                    state = EpisodeDetailSheetState(
                        isLoading = false,
                        episodeTitle = "The Walking Dead: Daryl Dixon",
                        showName = "The Walking Dead",
                        seasonEpisodeNumber = "S02E01",
                        overview = "Daryl washes ashore in France and struggles to piece together how he got there and why.",
                        rating = 8.5,
                        voteCount = 1234,
                        isWatched = true,
                        playCount = 3,
                        availableActions = persistentListOf(
                            EpisodeSheetActionUi(EpisodeSheetActionItem.MARK_WATCHED, "Watch again"),
                            EpisodeSheetActionUi(EpisodeSheetActionItem.MARK_UNWATCHED, "Mark unwatched"),
                            EpisodeSheetActionUi(EpisodeSheetActionItem.OPEN_SHOW, "Open show"),
                        ),
                    ),
                )
            }
        }
    }

    @Test
    fun episodeDetailSinglePlay() {
        composeTestRule.captureMultiDevice("EpisodeDetailSinglePlay") {
            TvManiacBackground {
                EpisodeDetailContent(
                    state = EpisodeDetailSheetState(
                        isLoading = false,
                        episodeTitle = "The Walking Dead: Daryl Dixon",
                        showName = "The Walking Dead",
                        seasonEpisodeNumber = "S02E01",
                        overview = "Daryl washes ashore in France and struggles to piece together how he got there and why.",
                        rating = 8.5,
                        voteCount = 1234,
                        isWatched = true,
                        playCount = 1,
                        availableActions = persistentListOf(
                            EpisodeSheetActionUi(EpisodeSheetActionItem.MARK_UNWATCHED, "Mark unwatched"),
                        ),
                    ),
                )
            }
        }
    }

    @Test
    fun `should show the error and report its id given the error closes`() {
        val actions = mutableListOf<EpisodeSheetAction>()
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            TvManiacBackground {
                EpisodeDetailContent(state = errorState, onAction = actions::add)
            }
        }

        composeTestRule.mainClock.advanceTimeBy(1_000)
        composeTestRule.onNodeWithText("Couldn't mark it.").assertIsDisplayed()

        composeTestRule.mainClock.advanceTimeBy(10_000)
        assertEquals(listOf(EpisodeSheetAction.MessageShown(1)), actions)
    }

    @Test
    fun episodeDetailError() {
        composeTestRule.captureMultiDevice("EpisodeDetailError") {
            TvManiacBackground {
                EpisodeDetailContent(state = errorState)
            }
        }
    }

    @Test
    @Config(qualifiers = "de")
    fun `should show the votes in German given the phone is in German`() {
        composeTestRule.setContent {
            TvManiacBackground {
                EpisodeDetailContent(
                    state = EpisodeDetailSheetState(
                        isLoading = false,
                        episodeTitle = "Wednesday",
                        rating = 7.9,
                        voteCount = 856,
                    ),
                )
            }
        }

        composeTestRule.onNodeWithText("856 Stimmen", substring = true).assertExists()
    }
}
