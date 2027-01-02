package com.thomaskioko.tvmaniac.ui.upnext

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.components.BoxTextItems
import com.thomaskioko.tvmaniac.compose.components.EmptyStateView
import com.thomaskioko.tvmaniac.compose.components.EpisodeRowMenuItem
import com.thomaskioko.tvmaniac.compose.components.LoadingIndicator
import com.thomaskioko.tvmaniac.compose.components.ProgressEpisodeRow
import com.thomaskioko.tvmaniac.compose.components.SelectableFilterChip
import com.thomaskioko.tvmaniac.compose.components.SnackBarStyle
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.components.TvManiacSnackBarHost
import com.thomaskioko.tvmaniac.compose.components.TvManiacTopBar
import com.thomaskioko.tvmaniac.compose.extensions.copy
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.core.base.ActivityScope
import com.thomaskioko.tvmaniac.i18n.MR
import com.thomaskioko.tvmaniac.i18n.cd_back
import com.thomaskioko.tvmaniac.i18n.label_discover_up_next
import com.thomaskioko.tvmaniac.i18n.label_new_season
import com.thomaskioko.tvmaniac.i18n.label_start_watching
import com.thomaskioko.tvmaniac.i18n.label_upnext_empty
import com.thomaskioko.tvmaniac.i18n.label_upnext_sort_air_date
import com.thomaskioko.tvmaniac.i18n.label_upnext_sort_last_watched
import com.thomaskioko.tvmaniac.i18n.resolve
import com.thomaskioko.tvmaniac.presentation.upnext.MarkWatched
import com.thomaskioko.tvmaniac.presentation.upnext.MarkWatchedLongPressed
import com.thomaskioko.tvmaniac.presentation.upnext.OpenShow
import com.thomaskioko.tvmaniac.presentation.upnext.RefreshUpNext
import com.thomaskioko.tvmaniac.presentation.upnext.UpNextAction
import com.thomaskioko.tvmaniac.presentation.upnext.UpNextBackClicked
import com.thomaskioko.tvmaniac.presentation.upnext.UpNextChangeSortOption
import com.thomaskioko.tvmaniac.presentation.upnext.UpNextEpisodeClicked
import com.thomaskioko.tvmaniac.presentation.upnext.UpNextMessageShown
import com.thomaskioko.tvmaniac.presentation.upnext.UpNextPresenter
import com.thomaskioko.tvmaniac.presentation.upnext.UpNextState
import com.thomaskioko.tvmaniac.presentation.upnext.model.UpNextEpisodeUiModel
import com.thomaskioko.tvmaniac.presentation.upnext.model.UpNextSortOrder
import com.thomaskioko.tvmaniac.testtags.upnext.UpNextTestTags
import com.thomaskioko.tvmaniac.testtags.upnext.UpNextTestTags.SCREEN_TEST_TAG
import com.thomaskioko.tvmaniac.ui.upnext.preview.UpNextStatePreviewParameterProvider
import io.github.thomaskioko.codegen.annotations.ScreenUi
import io.github.thomaskioko.codegen.annotations.TabUi
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.launch

@TabUi(presenter = UpNextPresenter::class, parentScope = ActivityScope::class)
@Composable
public fun UpNextScreen(
    presenter: UpNextPresenter,
    modifier: Modifier = Modifier,
) {
    val state by presenter.state.collectAsState()

    UpNextScreen(
        state = state,
        modifier = modifier,
        onAction = presenter::dispatch,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun UpNextScreen(
    state: UpNextState,
    modifier: Modifier = Modifier,
    onAction: (UpNextAction) -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        modifier = modifier.statusBarsPadding(),
    ) { contentPadding ->
        UpNextScreenContent(
            state = state,
            onAction = onAction,
            modifier = Modifier
                .padding(contentPadding.copy(copyBottom = false))
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .testTag(SCREEN_TEST_TAG),
        )
    }
}

@ScreenUi(presenter = UpNextPresenter::class, parentScope = ActivityScope::class)
@Composable
public fun UpNextListScreen(
    presenter: UpNextPresenter,
    modifier: Modifier = Modifier,
) {
    val state by presenter.state.collectAsState()

    UpNextListScreen(
        state = state,
        modifier = modifier,
        onAction = presenter::dispatch,
    )
}

@Composable
internal fun UpNextListScreen(
    state: UpNextState,
    onAction: (UpNextAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    Scaffold(
        modifier = modifier.statusBarsPadding(),
        topBar = {
            TvManiacTopBar(
                title = {
                    Text(
                        text = MR.strings.label_discover_up_next.resolve(context),
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = TvManiacSpacing.medium),
                    )
                },
                navigationIcon = {
                    Image(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = MR.strings.cd_back.resolve(context),
                        colorFilter = ColorFilter.tint(color = MaterialTheme.colorScheme.onSurface),
                        modifier = Modifier
                            .testTag(UpNextTestTags.BACK_BUTTON_TEST_TAG)
                            .clickable(onClick = { onAction(UpNextBackClicked) })
                            .padding(TvManiacSpacing.medium),
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { contentPadding ->
        UpNextScreenContent(
            state = state,
            onAction = onAction,
            modifier = Modifier
                .padding(contentPadding)
                .testTag(SCREEN_TEST_TAG),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun UpNextScreenContent(
    state: UpNextState,
    onAction: (UpNextAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (!state.isEmpty && !state.showLoading) {
                SortChipsRow(
                    currentSortOption = state.sortOption,
                    onSortOptionSelected = { sortOption ->
                        if (sortOption != state.sortOption) {
                            onAction(UpNextChangeSortOption(sortOption))
                            scope.launch { listState.scrollToItem(0) }
                        }
                    },
                )
            }

            PullToRefreshBox(
                isRefreshing = state.isRefreshing,
                onRefresh = { onAction(RefreshUpNext) },
                modifier = Modifier.weight(1f),
            ) {
                when {
                    state.showLoading -> LoadingIndicator(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag(UpNextTestTags.PROGRESS_INDICATOR),
                    )

                    state.isEmpty -> UpNextEmptyState()
                    else -> UpNextLoadedContent(
                        state = state,
                        listState = listState,
                        onAction = onAction,
                    )
                }
            }
        }

        TvManiacSnackBarHost(
            message = state.message?.message,
            messageId = state.message?.id,
            style = SnackBarStyle.Error,
            onDismiss = { state.message?.let { onAction(UpNextMessageShown(it.id)) } },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding(),
        )
    }
}

@Composable
private fun UpNextEmptyState() {
    val context = LocalContext.current
    LazyColumn(
        modifier = Modifier
            .testTag(UpNextTestTags.EMPTY_STATE_LIST_TEST_TAG)
            .fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            EmptyStateView(
                modifier = Modifier.testTag(UpNextTestTags.EMPTY_STATE_TEST_TAG),
                imageVector = Icons.Outlined.Inbox,
                title = MR.strings.label_upnext_empty.resolve(context),
            )
        }
    }
}

@Composable
private fun UpNextLoadedContent(
    state: UpNextState,
    listState: LazyListState,
    onAction: (UpNextAction) -> Unit,
) {
    LazyColumn(
        state = listState,
        verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.xSmall),
        contentPadding = PaddingValues(horizontal = TvManiacSpacing.xSmall, vertical = TvManiacSpacing.xSmall),
        modifier = Modifier
            .testTag(UpNextTestTags.PAGE_LIST_TEST_TAG)
            .fillMaxSize(),
    ) {
        episodeRows(state.episodes, showProgressBar = true, state.updatingEpisodeIds, onAction)

        if (state.startWatching.isNotEmpty()) {
            item(key = UpNextTestTags.START_WATCHING_TITLE, contentType = "GroupTitle") {
                BoxTextItems(
                    title = MR.strings.label_start_watching.resolve(LocalContext.current),
                    modifier = Modifier
                        .animateItem()
                        .padding(horizontal = TvManiacSpacing.xSmall, vertical = TvManiacSpacing.small)
                        .testTag(UpNextTestTags.START_WATCHING_TITLE)
                        .semantics(mergeDescendants = true) { heading() },
                )
            }
            episodeRows(state.startWatching, showProgressBar = false, state.updatingEpisodeIds, onAction)
        }

        item {
            Spacer(modifier = Modifier.navigationBarsPadding())
        }
    }
}

private fun LazyListScope.episodeRows(
    episodes: ImmutableList<UpNextEpisodeUiModel>,
    showProgressBar: Boolean,
    updatingEpisodeIds: ImmutableSet<Long>,
    onAction: (UpNextAction) -> Unit,
) {
    items(
        items = episodes,
        key = { it.showId },
        contentType = { "UpNextItem" },
    ) { episode ->
        UpNextRow(
            episode = episode,
            showProgressBar = showProgressBar,
            updatingEpisodeIds = updatingEpisodeIds,
            onAction = onAction,
            modifier = Modifier.animateItem(),
        )
    }
}

@Composable
private fun UpNextRow(
    episode: UpNextEpisodeUiModel,
    showProgressBar: Boolean,
    updatingEpisodeIds: ImmutableSet<Long>,
    onAction: (UpNextAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val menuItems = episode.menuItems.map { model ->
        EpisodeRowMenuItem(model.item.name, model.label, model.isDestructive, model.startsGroup) {
            episode.episodeId?.let { onAction(UpNextAction.EpisodeMenuItemClicked(it, model.item)) }
        }
    }.toImmutableList()

    ProgressEpisodeRow(
        modifier = modifier,
        episodeId = episode.episodeId,
        showName = episode.showName,
        episodeNumber = episode.formattedEpisodeNumber,
        remainingEpisodes = episode.remainingEpisodes,
        runtime = episode.formattedRuntime,
        episodeTitle = episode.episodeName,
        imageUrl = episode.imageUrl,
        watchedCount = episode.watchedCount,
        totalCount = episode.totalCount,
        showProgressBar = showProgressBar,
        timeLeft = episode.timeLeft,
        newSeasonLabel = if (episode.isNewSeason) MR.strings.label_new_season.resolve(LocalContext.current) else null,
        contentDescription = episode.contentDescription,
        watchedLabel = episode.watchedLabel,
        menuItems = menuItems,
        testTag = UpNextTestTags.episodeRow(episode.showId),
        markWatchedTestTag = UpNextTestTags.watchedButton(episode.showId),
        onClick = { episode.episodeId?.let { onAction(UpNextEpisodeClicked(it)) } },
        onShowTitleClick = { onAction(OpenShow(episode.showId)) },
        onMarkWatched = {
            onAction(
                MarkWatched(
                    showId = episode.showId,
                    episodeId = episode.episodeId!!,
                    seasonNumber = episode.seasonNumber!!,
                    episodeNumber = episode.episodeNumber!!,
                ),
            )
        },
        onMarkWatchedLongPress = {
            onAction(
                MarkWatchedLongPressed(
                    showId = episode.showId,
                    episodeId = episode.episodeId!!,
                    seasonNumber = episode.seasonNumber!!,
                    episodeNumber = episode.episodeNumber!!,
                ),
            )
        },
        isUpdating = episode.episodeId != null && episode.episodeId in updatingEpisodeIds,
    )
}

@Composable
private fun TopBarContent(
    state: UpNextState,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (state.isLoading) {
            LoadingIndicator(
                modifier = Modifier
                    .padding(start = TvManiacSpacing.xSmall)
                    .size(20.dp),
            )
        }
    }
}

@Composable
private fun SortChipsRow(
    currentSortOption: UpNextSortOrder,
    onSortOptionSelected: (UpNextSortOrder) -> Unit,
) {
    val context = LocalContext.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = TvManiacSpacing.xSmall, vertical = TvManiacSpacing.xxSmall),
        horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.xSmall),
    ) {
        SelectableFilterChip(
            label = MR.strings.label_upnext_sort_last_watched.resolve(context),
            isSelected = currentSortOption == UpNextSortOrder.LAST_WATCHED,
            onClick = { onSortOptionSelected(UpNextSortOrder.LAST_WATCHED) },
        )
        SelectableFilterChip(
            label = MR.strings.label_upnext_sort_air_date.resolve(context),
            isSelected = currentSortOption == UpNextSortOrder.AIR_DATE,
            onClick = { onSortOptionSelected(UpNextSortOrder.AIR_DATE) },
        )
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun UpNextListScreenPreview(
    @PreviewParameter(UpNextStatePreviewParameterProvider::class) state: UpNextState,
) {
    UpNextListScreen(
        state = state,
        onAction = {},
    )
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun UpNextScreenPreview(
    @PreviewParameter(UpNextStatePreviewParameterProvider::class) state: UpNextState,
) {
    UpNextScreen(
        state = state,
        onAction = {},
    )
}
