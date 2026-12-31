package com.thomaskioko.tvmaniac.compose.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.theme.ImageDimens
import com.thomaskioko.tvmaniac.compose.theme.TvManiacElevation
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.compose.util.LocalBlurUnwatchedEnabled
import com.thomaskioko.tvmaniac.compose.util.LocalHapticFeedbackEnabled
import com.thomaskioko.tvmaniac.i18n.MR
import com.thomaskioko.tvmaniac.i18n.label_action_more
import com.thomaskioko.tvmaniac.i18n.label_episode_action_mark_unwatched
import com.thomaskioko.tvmaniac.i18n.label_episode_action_mark_watched
import com.thomaskioko.tvmaniac.i18n.resolve
import com.thomaskioko.tvmaniac.i18n.title_go_to_episode

public val DetailedEpisodeCardWidth: Dp = 300.dp

public val DetailedEpisodeCardMenuAnchor: Modifier = Modifier
    .wrapContentSize(Alignment.BottomEnd)
    .padding(end = TvManiacSpacing.medium, bottom = TvManiacSpacing.small)
    .size(TvManiacSpacing.xxLarge)

@Composable
public fun DetailedEpisodeCard(
    imageUrl: String?,
    episodeNumber: String,
    episodeTitle: String,
    overview: String?,
    isWatched: Boolean,
    hasAired: Boolean,
    daysUntilAir: Int?,
    testTag: String,
    markWatchedTestTag: String,
    menuButtonTestTag: String,
    onClick: () -> Unit,
    onMarkWatched: () -> Unit,
    modifier: Modifier = Modifier,
    showName: String? = null,
    badge: String? = null,
    airDate: String? = null,
    runtime: String? = null,
    rating: Double? = null,
    isUpdating: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    onMenuClick: (() -> Unit)? = null,
    onMarkWatchedLongPress: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val moreLabel = MR.strings.label_action_more.resolve(context)

    Surface(
        modifier = modifier
            .width(DetailedEpisodeCardWidth)
            .heightIn(min = CARD_MIN_HEIGHT),
        shape = MaterialTheme.shapes.large,
        color = TvManiacTheme.colorScheme.grey,
        contentColor = TvManiacTheme.colorScheme.onScrim,
        shadowElevation = TvManiacElevation.medium,
    ) {
        Box(
            modifier = Modifier
                .combinedClickable(
                    onClickLabel = MR.strings.title_go_to_episode.resolve(context),
                    onClick = onClick,
                    onLongClickLabel = onLongClick?.let { moreLabel },
                    onLongClick = onLongClick,
                    hapticFeedbackEnabled = LocalHapticFeedbackEnabled.current,
                )
                .testTag(testTag),
            propagateMinConstraints = true,
        ) {
            BlurredBackground(imageUrl = imageUrl, modifier = Modifier.matchParentSize())

            Column(verticalArrangement = Arrangement.SpaceBetween) {
                Column {
                    FadingImage(
                        imageUrl = imageUrl,
                        isHidden = LocalBlurUnwatchedEnabled.current && !isWatched,
                    )

                    Column(
                        modifier = Modifier.padding(
                            start = TvManiacSpacing.medium,
                            end = TvManiacSpacing.medium,
                            top = TvManiacSpacing.small,
                        ),
                        verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.xxSmall),
                    ) {
                        NumberLine(badge = badge, isWatched = isWatched, episodeNumber = episodeNumber, airDate = airDate)

                        Text(
                            text = showName ?: episodeTitle,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )

                        Column {
                            showName?.let { OverviewText(text = episodeTitle, lines = 1) }
                            OverviewText(text = overview.orEmpty(), lines = if (showName == null) OVERVIEW_LINES else OVERVIEW_LINES - 1)
                        }
                    }
                }

                Row(
                    modifier = Modifier.padding(
                        start = TvManiacSpacing.medium,
                        end = TvManiacSpacing.medium,
                        bottom = TvManiacSpacing.small,
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FlowRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        itemVerticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier.width(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.xxSmall),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (hasAired) {
                                CardCheck(
                                    isWatched = isWatched,
                                    isUpdating = isUpdating,
                                    onClick = onMarkWatched,
                                    onLongClick = onMarkWatchedLongPress,
                                    modifier = Modifier.testTag(markWatchedTestTag),
                                )
                            } else {
                                EpisodeAirCountdown(
                                    daysUntilAir = daysUntilAir,
                                    color = TvManiacTheme.colorScheme.onScrim,
                                    modifier = Modifier
                                        .sizeIn(minWidth = TvManiacSpacing.xxLarge, minHeight = TvManiacSpacing.xxLarge)
                                        .wrapContentSize(),
                                )
                            }

                            runtime?.let { Text(text = it, style = MaterialTheme.typography.labelMedium) }
                        }

                        rating?.let { Score(rating = it) }
                    }

                    IconButton(
                        onClick = { onMenuClick?.invoke() },
                        enabled = onMenuClick != null,
                        colors = IconButtonDefaults.iconButtonColors(
                            contentColor = TvManiacTheme.colorScheme.onScrim,
                            disabledContentColor = TvManiacTheme.colorScheme.onScrim,
                        ),
                        modifier = Modifier
                            .size(TvManiacSpacing.xxLarge)
                            .testTag(menuButtonTestTag),
                    ) {
                        Icon(imageVector = Icons.Filled.MoreHoriz, contentDescription = moreLabel)
                    }
                }
            }
        }
    }
}

@Composable
private fun BlurredBackground(imageUrl: String?, modifier: Modifier = Modifier) {
    Box(modifier = modifier) {
        AsyncImageComposable(
            model = imageUrl,
            contentDescription = null,
            modifier = Modifier
                .fillMaxSize()
                .scale(BACKGROUND_OVERSCAN),
            contentScale = ContentScale.Crop,
            blurContent = true,
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(TvManiacTheme.colorScheme.scrim.copy(alpha = BACKGROUND_DIM_ALPHA)),
        )
    }
}

@Composable
private fun FadingImage(imageUrl: String?, isHidden: Boolean) {
    val opaque = TvManiacTheme.colorScheme.scrim

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(ImageDimens.BackdropAspect)
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                drawRect(
                    brush = Brush.verticalGradient(IMAGE_FADE_START to opaque, 1f to Color.Transparent),
                    blendMode = BlendMode.DstIn,
                )
            },
    ) {
        PosterPlaceholder()
        AsyncImageComposable(
            model = imageUrl,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            blurContent = isHidden,
        )
    }
}

@Composable
private fun NumberLine(badge: String?, isWatched: Boolean, episodeNumber: String, airDate: String?) {
    val muted = mutedOnScrim()

    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = BADGE_HEIGHT),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.xxSmall, Alignment.CenterVertically),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.width(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.xSmall),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            badge?.let { Badge(label = it, isWatched = isWatched) }

            Text(text = episodeNumber, style = MaterialTheme.typography.labelSmall, color = muted)
        }

        airDate?.let {
            Text(text = it, modifier = Modifier.width(IntrinsicSize.Max), style = MaterialTheme.typography.bodySmall, color = muted)
        }
    }
}

@Composable
private fun Badge(label: String, isWatched: Boolean) {
    val onScrim = TvManiacTheme.colorScheme.onScrim
    val content = if (isWatched) onScrim else TvManiacTheme.colorScheme.scrim

    Row(
        modifier = Modifier
            .heightIn(min = BADGE_HEIGHT)
            .clip(CircleShape)
            .background(if (isWatched) onScrim.copy(alpha = WATCHED_BADGE_ALPHA) else onScrim)
            .padding(horizontal = TvManiacSpacing.xSmall),
        horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.xxSmall),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isWatched) {
            Icon(imageVector = Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(12.dp), tint = content)
        }
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = content,
        )
    }
}

@Composable
private fun OverviewText(text: String, lines: Int) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = mutedOnScrim(),
        minLines = lines,
        maxLines = lines,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun CardCheck(
    isWatched: Boolean,
    isUpdating: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val hapticEnabled = LocalHapticFeedbackEnabled.current
    val label = if (isWatched) {
        MR.strings.label_episode_action_mark_unwatched.resolve(LocalContext.current)
    } else {
        MR.strings.label_episode_action_mark_watched.resolve(LocalContext.current)
    }

    Box(
        modifier = Modifier
            .size(TvManiacSpacing.xxLarge)
            .clip(CircleShape)
            .combinedClickable(
                enabled = !isUpdating,
                onClick = {
                    if (hapticEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
                onLongClick = onLongClick,
                hapticFeedbackEnabled = hapticEnabled,
            )
            .semantics {
                contentDescription = label
                selected = isWatched
            }
            .then(modifier),
        contentAlignment = Alignment.Center,
    ) {
        when {
            isUpdating -> CircularProgressIndicator(
                modifier = Modifier.size(CHECK_SIZE),
                strokeWidth = 2.dp,
                color = TvManiacTheme.colorScheme.onScrim,
            )
            isWatched -> Box(
                modifier = Modifier
                    .size(CHECK_SIZE)
                    .background(TvManiacTheme.colorScheme.success, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = TvManiacTheme.colorScheme.scrim,
                )
            }
            else -> Box(
                modifier = Modifier
                    .size(CHECK_SIZE)
                    .border(2.dp, TvManiacTheme.colorScheme.onScrim, CircleShape),
            )
        }
    }
}

@Composable
private fun Score(rating: Double) {
    val muted = mutedOnScrim()

    Row(
        modifier = Modifier.width(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.xxSmall),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(imageVector = Icons.Filled.Star, contentDescription = null, modifier = Modifier.size(16.dp), tint = muted)
        Text(
            text = "%.1f".format(LocalConfiguration.current.locales[0], rating),
            style = MaterialTheme.typography.labelMedium,
            color = muted,
        )
    }
}

@Composable
private fun mutedOnScrim(): Color = TvManiacTheme.colorScheme.onScrim.copy(alpha = MUTED_ALPHA)

private val CARD_MIN_HEIGHT = 340.dp
private val BADGE_HEIGHT = 18.dp
private val CHECK_SIZE = 22.dp
private const val OVERVIEW_LINES = 3
private const val IMAGE_FADE_START = 2f / 3f
private const val BACKGROUND_OVERSCAN = 1.25f
private const val BACKGROUND_DIM_ALPHA = 0.7f
private const val MUTED_ALPHA = 0.7f
private const val WATCHED_BADGE_ALPHA = 0.2f

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun DetailedEpisodeCardPreview() {
    DetailedEpisodeCard(
        imageUrl = "/still.jpg",
        episodeNumber = "S01 | E05",
        episodeTitle = "Solitude",
        overview = "Determined to find answers, Jonah pieces together a chilling theory about the true motive.",
        isWatched = false,
        hasAired = true,
        daysUntilAir = null,
        testTag = "",
        markWatchedTestTag = "",
        menuButtonTestTag = "",
        onClick = {},
        onMarkWatched = {},
        badge = "Up Next",
        airDate = "Nov 19, 2026",
        runtime = "54m",
        rating = 7.5,
        onMenuClick = {},
    )
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun DetailedEpisodeCardWatchedPreview() {
    DetailedEpisodeCard(
        imageUrl = "/still.jpg",
        episodeNumber = "S01 | E06",
        episodeTitle = "Only Connect",
        overview = "Jonah makes a grim discovery in the woods.",
        isWatched = true,
        hasAired = true,
        daysUntilAir = null,
        testTag = "",
        markWatchedTestTag = "",
        menuButtonTestTag = "",
        onClick = {},
        onMarkWatched = {},
        badge = "Watched",
        airDate = "Nov 26, 2026",
        runtime = "45m",
        rating = 7.5,
        onMenuClick = {},
    )
}
