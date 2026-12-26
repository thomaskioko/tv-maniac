package com.thomaskioko.tvmaniac.continuewatching.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.components.EpisodeRowMenu
import com.thomaskioko.tvmaniac.compose.components.EpisodeRowMenuItem
import com.thomaskioko.tvmaniac.compose.components.MarkWatchedButton
import com.thomaskioko.tvmaniac.compose.components.NewBadge
import com.thomaskioko.tvmaniac.compose.components.PosterCard
import com.thomaskioko.tvmaniac.compose.components.PremiereBadge
import com.thomaskioko.tvmaniac.compose.components.TextTitlePill
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.components.WatchedRowOverlay
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.compose.util.LocalBlurUnwatchedEnabled
import com.thomaskioko.tvmaniac.continuewatching.presenter.model.EpisodeBadge
import com.thomaskioko.tvmaniac.continuewatching.presenter.model.UpNextEpisodeItem
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeMenuItem
import com.thomaskioko.tvmaniac.testtags.episodetracking.EpisodeActionsTestTags
import com.thomaskioko.tvmaniac.testtags.myshows.MyShowsTestTags
import kotlinx.collections.immutable.toImmutableList

@Composable
internal fun ContinueWatchingUpNextListItem(
    item: UpNextEpisodeItem,
    premiereLabel: String,
    newLabel: String,
    onItemClicked: (Long, Long) -> Unit,
    onShowTitleClicked: (Long) -> Unit,
    onMarkWatched: () -> Unit,
    onMenuItemClick: (EpisodeMenuItem) -> Unit,
    modifier: Modifier = Modifier,
    onMarkWatchedLongPress: (() -> Unit)? = null,
    isUpdating: Boolean = false,
) {
    val menuItems = item.menuItems.map { model ->
        EpisodeRowMenuItem(model.item.name, model.label, model.isDestructive, model.startsGroup) { onMenuItemClick(model.item) }
    }.toImmutableList()

    EpisodeRowMenu(
        episodeId = item.episodeId,
        items = menuItems,
        modifier = modifier,
        onClick = { onItemClicked(item.showId, item.episodeId) },
    ) { gestures, openMenu ->
        WatchedRowOverlay(
            watchedLabel = item.watchedLabel,
            shape = MaterialTheme.shapes.small,
            testTag = EpisodeActionsTestTags.watchedRow(item.episodeId),
        ) {
            Card(
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .clip(MaterialTheme.shapes.small)
                    .then(gestures)
                    .testTag(MyShowsTestTags.showCard(item.showId)),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            ) {
                Row(
                    modifier = Modifier.height(IntrinsicSize.Min),
                    verticalAlignment = Alignment.Top,
                ) {
                    PosterCard(
                        imageUrl = item.stillImage ?: item.showPoster,
                        blurContent = LocalBlurUnwatchedEnabled.current,
                        onLongClick = openMenu,
                        modifier = Modifier
                            .width(100.dp)
                            .aspectRatio(0.8f),
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(vertical = TvManiacSpacing.xSmall, horizontal = TvManiacSpacing.medium),
                    ) {
                        TextTitlePill(
                            showName = item.showName,
                            onClick = { onShowTitleClicked(item.showId) },
                            onLongClick = openMenu,
                        )

                        Spacer(modifier = Modifier.height(TvManiacSpacing.medium))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.xxSmall),
                        ) {
                            Text(
                                text = item.episodeNumberFormatted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            if (item.remainingEpisodes > 0) {
                                Text(
                                    text = "+${item.remainingEpisodes}",
                                    maxLines = 1,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                )
                            }
                        }

                        Text(
                            modifier = Modifier.padding(top = TvManiacSpacing.xxSmall),
                            text = item.episodeTitle,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                        )

                        Spacer(modifier = Modifier.weight(1f))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.xxSmall),
                        ) {
                            when (item.badge) {
                                EpisodeBadge.PREMIERE -> PremiereBadge(text = premiereLabel)
                                EpisodeBadge.NEW -> NewBadge(text = newLabel)
                                null -> {}
                            }
                        }
                    }

                    MarkWatchedButton(
                        isWatched = false,
                        isUpdating = isUpdating,
                        onToggle = onMarkWatched,
                        onLongPress = onMarkWatchedLongPress,
                        modifier = Modifier
                            .align(Alignment.CenterVertically)
                            .padding(TvManiacSpacing.small),
                    )
                }
            }
        }
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun ContinueWatchingUpNextListItemPreview() {
    ContinueWatchingUpNextListItem(
        item = UpNextEpisodeItem(
            showId = 1L,
            showName = "The Walking Dead: Daryl Dixon",
            showPoster = "/poster.jpg",
            episodeId = 123L,
            episodeTitle = "L'âme Perdue",
            episodeNumberFormatted = "S02 | E01",
            seasonId = 1L,
            seasonNumber = 2,
            episodeNumber = 1,
            runtime = "45 min",
            stillImage = "/still.jpg",
            overview = "Daryl washes ashore in France.",
            remainingEpisodes = 7,
        ),
        premiereLabel = "PREMIERE",
        newLabel = "NEW",
        onItemClicked = { _, _ -> },
        onShowTitleClicked = {},
        onMarkWatched = {},
        onMenuItemClick = {},
    )
}
