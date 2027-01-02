package com.thomaskioko.tvmaniac.discover.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.thomaskioko.tvmaniac.compose.components.PosterCaptionCard
import com.thomaskioko.tvmaniac.compose.components.PosterCaptionRow
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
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
            PosterCaptionRow(
                title = category,
                seeAllLabel = MR.strings.btn_see_all.resolve(LocalContext.current),
                shows = tvShows,
                showKey = { tvShow -> "${rowKey}_${tvShow.showId}" },
                onSeeAllClicked = onMoreClicked,
                seeAllModifier = Modifier.testTag(DiscoverTestTags.moreButton(rowKey)),
            ) { tvShow ->
                PosterCaptionCard(
                    imageUrl = tvShow.posterImageUrl,
                    onClick = { onItemClicked(tvShow.showId) },
                    modifier = Modifier.testTag(DiscoverTestTags.showCard(rowKey, tvShow.showId)),
                    title = tvShow.title,
                    score = tvShow.score,
                    date = tvShow.date,
                    isInLibrary = tvShow.inLibrary,
                    libraryImageOverlay = libraryImageOverlay,
                )
            }
        }
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
internal fun HorizontalRowContentPreview() {
    HorizontalRowContent(
        category = "Trending",
        rowKey = DiscoverTestTags.ROW_KEY_TRENDING,
        tvShows = discoverCatalogContentSuccess.topRatedShows,
        onItemClicked = {},
        onMoreClicked = {},
    )
}
