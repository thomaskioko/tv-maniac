package com.thomaskioko.tvmaniac.compose.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.theme.Layout
import com.thomaskioko.tvmaniac.compose.theme.TvManiacOpacity
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.compose.util.LocalBlurUnwatchedEnabled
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
                    .height(140.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .then(gestures)
                    .testTag(testTag),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
                shape = MaterialTheme.shapes.medium,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PosterCard(
                        imageUrl = imageUrl,
                        onClick = onClick,
                        onLongClick = openMenu,
                        title = showName,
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
                            showName = showName,
                            onClick = onShowTitleClick,
                            onLongClick = openMenu,
                        )

                        Spacer(modifier = Modifier.height(TvManiacSpacing.xSmall))

                        Text(
                            text = buildString {
                                append(episodeNumber)
                                if (remainingEpisodes > 0) append(" +$remainingEpisodes")
                                runtime?.let { append(" ($it)") }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )

                        episodeTitle?.let { name ->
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
                            val progress = if (totalCount > 0) {
                                watchedCount.toFloat() / totalCount.toFloat()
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
                                trackColor = MaterialTheme.colorScheme.secondary.copy(alpha = TvManiacOpacity.light),
                                strokeCap = StrokeCap.Round,
                            )

                            if (totalCount > 0) {
                                val countText = "$watchedCount/$totalCount"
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
                            .testTag(markWatchedTestTag),
                    )
                }
            }
        }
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
        watchedLabel = null,
        menuItems = persistentListOf(),
        testTag = "",
        markWatchedTestTag = "",
        onClick = {},
        onShowTitleClick = {},
        onMarkWatched = {},
    )
}
