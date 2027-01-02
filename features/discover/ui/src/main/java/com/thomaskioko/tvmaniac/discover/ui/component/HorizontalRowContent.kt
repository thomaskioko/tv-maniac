package com.thomaskioko.tvmaniac.discover.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.components.BoxTextItems
import com.thomaskioko.tvmaniac.compose.components.KeepRowAtStart
import com.thomaskioko.tvmaniac.compose.components.PosterCard
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.discover.presenter.model.DiscoverShow
import com.thomaskioko.tvmaniac.discover.ui.discoverCatalogContentSuccess
import com.thomaskioko.tvmaniac.i18n.MR
import com.thomaskioko.tvmaniac.i18n.btn_see_all
import com.thomaskioko.tvmaniac.i18n.resolve
import com.thomaskioko.tvmaniac.testtags.discover.DiscoverTestTags
import kotlinx.collections.immutable.ImmutableList

@Composable
internal fun HorizontalRowContent(
    modifier: Modifier = Modifier,
    category: String,
    rowKey: String,
    tvShows: ImmutableList<DiscoverShow>,
    onItemClicked: (Long) -> Unit,
    onMoreClicked: () -> Unit,
    libraryImageOverlay: ImageVector = Icons.Filled.Bookmarks,
    visible: Boolean = true,
) {
    Box(modifier = modifier) {
        AnimatedVisibility(visible = visible && tvShows.isNotEmpty()) {
            Column {
                BoxTextItems(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = TvManiacSpacing.medium),
                    title = category,
                    label = MR.strings.btn_see_all.resolve(LocalContext.current),
                    onMoreClicked = onMoreClicked,
                    moreModifier = Modifier.testTag(DiscoverTestTags.moreButton(rowKey)),
                )

                val lazyListState = rememberLazyListState()

                KeepRowAtStart(rowState = lazyListState, firstCardKey = tvShows.firstOrNull()?.showId)

                LazyRow(
                    state = lazyListState,
                    flingBehavior = rememberSnapFlingBehavior(lazyListState, SnapPosition.Start),
                    contentPadding = PaddingValues(horizontal = TvManiacSpacing.medium),
                    horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.xSmall),
                ) {
                    items(
                        items = tvShows,
                        key = { tvShow -> "${rowKey}_${tvShow.showId}" },
                        contentType = { "ShowModel" },
                    ) { tvShow ->
                        PosterCard(
                            imageUrl = tvShow.posterImageUrl,
                            onClick = { onItemClicked(tvShow.showId) },
                            modifier = Modifier.testTag(DiscoverTestTags.showCard(rowKey, tvShow.showId)),
                            title = tvShow.title,
                            isInLibrary = tvShow.inLibrary,
                            libraryImageOverlay = libraryImageOverlay,
                        )
                    }
                }
            }
        }
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
internal fun HorizontalRowContentPreview() {
    HorizontalRowContent(
        modifier = Modifier.height(220.dp),
        category = "Trending",
        rowKey = DiscoverTestTags.ROW_KEY_TRENDING,
        tvShows = discoverCatalogContentSuccess.topRatedShows,
        onItemClicked = {},
        onMoreClicked = {},
    )
}
