package com.thomaskioko.tvmaniac.episodedetails.ui

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.components.HorizontalOutlinedButton
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.compose.util.LocalHapticFeedbackEnabled
import com.thomaskioko.tvmaniac.episodedetails.presenter.EpisodeDetailsAction
import com.thomaskioko.tvmaniac.episodedetails.presenter.EpisodeDetailsLabels
import com.thomaskioko.tvmaniac.episodedetails.presenter.EpisodeInfoModel
import com.thomaskioko.tvmaniac.i18n.MR
import com.thomaskioko.tvmaniac.i18n.label_episode_watched_without_name
import com.thomaskioko.tvmaniac.testtags.episodedetails.EpisodeDetailsTestTags

private const val TOP_SCORE = 10
private val PILL_MIN_HEIGHT = 44.dp

@Composable
internal fun EpisodeSummarySection(
    episode: EpisodeInfoModel,
    labels: EpisodeDetailsLabels,
    onAction: (EpisodeDetailsAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = TvManiacSpacing.medium),
        verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.xSmall),
    ) {
        EpisodePill(
            code = episode.code,
            label = labels.goToEpisode,
            onClick = { onAction(EpisodeDetailsAction.PickerOpened) },
        )

        Text(
            text = episode.title,
            modifier = Modifier.testTag(EpisodeDetailsTestTags.TITLE_TEST_TAG),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )

        episode.rating?.let { EpisodeScore(rating = it, votes = episode.votes) }

        EpisodeFacts(episode = episode, watchedLabel = labels.watched)

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.xSmall),
            verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.xSmall),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            CheckButton(
                label = episode.toggleLabel,
                longClickLabel = labels.more,
                isWatched = episode.isWatched,
                isUpdating = episode.isUpdating,
                onClick = { onAction(EpisodeDetailsAction.CheckClicked) },
                onLongClick = { onAction(EpisodeDetailsAction.CheckHeld) },
            )

            HorizontalOutlinedButton(
                text = episode.userRating?.let { "${labels.rate} · $it" } ?: labels.rate,
                onClick = { onAction(EpisodeDetailsAction.RatingClicked) },
                modifier = Modifier
                    .heightIn(min = TvManiacSpacing.xxLarge)
                    .testTag(EpisodeDetailsTestTags.RATE_BUTTON_TEST_TAG),
                shape = CircleShape,
                borderColor = MaterialTheme.colorScheme.onSurface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                leadingIcon = {
                    Icon(
                        imageVector = if (episode.userRating != null) Icons.Filled.Star else Icons.Outlined.StarOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                },
            )
        }
    }
}

@Composable
private fun EpisodePill(
    code: String,
    label: String,
    onClick: () -> Unit,
) {
    val style = MaterialTheme.typography.titleMedium
    val arrowSize = with(LocalDensity.current) { style.lineHeight.toDp() }

    Surface(
        onClick = onClick,
        modifier = Modifier
            .testTag(EpisodeDetailsTestTags.PILL_TEST_TAG)
            .semantics {
                role = Role.Button
                contentDescription = "$code, $label"
            },
        shape = CircleShape,
        color = cardColor,
        border = faintBorder,
    ) {
        Row(
            modifier = Modifier
                .testTag(EpisodeDetailsTestTags.PILL_SHAPE_TEST_TAG)
                .heightIn(min = PILL_MIN_HEIGHT)
                .padding(horizontal = TvManiacSpacing.medium, vertical = TvManiacSpacing.xxSmall),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = code,
                style = style,
                color = MaterialTheme.colorScheme.secondary,
            )
            Icon(
                imageVector = Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
                modifier = Modifier.size(arrowSize),
                tint = MaterialTheme.colorScheme.secondary,
            )
        }
    }
}

@Composable
private fun EpisodeScore(
    rating: Double,
    votes: String?,
) {
    val locale = LocalConfiguration.current.locales[0]

    val outOf = SpanStyle(
        fontSize = MaterialTheme.typography.bodySmall.fontSize,
        fontWeight = MaterialTheme.typography.bodySmall.fontWeight,
        color = MaterialTheme.colorScheme.mutedText,
    )

    FlowRow(
        modifier = Modifier.testTag(EpisodeDetailsTestTags.SCORE_TEST_TAG),
        horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.xSmall),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Filled.Star,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = MaterialTheme.colorScheme.secondary,
        )

        Text(
            text = buildAnnotatedString {
                append("%.1f".format(locale, rating))
                withStyle(outOf) { append("/$TOP_SCORE") }
            },
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )

        votes?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.mutedText,
            )
        }
    }
}

@Composable
private fun EpisodeFacts(
    episode: EpisodeInfoModel,
    watchedLabel: String,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.small),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        listOfNotNull(episode.airDate, episode.runtime).forEach { fact ->
            Text(
                text = fact,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.mutedText,
            )
        }

        if (episode.isWatched) {
            val description = stringResource(MR.strings.label_episode_watched_without_name.resourceId, episode.code)

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.xSmall),
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = TvManiacTheme.colorScheme.success,
                )
                Text(
                    text = watchedLabel,
                    modifier = Modifier.semantics { contentDescription = description },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
private fun CheckButton(
    label: String,
    longClickLabel: String,
    isWatched: Boolean,
    isUpdating: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val hapticEnabled = LocalHapticFeedbackEnabled.current
    val contentColor = if (isWatched) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSecondary

    Surface(
        modifier = Modifier
            .heightIn(min = TvManiacSpacing.xxLarge)
            .clip(CircleShape)
            .combinedClickable(
                enabled = !isUpdating,
                role = Role.Button,
                onClick = {
                    if (hapticEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
                onLongClickLabel = longClickLabel,
                onLongClick = onLongClick,
                hapticFeedbackEnabled = hapticEnabled,
            )
            .testTag(EpisodeDetailsTestTags.CHECK_BUTTON_TEST_TAG),
        shape = CircleShape,
        color = if (isWatched) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.secondary,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = TvManiacSpacing.large, vertical = TvManiacSpacing.small),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.xSmall),
        ) {
            if (isUpdating) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = contentColor)
            } else {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = if (isWatched) TvManiacTheme.colorScheme.success else contentColor,
                )
            }

            Text(text = label, style = MaterialTheme.typography.labelLarge, color = contentColor)
        }
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun EpisodeSummarySectionPreview() {
    EpisodeSummarySection(
        episode = previewEpisode.copy(isWatched = true, userRating = 8, toggleLabel = "Mark unwatched"),
        labels = previewLabels,
        onAction = {},
    )
}
