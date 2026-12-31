package com.thomaskioko.tvmaniac.settings.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.thomaskioko.tvmaniac.compose.components.ChoiceChipGroup
import com.thomaskioko.tvmaniac.compose.components.CompactEpisodeCard
import com.thomaskioko.tvmaniac.compose.components.DetailedEpisodeCard
import com.thomaskioko.tvmaniac.compose.components.PosterEpisodeCard
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.components.rememberReduceMotionEnabled
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.settings.presenter.EpisodeCardStyleLabels
import com.thomaskioko.tvmaniac.settings.presenter.EpisodeCardStyleSelected
import com.thomaskioko.tvmaniac.settings.presenter.SettingsActions
import com.thomaskioko.tvmaniac.settings.presenter.SettingsState
import com.thomaskioko.tvmaniac.settings.presenter.model.SettingsEpisodeCardStyle
import com.thomaskioko.tvmaniac.settings.ui.episodeCardStyleState
import com.thomaskioko.tvmaniac.testtags.settings.SettingsTestTags
import kotlinx.collections.immutable.persistentListOf

@Composable
internal fun EpisodeCardStylePage(
    state: SettingsState,
    onAction: (SettingsActions) -> Unit,
    modifier: Modifier = Modifier,
) {
    val labels = state.labels.episodeCardStyle

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .testTag(SettingsTestTags.LIST_TEST_TAG)
            .padding(horizontal = TvManiacSpacing.medium)
            .padding(top = TvManiacSpacing.medium, bottom = TvManiacSpacing.large),
        verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.large),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.xxxSmall)) {
            Text(
                text = labels.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = labels.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = labels.sections,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.small)) {
            Text(
                text = labels.livePreview,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            EpisodeCardStylePreview(style = state.episodeCardStyle, labels = labels)
        }

        ChoiceChipGroup(
            title = labels.title,
            options = SettingsEpisodeCardStyle.entries,
            isSelected = { it == state.episodeCardStyle },
            label = labels::styleLabel,
            testTagFor = { SettingsTestTags.episodeCardStyleChip(it.name) },
            onSelected = { onAction(EpisodeCardStyleSelected(it)) },
        )
    }
}

@Composable
private fun EpisodeCardStylePreview(
    style: SettingsEpisodeCardStyle,
    labels: EpisodeCardStyleLabels,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = rememberReduceMotionEnabled()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .focusProperties { onEnter = { cancelFocusChange() } }
            .focusGroup()
            .clearAndSetSemantics {
                contentDescription = labels.previewDescription
                role = Role.Image
            },
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = style,
            transitionSpec = {
                fadeIn(previewSpec(reduceMotion)) togetherWith fadeOut(previewSpec(reduceMotion)) using
                    SizeTransform { _, _ -> previewSpec(reduceMotion) }
            },
            contentAlignment = Alignment.Center,
            label = "episode_card_style_preview",
        ) { shownStyle ->
            EpisodeCardSample(style = shownStyle, labels = labels)
        }

        Box(modifier = Modifier.matchParentSize().pointerInput(Unit) {})
    }
}

private fun <T> previewSpec(reduceMotion: Boolean): FiniteAnimationSpec<T> =
    if (reduceMotion) snap() else tween(PREVIEW_ANIMATION_MILLIS)

@Composable
private fun EpisodeCardSample(style: SettingsEpisodeCardStyle, labels: EpisodeCardStyleLabels) {
    when (style) {
        SettingsEpisodeCardStyle.DETAILED -> DetailedEpisodeCard(
            imageUrl = null,
            episodeNumber = labels.sampleEpisodeNumber,
            episodeTitle = labels.sampleEpisodeTitle,
            overview = labels.sampleOverview,
            runtime = labels.sampleRuntime,
            isWatched = false,
            hasAired = true,
            daysUntilAir = null,
            testTag = "",
            markWatchedTestTag = "",
            menuButtonTestTag = "",
            onClick = {},
            onMarkWatched = {},
            onMenuClick = {},
        )

        SettingsEpisodeCardStyle.COMPACT -> CompactEpisodeCard(
            episodeId = 0,
            episodeNumber = labels.sampleEpisodeNumber,
            episodeTitle = labels.sampleEpisodeTitle,
            imageUrl = null,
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

        SettingsEpisodeCardStyle.POSTER -> PosterEpisodeCard(
            title = labels.sampleEpisodeTitle,
            episodeNumber = labels.sampleEpisodeNumber,
            imageUrl = null,
            runtime = labels.sampleRuntime,
            testTag = "",
            onClick = {},
            onLongClick = null,
        )
    }
}

private fun EpisodeCardStyleLabels.styleLabel(style: SettingsEpisodeCardStyle): String = when (style) {
    SettingsEpisodeCardStyle.DETAILED -> styleDetailed
    SettingsEpisodeCardStyle.COMPACT -> styleCompact
    SettingsEpisodeCardStyle.POSTER -> stylePoster
}

private const val PREVIEW_ANIMATION_MILLIS = 300

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun EpisodeCardStylePagePreview() {
    EpisodeCardStylePage(
        state = episodeCardStyleState,
        onAction = {},
    )
}
