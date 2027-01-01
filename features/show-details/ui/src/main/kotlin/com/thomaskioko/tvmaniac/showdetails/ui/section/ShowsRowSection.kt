package com.thomaskioko.tvmaniac.showdetails.ui.section

import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.components.PosterCard
import com.thomaskioko.tvmaniac.compose.components.TextLoadingItem
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.presenter.showdetails.model.ShowModel
import kotlinx.collections.immutable.ImmutableList

@Composable
internal fun ShowsRowSection(
    title: String,
    shows: ImmutableList<ShowModel>,
    onShowClicked: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 1.dp),
    ) {
        if (shows.isNotEmpty()) {
            Column {
                Spacer(modifier = Modifier.height(TvManiacSpacing.medium))

                HorizontalRowContent(
                    title = title,
                    items = shows,
                    onShowClicked = onShowClicked,
                )
            }
        }
    }
}

@Composable
private fun HorizontalRowContent(
    title: String,
    items: ImmutableList<ShowModel>,
    onShowClicked: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val lazyListState = rememberLazyListState()

    TextLoadingItem(title = title) {
        LazyRow(
            modifier = modifier,
            state = lazyListState,
            flingBehavior = rememberSnapFlingBehavior(lazyListState, SnapPosition.Start),
            contentPadding = PaddingValues(horizontal = TvManiacSpacing.medium),
            horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.xxSmall),
        ) {
            items(
                items = items,
                key = { it.showId },
                contentType = { "ShowModel" },
            ) { tvShow ->
                PosterCard(
                    imageUrl = tvShow.posterImageUrl,
                    onClick = { onShowClicked(tvShow.showId) },
                    title = tvShow.title,
                )
            }
        }
    }
}
