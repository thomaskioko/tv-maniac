package com.thomaskioko.tvmaniac.compose.components

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.theme.LocalLandscapeWidthScale
import com.thomaskioko.tvmaniac.compose.theme.TvManiacElevation
import com.thomaskioko.tvmaniac.compose.theme.TvManiacIconSize
import com.thomaskioko.tvmaniac.compose.theme.TvManiacOpacity
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.compose.util.LocalBlurUnwatchedEnabled
import com.thomaskioko.tvmaniac.compose.util.LocalHapticFeedbackEnabled
import com.thomaskioko.tvmaniac.i18n.MR
import com.thomaskioko.tvmaniac.i18n.day_label
import com.thomaskioko.tvmaniac.i18n.label_action_more
import com.thomaskioko.tvmaniac.i18n.label_tbd
import com.thomaskioko.tvmaniac.i18n.label_watched
import com.thomaskioko.tvmaniac.i18n.resolve
import com.thomaskioko.tvmaniac.i18n.title_go_to_episode

@Composable
public fun PosterEpisodeCard(
    title: String,
    episodeNumber: String,
    imageUrl: String?,
    runtime: String?,
    testTag: String,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    isWatched: Boolean = false,
    hasAired: Boolean = true,
    daysUntilAir: Int? = null,
) {
    val longClickLabel = MR.strings.label_action_more.resolve(LocalContext.current)

    Card(
        modifier = modifier
            .width(300.dp * LocalLandscapeWidthScale.current)
            .height(160.dp * LocalLandscapeWidthScale.current),
        shape = MaterialTheme.shapes.small,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = TvManiacElevation.medium),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .combinedClickable(
                    onClickLabel = MR.strings.title_go_to_episode.resolve(LocalContext.current),
                    onClick = onClick,
                    onLongClickLabel = onLongClick?.let { longClickLabel },
                    onLongClick = onLongClick,
                    hapticFeedbackEnabled = LocalHapticFeedbackEnabled.current,
                )
                .testTag(testTag),
        ) {
            if (imageUrl.isNullOrEmpty()) PosterPlaceholder()

            AsyncImageComposable(
                model = imageUrl,
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(MaterialTheme.shapes.small),
                contentScale = ContentScale.Crop,
                blurContent = LocalBlurUnwatchedEnabled.current && !isWatched,
            )

            val scrimColor = TvManiacTheme.colorScheme.scrim
            val brush = remember(scrimColor) {
                Brush.verticalGradient(
                    listOf(
                        Color.Transparent,
                        scrimColor.copy(alpha = TvManiacOpacity.muted),
                    ),
                    startY = 0f,
                    endY = 400f,
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(brush),
            )

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(TvManiacSpacing.small),
                verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.xxSmall),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TvManiacTheme.colorScheme.onScrim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Text(
                    text = episodeNumber,
                    style = MaterialTheme.typography.labelLarge,
                    color = TvManiacTheme.colorScheme.onScrim.copy(alpha = TvManiacOpacity.strong),
                    maxLines = 1,
                )
            }

            if (isWatched) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(TvManiacSpacing.xSmall)
                        .size(TvManiacSpacing.large)
                        .background(TvManiacTheme.colorScheme.success, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = MR.strings.label_watched.resolve(LocalContext.current),
                        modifier = Modifier.size(TvManiacIconSize.small),
                        tint = TvManiacTheme.colorScheme.scrim,
                    )
                }
            }

            val timeLabel = if (hasAired) runtime else airCountdownLabel(daysUntilAir)
            timeLabel?.let { label ->
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(TvManiacSpacing.xSmall)
                        .background(
                            scrimColor.copy(alpha = 0.6f),
                            shape = MaterialTheme.shapes.small,
                        )
                        .padding(horizontal = TvManiacSpacing.xSmall, vertical = TvManiacSpacing.xxxSmall),
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = TvManiacTheme.colorScheme.onScrim,
                    )
                }
            }
        }
    }
}

@Composable
private fun airCountdownLabel(daysUntilAir: Int?): String = if (daysUntilAir != null && daysUntilAir > 0) {
    "$daysUntilAir ${pluralStringResource(MR.plurals.day_label.resourceId, daysUntilAir)}"
} else {
    MR.strings.label_tbd.resolve(LocalContext.current)
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun PosterEpisodeCardPreview() {
    PosterEpisodeCard(
        modifier = Modifier.wrapContentSize(),
        title = "The Walking Dead: Daryl Dixon",
        episodeNumber = "S02E01",
        imageUrl = "/still.jpg",
        runtime = "45 min",
        testTag = "",
        onClick = {},
        onLongClick = {},
    )
}
