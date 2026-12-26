package com.thomaskioko.tvmaniac.showdetails.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.extensions.calculateScrollOffset
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeMenuItem
import com.thomaskioko.tvmaniac.i18n.MR
import com.thomaskioko.tvmaniac.i18n.resolve
import com.thomaskioko.tvmaniac.i18n.title_continue_tracking
import com.thomaskioko.tvmaniac.presenter.showdetails.model.ContinueTrackingEpisodeModel
import com.thomaskioko.tvmaniac.testtags.showdetails.ShowDetailsTestTags
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf

@Composable
internal fun ContinueTrackingSection(
    episodes: ImmutableList<ContinueTrackingEpisodeModel>,
    scrollIndex: Int,
    onMarkWatched: (ContinueTrackingEpisodeModel) -> Unit,
    onMenuItemClick: (ContinueTrackingEpisodeModel, EpisodeMenuItem) -> Unit,
    modifier: Modifier = Modifier,
    onMarkWatchedLongPress: ((ContinueTrackingEpisodeModel) -> Unit)? = null,
    updatingEpisodeIds: ImmutableSet<Long> = persistentSetOf(),
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 1.dp),
    ) {
        AnimatedVisibility(
            visible = episodes.isNotEmpty(),
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Column {
                Spacer(modifier = Modifier.height(TvManiacSpacing.medium))

                Text(
                    text = MR.strings.title_continue_tracking.resolve(LocalContext.current),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = TvManiacSpacing.medium),
                )

                Spacer(modifier = Modifier.height(TvManiacSpacing.small))

                val lazyListState = rememberLazyListState()
                val scrollOffsetPx = calculateScrollOffset(
                    itemWidth = CARD_WIDTH_DP,
                    itemSpacing = CARD_SPACING_DP,
                    visibleFraction = PREVIOUS_ITEM_VISIBLE_FRACTION,
                )

                LaunchedEffect(scrollIndex) {
                    if (scrollIndex > 0 && scrollIndex < episodes.size) {
                        lazyListState.animateScrollToItem(
                            index = scrollIndex - 1,
                            scrollOffset = scrollOffsetPx,
                        )
                    }
                }

                LazyRow(
                    state = lazyListState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(ShowDetailsTestTags.CONTINUE_TRACKING_LIST_TEST_TAG),
                    flingBehavior = rememberSnapFlingBehavior(lazyListState, SnapPosition.Start),
                    contentPadding = PaddingValues(horizontal = TvManiacSpacing.medium),
                    horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.small),
                ) {
                    itemsIndexed(
                        items = episodes,
                        key = { _, episode -> episode.episodeId },
                    ) { _, episode ->
                        ContinueTrackingCard(
                            episode = episode,
                            onMarkWatched = { onMarkWatched(episode) },
                            onMarkWatchedLongPress = onMarkWatchedLongPress?.let { { it(episode) } },
                            onMenuItemClick = { onMenuItemClick(episode, it) },
                            isUpdating = episode.episodeId in updatingEpisodeIds,
                        )
                    }
                }
            }
        }
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun ContinueTrackingSectionPreview() {
    ContinueTrackingSection(
        episodes = persistentListOf(
            ContinueTrackingEpisodeModel(
                episodeId = 1L,
                seasonId = 1L,
                showId = 1L,
                episodeNumber = 1,
                seasonNumber = 2,
                episodeNumberFormatted = "S02 | E01",
                episodeTitle = "First Episode",
                imageUrl = "/still1.jpg",
                isWatched = true,
                daysUntilAir = null,
                hasAired = true,
            ),
            ContinueTrackingEpisodeModel(
                episodeId = 2L,
                seasonId = 1L,
                showId = 1L,
                episodeNumber = 2,
                seasonNumber = 2,
                episodeNumberFormatted = "S02 | E02",
                episodeTitle = "Second Episode",
                imageUrl = null,
                isWatched = false,
                daysUntilAir = null,
                hasAired = true,
            ),
            ContinueTrackingEpisodeModel(
                episodeId = 3L,
                seasonId = 1L,
                showId = 1L,
                episodeNumber = 3,
                seasonNumber = 2,
                episodeNumberFormatted = "S02 | E03",
                episodeTitle = "Upcoming Episode",
                imageUrl = null,
                isWatched = false,
                daysUntilAir = 7,
                hasAired = false,
            ),
        ),
        scrollIndex = 1,
        onMarkWatched = {},
        onMenuItemClick = { _, _ -> },
    )
}

private val CARD_WIDTH_DP = 300.dp
private val CARD_SPACING_DP = TvManiacSpacing.small
private const val PREVIOUS_ITEM_VISIBLE_FRACTION = 0.1f
