package com.thomaskioko.tvmaniac.episodedetails.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.TargetedFlingBehavior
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
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.thomaskioko.tvmaniac.compose.components.AsyncImageComposable
import com.thomaskioko.tvmaniac.compose.components.PosterPlaceholder
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.theme.ImageDimens
import com.thomaskioko.tvmaniac.compose.theme.TvManiacElevation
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
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

private const val RESTING_OFFSET = 0.01f
private const val SIDE_PAGE_SCALE = 0.88f
private const val FADE_OUT_BY_THE_MIDDLE = 2f
private val MINIMUM_SWIPE_SPEED = 400.dp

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
    onPagerShown: (PagerState?) -> Unit = {},
) {
    val episodeIds = episodes.map { it.id }

    key(episodeIds) {
        val selectedPage = episodeIds.indexOf(selectedEpisodeId)
        val pagerState = rememberPagerState(initialPage = selectedPage.coerceAtLeast(0)) { episodes.size }
        val currentOnEpisodeSelected by rememberUpdatedState(onEpisodeSelected)
        var restedPage by remember(pagerState) { mutableIntStateOf(pagerState.currentPage) }
        val minimumVelocity = with(LocalDensity.current) { MINIMUM_SWIPE_SPEED.toPx() }
        val flingBehavior = remember(pagerState, minimumVelocity) { OnePageFling(pagerState, minimumVelocity) }

        DisposableEffect(pagerState) {
            onPagerShown(pagerState)
            onDispose { onPagerShown(null) }
        }

        LaunchedEffect(pagerState, flingBehavior, selectedPage) {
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
                .onEach {
                    restedPage = it
                    flingBehavior.startPage = it
                }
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

        val layoutDirection = LocalLayoutDirection.current

        HorizontalPager(
            state = pagerState,
            modifier = modifier
                .fillMaxWidth()
                .testTag(EpisodeDetailsTestTags.IMAGE_PAGER_TEST_TAG)
                .semantics(mergeDescendants = true) {
                    contentDescription = description
                    customActions = screenReaderActions
                },
            contentPadding = PaddingValues(horizontal = TvManiacSpacing.large),
            pageSpacing = TvManiacSpacing.xSmall,
            flingBehavior = flingBehavior,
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
                modifier = Modifier
                    .scaledByDistance(pagerState, page, layoutDirection)
                    .testTag(EpisodeDetailsTestTags.episodePage(episode.id)),
            )
        }
    }
}

internal fun Modifier.fadedByDistance(
    pagerState: () -> PagerState?,
    page: Int,
    episodes: ImmutableList<EpisodePageModel>,
    isReduceMotion: Boolean,
): Modifier = graphicsLayer {
    val pager = pagerState() ?: return@graphicsLayer
    val position = pager.position

    alpha = if (isReduceMotion) {
        if (pager.isOn(page)) 1f else 0f
    } else {
        val otherPage = if (position > page) page + 1 else page - 1
        val fadeRate = if (episodes.getOrNull(otherPage)?.info != null) 1f else FADE_OUT_BY_THE_MIDDLE

        (1f - (position - page).absoluteValue * fadeRate).coerceAtLeast(0f)
    }
}

internal fun PagerState.isOn(page: Int): Boolean = position.roundToInt() == page

internal fun PagerState.pagesInView(): List<Int> =
    listOf(floor(position + RESTING_OFFSET).toInt(), ceil(position - RESTING_OFFSET).toInt()).distinct()

private val PagerState.position: Float
    get() = currentPage + currentPageOffsetFraction

private class OnePageFling(
    private val pagerState: PagerState,
    private val minimumVelocity: Float,
) : TargetedFlingBehavior {
    var startPage: Int = pagerState.currentPage

    override suspend fun ScrollScope.performFling(
        initialVelocity: Float,
        onRemainingDistanceUpdated: (Float) -> Unit,
    ): Float {
        val position = pagerState.position
        val page = when {
            initialVelocity > minimumVelocity -> floor(position).toInt() + 1
            initialVelocity < -minimumVelocity -> ceil(position).toInt() - 1
            else -> position.roundToInt()
        }
        startPage = page.coerceIn(startPage - 1, startPage + 1).coerceIn(0, pagerState.pageCount - 1)

        val pageStep = with(pagerState.layoutInfo) { pageSize + pageSpacing }
        val distance = (startPage - position) * pageStep
        var travelled = 0f
        animate(
            initialValue = 0f,
            targetValue = distance,
            initialVelocity = initialVelocity.takeIf { it * distance > 0f } ?: 0f,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        ) { value, _ ->
            val next = value.coerceIn(minOf(0f, distance), maxOf(0f, distance))
            scrollBy(next - travelled)
            travelled = next
            onRemainingDistanceUpdated(distance - travelled)
        }
        return 0f
    }
}

private fun Modifier.scaledByDistance(pagerState: PagerState, page: Int, layoutDirection: LayoutDirection): Modifier = graphicsLayer {
    val distance = page - pagerState.position
    val isToTheRight = (distance > 0) == (layoutDirection == LayoutDirection.Ltr)
    val scale = lerp(1f, SIDE_PAGE_SCALE, distance.absoluteValue.coerceAtMost(1f))

    scaleX = scale
    scaleY = scale
    transformOrigin = TransformOrigin(pivotFractionX = if (isToTheRight) 0f else 1f, pivotFractionY = 0.5f)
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
            .shadow(elevation = TvManiacElevation.large, shape = MaterialTheme.shapes.medium)
            .clip(MaterialTheme.shapes.medium)
            .border(faintBorder, MaterialTheme.shapes.medium),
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
