package com.thomaskioko.tvmaniac.seasondetails.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.components.EpisodeRowMenu
import com.thomaskioko.tvmaniac.compose.components.EpisodeRowMenuItem
import com.thomaskioko.tvmaniac.compose.components.MarkWatchedButton
import com.thomaskioko.tvmaniac.compose.components.PosterCard
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.compose.util.LocalBlurUnwatchedEnabled
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeMenuItem
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeMenuItemModel
import com.thomaskioko.tvmaniac.i18n.MR
import com.thomaskioko.tvmaniac.i18n.day_label
import com.thomaskioko.tvmaniac.i18n.label_tbd
import com.thomaskioko.tvmaniac.i18n.resolve
import com.thomaskioko.tvmaniac.seasondetails.ui.episodeDetailsModel
import com.thomaskioko.tvmaniac.testtags.seasondetails.SeasonDetailsTestTags
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList

@Composable
internal fun EpisodeItem(
    imageUrl: String?,
    title: String,
    episodeOverview: String,
    isWatched: Boolean,
    isProcessing: Boolean,
    hasAired: Boolean,
    onWatchedToggle: () -> Unit,
    onMenuItemClick: (EpisodeMenuItem) -> Unit,
    modifier: Modifier = Modifier,
    episodeId: Long? = null,
    daysUntilAir: Int? = null,
    shape: Shape = MaterialTheme.shapes.small,
    onEpisodeClicked: () -> Unit = {},
    onWatchedLongPress: (() -> Unit)? = null,
    episodeMenuItems: ImmutableList<EpisodeMenuItemModel> = persistentListOf(),
) {
    val menuItems = episodeMenuItems.map { model ->
        EpisodeRowMenuItem(model.item.name, model.label, model.isDestructive, model.startsGroup) { onMenuItemClick(model.item) }
    }.toImmutableList()

    EpisodeRowMenu(episodeId = episodeId, items = menuItems, onClick = onEpisodeClicked) { gestures, openMenu ->
        Card(
            shape = shape,
            modifier = modifier
                .clip(shape)
                .then(gestures),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface,
            ),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PosterCard(
                    imageUrl = imageUrl,
                    blurContent = LocalBlurUnwatchedEnabled.current && !isWatched,
                    onClick = onEpisodeClicked,
                    onLongClick = openMenu,
                    modifier = Modifier
                        .width(100.dp)
                        .aspectRatio(0.8f),
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = TvManiacSpacing.xxSmall, horizontal = TvManiacSpacing.xSmall),
                ) {
                    Text(
                        text = title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(vertical = TvManiacSpacing.xxSmall),
                    )

                    Text(
                        text = episodeOverview,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier,
                    )
                }

                if (hasAired) {
                    val toggleTag = episodeId?.let {
                        if (isWatched) {
                            SeasonDetailsTestTags.markEpisodeUnwatchedButton(it)
                        } else {
                            SeasonDetailsTestTags.markEpisodeWatchedButton(it)
                        }
                    }

                    MarkWatchedButton(
                        isWatched = isWatched,
                        isUpdating = isProcessing,
                        onToggle = onWatchedToggle,
                        onLongPress = onWatchedLongPress,
                        modifier = Modifier
                            .padding(TvManiacSpacing.small)
                            .let { if (toggleTag != null) it.testTag(toggleTag) else it },
                    )
                } else if (daysUntilAir != null && daysUntilAir > 0) {
                    Column(
                        modifier = Modifier.padding(TvManiacSpacing.small),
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
                        modifier = Modifier.padding(TvManiacSpacing.small),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun WatchlistRowItemPreview() {
    EpisodeItem(
        title = episodeDetailsModel.episodeNumberTitle,
        episodeOverview = episodeDetailsModel.overview,
        imageUrl = episodeDetailsModel.imageUrl,
        isWatched = false,
        isProcessing = false,
        hasAired = true,
        onWatchedToggle = {},
        onMenuItemClick = {},
        onEpisodeClicked = {},
    )
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun WatchlistRowItemWatchedPreview() {
    EpisodeItem(
        title = episodeDetailsModel.episodeNumberTitle,
        episodeOverview = episodeDetailsModel.overview,
        imageUrl = episodeDetailsModel.imageUrl,
        isWatched = true,
        isProcessing = false,
        hasAired = true,
        onWatchedToggle = {},
        onMenuItemClick = {},
        onEpisodeClicked = {},
    )
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun EpisodeItemFuturePreview() {
    EpisodeItem(
        title = episodeDetailsModel.episodeNumberTitle,
        episodeOverview = episodeDetailsModel.overview,
        imageUrl = episodeDetailsModel.imageUrl,
        isWatched = false,
        isProcessing = false,
        hasAired = false,
        daysUntilAir = 7,
        onWatchedToggle = {},
        onMenuItemClick = {},
        onEpisodeClicked = {},
    )
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun EpisodeItemUnknownAirDatePreview() {
    EpisodeItem(
        title = episodeDetailsModel.episodeNumberTitle,
        episodeOverview = episodeDetailsModel.overview,
        imageUrl = episodeDetailsModel.imageUrl,
        isWatched = false,
        isProcessing = false,
        hasAired = false,
        onWatchedToggle = {},
        onMenuItemClick = {},
        onEpisodeClicked = {},
    )
}
