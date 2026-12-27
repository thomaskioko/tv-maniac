package com.thomaskioko.tvmaniac.episodedetails.ui

import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.thomaskioko.tvmaniac.compose.components.AsyncImageComposable
import com.thomaskioko.tvmaniac.compose.components.PosterPlaceholder
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.theme.ImageDimens
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.compose.util.LocalBlurUnwatchedEnabled
import com.thomaskioko.tvmaniac.episodedetails.presenter.EpisodePageModel
import com.thomaskioko.tvmaniac.testtags.episodedetails.EpisodeDetailsTestTags
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.onEach
import kotlin.math.absoluteValue

private const val RESTING_OFFSET = 0.01f

internal fun isPageBlurred(
    hideSpoilers: Boolean,
    pageId: Long,
    selectedEpisodeId: Long,
    isSelectedWatched: Boolean,
): Boolean = hideSpoilers && !(pageId == selectedEpisodeId && isSelectedWatched)

@Composable
internal fun EpisodeImagePager(
    episodes: ImmutableList<EpisodePageModel>,
    selectedEpisodeId: Long,
    isSelectedWatched: Boolean,
    description: String,
    previousLabel: String,
    nextLabel: String,
    onEpisodeSelected: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val episodeIds = episodes.map { it.id }

    key(episodeIds) {
        val selectedPage = episodeIds.indexOf(selectedEpisodeId)
        val pagerState = rememberPagerState(initialPage = selectedPage.coerceAtLeast(0)) { episodes.size }
        val currentOnEpisodeSelected by rememberUpdatedState(onEpisodeSelected)
        var restedPage by remember(pagerState) { mutableIntStateOf(pagerState.currentPage) }

        LaunchedEffect(pagerState, selectedPage) {
            if (selectedPage < 0) return@LaunchedEffect

            val isDraggedAway = pagerState.isScrollInProgress && restedPage == selectedPage
            if (!isDraggedAway) {
                pagerState.scroll(MutatePriority.PreventUserInput) {
                    with(pagerState) { updateCurrentPage(selectedPage) }
                }
            }

            snapshotFlow { pagerState.restingPage() }
                .filterNotNull()
                .distinctUntilChanged()
                .onEach { restedPage = it }
                .filter { it != selectedPage }
                .collect { currentOnEpisodeSelected(episodeIds[it]) }
        }

        val screenReaderActions = listOfNotNull(
            episodeIds.getOrNull(selectedPage + 1)?.let { id -> nextLabel to id },
            episodeIds.getOrNull(selectedPage - 1)?.let { id -> previousLabel to id },
        ).map { (label, id) ->
            CustomAccessibilityAction(label) {
                currentOnEpisodeSelected(id)
                true
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = modifier
                .fillMaxWidth()
                .onePageForEachDrag(pagerState)
                .testTag(EpisodeDetailsTestTags.IMAGE_PAGER_TEST_TAG)
                .semantics(mergeDescendants = true) {
                    contentDescription = description
                    customActions = screenReaderActions
                },
            contentPadding = PaddingValues(horizontal = TvManiacSpacing.xLarge + TvManiacSpacing.xSmall),
            pageSpacing = TvManiacSpacing.xSmall,
        ) { page ->
            val episode = episodes[page]
            EpisodeImage(
                imageUrl = episode.imageUrl,
                isBlurred = isPageBlurred(
                    hideSpoilers = LocalBlurUnwatchedEnabled.current,
                    pageId = episode.id,
                    selectedEpisodeId = selectedEpisodeId,
                    isSelectedWatched = isSelectedWatched,
                ),
                modifier = Modifier.testTag(EpisodeDetailsTestTags.episodePage(episode.id)),
            )
        }
    }
}

@Composable
private fun Modifier.onePageForEachDrag(pagerState: PagerState): Modifier {
    val limit = remember(pagerState) { OnePageLimit(pagerState) }
    return pointerInput(limit) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            limit.startPage = pagerState.targetPage
        }
    }.nestedScroll(limit)
}

private class OnePageLimit(private val pagerState: PagerState) : NestedScrollConnection {
    var startPage: Int = pagerState.currentPage

    private val pageStep: Float
        get() = with(pagerState.layoutInfo) { pageSize + pageSpacing }.toFloat()

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput || pageStep == 0f) return Offset.Zero
        val dragged = (pagerState.currentPage - startPage + pagerState.currentPageOffsetFraction) * pageStep
        val allowed = dragged - (dragged - available.x).coerceIn(-pageStep, pageStep)
        return Offset(x = available.x - allowed, y = 0f)
    }
}

private fun PagerState.restingPage(): Int? =
    settledPage.takeIf { !isScrollInProgress && currentPageOffsetFraction.absoluteValue < RESTING_OFFSET }

@Composable
private fun EpisodeImage(
    imageUrl: String?,
    isBlurred: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(ImageDimens.BackdropAspect)
            .clip(MaterialTheme.shapes.medium),
    ) {
        PosterPlaceholder(modifier = Modifier.fillMaxSize())

        imageUrl?.let {
            AsyncImageComposable(
                model = it,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                blurContent = isBlurred,
            )
        }
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun EpisodeImagePagerPreview() {
    EpisodeImagePager(
        episodes = previewPages,
        selectedEpisodeId = 2,
        isSelectedWatched = false,
        description = previewState.seasonLink,
        previousLabel = previewLabels.previousEpisode,
        nextLabel = previewLabels.nextEpisode,
        onEpisodeSelected = {},
    )
}
