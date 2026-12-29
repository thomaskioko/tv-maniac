package com.thomaskioko.tvmaniac.episodedetails.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.components.AsyncImageComposable
import com.thomaskioko.tvmaniac.compose.components.PosterPlaceholder
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.theme.ImageDimens
import com.thomaskioko.tvmaniac.compose.theme.LocalWindowWidthSizeClass
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.compose.util.LocalBlurUnwatchedEnabled
import com.thomaskioko.tvmaniac.episodedetails.presenter.EpisodePickerStyle
import com.thomaskioko.tvmaniac.episodedetails.presenter.PickerEpisodeModel
import com.thomaskioko.tvmaniac.testtags.episodedetails.EpisodeDetailsTestTags
import kotlinx.collections.immutable.ImmutableList

private const val PHONE_NUMBER_COLUMNS = 5
private const val PHONE_IMAGE_COLUMNS = 2
private val SMALLEST_NUMBER_CELL = 56.dp
private val SMALLEST_IMAGE_CELL = 160.dp
private val CURRENT_OUTLINE_WIDTH = 2.dp
private val NUMBER_CELL_HEIGHT = 44.dp
private const val LABEL_FADE_STOP = 0.4f
private const val LABEL_FADE_ALPHA = 0.6f
private const val LABEL_BOTTOM_ALPHA = 0.8f

private class PickerCells(
    private val phoneColumns: Int,
    private val smallestCell: Dp,
    private val isPhone: Boolean,
) : GridCells {
    override fun Density.calculateCrossAxisCellSizes(availableSize: Int, spacing: Int): List<Int> {
        val fitting = with(GridCells.Adaptive(smallestCell)) { calculateCrossAxisCellSizes(availableSize, spacing) }
        if (!isPhone || fitting.size <= phoneColumns) return fitting

        return with(GridCells.Fixed(phoneColumns)) { calculateCrossAxisCellSizes(availableSize, spacing) }
    }
}

private class GridPadding(private val hiddenHeight: () -> Dp) : PaddingValues {
    override fun calculateLeftPadding(layoutDirection: LayoutDirection): Dp = TvManiacSpacing.medium

    override fun calculateTopPadding(): Dp = TvManiacSpacing.xSmall

    override fun calculateRightPadding(layoutDirection: LayoutDirection): Dp = TvManiacSpacing.medium

    override fun calculateBottomPadding(): Dp = TvManiacSpacing.xSmall + hiddenHeight()
}

@Composable
internal fun EpisodePickerGrid(
    episodes: ImmutableList<PickerEpisodeModel>,
    style: EpisodePickerStyle,
    seasonNumber: Long?,
    selectedEpisodeId: Long,
    isSelectedWatched: Boolean,
    onEpisodeSelected: (Long) -> Unit,
    modifier: Modifier = Modifier,
    hiddenHeight: () -> Dp = { TvManiacSpacing.none },
) {
    val isPhone = LocalWindowWidthSizeClass.current == WindowWidthSizeClass.Compact
    val hideSpoilers = LocalBlurUnwatchedEnabled.current
    val currentHiddenHeight by rememberUpdatedState(hiddenHeight)
    val contentPadding = remember { GridPadding(hiddenHeight = { currentHiddenHeight() }) }

    key(seasonNumber, style) {
        val currentIndex = episodes.indexOfFirst { it.isCurrent }.coerceAtLeast(0)
        val gridState = rememberLazyGridState(initialFirstVisibleItemIndex = currentIndex)

        LaunchedEffect(gridState) {
            gridState.scrollToItem(currentIndex)
        }

        LazyVerticalGrid(
            columns = when (style) {
                EpisodePickerStyle.NUMBERS -> PickerCells(PHONE_NUMBER_COLUMNS, SMALLEST_NUMBER_CELL, isPhone)
                EpisodePickerStyle.IMAGES -> PickerCells(PHONE_IMAGE_COLUMNS, SMALLEST_IMAGE_CELL, isPhone)
            },
            state = gridState,
            modifier = modifier
                .fillMaxWidth()
                .testTag(EpisodeDetailsTestTags.PICKER_GRID_TEST_TAG),
            contentPadding = contentPadding,
            horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.xSmall),
            verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.xSmall),
        ) {
            items(items = episodes, key = { it.id }) { episode ->
                val onClick = { onEpisodeSelected(episode.id) }

                when (style) {
                    EpisodePickerStyle.NUMBERS -> NumberCell(episode = episode, onClick = onClick)
                    EpisodePickerStyle.IMAGES -> ImageCell(
                        episode = episode,
                        isBlurred = isPageBlurred(
                            hideSpoilers = hideSpoilers,
                            pageId = episode.id,
                            selectedEpisodeId = selectedEpisodeId,
                            isSelectedWatched = isSelectedWatched,
                        ),
                        onClick = onClick,
                    )
                }
            }
        }
    }
}

@Composable
private fun NumberCell(
    episode: PickerEpisodeModel,
    onClick: () -> Unit,
) {
    val shape = MaterialTheme.shapes.medium
    val style = MaterialTheme.typography.labelLarge
    val accent = TvManiacTheme.colorScheme.accent

    Box(
        modifier = Modifier
            .heightIn(min = NUMBER_CELL_HEIGHT)
            .clip(shape)
            .background(if (episode.isCurrent) accent.copy(alpha = ACCENT_TINT_ALPHA) else cardColor)
            .border(if (episode.isCurrent) BorderStroke(CURRENT_OUTLINE_WIDTH, accent) else faintBorder, shape)
            .episodeChoice(episode = episode, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = episode.number.toString(),
            modifier = Modifier
                .padding(TvManiacSpacing.xxSmall)
                .clearAndSetSemantics {},
            style = style,
            color = if (episode.isCurrent) accent else MaterialTheme.colorScheme.onSurface,
            autoSize = TextAutoSize.StepBased(
                minFontSize = MaterialTheme.typography.labelSmall.fontSize,
                maxFontSize = style.fontSize,
            ),
            maxLines = 1,
        )
    }
}

@Composable
private fun ImageCell(
    episode: PickerEpisodeModel,
    isBlurred: Boolean,
    onClick: () -> Unit,
) {
    val shape = MaterialTheme.shapes.medium
    val scrim = TvManiacTheme.colorScheme.scrim
    val accent = TvManiacTheme.colorScheme.accent

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(ImageDimens.BackdropAspect)
            .clip(shape)
            .then(if (episode.isCurrent) Modifier.border(CURRENT_OUTLINE_WIDTH, accent, shape) else Modifier)
            .episodeChoice(episode = episode, onClick = onClick),
    ) {
        PosterPlaceholder(modifier = Modifier.fillMaxSize())

        episode.imageUrl?.let {
            AsyncImageComposable(
                model = it,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                blurContent = isBlurred,
            )
        }

        Text(
            text = episode.label,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        LABEL_FADE_STOP to scrim.copy(alpha = LABEL_FADE_ALPHA),
                        1f to scrim.copy(alpha = LABEL_BOTTOM_ALPHA),
                    ),
                )
                .padding(start = TvManiacSpacing.xSmall, end = TvManiacSpacing.xSmall, top = TvManiacSpacing.xLarge)
                .padding(bottom = TvManiacSpacing.xSmall)
                .clearAndSetSemantics {},
            style = MaterialTheme.typography.bodySmall,
            color = TvManiacTheme.colorScheme.onScrim,
        )
    }
}

private fun Modifier.episodeChoice(episode: PickerEpisodeModel, onClick: () -> Unit): Modifier = this
    .clickable(role = Role.Button, onClick = onClick)
    .semantics {
        contentDescription = "${episode.label}, ${episode.title}"
        if (episode.isCurrent) selected = true
    }
    .testTag(EpisodeDetailsTestTags.pickerEpisode(episode.id))

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun EpisodePickerGridPreview() {
    EpisodePickerGrid(
        episodes = previewImagesPicker.episodes,
        style = EpisodePickerStyle.IMAGES,
        seasonNumber = 2,
        selectedEpisodeId = 2,
        isSelectedWatched = false,
        onEpisodeSelected = {},
    )
}
