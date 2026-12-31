package com.thomaskioko.tvmaniac.showdetails.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.components.CompactEpisodeCard
import com.thomaskioko.tvmaniac.compose.components.DetailedEpisodeCard
import com.thomaskioko.tvmaniac.compose.components.DetailedEpisodeCardMenuAnchor
import com.thomaskioko.tvmaniac.compose.components.DetailedEpisodeCardWidth
import com.thomaskioko.tvmaniac.compose.components.EpisodeRowMenu
import com.thomaskioko.tvmaniac.compose.components.EpisodeRowMenuItem
import com.thomaskioko.tvmaniac.compose.components.PosterEpisodeCard
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.components.rememberReduceMotionEnabled
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeMenuItem
import com.thomaskioko.tvmaniac.i18n.MR
import com.thomaskioko.tvmaniac.i18n.resolve
import com.thomaskioko.tvmaniac.i18n.title_continue_tracking
import com.thomaskioko.tvmaniac.presenter.showdetails.model.ContinueTrackingEpisodeModel
import com.thomaskioko.tvmaniac.presenter.showdetails.model.ShowDetailsCardStyle
import com.thomaskioko.tvmaniac.testtags.showdetails.ShowDetailsTestTags
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toImmutableList

@Composable
internal fun ContinueTrackingSection(
    episodes: ImmutableList<ContinueTrackingEpisodeModel>,
    scrollIndex: Int,
    cardStyle: ShowDetailsCardStyle,
    cardStyleLabel: String,
    onCardStyleClick: () -> Unit,
    onEpisodeClick: (ContinueTrackingEpisodeModel) -> Unit,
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
                TitleRow(cardStyle = cardStyle, cardStyleLabel = cardStyleLabel, onCardStyleClick = onCardStyleClick)

                val lazyListState = remember { LazyListState(firstVisibleItemIndex = scrollIndex) }
                val nextEpisodeId = episodes.getOrNull(scrollIndex)?.episodeId

                LaunchedEffect(nextEpisodeId, cardStyle) {
                    if (nextEpisodeId != null) lazyListState.animateScrollToItem(scrollIndex)
                }

                val cardHeights = remember { mutableStateMapOf<Long, Int>() }
                val tallestInView by remember(lazyListState) {
                    derivedStateOf {
                        lazyListState.layoutInfo.visibleItemsInfo.maxOfOrNull { cardHeights[it.key] ?: 0 } ?: 0
                    }
                }

                LazyRow(
                    state = lazyListState,
                    modifier = Modifier
                        .animateHeight()
                        .fillMaxWidth()
                        .testTag(ShowDetailsTestTags.CONTINUE_TRACKING_LIST_TEST_TAG),
                    flingBehavior = rememberSnapFlingBehavior(lazyListState, SnapPosition.Start),
                    contentPadding = PaddingValues(horizontal = TvManiacSpacing.medium),
                    horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.xSmall),
                ) {
                    itemsIndexed(
                        items = episodes,
                        key = { _, episode -> episode.episodeId },
                    ) { _, episode ->
                        EpisodeCard(
                            episode = episode,
                            cardStyle = cardStyle,
                            isUpdating = episode.episodeId in updatingEpisodeIds && !episode.isMarkPending,
                            onClick = { onEpisodeClick(episode) },
                            onMarkWatched = { onMarkWatched(episode) },
                            onMarkWatchedLongPress = onMarkWatchedLongPress?.let { { it(episode) } },
                            onMenuItemClick = { onMenuItemClick(episode, it) },
                            modifier = if (cardStyle == ShowDetailsCardStyle.Detailed) {
                                Modifier.layout { measurable, constraints ->
                                    cardHeights[episode.episodeId] = measurable.minIntrinsicHeight(DetailedEpisodeCardWidth.roundToPx())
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
private fun TitleRow(
    cardStyle: ShowDetailsCardStyle,
    cardStyleLabel: String,
    onCardStyleClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = TvManiacSpacing.medium, end = TvManiacSpacing.xxSmall),
    ) {
        Text(
            text = MR.strings.title_continue_tracking.resolve(LocalContext.current),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = TvManiacSpacing.medium, bottom = TvManiacSpacing.small, end = TvManiacSpacing.xxLarge),
        )

        IconButton(
            onClick = onCardStyleClick,
            modifier = Modifier
                .matchParentSize()
                .wrapContentSize(Alignment.CenterEnd, unbounded = true)
                .padding(top = TvManiacSpacing.xxSmall)
                .testTag(ShowDetailsTestTags.CONTINUE_TRACKING_CARD_STYLE_BUTTON_TEST_TAG),
        ) {
            Icon(
                imageVector = when (cardStyle) {
                    ShowDetailsCardStyle.Detailed -> Icons.AutoMirrored.Outlined.List
                    ShowDetailsCardStyle.Compact -> Icons.Outlined.Image
                    ShowDetailsCardStyle.Poster -> Icons.Outlined.GridView
                },
                contentDescription = cardStyleLabel,
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun EpisodeCard(
    episode: ContinueTrackingEpisodeModel,
    cardStyle: ShowDetailsCardStyle,
    isUpdating: Boolean,
    onClick: () -> Unit,
    onMarkWatched: () -> Unit,
    onMarkWatchedLongPress: (() -> Unit)?,
    onMenuItemClick: (EpisodeMenuItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val menuItems = episode.menuItems.map { model ->
        EpisodeRowMenuItem(model.item.name, model.label, model.isDestructive, model.startsGroup) {
            onMenuItemClick(model.item)
        }
    }.toImmutableList()
    val testTag = ShowDetailsTestTags.continueTrackingCard(episode.episodeId)
    val markWatchedTestTag = ShowDetailsTestTags.continueTrackingMarkWatchedButton(episode.episodeId)

    when (cardStyle) {
        ShowDetailsCardStyle.Detailed -> EpisodeRowMenu(
            episodeId = episode.episodeId,
            items = menuItems,
            menuAnchor = DetailedEpisodeCardMenuAnchor,
        ) { _, openMenu ->
            DetailedEpisodeCard(
                imageUrl = episode.imageUrl,
                episodeNumber = episode.episodeNumberFormatted,
                episodeTitle = episode.episodeTitle,
                overview = episode.overview,
                isWatched = episode.isWatched,
                hasAired = episode.hasAired,
                daysUntilAir = episode.daysUntilAir,
                testTag = testTag,
                markWatchedTestTag = markWatchedTestTag,
                menuButtonTestTag = ShowDetailsTestTags.continueTrackingMenuButton(episode.episodeId),
                onClick = onClick,
                onMarkWatched = onMarkWatched,
                modifier = modifier,
                badge = episode.badge?.label,
                airDate = episode.airDate,
                runtime = episode.runtime,
                rating = episode.rating,
                isUpdating = isUpdating,
                onLongClick = openMenu,
                onMenuClick = openMenu,
                onMarkWatchedLongPress = onMarkWatchedLongPress,
            )
        }

        ShowDetailsCardStyle.Compact -> CompactEpisodeCard(
            episodeId = episode.episodeId,
            episodeNumber = episode.episodeNumberFormatted,
            episodeTitle = episode.episodeTitle,
            imageUrl = episode.imageUrl,
            isWatched = episode.isWatched,
            hasAired = episode.hasAired,
            daysUntilAir = episode.daysUntilAir,
            watchedLabel = episode.watchedLabel,
            menuItems = menuItems,
            testTag = testTag,
            markWatchedTestTag = markWatchedTestTag,
            onClick = onClick,
            onMarkWatched = onMarkWatched,
            onMarkWatchedLongPress = onMarkWatchedLongPress,
            isUpdating = isUpdating,
            modifier = modifier,
        )

        ShowDetailsCardStyle.Poster -> EpisodeRowMenu(episodeId = episode.episodeId, items = menuItems) { _, openMenu ->
            PosterEpisodeCard(
                title = episode.episodeTitle,
                episodeNumber = episode.episodeNumberFormatted,
                imageUrl = episode.imageUrl,
                runtime = episode.runtime,
                testTag = testTag,
                onClick = onClick,
                onLongClick = openMenu,
                isWatched = episode.isWatched,
                hasAired = episode.hasAired,
                daysUntilAir = episode.daysUntilAir,
                modifier = modifier,
            )
        }
    }
}

@Composable
private fun Modifier.animateHeight(): Modifier {
    val animationSpec = if (rememberReduceMotionEnabled()) snap() else tween<IntSize>(HEIGHT_ANIMATION_MILLIS)

    return layout { measurable, constraints ->
        val shadowRoom = TvManiacSpacing.medium.roundToPx()
        val row = measurable.measure(constraints)
        layout(row.width, row.height - 2 * shadowRoom) { row.place(0, -shadowRoom) }
    }
        .animateContentSize(animationSpec)
        .padding(vertical = TvManiacSpacing.medium)
}

private const val HEIGHT_ANIMATION_MILLIS = 300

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
        cardStyle = ShowDetailsCardStyle.Detailed,
        cardStyleLabel = "Toggle list style",
        onCardStyleClick = {},
        onEpisodeClick = {},
        onMarkWatched = {},
        onMenuItemClick = { _, _ -> },
    )
}
