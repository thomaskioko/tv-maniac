package com.thomaskioko.tvmaniac.moreshows.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.pullrefresh.PullRefreshIndicator
import androidx.compose.material.pullrefresh.PullRefreshState
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import com.thomaskioko.tvmaniac.compose.components.InlineSectionError
import com.thomaskioko.tvmaniac.compose.components.LoadingIndicator
import com.thomaskioko.tvmaniac.compose.components.PosterCaptionCard
import com.thomaskioko.tvmaniac.compose.components.SnackBarStyle
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacLargeTopBar
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.components.TvManiacSnackBarHost
import com.thomaskioko.tvmaniac.compose.theme.Layout
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.core.base.ActivityScope
import com.thomaskioko.tvmaniac.i18n.MR
import com.thomaskioko.tvmaniac.i18n.generic_retry
import com.thomaskioko.tvmaniac.i18n.resolve
import com.thomaskioko.tvmaniac.moreshows.presentation.DismissErrorMessage
import com.thomaskioko.tvmaniac.moreshows.presentation.MoreBackClicked
import com.thomaskioko.tvmaniac.moreshows.presentation.MoreShowClicked
import com.thomaskioko.tvmaniac.moreshows.presentation.MoreShowsActions
import com.thomaskioko.tvmaniac.moreshows.presentation.MoreShowsPresenter
import com.thomaskioko.tvmaniac.moreshows.presentation.MoreShowsState
import com.thomaskioko.tvmaniac.moreshows.presentation.RefreshMoreShows
import com.thomaskioko.tvmaniac.moreshows.presentation.RetryLoadMore
import com.thomaskioko.tvmaniac.moreshows.presentation.TvShow
import com.thomaskioko.tvmaniac.moreshows.presentation.UpcomingMonthPresenter
import com.thomaskioko.tvmaniac.testtags.moreshows.MoreShowsTestTags
import io.github.thomaskioko.codegen.annotations.ScreenUi

@ScreenUi(presenter = MoreShowsPresenter::class, parentScope = ActivityScope::class)
@Composable
public fun MoreShowsScreen(
    presenter: MoreShowsPresenter,
    modifier: Modifier = Modifier,
) {
    val state by presenter.state.collectAsState()

    MoreShowsScreen(
        modifier = modifier,
        state = state,
        onAction = presenter::dispatch,
    )
}

@ScreenUi(presenter = UpcomingMonthPresenter::class, parentScope = ActivityScope::class)
@Composable
public fun UpcomingMonthScreen(
    presenter: UpcomingMonthPresenter,
    modifier: Modifier = Modifier,
) {
    val state by presenter.state.collectAsState()

    MoreShowsScreen(
        modifier = modifier,
        state = state,
        onAction = presenter::dispatch,
    )
}

@Composable
internal fun MoreShowsScreen(
    state: MoreShowsState,
    onAction: (MoreShowsActions) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val pagedList = state.pagingDataFlow.collectAsLazyPagingItems()

    val refreshState = rememberPullRefreshState(
        refreshing = state.isRefreshLoading,
        onRefresh = { onAction(RefreshMoreShows) },
    )

    Scaffold(
        modifier = modifier.statusBarsPadding(),
        topBar = {
            TvManiacLargeTopBar(
                title = state.categoryTitle.orEmpty(),
                onBackClicked = { onAction(MoreBackClicked) },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { contentPadding ->
        GridContent(
            contentPadding = contentPadding,
            lazyPagingItems = pagedList,
            scrollBehavior = scrollBehavior,
            refreshState = refreshState,
            refreshing = state.isRefreshLoading,
            appendError = state.appendError,
            onAction = onAction,
        )

        TvManiacSnackBarHost(
            modifier = Modifier.padding(contentPadding),
            message = state.errorMessage,
            style = SnackBarStyle.Error,
            onDismiss = { onAction(DismissErrorMessage) },
        )
    }
}

@ExperimentalFoundationApi
@Composable
internal fun GridContent(
    lazyPagingItems: LazyPagingItems<TvShow>,
    scrollBehavior: TopAppBarScrollBehavior,
    contentPadding: PaddingValues,
    refreshing: Boolean,
    appendError: String?,
    refreshState: PullRefreshState,
    onAction: (MoreShowsActions) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyGridState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pullRefresh(state = refreshState),
        contentAlignment = Alignment.Center,
    ) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(Layout.posterColumns),
            verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.small),
            horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.small),
            contentPadding = PaddingValues(horizontal = Layout.bodyMargin),
            state = listState,
            modifier = modifier
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .padding(contentPadding)
                .fillMaxSize()
                .testTag(MoreShowsTestTags.GRID_TEST_TAG),
        ) {
            items(
                count = lazyPagingItems.itemCount,
                key = { index -> index },
                contentType = { lazyPagingItems[it] },
            ) { index ->
                val show = lazyPagingItems[index]
                show?.let {
                    PosterCaptionCard(
                        imageUrl = show.posterImageUrl,
                        title = show.title,
                        onClick = { onAction(MoreShowClicked(show.showId)) },
                        modifier = Modifier
                            .animateItem()
                            .fillMaxWidth()
                            .testTag(MoreShowsTestTags.showCard(show.showId)),
                        date = show.date,
                        year = show.year,
                        imageWidth = Dp.Unspecified,
                        isInLibrary = show.inLibrary,
                    )
                }
            }

            if (lazyPagingItems.loadState.append == LoadState.Loading) {
                item(span = { GridItemSpan(1) }) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(TvManiacSpacing.large),
                    ) {
                        LoadingIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .wrapContentSize(Alignment.Center)
                                .padding(TvManiacSpacing.large),
                        )
                    }
                }
            }

            if (lazyPagingItems.loadState.append is LoadState.Error) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    InlineSectionError(
                        message = appendError.orEmpty(),
                        retryLabel = MR.strings.generic_retry.resolve(LocalContext.current),
                        onRetry = { onAction(RetryLoadMore) },
                        retryModifier = Modifier.testTag(MoreShowsTestTags.RETRY_TEST_TAG),
                    )
                }
            }
        }

        PullRefreshIndicator(
            refreshing = refreshing,
            state = refreshState,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(contentPadding),
            scale = true,
            backgroundColor = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.secondary,
        )
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun ShowsGridContentPreview(
    @PreviewParameter(MoreShowsPreviewParameterProvider::class) state: MoreShowsState,
) {
    MoreShowsScreen(
        state = state,
        onAction = {},
    )
}
