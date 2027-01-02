package com.thomaskioko.tvmaniac.compose.components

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
import com.thomaskioko.tvmaniac.compose.theme.TvManiacOpacity
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.compose.util.LocalBlurUnwatchedEnabled
import com.thomaskioko.tvmaniac.testtags.episodetracking.EpisodeActionsTestTags
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@Composable
public fun BadgeEpisodeRow(
    episodeId: Long,
    showName: String,
    episodeNumber: String,
    remainingEpisodes: Long,
    episodeTitle: String,
    imageUrl: String?,
    premiereLabel: String?,
    newLabel: String?,
    watchedLabel: String?,
    menuItems: ImmutableList<EpisodeRowMenuItem>,
    testTag: String,
    onClick: () -> Unit,
    onShowTitleClick: () -> Unit,
    onMarkWatched: () -> Unit,
    modifier: Modifier = Modifier,
    onMarkWatchedLongPress: (() -> Unit)? = null,
    isUpdating: Boolean = false,
) {
    EpisodeRowMenu(
        episodeId = episodeId,
        items = menuItems,
        modifier = modifier,
        onClick = onClick,
    ) { gestures, openMenu ->
        WatchedRowOverlay(
            watchedLabel = watchedLabel,
            shape = MaterialTheme.shapes.small,
            testTag = EpisodeActionsTestTags.watchedRow(episodeId),
        ) {
            Card(
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .clip(MaterialTheme.shapes.small)
                    .then(gestures)
                    .testTag(testTag),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            ) {
                Row(
                    modifier = Modifier.height(IntrinsicSize.Min),
                    verticalAlignment = Alignment.Top,
                ) {
                    PosterCard(
                        imageUrl = imageUrl,
                        blurContent = LocalBlurUnwatchedEnabled.current,
                        onClick = onClick,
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
                            showName = showName,
                            onClick = onShowTitleClick,
                            onLongClick = openMenu,
                        )

                        Spacer(modifier = Modifier.height(TvManiacSpacing.medium))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.xxSmall),
                        ) {
                            Text(
                                text = episodeNumber,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            if (remainingEpisodes > 0) {
                                Text(
                                    text = "+$remainingEpisodes",
                                    maxLines = 1,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                )
                            }
                        }

                        Text(
                            modifier = Modifier.padding(top = TvManiacSpacing.xxSmall),
                            text = episodeTitle,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = TvManiacOpacity.muted),
                        )

                        Spacer(modifier = Modifier.weight(1f))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.xxSmall),
                        ) {
                            premiereLabel?.let { PremiereBadge(text = it) }
                            newLabel?.let { NewBadge(text = it) }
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
private fun BadgeEpisodeRowPreview() {
    BadgeEpisodeRow(
        episodeId = 123L,
        showName = "The Walking Dead: Daryl Dixon",
        episodeNumber = "S02 | E01",
        remainingEpisodes = 7L,
        episodeTitle = "L'âme Perdue",
        imageUrl = "/still.jpg",
        premiereLabel = null,
        newLabel = "NEW",
        watchedLabel = null,
        menuItems = persistentListOf(),
        testTag = "",
        onClick = {},
        onShowTitleClick = {},
        onMarkWatched = {},
    )
}
