package com.thomaskioko.tvmaniac.ui.calendar.roborrazi

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import com.thomaskioko.tvmaniac.compose.components.TvManiacBackground
import com.thomaskioko.tvmaniac.presentation.calendar.CalendarState
import com.thomaskioko.tvmaniac.presentation.calendar.model.CalendarDateGroup
import com.thomaskioko.tvmaniac.presentation.calendar.model.CalendarEpisodeItem
import com.thomaskioko.tvmaniac.screenshottests.captureMultiDevice
import com.thomaskioko.tvmaniac.ui.calendar.CalendarScreen
import kotlinx.collections.immutable.persistentListOf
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
class CalendarScreenshotTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun calendarScreenLoadingState() {
        composeTestRule.captureMultiDevice("CalendarScreenLoadingState") {
            TvManiacBackground {
                CalendarScreen(
                    state = CalendarState(
                        isLoading = true,
                        isLoggedIn = true,
                        weekLabel = "Jan 31, 2026 - Feb 6, 2026",
                    ),
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun calendarScreenNotLoggedIn() {
        composeTestRule.captureMultiDevice("CalendarScreenNotLoggedIn") {
            TvManiacBackground {
                CalendarScreen(
                    state = CalendarState(
                        isLoading = false,
                        isLoggedIn = false,
                        weekLabel = "Jan 31, 2026 - Feb 6, 2026",
                        canNavigateNext = false,
                        loginTitle = "Nothing to see here",
                        loginMessage = "Sign in to see your calendar",
                    ),
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun calendarScreenEmptyState() {
        composeTestRule.captureMultiDevice("CalendarScreenEmptyState") {
            TvManiacBackground {
                CalendarScreen(
                    state = CalendarState(
                        isLoading = false,
                        isLoggedIn = true,
                        weekLabel = "Jan 31, 2026 - Feb 6, 2026",
                        emptyTitle = "Nothing to see here",
                        emptyMessage = "No upcoming episodes",
                    ),
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun calendarScreenLockedState() {
        composeTestRule.captureMultiDevice("CalendarScreenLockedState") {
            TvManiacBackground {
                CalendarScreen(
                    state = CalendarState(
                        isLoading = false,
                        isLoggedIn = true,
                        isLocked = true,
                        lockedTitle = "Calendar is a Premium feature",
                        lockedMessage = "Upgrade to Premium to see your upcoming episodes.",
                        lockedBadgeText = "Premium",
                        lockedActionText = "Upgrade to Premium",
                        weekLabel = "Jan 31, 2026 - Feb 6, 2026",
                        moreEpisodesFormat = "+%d episodes",
                        dateGroups = persistentListOf(
                            CalendarDateGroup(
                                dateLabel = "Today, Jan 31, 2026",
                                episodes = persistentListOf(
                                    CalendarEpisodeItem(
                                        showId = 1,
                                        episodeId = 100L,
                                        showTitle = "Severance",
                                        posterUrl = null,
                                        episodeInfo = "S02E01 · Hello, Ms. Cobel",
                                        airTime = "03:00 on Apple TV+",
                                        additionalEpisodesCount = 0,
                                        overview = "Mark leads the team on a new mission.",
                                        rating = 8.5,
                                        votes = 120,
                                        runtime = 50,
                                        formattedAirDate = "Friday, January 31, 2026 at 03:00",
                                    ),
                                ),
                            ),
                            CalendarDateGroup(
                                dateLabel = "Tomorrow, Feb 1, 2026",
                                episodes = persistentListOf(
                                    CalendarEpisodeItem(
                                        showId = 2,
                                        episodeId = 200L,
                                        showTitle = "Hell's Paradise",
                                        posterUrl = null,
                                        episodeInfo = "S02E04 · The Battle Begins",
                                        airTime = "15:45",
                                        additionalEpisodesCount = 1,
                                        overview = null,
                                        rating = null,
                                        votes = null,
                                        runtime = 24,
                                        formattedAirDate = "Saturday, February 1, 2026 at 15:45",
                                    ),
                                ),
                            ),
                        ),
                    ),
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun calendarScreenContentLoaded() {
        composeTestRule.captureMultiDevice("CalendarScreenContentLoaded") {
            TvManiacBackground {
                CalendarScreen(
                    state = CalendarState(
                        isLoading = false,
                        isLoggedIn = true,
                        weekLabel = "Jan 31, 2026 - Feb 6, 2026",
                        canNavigatePrevious = false,
                        moreEpisodesFormat = "+%d episodes",
                        dateGroups = persistentListOf(
                            CalendarDateGroup(
                                dateLabel = "Today, Jan 31, 2026",
                                episodes = persistentListOf(
                                    CalendarEpisodeItem(
                                        showId = 1,
                                        episodeId = 100L,
                                        showTitle = "Severance",
                                        posterUrl = null,
                                        episodeInfo = "S02E01 · Hello, Ms. Cobel",
                                        airTime = "03:00 on Apple TV+",
                                        additionalEpisodesCount = 0,
                                        overview = "Mark leads the team on a new mission.",
                                        rating = 8.5,
                                        votes = 120,
                                        runtime = 50,
                                        formattedAirDate = "Friday, January 31, 2026 at 03:00",
                                    ),
                                ),
                            ),
                            CalendarDateGroup(
                                dateLabel = "Tomorrow, Feb 1, 2026",
                                episodes = persistentListOf(
                                    CalendarEpisodeItem(
                                        showId = 2,
                                        episodeId = 200L,
                                        showTitle = "Hell's Paradise",
                                        posterUrl = null,
                                        episodeInfo = "S02E04 · The Battle Begins",
                                        airTime = "15:45",
                                        additionalEpisodesCount = 1,
                                        overview = null,
                                        rating = null,
                                        votes = null,
                                        runtime = 24,
                                        formattedAirDate = "Saturday, February 1, 2026 at 15:45",
                                    ),
                                    CalendarEpisodeItem(
                                        showId = 3,
                                        episodeId = 300L,
                                        showTitle = "The Exam Game",
                                        posterUrl = null,
                                        episodeInfo = "S01E18",
                                        airTime = null,
                                        additionalEpisodesCount = 0,
                                        overview = null,
                                        rating = null,
                                        votes = null,
                                        runtime = null,
                                        formattedAirDate = "Saturday, February 1, 2026",
                                    ),
                                ),
                            ),
                        ),
                    ),
                    onAction = {},
                )
            }
        }
    }
}
