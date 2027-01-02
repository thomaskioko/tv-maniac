package com.thomaskioko.tvmaniac.sectionbrowse.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.components.SelectableFilterChip
import com.thomaskioko.tvmaniac.compose.components.ShimmerBox
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.components.rememberReduceMotionEnabled
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.sectionbrowse.presenter.model.SectionRowModel
import com.thomaskioko.tvmaniac.testtags.sectionbrowse.SectionBrowseTestTags
import kotlinx.collections.immutable.ImmutableList

private val LOADING_CHIP_WIDTH = 80.dp
private const val LOADING_CHIPS = 6

@Composable
internal fun SectionBrowseChips(
    rows: ImmutableList<SectionRowModel>,
    selectedId: String?,
    isLoading: Boolean,
    sidePadding: PaddingValues,
    onChipClicked: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val chipsState = rememberLazyListState()
    val isReduceMotion = rememberReduceMotionEnabled()
    val selectedIndex = rows.indexOfFirst { it.id == selectedId }

    LaunchedEffect(selectedIndex) {
        when {
            selectedIndex < 0 || chipsState.isFullyVisible(selectedIndex) -> Unit
            isReduceMotion -> chipsState.scrollToItem(selectedIndex)
            else -> chipsState.animateScrollToItem(selectedIndex)
        }
    }

    LazyRow(
        state = chipsState,
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .padding(sidePadding)
            .testTag(SectionBrowseTestTags.CHIPS_TEST_TAG),
        contentPadding = PaddingValues(horizontal = TvManiacSpacing.medium),
        horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.xSmall),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(items = rows, key = { it.id }, contentType = { "chip" }) { row ->
            SelectableFilterChip(
                label = row.title,
                isSelected = row.id == selectedId,
                onClick = { onChipClicked(row.id) },
                modifier = Modifier.testTag(SectionBrowseTestTags.chip(row.id)),
            )
        }
        if (isLoading) {
            items(LOADING_CHIPS) {
                ShimmerBox(
                    modifier = Modifier
                        .padding(vertical = TvManiacSpacing.xSmall)
                        .width(LOADING_CHIP_WIDTH)
                        .height(TvManiacSpacing.xLarge),
                    shape = MaterialTheme.shapes.medium,
                )
            }
        }
    }
}

private fun LazyListState.isFullyVisible(index: Int): Boolean {
    val chip = layoutInfo.visibleItemsInfo.firstOrNull { it.index == index } ?: return false
    val end = layoutInfo.viewportEndOffset - layoutInfo.afterContentPadding
    return chip.offset >= 0 && chip.offset + chip.size <= end
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun SectionBrowseChipsPreview() {
    SectionBrowseChips(
        rows = sectionBrowseContentState.rows,
        selectedId = "genre:action",
        isLoading = false,
        sidePadding = PaddingValues(),
        onChipClicked = {},
    )
}
