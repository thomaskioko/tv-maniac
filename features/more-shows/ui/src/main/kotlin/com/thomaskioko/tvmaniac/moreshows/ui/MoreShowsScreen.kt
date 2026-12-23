package com.thomaskioko.tvmaniac.moreshows.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.pullrefresh.PullRefreshIndicator
import androidx.compose.material.pullrefresh.PullRefreshState
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import com.thomaskioko.tvmaniac.compose.components.LoadingIndicator
import com.thomaskioko.tvmaniac.compose.components.PosterCard
import com.thomaskioko.tvmaniac.compose.components.SnackBarStyle
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.components.TvManiacSnackBarHost
import com.thomaskioko.tvmaniac.compose.components.TvManiacTopBar
import com.thomaskioko.tvmaniac.compose.theme.ImageDimens
import com.thomaskioko.tvmaniac.compose.theme.Layout
import com.thomaskioko.tvmaniac.core.base.ActivityScope
import com.thomaskioko.tvmaniac.moreshows.presentation.DismissErrorMessage
import com.thomaskioko.tvmaniac.moreshows.presentation.MoreBackClicked
import com.thomaskioko.tvmaniac.moreshows.presentation.MoreShowClicked
import com.thomaskioko.tvmaniac.moreshows.presentation.MoreShowsActions
import com.thomaskioko.tvmaniac.moreshows.presentation.MoreShowsPresenter
import com.thomaskioko.tvmaniac.moreshows.presentation.MoreShowsState
import com.thomaskioko.tvmaniac.moreshows.presentation.RefreshMoreShows
import com.thomaskioko.tvmaniac.moreshows.presentation.TvShow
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

@Composable
internal fun MoreShowsScreen(
    state: MoreShowsState,
    onAction: (MoreShowsActions) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val pagedList = state.pagingDataFlow.collectAsLazyPagingItems()
    val refreshing = remember { pagedList.loadState.refresh is LoadState.Loading }

    val refreshState = rememberPullRefreshState(
        refreshing = false,
        onRefresh = { onAction(RefreshMoreShows) },
    )

    Scaffold(
        modifier = modifier.statusBarsPadding(),
        topBar = {
            TvManiacTopBar(
                title = {
                    Text(
                        text = state.categoryTitle ?: "",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp),
                    )
                },
                navigationIcon = {
                    Image(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(color = MaterialTheme.colorScheme.onSurface),
                        modifier = Modifier
                            .clickable(onClick = { onAction(MoreBackClicked) })
                            .padding(16.dp),
                    )
                },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { contentPadding ->
        GridContent(
            contentPadding = contentPadding,
            lazyPagingItems = pagedList,
            scrollBehavior = scrollBehavior,
            refreshState = refreshState,
            refreshing = refreshing,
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
            verticalArrangement = Arrangement.spacedBy(ImageDimens.GridItemSpacing),
            horizontalArrangement = Arrangement.spacedBy(ImageDimens.GridItemSpacing),
            state = listState,
            modifier = modifier
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .padding(contentPadding)
                .padding(horizontal = ImageDimens.GridItemSpacing)
                .fillMaxHeight()
                .testTag(MoreShowsTestTags.GRID_TEST_TAG),
        ) {
            items(
                count = lazyPagingItems.itemCount,
                key = { index -> index },
                contentType = { lazyPagingItems[it] },
            ) { index ->
                val show = lazyPagingItems[index]
                show?.let {
                    PosterCard(
                        imageUrl = show.posterImageUrl,
                        onClick = { onAction(MoreShowClicked(show.showId)) },
                        modifier = Modifier
                            .animateItem()
                            .fillMaxWidth()
                            .testTag(MoreShowsTestTags.showCard(show.showId)),
                        title = show.title,
                        isInLibrary = show.inLibrary,
                    )
                }
            }

            if (lazyPagingItems.loadState.append == LoadState.Loading) {
                item(span = { GridItemSpan(1) }) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                    ) {
                        LoadingIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .wrapContentSize(Alignment.Center)
                                .padding(24.dp),
                        )
                    }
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
