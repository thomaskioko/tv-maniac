package com.thomaskioko.tvmaniac.discover.ui.component

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import com.thomaskioko.tvmaniac.compose.components.ExpandingText
import com.thomaskioko.tvmaniac.compose.components.GlassHeaderDefaults
import com.thomaskioko.tvmaniac.compose.components.ParallaxCarouselImage
import com.thomaskioko.tvmaniac.compose.components.ShowLogo
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.compose.util.LocalAutoAdvanceEnabled
import com.thomaskioko.tvmaniac.discover.presenter.model.DiscoverShow
import com.thomaskioko.tvmaniac.discover.ui.discoverFeaturedContentSuccess
import com.thomaskioko.tvmaniac.discover.ui.discoverShow
import com.thomaskioko.tvmaniac.testtags.discover.DiscoverTestTags
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

@Composable
internal fun DiscoverHeaderContent(
    showList: ImmutableList<DiscoverShow>,
    pagerState: PagerState,
    modifier: Modifier = Modifier,
    onShowClicked: (Long) -> Unit,
) {
    Column(
        modifier = modifier.windowInsetsPadding(
            WindowInsets.systemBars.only(WindowInsetsSides.Horizontal),
        ),
    ) {
        PosterCardsPager(
            pagerState = pagerState,
            list = showList,
            onClick = onShowClicked,
        )
    }
}

@Composable
internal fun PosterCardsPager(
    pagerState: PagerState,
    list: ImmutableList<DiscoverShow>,
    modifier: Modifier = Modifier,
    onClick: (Long) -> Unit,
) {
    val memoizedOnClick = remember(onClick) { onClick }
    if (list.isEmpty()) return

    val density = LocalDensity.current
    val containerHeight = with(density) {
        LocalWindowInfo.current.containerSize.height.toDp()
    }
    val pagerHeight = containerHeight / 1.5f
    Box {
        HorizontalPager(
            modifier = modifier
                .fillMaxWidth()
                .height(pagerHeight)
                .testTag(DiscoverTestTags.FEATURED_PAGER_TEST_TAG),
            state = pagerState,
            key = { index -> list[index].showId },
            verticalAlignment = Alignment.Bottom,
        ) { currentPage ->

            val currentShow = remember(list, currentPage) { list[currentPage] }
            ParallaxCarouselImage(
                state = pagerState,
                currentPage = currentPage,
                imageUrl = currentShow.headerImageUrl,
                modifier = Modifier
                    .testTag(DiscoverTestTags.featuredShowItem(currentShow.showId))
                    .semantics {
                        contentDescription = currentShow.title
                        heading()
                    }
                    .clickable(role = Role.Button, onClick = { memoizedOnClick(currentShow.showId) }),
            ) {
                ShowCardOverlay(
                    title = currentShow.title,
                    logoUrl = currentShow.logoImageUrl,
                    overview = currentShow.overView,
                    pageHeight = pagerHeight,
                )
            }
        }

        if (list.isNotEmpty()) {
            val isInPreview = LocalInspectionMode.current
            val autoAdvanceEnabled = LocalAutoAdvanceEnabled.current
            LaunchedEffect(Unit) {
                if (!pagerState.isScrollInProgress && pagerState.currentPageOffsetFraction != 0f) {
                    pagerState.scrollToPage(pagerState.currentPage)
                }
            }
            LaunchedEffect(key1 = list.size, key2 = autoAdvanceEnabled) {
                if (isInPreview) return@LaunchedEffect
                if (!autoAdvanceEnabled) return@LaunchedEffect

                while (true) {
                    delay(4_500.milliseconds)

                    val nextPage = if (pagerState.currentPage + 1 < list.size) {
                        pagerState.currentPage + 1
                    } else {
                        0
                    }

                    pagerState.animateScrollToPage(
                        page = nextPage,
                        animationSpec = tween(
                            durationMillis = 800,
                            easing = FastOutSlowInEasing,
                        ),
                    )
                }
            }

            CircularIndicator(
                modifier = Modifier.align(Alignment.BottomCenter),
                totalItems = list.size,
                currentPage = pagerState.currentPage,
                isUserScrolling = pagerState.isScrollInProgress,
            )
        }
    }
}

@Composable
private fun ShowCardOverlay(
    title: String,
    logoUrl: String?,
    overview: String?,
    pageHeight: Dp,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Bottom,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(modifier = Modifier.widthIn(max = pageHeight)) {
            ShowLogo(title = title, logoUrl = logoUrl, modifier = Modifier.semantics { hideFromAccessibility() })
        }

        Box(
            modifier = Modifier
                .heightIn(min = pageHeight * (1f - GlassHeaderDefaults.LogoBottom))
                .padding(
                    start = TvManiacSpacing.medium,
                    top = TvManiacSpacing.xSmall,
                    end = TvManiacSpacing.medium,
                    bottom = TvManiacSpacing.xLarge,
                ),
            contentAlignment = Alignment.TopCenter,
        ) {
            overview?.let {
                ExpandingText(
                    text = it,
                    textStyle = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
                )
            }
        }
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
internal fun DiscoverHeaderContentPreview() {
    val pagerState = rememberPagerState(pageCount = { 5 })
    DiscoverHeaderContent(
        showList = discoverFeaturedContentSuccess.featuredShows,
        pagerState = pagerState,
        onShowClicked = {},
    )
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun DiscoverHeaderContentLogoPreview() {
    val pagerState = rememberPagerState(pageCount = { 1 })
    DiscoverHeaderContent(
        showList = persistentListOf(
            discoverShow.copy(
                headerImageUrl = discoverShow.posterImageUrl,
                logoImageUrl = "/kEl2t3OhXc3Zb9FBh1AuYzRTgZp.png",
            ),
        ),
        pagerState = pagerState,
        onShowClicked = {},
    )
}
