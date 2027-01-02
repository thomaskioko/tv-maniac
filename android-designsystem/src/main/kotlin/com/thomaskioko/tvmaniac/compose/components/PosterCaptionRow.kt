package com.thomaskioko.tvmaniac.compose.components

import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@Composable
public fun <T> PosterCaptionRow(
    title: String,
    seeAllLabel: String,
    shows: ImmutableList<T>,
    showKey: (T) -> Any,
    onSeeAllClicked: () -> Unit,
    modifier: Modifier = Modifier,
    seeAllModifier: Modifier = Modifier,
    isLoading: Boolean = false,
    error: String? = null,
    retryLabel: String? = null,
    onRetry: (() -> Unit)? = null,
    retryModifier: Modifier = Modifier,
    card: @Composable (T) -> Unit,
) {
    Column(modifier = modifier.padding(bottom = TvManiacSpacing.large)) {
        BoxTextItems(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = TvManiacSpacing.medium),
            title = title,
            label = seeAllLabel,
            onMoreClicked = onSeeAllClicked,
            moreModifier = seeAllModifier,
        )

        when {
            error != null -> Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                PosterCaptionSpace()
                InlineSectionError(
                    message = error,
                    retryLabel = retryLabel,
                    onRetry = onRetry,
                    retryModifier = retryModifier,
                )
            }
            isLoading -> LoadingCards()
            else -> ShowCards(shows = shows, showKey = showKey, card = card)
        }
    }
}

@Composable
public fun PosterCaptionLoadingRow(modifier: Modifier = Modifier) {
    Column(modifier = modifier.padding(bottom = TvManiacSpacing.large)) {
        ShimmerBox(
            modifier = Modifier
                .padding(horizontal = TvManiacSpacing.medium, vertical = TvManiacSpacing.small)
                .width(LOADING_TITLE_WIDTH)
                .height(TvManiacSpacing.large),
        )
        LoadingCards()
    }
}

@Composable
private fun <T> ShowCards(
    shows: ImmutableList<T>,
    showKey: (T) -> Any,
    card: @Composable (T) -> Unit,
) {
    val lazyListState = rememberLazyListState()

    KeepRowAtStart(rowState = lazyListState, firstCardKey = shows.firstOrNull()?.let(showKey))

    LazyRow(
        state = lazyListState,
        flingBehavior = rememberSnapFlingBehavior(lazyListState, SnapPosition.Start),
        contentPadding = PaddingValues(horizontal = TvManiacSpacing.medium),
        horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.small),
    ) {
        items(items = shows, key = showKey, contentType = { "ShowModel" }) { show -> card(show) }
    }
}

@Composable
private fun LoadingCards() {
    LazyRow(
        contentPadding = PaddingValues(horizontal = TvManiacSpacing.medium),
        horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.small),
        userScrollEnabled = false,
    ) {
        items(LOADING_CARDS) { PosterCaptionLoadingCard() }
    }
}

private val LOADING_TITLE_WIDTH = 120.dp
private const val LOADING_CARDS = 8

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun PosterCaptionRowPreview() {
    PosterCaptionRow(
        title = "Drama",
        seeAllLabel = "See All",
        shows = persistentListOf("Loki", "Andor"),
        showKey = { it },
        onSeeAllClicked = {},
    ) { title ->
        PosterCaptionCard(imageUrl = null, title = title, onClick = {}, score = 8.2)
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun PosterCaptionLoadingRowPreview() {
    PosterCaptionLoadingRow()
}
