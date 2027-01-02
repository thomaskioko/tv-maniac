package com.thomaskioko.tvmaniac.compose.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.theme.ImageType
import com.thomaskioko.tvmaniac.compose.theme.LocalPosterCornerRadius
import com.thomaskioko.tvmaniac.compose.theme.TvManiacBorder
import com.thomaskioko.tvmaniac.compose.theme.TvManiacOpacity
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.compose.util.LocalHapticFeedbackEnabled
import com.thomaskioko.tvmaniac.testtags.episodetracking.EpisodeActionsTestTags
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@Composable
public fun ProgressEpisodeRow(
    episodeId: Long?,
    showName: String,
    episodeNumber: String,
    remainingEpisodes: Long,
    runtime: String?,
    episodeTitle: String?,
    imageUrl: String?,
    watchedCount: Long,
    totalCount: Long,
    showProgressBar: Boolean,
    timeLeft: String?,
    newSeasonLabel: String?,
    contentDescription: String,
    watchedLabel: String?,
    menuItems: ImmutableList<EpisodeRowMenuItem>,
    testTag: String,
    markWatchedTestTag: String,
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
            shape = MaterialTheme.shapes.medium,
            testTag = episodeId?.let(EpisodeActionsTestTags::watchedRow).orEmpty(),
            modifier = Modifier.padding(horizontal = TvManiacSpacing.xSmall),
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .then(gestures)
                    .semantics { this.contentDescription = contentDescription }
                    .testTag(testTag),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
                shape = MaterialTheme.shapes.medium,
            ) {
                Row(
                    modifier = Modifier.padding(start = TvManiacSpacing.small),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = TvManiacSpacing.xSmall)
                            .clearAndSetSemantics {},
                        horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.medium),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PosterWithBadge(imageUrl = imageUrl, showName = showName, remainingEpisodes = remainingEpisodes)

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.xxxSmall),
                        ) {
                            Text(
                                text = showName,
                                modifier = Modifier.combinedClickable(
                                    onClick = onShowTitleClick,
                                    onLongClick = openMenu,
                                    hapticFeedbackEnabled = LocalHapticFeedbackEnabled.current,
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )

                            EpisodeNumberLine(episodeNumber = episodeNumber, runtime = runtime, newSeasonLabel = newSeasonLabel)

                            episodeTitle?.let { name ->
                                Text(
                                    text = name,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            if (totalCount > 0) {
                                ProgressLine(watchedCount, totalCount, showProgressBar, timeLeft)
                            }
                        }
                    }

                    val markWatchedLabel = markWatchedLabel(isWatched = false)
                    MarkWatchedButton(
                        isWatched = false,
                        isUpdating = isUpdating,
                        onToggle = onMarkWatched,
                        onLongPress = onMarkWatchedLongPress,
                        modifier = Modifier
                            .padding(TvManiacSpacing.small)
                            .semantics { this.contentDescription = markWatchedLabel }
                            .testTag(markWatchedTestTag),
                    )
                }
            }
        }
    }
}

@Composable
private fun PosterWithBadge(
    imageUrl: String?,
    showName: String,
    remainingEpisodes: Long,
) {
    Box {
        Box(
            modifier = Modifier
                .width(60.dp)
                .aspectRatio(ImageType.Poster.aspect)
                .clip(RoundedCornerShape(LocalPosterCornerRadius.current)),
        ) {
            PosterPlaceholder(imageSize = 20.dp, title = showName, titleStyle = MaterialTheme.typography.labelSmall)
            AsyncImageComposable(
                model = imageUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }

        if (remainingEpisodes > 0) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = TvManiacSpacing.xSmall, y = -TvManiacSpacing.xxSmall),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondary,
                border = BorderStroke(TvManiacBorder.thick, MaterialTheme.colorScheme.surface),
            ) {
                Text(
                    text = "$remainingEpisodes",
                    modifier = Modifier
                        .widthIn(min = 24.dp)
                        .padding(horizontal = TvManiacSpacing.xSmall, vertical = TvManiacSpacing.xxSmall),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun EpisodeNumberLine(
    episodeNumber: String,
    runtime: String?,
    newSeasonLabel: String?,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.xSmall),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = episodeNumber,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        runtime?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        newSeasonLabel?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary,
            )
        }
    }
}

@Composable
private fun ProgressLine(
    watchedCount: Long,
    totalCount: Long,
    showProgressBar: Boolean,
    timeLeft: String?,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.xSmall),
    ) {
        if (showProgressBar) {
            LinearProgressIndicator(
                progress = { watchedCount.toFloat() / totalCount.toFloat() },
                modifier = Modifier
                    .weight(1f)
                    .height(4.dp)
                    .clip(MaterialTheme.shapes.small),
                color = MaterialTheme.colorScheme.secondary,
                trackColor = MaterialTheme.colorScheme.secondary.copy(alpha = TvManiacOpacity.light),
                strokeCap = StrokeCap.Round,
            )
        }

        Text(
            text = listOfNotNull("$watchedCount/$totalCount", timeLeft).joinToString(" · "),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun ProgressEpisodeRowPreview() {
    ProgressEpisodeRow(
        episodeId = 101L,
        showName = "Breaking Bad",
        episodeNumber = "S05E14",
        remainingEpisodes = 7L,
        runtime = "47m",
        episodeTitle = "Ozymandias",
        imageUrl = null,
        watchedCount = 55L,
        totalCount = 62L,
        showProgressBar = true,
        timeLeft = "5h 29m left",
        newSeasonLabel = null,
        contentDescription = "",
        watchedLabel = null,
        menuItems = persistentListOf(),
        testTag = "",
        markWatchedTestTag = "",
        onClick = {},
        onShowTitleClick = {},
        onMarkWatched = {},
    )
}
