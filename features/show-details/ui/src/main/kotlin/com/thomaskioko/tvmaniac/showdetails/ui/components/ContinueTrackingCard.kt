package com.thomaskioko.tvmaniac.showdetails.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.components.EpisodeRowMenu
import com.thomaskioko.tvmaniac.compose.components.EpisodeRowMenuItem
import com.thomaskioko.tvmaniac.compose.components.MarkWatchedButton
import com.thomaskioko.tvmaniac.compose.components.PosterCard
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.components.WatchedRowOverlay
import com.thomaskioko.tvmaniac.compose.theme.TvManiacElevation
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.compose.util.LocalBlurUnwatchedEnabled
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeMenuItem
import com.thomaskioko.tvmaniac.i18n.MR
import com.thomaskioko.tvmaniac.i18n.day_label
import com.thomaskioko.tvmaniac.i18n.label_tbd
import com.thomaskioko.tvmaniac.i18n.resolve
import com.thomaskioko.tvmaniac.i18n.title_go_to_episode
import com.thomaskioko.tvmaniac.presenter.showdetails.model.ContinueTrackingEpisodeModel
import com.thomaskioko.tvmaniac.testtags.episodetracking.EpisodeActionsTestTags
import com.thomaskioko.tvmaniac.testtags.showdetails.ShowDetailsTestTags
import kotlinx.collections.immutable.toImmutableList

@Composable
internal fun ContinueTrackingCard(
    episode: ContinueTrackingEpisodeModel,
    onMarkWatched: () -> Unit,
    onMenuItemClick: (EpisodeMenuItem) -> Unit,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
    onMarkWatchedLongPress: (() -> Unit)? = null,
    isUpdating: Boolean = false,
) {
    val menuItems = episode.menuItems.map { model ->
        EpisodeRowMenuItem(model.item.name, model.label, model.isDestructive, model.startsGroup) { onMenuItemClick(model.item) }
    }.toImmutableList()

    val tapLabel = MR.strings.title_go_to_episode.resolve(LocalContext.current)

    EpisodeRowMenu(episodeId = episode.episodeId, items = menuItems, onClick = onClick) { gestures, openMenu ->
        WatchedRowOverlay(
            watchedLabel = episode.watchedLabel,
            shape = MaterialTheme.shapes.medium,
            testTag = EpisodeActionsTestTags.watchedRow(episode.episodeId),
        ) {
            Card(
                modifier = modifier
                    .width(300.dp)
                    .height(120.dp),
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = TvManiacElevation.medium),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .semantics { onClick(label = tapLabel, action = null) }
                        .then(gestures)
                        .testTag(ShowDetailsTestTags.continueTrackingCard(episode.episodeId)),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PosterCard(
                        imageUrl = episode.imageUrl,
                        imageWidth = 100.dp,
                        blurContent = LocalBlurUnwatchedEnabled.current && !episode.isWatched,
                        onClick = onClick,
                        onLongClick = openMenu,
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = TvManiacSpacing.small),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = episode.episodeNumberFormatted,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )

                        Text(
                            text = episode.episodeTitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = TvManiacSpacing.xxSmall),
                        )
                    }

                    if (episode.hasAired) {
                        MarkWatchedButton(
                            isWatched = episode.isWatched,
                            isUpdating = isUpdating && !episode.isMarkPending,
                            onToggle = onMarkWatched,
                            onLongPress = onMarkWatchedLongPress,
                            modifier = Modifier
                                .padding(end = TvManiacSpacing.small)
                                .semantics { selected = episode.isWatched }
                                .testTag(ShowDetailsTestTags.continueTrackingMarkWatchedButton(episode.episodeId)),
                        )
                    } else {
                        val daysUntilAir = episode.daysUntilAir
                        if (daysUntilAir != null && daysUntilAir > 0) {
                            Column(
                                modifier = Modifier.padding(end = TvManiacSpacing.small),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = daysUntilAir.toString(),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = pluralStringResource(
                                        MR.plurals.day_label.resourceId,
                                        daysUntilAir,
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        } else {
                            Text(
                                text = MR.strings.label_tbd.resolve(LocalContext.current),
                                modifier = Modifier.padding(end = TvManiacSpacing.small),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun ContinueTrackingCardPreview() {
    ContinueTrackingCard(
        episode = ContinueTrackingEpisodeModel(
            episodeId = 123L,
            seasonId = 1L,
            showId = 1L,
            episodeNumber = 3,
            seasonNumber = 2,
            episodeNumberFormatted = "S02 | E03",
            episodeTitle = "Re:start",
            imageUrl = "/still.jpg",
            isWatched = false,
            daysUntilAir = null,
            hasAired = true,
        ),
        onMarkWatched = {},
        onMenuItemClick = {},
    )
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun ContinueTrackingCardWatchedPreview() {
    ContinueTrackingCard(
        episode = ContinueTrackingEpisodeModel(
            episodeId = 123L,
            seasonId = 1L,
            showId = 1L,
            episodeNumber = 2,
            seasonNumber = 2,
            episodeNumberFormatted = "S02 | E02",
            episodeTitle = "Previous Episode",
            imageUrl = "/still.jpg",
            isWatched = true,
            daysUntilAir = null,
            hasAired = true,
        ),
        onMarkWatched = {},
        onMenuItemClick = {},
    )
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun ContinueTrackingCardFuturePreview() {
    ContinueTrackingCard(
        episode = ContinueTrackingEpisodeModel(
            episodeId = 123L,
            seasonId = 1L,
            showId = 1L,
            episodeNumber = 5,
            seasonNumber = 2,
            episodeNumberFormatted = "S02 | E05",
            episodeTitle = "Upcoming Episode",
            imageUrl = "/still.jpg",
            isWatched = false,
            daysUntilAir = 7,
            hasAired = false,
        ),
        onMarkWatched = {},
        onMenuItemClick = {},
    )
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun ContinueTrackingCardUnknownAirDatePreview() {
    ContinueTrackingCard(
        episode = ContinueTrackingEpisodeModel(
            episodeId = 123L,
            seasonId = 1L,
            showId = 1L,
            episodeNumber = 6,
            seasonNumber = 2,
            episodeNumberFormatted = "S02 | E06",
            episodeTitle = "Unknown Air Date",
            imageUrl = "/still.jpg",
            isWatched = false,
            daysUntilAir = null,
            hasAired = false,
        ),
        onMarkWatched = {},
        onMenuItemClick = {},
    )
}
