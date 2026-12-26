package com.thomaskioko.tvmaniac.ui.upnext

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.components.EpisodeRowMenu
import com.thomaskioko.tvmaniac.compose.components.EpisodeRowMenuItem
import com.thomaskioko.tvmaniac.compose.components.MarkWatchedButton
import com.thomaskioko.tvmaniac.compose.components.PosterCard
import com.thomaskioko.tvmaniac.compose.components.TextTitlePill
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.components.WatchedRowOverlay
import com.thomaskioko.tvmaniac.compose.theme.Layout
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.compose.util.LocalBlurUnwatchedEnabled
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeMenuItem
import com.thomaskioko.tvmaniac.presentation.upnext.model.UpNextEpisodeUiModel
import com.thomaskioko.tvmaniac.testtags.episodetracking.EpisodeActionsTestTags
import com.thomaskioko.tvmaniac.testtags.upnext.UpNextTestTags
import com.thomaskioko.tvmaniac.ui.upnext.preview.UpNextEpisodePreviewParameterProvider
import kotlinx.collections.immutable.toImmutableList

@Composable
internal fun UpNextListItem(
    item: UpNextEpisodeUiModel,
    onItemClicked: (Long) -> Unit,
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
        onClick = { onItemClicked(item.showId) },
    ) { gestures, openMenu ->
        WatchedRowOverlay(
            watchedLabel = item.watchedLabel,
            shape = MaterialTheme.shapes.medium,
            testTag = item.episodeId?.let(EpisodeActionsTestTags::watchedRow).orEmpty(),
            modifier = Modifier.padding(horizontal = TvManiacSpacing.xSmall),
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .then(gestures)
                    .testTag(UpNextTestTags.episodeRow(item.showId)),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
                shape = MaterialTheme.shapes.medium,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PosterCard(
                        imageUrl = item.imageUrl,
                        onClick = { onItemClicked(item.showId) },
                        onLongClick = openMenu,
                        title = item.showName,
                        imageWidth = Layout.posterWidthFixed,
                        aspectRatio = 100f / 140f,
                        blurContent = LocalBlurUnwatchedEnabled.current,
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(
                                start = TvManiacSpacing.small,
                                end = TvManiacSpacing.xxSmall,
                                top = TvManiacSpacing.small,
                                bottom = TvManiacSpacing.small,
                            ),
                    ) {
                        TextTitlePill(
                            showName = item.showName,
                            onClick = { onShowTitleClicked(item.showId) },
                            onLongClick = openMenu,
                        )

                        Spacer(modifier = Modifier.height(TvManiacSpacing.xSmall))

                        Text(
                            text = buildString {
                                append(item.formattedEpisodeNumber)
                                if (item.remainingEpisodes > 0) append(" +${item.remainingEpisodes}")
                                item.formattedRuntime?.let { append(" ($it)") }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )

                        item.episodeName?.let { name ->
                            Spacer(modifier = Modifier.height(TvManiacSpacing.xxxSmall))
                            Text(
                                text = name,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.xSmall),
                        ) {
                            val progress = if (item.totalCount > 0) {
                                item.watchedCount.toFloat() / item.totalCount.toFloat()
                            } else {
                                0f
                            }

                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(4.dp)
                                    .clip(MaterialTheme.shapes.small),
                                color = MaterialTheme.colorScheme.secondary,
                                trackColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f),
                                strokeCap = StrokeCap.Round,
                            )

                            if (item.totalCount > 0) {
                                val countText = "${item.watchedCount}/${item.totalCount}"
                                Text(
                                    text = countText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    MarkWatchedButton(
                        isWatched = false,
                        isUpdating = isUpdating,
                        onToggle = onMarkWatched,
                        onLongPress = onMarkWatchedLongPress,
                        modifier = Modifier
                            .padding(TvManiacSpacing.small)
                            .testTag(UpNextTestTags.watchedButton(item.showId)),
                    )
                }
            }
        }
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun UpNextListItemPreview(
    @PreviewParameter(UpNextEpisodePreviewParameterProvider::class) item: UpNextEpisodeUiModel,
) {
    Box(
        modifier = Modifier.wrapContentSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        UpNextListItem(
            item = item,
            onItemClicked = {},
            onShowTitleClicked = {},
            onMarkWatched = {},
            onMenuItemClick = {},
        )
    }
}
