package com.thomaskioko.tvmaniac.showdetails.roborrazi

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.components.TvManiacBackground
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.presenter.showdetails.model.ContinueTrackingEpisodeModel
import com.thomaskioko.tvmaniac.presenter.showdetails.model.EpisodeCardBadge
import com.thomaskioko.tvmaniac.presenter.showdetails.model.EpisodeCardBadgeType
import com.thomaskioko.tvmaniac.presenter.showdetails.model.ShowDetailsCardStyle
import com.thomaskioko.tvmaniac.screenshottests.captureMultiDevice
import com.thomaskioko.tvmaniac.showdetails.ui.ShowDetailsDialogs
import com.thomaskioko.tvmaniac.showdetails.ui.ShowDetailsScaffold
import com.thomaskioko.tvmaniac.showdetails.ui.components.ContinueTrackingSection
import com.thomaskioko.tvmaniac.showdetails.ui.previewCastListState
import com.thomaskioko.tvmaniac.showdetails.ui.previewCastState
import com.thomaskioko.tvmaniac.showdetails.ui.previewCrewState
import com.thomaskioko.tvmaniac.showdetails.ui.previewHeaderState
import com.thomaskioko.tvmaniac.showdetails.ui.previewHeaderStateInList
import com.thomaskioko.tvmaniac.showdetails.ui.previewHeaderStateMarkShowWatched
import com.thomaskioko.tvmaniac.showdetails.ui.previewHeaderStateMarkShowWatchedConfirm
import com.thomaskioko.tvmaniac.showdetails.ui.previewHeaderStateRated
import com.thomaskioko.tvmaniac.showdetails.ui.previewHostState
import com.thomaskioko.tvmaniac.showdetails.ui.previewHostStateWithMessage
import com.thomaskioko.tvmaniac.showdetails.ui.previewNoCastAndNoCrewState
import com.thomaskioko.tvmaniac.showdetails.ui.previewNoCastState
import com.thomaskioko.tvmaniac.showdetails.ui.previewNoCrewState
import com.thomaskioko.tvmaniac.showdetails.ui.previewProvidersState
import com.thomaskioko.tvmaniac.showdetails.ui.previewRecommendedState
import com.thomaskioko.tvmaniac.showdetails.ui.previewSeasonsEpisodesState
import com.thomaskioko.tvmaniac.showdetails.ui.previewSimilarState
import com.thomaskioko.tvmaniac.showdetails.ui.previewTrailersState
import com.thomaskioko.tvmaniac.showdetails.ui.section.ShowDetailsCastSection
import com.thomaskioko.tvmaniac.showdetails.ui.section.ShowDetailsHeaderSection
import com.thomaskioko.tvmaniac.showdetails.ui.section.ShowDetailsProvidersSection
import com.thomaskioko.tvmaniac.showdetails.ui.section.ShowDetailsRecommendedSection
import com.thomaskioko.tvmaniac.showdetails.ui.section.ShowDetailsSeasonEpisodesSection
import com.thomaskioko.tvmaniac.showdetails.ui.section.ShowDetailsSimilarSection
import com.thomaskioko.tvmaniac.showdetails.ui.section.ShowDetailsTrailersSection
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf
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
class ShowDetailsScreenScreenshotTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun showDetailsMarkShowWatchedMenu() {
        composeTestRule.captureMultiDevice("ShowDetailsMarkShowWatchedMenu") {
            TvManiacBackground {
                ShowDetailsScaffold(
                    hostState = previewHostState,
                    title = previewHeaderStateMarkShowWatched.title,
                    isHeaderEmpty = false,
                    listState = LazyListState(),
                    onHostAction = {},
                ) {
                    item(key = "header") {
                        ShowDetailsHeaderSection(state = previewHeaderStateMarkShowWatched, onAction = {})
                    }
                }
            }
        }
    }

    @Test
    fun showDetailsMarkShowWatchedConfirm() {
        composeTestRule.captureMultiDevice("ShowDetailsMarkShowWatchedConfirm") {
            TvManiacBackground {
                ShowDetailsDialogs(state = previewHeaderStateMarkShowWatchedConfirm, onAction = {})
            }
        }
    }

    @Test
    fun showDetailsLoadedState() {
        composeTestRule.captureMultiDevice("ShowDetailsLoadedState") {
            TvManiacBackground {
                ShowDetailsScaffold(
                    hostState = previewHostState,
                    title = previewHeaderState.title,
                    isHeaderEmpty = false,
                    listState = LazyListState(),
                    onHostAction = {},
                ) {
                    item(key = "header") {
                        ShowDetailsHeaderSection(state = previewHeaderState, onAction = {})
                    }
                    item(key = "season_episodes") {
                        ShowDetailsSeasonEpisodesSection(
                            state = previewSeasonsEpisodesState,
                            status = previewHeaderState.status,
                            onAction = {},
                        )
                    }
                    item(key = "providers") {
                        ShowDetailsProvidersSection(state = previewProvidersState)
                    }
                    item(key = "trailers") {
                        ShowDetailsTrailersSection(state = previewTrailersState, onAction = {})
                    }
                    item(key = "casts") {
                        ShowDetailsCastSection(state = previewCastState, onAction = {})
                    }
                    item(key = "similar") {
                        ShowDetailsSimilarSection(state = previewSimilarState, onAction = {})
                    }
                    item(key = "recommended") {
                        ShowDetailsRecommendedSection(state = previewRecommendedState, onAction = {})
                    }
                    item(key = "bottom_spacer") {
                        Spacer(modifier = Modifier.height(TvManiacSpacing.xxLarge))
                    }
                }
            }
        }
    }

    @Test
    fun showDetailsRecommendedSection() {
        composeTestRule.captureMultiDevice("ShowDetailsRecommendedSection") {
            TvManiacBackground {
                Column {
                    ShowDetailsRecommendedSection(state = previewRecommendedState, onAction = {})
                }
            }
        }
    }

    @Test
    fun showDetailsTrailersSection() {
        composeTestRule.captureMultiDevice("ShowDetailsTrailersSection") {
            TvManiacBackground {
                Column {
                    ShowDetailsTrailersSection(state = previewTrailersState, onAction = {})
                }
            }
        }
    }

    @Test
    fun showDetailsCastSectionGermanLargeText() {
        composeTestRule.captureMultiDevice("ShowDetailsCastSectionGermanLargeText") {
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density = density, fontScale = 2f)) {
                TvManiacBackground {
                    Column(modifier = Modifier.width(360.dp)) {
                        ShowDetailsCastSection(
                            state = previewCastState.copy(
                                title = "Besetzung & Crew",
                                castLabel = "Besetzung",
                                seeAllLabel = "Alle anzeigen",
                            ),
                            onAction = {},
                        )
                    }
                }
            }
        }
    }

    @Test
    fun showDetailsCastSection() {
        composeTestRule.captureMultiDevice("ShowDetailsCastSection") {
            TvManiacBackground {
                Column {
                    ShowDetailsCastSection(state = previewCastState, onAction = {})
                }
            }
        }
    }

    @Test
    fun showDetailsCastSectionList() {
        composeTestRule.captureMultiDevice("ShowDetailsCastSectionList") {
            TvManiacBackground {
                Column {
                    ShowDetailsCastSection(state = previewCastListState, onAction = {})
                }
            }
        }
    }

    @Test
    fun showDetailsCastSectionCrew() {
        composeTestRule.captureMultiDevice("ShowDetailsCastSectionCrew") {
            TvManiacBackground {
                Column {
                    ShowDetailsCastSection(state = previewCrewState, onAction = {})
                }
            }
        }
    }

    @Test
    fun showDetailsCastSectionNoCast() {
        composeTestRule.captureMultiDevice("ShowDetailsCastSectionNoCast") {
            TvManiacBackground {
                Column {
                    ShowDetailsCastSection(state = previewNoCastState, onAction = {})
                }
            }
        }
    }

    @Test
    fun showDetailsCastSectionNoCrew() {
        composeTestRule.captureMultiDevice("ShowDetailsCastSectionNoCrew") {
            TvManiacBackground {
                Column {
                    ShowDetailsCastSection(state = previewNoCrewState, onAction = {})
                }
            }
        }
    }

    @Test
    fun showDetailsCastSectionNoCastAndNoCrew() {
        composeTestRule.captureMultiDevice("ShowDetailsCastSectionNoCastAndNoCrew") {
            TvManiacBackground {
                Column {
                    ShowDetailsCastSection(state = previewNoCastAndNoCrewState, onAction = {})
                }
            }
        }
    }

    @Test
    fun showDetailsLoadedWithErrorInfoState() {
        composeTestRule.captureMultiDevice("ShowDetailsLoadedWithErrorInfoState") {
            TvManiacBackground {
                ShowDetailsScaffold(
                    hostState = previewHostStateWithMessage,
                    title = "",
                    isHeaderEmpty = true,
                    listState = LazyListState(),
                    onHostAction = {},
                    content = {},
                )
            }
        }
    }

    @Test
    fun showDetailsRatedState() {
        composeTestRule.captureMultiDevice("ShowDetailsRatedState") {
            TvManiacBackground {
                ShowDetailsScaffold(
                    hostState = previewHostState,
                    title = previewHeaderStateRated.title,
                    isHeaderEmpty = false,
                    listState = LazyListState(),
                    onHostAction = {},
                ) {
                    item(key = "header") {
                        ShowDetailsHeaderSection(state = previewHeaderStateRated, onAction = {})
                    }
                }
            }
        }
    }

    @Test
    fun showDetailsInListState() {
        composeTestRule.captureMultiDevice("ShowDetailsInListState") {
            TvManiacBackground {
                ShowDetailsScaffold(
                    hostState = previewHostState,
                    title = previewHeaderStateInList.title,
                    isHeaderEmpty = false,
                    listState = LazyListState(),
                    onHostAction = {},
                ) {
                    item(key = "header") {
                        ShowDetailsHeaderSection(state = previewHeaderStateInList, onAction = {})
                    }
                }
            }
        }
    }

    @Test
    fun showDetailsContinueTrackingMarkedCard() {
        composeTestRule.captureMultiDevice("ShowDetailsContinueTrackingMarkedCard") {
            TvManiacBackground {
                MarkedCardSection()
            }
        }
    }

    @Test
    fun showDetailsContinueTrackingMarkedCardLargeText() {
        composeTestRule.captureMultiDevice("ShowDetailsContinueTrackingMarkedCardLargeText") {
            LargeText {
                TvManiacBackground {
                    MarkedCardSection()
                }
            }
        }
    }

    @Test
    fun showDetailsContinueTrackingPosterRow() {
        composeTestRule.captureMultiDevice("ShowDetailsContinueTrackingPosterRow") {
            TvManiacBackground {
                Column {
                    PosterCardSection(scrollIndex = 0)
                    PosterCardSection(scrollIndex = 1)
                }
            }
        }
    }

    @Test
    fun showDetailsContinueTrackingSavingCard() {
        composeTestRule.captureMultiDevice("ShowDetailsContinueTrackingSavingCard") {
            TvManiacBackground {
                MarkedCardSection(isMarkPending = false)
            }
        }
    }
}

@Composable
private fun PosterCardSection(scrollIndex: Int) {
    ContinueTrackingSection(
        episodes = persistentListOf(
            continueTrackingEpisode(number = 1).copy(isWatched = true, episodeTitle = "Pilot", runtime = "54m"),
            continueTrackingEpisode(number = 2).copy(hasAired = false, daysUntilAir = 7, runtime = "45m"),
        ),
        scrollIndex = scrollIndex,
        cardStyle = ShowDetailsCardStyle.Poster,
        cardStyleLabel = "Toggle list style",
        onCardStyleClick = {},
        onEpisodeClick = {},
        onMarkWatched = {},
        onMenuItemClick = { _, _ -> },
    )
}

@Composable
private fun LargeText(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale = 2f), content = content)
}

@Composable
private fun MarkedCardSection(isMarkPending: Boolean = true) {
    Column {
        ContinueTrackingSection(
            episodes = persistentListOf(
                continueTrackingEpisode(number = 1).copy(
                    isWatched = true,
                    isMarkPending = isMarkPending,
                    watchedLabel = "Watched S01E01 · Pilot".takeIf { isMarkPending },
                    badge = EpisodeCardBadge(EpisodeCardBadgeType.WATCHED, "Watched"),
                ),
                continueTrackingEpisode(number = 2),
            ),
            scrollIndex = 0,
            cardStyle = ShowDetailsCardStyle.Compact,
            cardStyleLabel = "Toggle list style",
            onCardStyleClick = {},
            onEpisodeClick = {},
            onMarkWatched = {},
            onMenuItemClick = { _, _ -> },
            updatingEpisodeIds = persistentSetOf(1L),
        )
    }
}

private fun continueTrackingEpisode(number: Long) = ContinueTrackingEpisodeModel(
    episodeId = number,
    seasonId = 1L,
    showId = 1L,
    episodeNumber = number,
    seasonNumber = 1,
    episodeNumberFormatted = "S01 | E0$number",
    episodeTitle = "Glorious Purpose",
    imageUrl = null,
    isWatched = false,
    daysUntilAir = null,
    hasAired = true,
)
