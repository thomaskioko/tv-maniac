package com.thomaskioko.tvmaniac.compose.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.theme.TvManiacElevation
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.compose.util.LocalBlurUnwatchedEnabled
import com.thomaskioko.tvmaniac.i18n.MR
import com.thomaskioko.tvmaniac.i18n.day_label
import com.thomaskioko.tvmaniac.i18n.label_tbd
import com.thomaskioko.tvmaniac.i18n.resolve
import com.thomaskioko.tvmaniac.i18n.title_go_to_episode
import com.thomaskioko.tvmaniac.testtags.episodetracking.EpisodeActionsTestTags
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@Composable
public fun CompactEpisodeCard(
    episodeId: Long,
    episodeNumber: String,
    episodeTitle: String,
    imageUrl: String?,
    isWatched: Boolean,
    hasAired: Boolean,
    daysUntilAir: Int?,
    watchedLabel: String?,
    menuItems: ImmutableList<EpisodeRowMenuItem>,
    testTag: String,
    markWatchedTestTag: String,
    onClick: () -> Unit,
    onMarkWatched: () -> Unit,
    modifier: Modifier = Modifier,
    onMarkWatchedLongPress: (() -> Unit)? = null,
    isUpdating: Boolean = false,
    showName: String? = null,
    onLongClick: (() -> Unit)? = null,
) {
    val tapLabel = MR.strings.title_go_to_episode.resolve(LocalContext.current)

    EpisodeRowMenu(episodeId = episodeId, items = menuItems, onClick = onClick, onLongClick = onLongClick) { gestures, openMenu ->
        WatchedRowOverlay(
            watchedLabel = watchedLabel,
            shape = MaterialTheme.shapes.medium,
            testTag = EpisodeActionsTestTags.watchedRow(episodeId),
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
                        .testTag(testTag),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PosterCard(
                        imageUrl = imageUrl,
                        imageWidth = 100.dp,
                        blurContent = LocalBlurUnwatchedEnabled.current && !isWatched,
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
                            text = showName ?: episodeNumber,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )

                        Text(
                            text = if (showName == null) episodeTitle else "$episodeNumber · $episodeTitle",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = TvManiacSpacing.xxSmall),
                        )
                    }

                    if (hasAired) {
                        val checkLabel = markWatchedLabel(isWatched)

                        MarkWatchedButton(
                            isWatched = isWatched,
                            isUpdating = isUpdating,
                            onToggle = onMarkWatched,
                            onLongPress = onMarkWatchedLongPress,
                            modifier = Modifier
                                .padding(end = TvManiacSpacing.small)
                                .semantics {
                                    contentDescription = checkLabel
                                    selected = isWatched
                                }
                                .testTag(markWatchedTestTag),
                        )
                    } else {
                        EpisodeAirCountdown(
                            daysUntilAir = daysUntilAir,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .padding(end = TvManiacSpacing.small)
                                .widthIn(max = COUNTDOWN_MAX_WIDTH),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun EpisodeAirCountdown(
    daysUntilAir: Int?,
    color: Color,
    modifier: Modifier = Modifier,
) {
    if (daysUntilAir != null && daysUntilAir > 0) {
        Column(
            modifier = modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = daysUntilAir.toString(),
                style = MaterialTheme.typography.titleLarge,
                color = color,
            )
            Text(
                text = pluralStringResource(
                    MR.plurals.day_label.resourceId,
                    daysUntilAir,
                ),
                style = MaterialTheme.typography.labelSmall,
                color = color,
            )
        }
    } else {
        Text(
            text = MR.strings.label_tbd.resolve(LocalContext.current),
            modifier = modifier,
            style = MaterialTheme.typography.titleSmall,
            color = color,
            textAlign = TextAlign.Center,
        )
    }
}

private val COUNTDOWN_MAX_WIDTH = 88.dp

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun CompactEpisodeCardPreview() {
    CompactEpisodeCard(
        episodeId = 123L,
        episodeNumber = "S02 | E03",
        episodeTitle = "Re:start",
        imageUrl = "/still.jpg",
        isWatched = false,
        hasAired = true,
        daysUntilAir = null,
        watchedLabel = null,
        menuItems = persistentListOf(),
        testTag = "",
        markWatchedTestTag = "",
        onClick = {},
        onMarkWatched = {},
    )
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun CompactEpisodeCardWatchedPreview() {
    CompactEpisodeCard(
        episodeId = 123L,
        episodeNumber = "S02 | E02",
        episodeTitle = "Previous Episode",
        imageUrl = "/still.jpg",
        isWatched = true,
        hasAired = true,
        daysUntilAir = null,
        watchedLabel = null,
        menuItems = persistentListOf(),
        testTag = "",
        markWatchedTestTag = "",
        onClick = {},
        onMarkWatched = {},
    )
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun CompactEpisodeCardFuturePreview() {
    CompactEpisodeCard(
        episodeId = 123L,
        episodeNumber = "S02 | E05",
        episodeTitle = "Upcoming Episode",
        imageUrl = "/still.jpg",
        isWatched = false,
        hasAired = false,
        daysUntilAir = 7,
        watchedLabel = null,
        menuItems = persistentListOf(),
        testTag = "",
        markWatchedTestTag = "",
        onClick = {},
        onMarkWatched = {},
    )
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun CompactEpisodeCardUnknownAirDatePreview() {
    CompactEpisodeCard(
        episodeId = 123L,
        episodeNumber = "S02 | E06",
        episodeTitle = "Unknown Air Date",
        imageUrl = "/still.jpg",
        isWatched = false,
        hasAired = false,
        daysUntilAir = null,
        watchedLabel = null,
        menuItems = persistentListOf(),
        testTag = "",
        markWatchedTestTag = "",
        onClick = {},
        onMarkWatched = {},
    )
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun CompactEpisodeCardShowNamePreview() {
    CompactEpisodeCard(
        episodeId = 123L,
        episodeNumber = "S02 | E03",
        episodeTitle = "Re:start",
        imageUrl = "/still.jpg",
        isWatched = false,
        hasAired = true,
        daysUntilAir = null,
        watchedLabel = null,
        menuItems = persistentListOf(),
        testTag = "",
        markWatchedTestTag = "",
        onClick = {},
        onMarkWatched = {},
        showName = "The Walking Dead: Daryl Dixon",
    )
}
