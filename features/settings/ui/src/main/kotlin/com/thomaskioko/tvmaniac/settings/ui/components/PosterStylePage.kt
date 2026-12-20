package com.thomaskioko.tvmaniac.settings.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.components.ChoiceChipGroup
import com.thomaskioko.tvmaniac.compose.components.PremiumOverlay
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.theme.ImageDimens
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.settings.presenter.LandscapeWidthSelected
import com.thomaskioko.tvmaniac.settings.presenter.PosterCornerStyleSelected
import com.thomaskioko.tvmaniac.settings.presenter.PosterStyleLabels
import com.thomaskioko.tvmaniac.settings.presenter.PosterStyleReset
import com.thomaskioko.tvmaniac.settings.presenter.PosterWidthSelected
import com.thomaskioko.tvmaniac.settings.presenter.SettingsActions
import com.thomaskioko.tvmaniac.settings.presenter.SettingsState
import com.thomaskioko.tvmaniac.settings.presenter.UpgradeToPremiumClicked
import com.thomaskioko.tvmaniac.settings.presenter.model.SettingsPosterCornerStyle
import com.thomaskioko.tvmaniac.settings.presenter.model.SettingsPosterWidth
import com.thomaskioko.tvmaniac.settings.ui.posterStyleLockedState
import com.thomaskioko.tvmaniac.settings.ui.posterStyleMixedState
import com.thomaskioko.tvmaniac.settings.ui.posterStyleState
import com.thomaskioko.tvmaniac.testtags.settings.SettingsTestTags

private val POSTER_PREVIEW_BASE_WIDTH = 96.dp
private val LANDSCAPE_PREVIEW_BASE_WIDTH = 152.dp

@Composable
internal fun PosterStylePage(
    state: SettingsState,
    onAction: (SettingsActions) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locked = state.premium.posterStyleLocked
    val labels = state.labels.posterStyle

    PremiumOverlay(
        locked = locked,
        badgeText = state.premium.badgeText,
        title = state.premium.themesLockedTitle,
        message = state.premium.themesLockedMessage,
        actionText = state.premium.upgradeText,
        onActionClick = { onAction(UpgradeToPremiumClicked) },
        modifier = modifier
            .fillMaxSize()
            .testTag(SettingsTestTags.POSTER_STYLE_LOCKED_TEST_TAG),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .testTag(SettingsTestTags.LIST_TEST_TAG)
                .padding(horizontal = TvManiacSpacing.medium)
                .padding(top = TvManiacSpacing.medium, bottom = TvManiacSpacing.large),
            verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.large),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.xxxSmall)) {
                PosterStyleHeader(
                    title = labels.title,
                    resetLabel = labels.reset,
                    enabled = !locked,
                    onReset = { onAction(PosterStyleReset) },
                )

                Text(
                    text = labels.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            PosterStyleLivePreview(
                title = labels.livePreview,
                postersLabel = labels.postersLabel,
                landscapeLabel = labels.landscapeLabel,
                posterWidth = state.posterWidth,
                landscapeWidth = state.landscapeWidth,
                cornerStyle = state.posterCornerStyle,
            )

            ChoiceChipGroup(
                title = labels.postersLabel,
                options = SettingsPosterWidth.entries,
                isSelected = { it == state.posterWidth },
                enabled = !locked,
                label = labels::widthLabel,
                testTagFor = { SettingsTestTags.posterWidthChip(it.name) },
                onSelected = { onAction(PosterWidthSelected(it)) },
            )

            ChoiceChipGroup(
                title = labels.landscapeLabel,
                options = SettingsPosterWidth.entries,
                isSelected = { it == state.landscapeWidth },
                enabled = !locked,
                label = labels::widthLabel,
                testTagFor = { SettingsTestTags.landscapeWidthChip(it.name) },
                onSelected = { onAction(LandscapeWidthSelected(it)) },
            )

            ChoiceChipGroup(
                title = labels.cornerLabel,
                options = SettingsPosterCornerStyle.entries,
                isSelected = { it == state.posterCornerStyle },
                enabled = !locked,
                label = labels::cornerStyleLabel,
                testTagFor = { SettingsTestTags.posterCornerStyleChip(it.name) },
                onSelected = { onAction(PosterCornerStyleSelected(it)) },
            )
        }
    }
}

@Composable
private fun PosterStyleHeader(
    title: String,
    resetLabel: String,
    enabled: Boolean,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )

        Text(
            text = resetLabel,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier
                .testTag(SettingsTestTags.POSTER_STYLE_RESET_BUTTON_TEST_TAG)
                .clickable(enabled = enabled, onClick = onReset),
        )
    }
}

@Composable
private fun PosterStyleLivePreview(
    title: String,
    postersLabel: String,
    landscapeLabel: String,
    posterWidth: SettingsPosterWidth,
    landscapeWidth: SettingsPosterWidth,
    cornerStyle: SettingsPosterCornerStyle,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.small),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .testTag(SettingsTestTags.POSTER_STYLE_PREVIEW_TEST_TAG),
            horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.large),
            verticalAlignment = Alignment.Bottom,
        ) {
            PosterStylePreviewCard(
                label = postersLabel,
                baseWidth = POSTER_PREVIEW_BASE_WIDTH,
                width = posterWidth,
                aspectRatio = ImageDimens.PosterAspect,
                cornerStyle = cornerStyle,
                modifier = Modifier.testTag(SettingsTestTags.POSTER_STYLE_PREVIEW_ROW_TEST_TAG),
            )
            PosterStylePreviewCard(
                label = landscapeLabel,
                baseWidth = LANDSCAPE_PREVIEW_BASE_WIDTH,
                width = landscapeWidth,
                aspectRatio = ImageDimens.BackdropAspect,
                cornerStyle = cornerStyle,
                modifier = Modifier.testTag(SettingsTestTags.POSTER_STYLE_PREVIEW_GRID_TEST_TAG),
            )
        }
    }
}

@Composable
private fun PosterStylePreviewCard(
    label: String,
    baseWidth: Dp,
    width: SettingsPosterWidth,
    aspectRatio: Float,
    cornerStyle: SettingsPosterCornerStyle,
    modifier: Modifier = Modifier,
) {
    val previewWidth by animateDpAsState(
        targetValue = baseWidth * width.scale,
        label = "poster_style_preview_width",
    )
    val previewCorner by animateDpAsState(
        targetValue = cornerStyle.cornerRadius.dp,
        label = "poster_style_preview_corner",
    )

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.xSmall),
    ) {
        Box(
            modifier = Modifier
                .width(previewWidth)
                .aspectRatio(aspectRatio)
                .clip(RoundedCornerShape(previewCorner))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                    shape = RoundedCornerShape(previewCorner),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Movie,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(32.dp),
            )
        }

        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun PosterStyleLabels.widthLabel(width: SettingsPosterWidth): String = when (width) {
    SettingsPosterWidth.COMPACT -> widthCompact
    SettingsPosterWidth.STANDARD -> widthStandard
    SettingsPosterWidth.COMFORTABLE -> widthComfortable
    SettingsPosterWidth.LARGE -> widthLarge
}

private fun PosterStyleLabels.cornerStyleLabel(style: SettingsPosterCornerStyle): String = when (style) {
    SettingsPosterCornerStyle.SHARP -> cornerSharp
    SettingsPosterCornerStyle.CLASSIC -> cornerClassic
    SettingsPosterCornerStyle.ROUNDED -> cornerRounded
    SettingsPosterCornerStyle.PILL -> cornerPill
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun PosterStylePagePreview() {
    PosterStylePage(
        state = posterStyleState,
        onAction = {},
    )
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun PosterStylePageLockedPreview() {
    PosterStylePage(
        state = posterStyleLockedState,
        onAction = {},
    )
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun PosterStylePageMixedPreview() {
    PosterStylePage(
        state = posterStyleMixedState,
        onAction = {},
    )
}
