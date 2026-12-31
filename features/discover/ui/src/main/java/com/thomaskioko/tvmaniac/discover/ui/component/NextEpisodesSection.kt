package com.thomaskioko.tvmaniac.discover.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.thomaskioko.tvmaniac.compose.components.BoxTextItems
import com.thomaskioko.tvmaniac.compose.components.CompactEpisodeCard
import com.thomaskioko.tvmaniac.compose.components.DetailedEpisodeCard
import com.thomaskioko.tvmaniac.compose.components.DetailedEpisodeCardWidth
import com.thomaskioko.tvmaniac.compose.components.KeepRowAtStart
import com.thomaskioko.tvmaniac.compose.components.PosterEpisodeCard
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.components.WatchedRowOverlay
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.discover.presenter.model.DiscoverCardStyle
import com.thomaskioko.tvmaniac.discover.presenter.model.NextEpisodeUiModel
import com.thomaskioko.tvmaniac.i18n.MR
import com.thomaskioko.tvmaniac.i18n.resolve
import com.thomaskioko.tvmaniac.i18n.str_more
import com.thomaskioko.tvmaniac.testtags.discover.DiscoverTestTags
import com.thomaskioko.tvmaniac.testtags.episodetracking.EpisodeActionsTestTags
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf

@Composable
internal fun NextEpisodesSection(
    title: String,
    modifier: Modifier = Modifier,
    nextEpisodes: ImmutableList<NextEpisodeUiModel>,
    onEpisodeClick: (NextEpisodeUiModel) -> Unit,
    onEpisodeLongClick: (NextEpisodeUiModel) -> Unit,
    onSeeAllClick: () -> Unit = {},
    cardStyle: DiscoverCardStyle = DiscoverCardStyle.Detailed,
    cardStyleLabel: String = "",
    updatingEpisodeIds: ImmutableSet<Long> = persistentSetOf(),
    onCheckClick: (NextEpisodeUiModel) -> Unit = {},
    onCheckLongClick: (NextEpisodeUiModel) -> Unit = {},
    onCardStyleClick: () -> Unit = {},
) {
    Box(modifier = modifier) {
        AnimatedVisibility(
            visible = nextEpisodes.isNotEmpty(),
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = TvManiacSpacing.medium, end = TvManiacSpacing.xxSmall),
                ) {
                    BoxTextItems(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = TvManiacSpacing.xxLarge),
                        title = title,
                        label = MR.strings.str_more.resolve(LocalContext.current),
                        onMoreClicked = onSeeAllClick,
                        moreModifier = Modifier.testTag(DiscoverTestTags.moreButton(DiscoverTestTags.ROW_KEY_UP_NEXT)),
                    )

                    CardStyleButton(
                        cardStyle = cardStyle,
                        label = cardStyleLabel,
                        onClick = onCardStyleClick,
                        modifier = Modifier
                            .matchParentSize()
                            .wrapContentSize(Alignment.CenterEnd, unbounded = true),
                    )
                }

                val lazyListState = rememberLazyListState()

                KeepRowAtStart(rowState = lazyListState, firstCardKey = nextEpisodes.firstOrNull()?.listKey)

                val cardHeights = remember { mutableStateMapOf<Any, Int>() }
                val tallestInView by remember(lazyListState) {
                    derivedStateOf {
                        lazyListState.layoutInfo.visibleItemsInfo.maxOfOrNull { cardHeights[it.key] ?: 0 } ?: 0
                    }
                }

                LazyRow(
                    state = lazyListState,
                    flingBehavior = rememberSnapFlingBehavior(lazyListState, SnapPosition.Start),
                    contentPadding = PaddingValues(horizontal = TvManiacSpacing.medium),
                    horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.small),
                ) {
                    items(
                        items = nextEpisodes,
                        key = { episode -> episode.listKey },
                        contentType = { "NextEpisode" },
                    ) { episode ->
                        UpNextCard(
                            episode = episode,
                            cardStyle = cardStyle,
                            isUpdating = episode.episodeId in updatingEpisodeIds,
                            onClick = { onEpisodeClick(episode) },
                            onLongClick = { onEpisodeLongClick(episode) },
                            onCheckClick = { onCheckClick(episode) },
                            onCheckLongClick = { onCheckLongClick(episode) },
                            modifier = if (cardStyle == DiscoverCardStyle.Detailed) {
                                Modifier.layout { measurable, constraints ->
                                    cardHeights[episode.listKey] = measurable.minIntrinsicHeight(DetailedEpisodeCardWidth.roundToPx())
                                    val card = measurable.measure(constraints.copy(minHeight = tallestInView))
                                    layout(card.width, card.height) { card.place(0, 0) }
                                }
                            } else {
                                Modifier
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CardStyleButton(
    cardStyle: DiscoverCardStyle,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    IconButton(
        onClick = onClick,
        modifier = modifier.testTag(DiscoverTestTags.UP_NEXT_CARD_STYLE_BUTTON_TEST_TAG),
    ) {
        Icon(
            imageVector = when (cardStyle) {
                DiscoverCardStyle.Detailed -> Icons.AutoMirrored.Outlined.List
                DiscoverCardStyle.Compact -> Icons.Outlined.Image
                DiscoverCardStyle.Poster -> Icons.Outlined.GridView
            },
            contentDescription = label,
            tint = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun UpNextCard(
    episode: NextEpisodeUiModel,
    cardStyle: DiscoverCardStyle,
    isUpdating: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onCheckClick: () -> Unit,
    onCheckLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val testTag = DiscoverTestTags.upNextCard(episode.showId)
    val checkTestTag = DiscoverTestTags.upNextCheckButton(episode.episodeId)
    val watchedTestTag = EpisodeActionsTestTags.watchedRow(episode.episodeId)

    when (cardStyle) {
        DiscoverCardStyle.Detailed -> WatchedRowOverlay(
            watchedLabel = episode.watchedLabel,
            shape = MaterialTheme.shapes.large,
            testTag = watchedTestTag,
        ) {
            DetailedEpisodeCard(
                imageUrl = episode.imageUrl,
                showName = episode.showName,
                episodeNumber = episode.episodeNumberFormatted,
                episodeTitle = episode.episodeTitle,
                overview = episode.overview,
                airDate = episode.airDate,
                runtime = episode.runtime,
                rating = episode.rating,
                isWatched = false,
                hasAired = true,
                daysUntilAir = null,
                isUpdating = isUpdating,
                testTag = testTag,
                markWatchedTestTag = checkTestTag,
                menuButtonTestTag = DiscoverTestTags.upNextMenuButton(episode.episodeId),
                onClick = onClick,
                onLongClick = onLongClick,
                onMenuClick = onLongClick,
                onMarkWatched = onCheckClick,
                onMarkWatchedLongPress = onCheckLongClick,
                modifier = modifier,
            )
        }

        DiscoverCardStyle.Compact -> CompactEpisodeCard(
            episodeId = episode.episodeId,
            showName = episode.showName,
            episodeNumber = episode.episodeNumberFormatted,
            episodeTitle = episode.episodeTitle,
            imageUrl = episode.imageUrl,
            isWatched = false,
            hasAired = true,
            daysUntilAir = null,
            watchedLabel = episode.watchedLabel,
            menuItems = persistentListOf(),
            isUpdating = isUpdating,
            testTag = testTag,
            markWatchedTestTag = checkTestTag,
            onClick = onClick,
            onLongClick = onLongClick,
            onMarkWatched = onCheckClick,
            onMarkWatchedLongPress = onCheckLongClick,
            modifier = modifier,
        )

        DiscoverCardStyle.Poster -> WatchedRowOverlay(
            watchedLabel = episode.watchedLabel,
            shape = MaterialTheme.shapes.small,
            testTag = watchedTestTag,
        ) {
            PosterEpisodeCard(
                title = episode.showName,
                episodeNumber = episode.episodeNumberFormatted,
                imageUrl = episode.imageUrl,
                runtime = episode.runtime,
                testTag = testTag,
                onClick = onClick,
                onLongClick = onLongClick,
                modifier = modifier,
            )
        }
    }
}

private val NextEpisodeUiModel.listKey: String
    get() = "next_episode_${showId}_$episodeId"

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun NextEpisodesSectionPreview() {
    NextEpisodesSection(
        title = "Up Next",
        nextEpisodes = persistentListOf(
            NextEpisodeUiModel(
                showId = 1L,
                showName = "The Walking Dead: Daryl Dixon",
                imageUrl = "/still1.jpg",
                episodeId = 123L,
                episodeTitle = "L'âme Perdue",
                episodeNumberFormatted = "S02E01",
                seasonId = 1L,
                seasonNumber = 2,
                episodeNumber = 1,
                runtime = "45m",
                overview = "Daryl washes ashore in France and struggles to piece together how he got there and why.",
                isNew = true,
            ),
            NextEpisodeUiModel(
                showId = 2L,
                showName = "Wednesday",
                imageUrl = "/still1.jpg",
                episodeId = 124L,
                episodeTitle = "Wednesday's Child Is Full of Woe",
                episodeNumberFormatted = "S02E02",
                seasonId = 2L,
                seasonNumber = 2,
                episodeNumber = 2,
                runtime = "50m",
                overview = "Wednesday arrives at Nevermore Academy and immediately gets off on the wrong foot.",
                isNew = false,
            ),
            NextEpisodeUiModel(
                showId = 3L,
                showName = "House of the Dragon",
                imageUrl = "/still1.jpg",
                episodeId = 125L,
                episodeTitle = "The Heirs of the Dragon",
                episodeNumberFormatted = "S03E01",
                seasonId = 3L,
                seasonNumber = 3,
                episodeNumber = 1,
                runtime = "66m",
                overview = "King Viserys hosts a tournament to celebrate the birth of his second child.",
                isNew = true,
            ),
        ),
        onEpisodeClick = {},
        onEpisodeLongClick = {},
    )
}
