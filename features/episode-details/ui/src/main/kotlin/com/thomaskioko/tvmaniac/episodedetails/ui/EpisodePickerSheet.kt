package com.thomaskioko.tvmaniac.episodedetails.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.components.InlineSectionError
import com.thomaskioko.tvmaniac.compose.components.LoadingIndicator
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.episodedetails.presenter.EpisodeDetailsAction
import com.thomaskioko.tvmaniac.episodedetails.presenter.EpisodeDetailsLabels
import com.thomaskioko.tvmaniac.episodedetails.presenter.EpisodePickerState
import com.thomaskioko.tvmaniac.episodedetails.presenter.EpisodePickerStyle
import com.thomaskioko.tvmaniac.episodedetails.presenter.PickerSeasonModel
import com.thomaskioko.tvmaniac.testtags.episodedetails.EpisodeDetailsTestTags
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.flow.first

private val PLACEHOLDER_HEIGHT = 128.dp

@Composable
internal fun EpisodePickerSheet(
    picker: EpisodePickerState?,
    labels: EpisodeDetailsLabels,
    selectedEpisodeId: Long,
    isSelectedWatched: Boolean,
    onAction: (EpisodeDetailsAction) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState()
    var lastPicker by remember { mutableStateOf(picker) }
    val closingPicker = lastPicker
    val shownPicker = picker ?: closingPicker ?: return
    val sendWhileOpen: (EpisodeDetailsAction) -> Unit = { action -> if (picker != null) onAction(action) }
    val density = LocalDensity.current
    val halfWindowHeight = with(density) { (LocalWindowInfo.current.containerSize.height / 2).toDp() }

    SideEffect { if (picker != null) lastPicker = picker }

    LaunchedEffect(picker == null) {
        if (picker != null) {
            snapshotFlow { sheetState.hasExpandedState }.first { it }
            sheetState.show()
        } else {
            try {
                sheetState.hide()
            } finally {
                lastPicker = null
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = { sendWhileOpen(EpisodeDetailsAction.PickerDismissed) },
        sheetState = sheetState,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
    ) {
        BackHandler(enabled = picker?.isChoosingSeason == true) { onAction(EpisodeDetailsAction.SeasonListClosed) }

        EpisodePickerContent(
            picker = shownPicker,
            labels = labels,
            selectedEpisodeId = selectedEpisodeId,
            isSelectedWatched = isSelectedWatched,
            onAction = sendWhileOpen,
            modifier = Modifier.fillMaxHeight(),
            hiddenHeight = {
                if (sheetState.hasPartiallyExpandedState) {
                    with(density) { sheetState.requireOffset().toDp() }.coerceIn(TvManiacSpacing.none, halfWindowHeight)
                } else {
                    halfWindowHeight
                }
            },
        )
    }
}

@Composable
internal fun EpisodePickerContent(
    picker: EpisodePickerState,
    labels: EpisodeDetailsLabels,
    selectedEpisodeId: Long,
    isSelectedWatched: Boolean,
    onAction: (EpisodeDetailsAction) -> Unit,
    modifier: Modifier = Modifier,
    hiddenHeight: () -> Dp = { TvManiacSpacing.none },
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag(EpisodeDetailsTestTags.PICKER_TEST_TAG),
    ) {
        PickerHeader(picker = picker, labels = labels, onAction = onAction)

        if (picker.isChoosingSeason) {
            SeasonList(seasons = picker.seasons, onAction = onAction)
        } else {
            picker.seasons.firstOrNull { it.isSelected }?.let { season ->
                SeasonButton(
                    season = season,
                    chooseLabel = labels.chooseSeason,
                    onClick = { onAction(EpisodeDetailsAction.SeasonListOpened) },
                )
            }

            StyleSwitch(style = picker.style, labels = labels, onAction = onAction)

            SeasonEpisodes(
                picker = picker,
                labels = labels,
                selectedEpisodeId = selectedEpisodeId,
                isSelectedWatched = isSelectedWatched,
                hiddenHeight = hiddenHeight,
                onAction = onAction,
            )
        }
    }
}

@Composable
private fun PickerHeader(
    picker: EpisodePickerState,
    labels: EpisodeDetailsLabels,
    onAction: (EpisodeDetailsAction) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = TvManiacSpacing.xxSmall),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (picker.isChoosingSeason) {
            IconButton(
                onClick = { onAction(EpisodeDetailsAction.SeasonListClosed) },
                modifier = Modifier.testTag(EpisodeDetailsTestTags.PICKER_BACK_BUTTON_TEST_TAG),
            ) {
                Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = labels.back)
            }
        } else {
            Spacer(modifier = Modifier.size(TvManiacSpacing.small))
        }

        Text(
            text = if (picker.isChoosingSeason) labels.chooseSeason else labels.goToEpisode,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )

        IconButton(
            onClick = { onAction(EpisodeDetailsAction.PickerDismissed) },
            modifier = Modifier.testTag(EpisodeDetailsTestTags.PICKER_CLOSE_BUTTON_TEST_TAG),
        ) {
            Icon(imageVector = Icons.Outlined.Close, contentDescription = labels.close)
        }
    }
}

@Composable
private fun SeasonButton(
    season: PickerSeasonModel,
    chooseLabel: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = TvManiacSpacing.medium, vertical = TvManiacSpacing.xxSmall)
            .clip(CircleShape)
            .background(cardColor)
            .border(faintBorder, CircleShape)
            .clickable(onClickLabel = chooseLabel, role = Role.Button, onClick = onClick)
            .testTag(EpisodeDetailsTestTags.PICKER_SEASON_BUTTON_TEST_TAG)
            .heightIn(min = TvManiacSpacing.xxLarge)
            .padding(horizontal = TvManiacSpacing.medium, vertical = TvManiacSpacing.xSmall),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.xSmall),
    ) {
        Icon(imageVector = Icons.Outlined.Layers, contentDescription = null, tint = TvManiacTheme.colorScheme.accent)
        SeasonLabels(season = season, modifier = Modifier.weight(1f))
        Icon(
            imageVector = Icons.Filled.KeyboardArrowDown,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SeasonLabels(
    season: PickerSeasonModel,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.xSmall),
    ) {
        Text(
            text = season.title,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = season.episodeCount,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun StyleSwitch(
    style: EpisodePickerStyle,
    labels: EpisodeDetailsLabels,
    onAction: (EpisodeDetailsAction) -> Unit,
) {
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = TvManiacSpacing.medium, vertical = TvManiacSpacing.xxSmall)
                .testTag(EpisodeDetailsTestTags.PICKER_STYLE_SWITCH_TEST_TAG)
                .background(cardColor, CircleShape)
                .border(faintBorder, CircleShape)
                .padding(TvManiacSpacing.xxSmall),
            space = TvManiacSpacing.none,
        ) {
            EpisodePickerStyle.entries.forEach { entry ->
                val (label, icon, tag) = entry.segment(labels)
                SegmentedButton(
                    selected = entry == style,
                    onClick = { onAction(EpisodeDetailsAction.PickerStyleSelected(entry)) },
                    shape = CircleShape,
                    modifier = Modifier.testTag(tag),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = TvManiacTheme.colorScheme.accent.copy(alpha = ACCENT_TINT_ALPHA),
                        activeContentColor = TvManiacTheme.colorScheme.accent,
                        activeBorderColor = Color.Transparent,
                        inactiveContainerColor = Color.Transparent,
                        inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        inactiveBorderColor = Color.Transparent,
                    ),
                    icon = { Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(SegmentedButtonDefaults.IconSize)) },
                    label = { Text(text = label) },
                )
            }
        }
    }
}

private fun EpisodePickerStyle.segment(labels: EpisodeDetailsLabels): Triple<String, ImageVector, String> = when (this) {
    EpisodePickerStyle.NUMBERS -> Triple(labels.numbers, Icons.Outlined.GridView, EpisodeDetailsTestTags.PICKER_NUMBERS_TEST_TAG)
    EpisodePickerStyle.IMAGES -> Triple(labels.images, Icons.Outlined.Image, EpisodeDetailsTestTags.PICKER_IMAGES_TEST_TAG)
}

@Composable
private fun SeasonEpisodes(
    picker: EpisodePickerState,
    labels: EpisodeDetailsLabels,
    selectedEpisodeId: Long,
    isSelectedWatched: Boolean,
    hiddenHeight: () -> Dp,
    onAction: (EpisodeDetailsAction) -> Unit,
) {
    val error = picker.error
    when {
        error != null -> InlineSectionError(
            message = error,
            modifier = Modifier.padding(vertical = TvManiacSpacing.large),
            retryLabel = labels.retry,
            onRetry = { onAction(EpisodeDetailsAction.PickerRetryClicked) },
            retryModifier = Modifier
                .heightIn(min = TvManiacSpacing.xxLarge)
                .testTag(EpisodeDetailsTestTags.PICKER_RETRY_BUTTON_TEST_TAG),
            maxLines = Int.MAX_VALUE,
        )

        picker.isLoading -> LoadingIndicator(
            modifier = Modifier
                .height(PLACEHOLDER_HEIGHT)
                .testTag(EpisodeDetailsTestTags.PICKER_LOADING_TEST_TAG),
        )

        picker.episodes.isEmpty() -> Text(
            text = labels.seasonUnaired,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = TvManiacSpacing.medium, vertical = TvManiacSpacing.xLarge),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        else -> EpisodePickerGrid(
            episodes = picker.episodes,
            style = picker.style,
            seasonNumber = picker.seasons.firstOrNull { it.isSelected }?.seasonNumber,
            selectedEpisodeId = selectedEpisodeId,
            isSelectedWatched = isSelectedWatched,
            hiddenHeight = hiddenHeight,
            onEpisodeSelected = { onAction(EpisodeDetailsAction.EpisodeSelected(it)) },
        )
    }
}

@Composable
private fun SeasonList(
    seasons: ImmutableList<PickerSeasonModel>,
    onAction: (EpisodeDetailsAction) -> Unit,
) {
    LazyColumn(modifier = Modifier.fillMaxWidth()) {
        items(items = seasons, key = { it.seasonNumber }) { season ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = TvManiacSpacing.medium, vertical = TvManiacSpacing.xxxSmall)
                    .clip(MaterialTheme.shapes.medium)
                    .background(
                        if (season.isSelected) {
                            TvManiacTheme.colorScheme.accent.copy(alpha = ACCENT_TINT_ALPHA)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                    )
                    .selectable(
                        selected = season.isSelected,
                        role = Role.RadioButton,
                        onClick = { onAction(EpisodeDetailsAction.PickerSeasonSelected(season.seasonNumber)) },
                    )
                    .testTag(EpisodeDetailsTestTags.pickerSeason(season.seasonNumber))
                    .heightIn(min = TvManiacSpacing.xxLarge)
                    .padding(horizontal = TvManiacSpacing.small, vertical = TvManiacSpacing.xSmall),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.xSmall),
            ) {
                SeasonLabels(season = season, modifier = Modifier.weight(1f))
                if (season.isSelected) {
                    Icon(imageVector = Icons.Filled.Check, contentDescription = null, tint = TvManiacTheme.colorScheme.accent)
                }
            }
        }
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun EpisodePickerContentPreview(
    @PreviewParameter(EpisodePickerPreviewParameterProvider::class) picker: EpisodePickerState,
) {
    EpisodePickerContent(
        picker = picker,
        labels = previewLabels,
        selectedEpisodeId = 2,
        isSelectedWatched = false,
        onAction = {},
    )
}
