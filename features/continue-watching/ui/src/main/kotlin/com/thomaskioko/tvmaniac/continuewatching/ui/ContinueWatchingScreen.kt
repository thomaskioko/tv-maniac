package com.thomaskioko.tvmaniac.continuewatching.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.components.BadgeEpisodeRow
import com.thomaskioko.tvmaniac.compose.components.CompactShowRow
import com.thomaskioko.tvmaniac.compose.components.DetailedShowCard
import com.thomaskioko.tvmaniac.compose.components.EmptyStateView
import com.thomaskioko.tvmaniac.compose.components.EpisodeRowMenuItem
import com.thomaskioko.tvmaniac.compose.components.LoadingIndicator
import com.thomaskioko.tvmaniac.compose.components.PosterCard
import com.thomaskioko.tvmaniac.compose.components.ShowLinearProgressIndicator
import com.thomaskioko.tvmaniac.compose.components.SnackBarStyle
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.components.TvManiacSnackBarHost
import com.thomaskioko.tvmaniac.compose.components.metadataWithAccentDots
import com.thomaskioko.tvmaniac.compose.theme.ImageDimens
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.continuewatching.presenter.ContinueWatchingAction
import com.thomaskioko.tvmaniac.continuewatching.presenter.ContinueWatchingEpisodeClicked
import com.thomaskioko.tvmaniac.continuewatching.presenter.ContinueWatchingListStyle
import com.thomaskioko.tvmaniac.continuewatching.presenter.ContinueWatchingMessageShown
import com.thomaskioko.tvmaniac.continuewatching.presenter.ContinueWatchingPresenter
import com.thomaskioko.tvmaniac.continuewatching.presenter.ContinueWatchingShowClicked
import com.thomaskioko.tvmaniac.continuewatching.presenter.ContinueWatchingState
import com.thomaskioko.tvmaniac.continuewatching.presenter.MarkUpNextEpisodeWatched
import com.thomaskioko.tvmaniac.continuewatching.presenter.MarkUpNextEpisodeWatchedLongPressed
import com.thomaskioko.tvmaniac.continuewatching.presenter.RefreshContinueWatching
import com.thomaskioko.tvmaniac.continuewatching.presenter.ShowTitleClicked
import com.thomaskioko.tvmaniac.continuewatching.presenter.model.ContinueWatchingItem
import com.thomaskioko.tvmaniac.continuewatching.presenter.model.EpisodeBadge
import com.thomaskioko.tvmaniac.continuewatching.presenter.model.UpNextEpisodeItem
import com.thomaskioko.tvmaniac.core.base.ActivityScope
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeMenuItem
import com.thomaskioko.tvmaniac.testtags.myshows.MyShowsTestTags
import io.github.thomaskioko.codegen.annotations.TabUi
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.toImmutableList

@TabUi(presenter = ContinueWatchingPresenter::class, parentScope = ActivityScope::class)
@Composable
public fun ContinueWatchingScreen(
    presenter: ContinueWatchingPresenter,
    modifier: Modifier = Modifier,
) {
    val state by presenter.state.collectAsState()

    ContinueWatchingScreen(
        state = state,
        onAction = presenter::dispatch,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun ContinueWatchingScreen(
    state: ContinueWatchingState,
    modifier: Modifier = Modifier,
    onAction: (ContinueWatchingAction) -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag(MyShowsTestTags.SCREEN_TEST_TAG),
    ) {
        PullToRefreshBox(
            modifier = Modifier.padding(horizontal = TvManiacSpacing.xSmall),
            isRefreshing = state.isRefreshing,
            onRefresh = { onAction(RefreshContinueWatching(forceRefresh = true)) },
        ) {
            AnimatedContent(
                targetState = state.listStyle,
                transitionSpec = {
                    (scaleIn(animationSpec = spring()) + fadeIn()) togetherWith
                        (scaleOut(animationSpec = spring()) + fadeOut())
                },
                label = "list_style_animation",
            ) { listStyle ->
                val hasNoItems = state.watchNextItems.isEmpty() && state.staleItems.isEmpty()
                val hasNoEpisodes = state.watchNextEpisodes.isEmpty() && state.staleEpisodes.isEmpty()

                when {
                    state.showLoading -> {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            LoadingIndicator()
                        }
                    }

                    listStyle == ContinueWatchingListStyle.Grid -> {
                        if (hasNoItems) {
                            EmptyStateView(
                                modifier = Modifier.testTag(MyShowsTestTags.EMPTY_STATE_TEST_TAG),
                                imageVector = Icons.Outlined.Inbox,
                                title = state.labels.emptyTitle,
                                message = state.labels.emptyResultMessage.ifBlank { null },
                            )
                        } else {
                            SectionedContinueWatchingGridContent(
                                watchNextTitle = state.labels.watchingTitle,
                                staleTitle = state.labels.staleTitle,
                                watchNextItems = state.watchNextItems,
                                staleItems = state.staleItems,
                                scrollBehavior = scrollBehavior,
                                onItemClicked = { onAction(ContinueWatchingShowClicked(it)) },
                            )
                        }
                    }

                    listStyle == ContinueWatchingListStyle.Compact -> {
                        if (hasNoItems) {
                            EmptyStateView(
                                modifier = Modifier.testTag(MyShowsTestTags.EMPTY_STATE_TEST_TAG),
                                imageVector = Icons.Outlined.Inbox,
                                title = state.labels.emptyTitle,
                                message = state.labels.emptyResultMessage.ifBlank { null },
                            )
                        } else {
                            SectionedContinueWatchingCompactContent(
                                watchNextTitle = state.labels.watchingTitle,
                                staleTitle = state.labels.staleTitle,
                                watchNextItems = state.watchNextItems,
                                staleItems = state.staleItems,
                                scrollBehavior = scrollBehavior,
                                onItemClicked = { onAction(ContinueWatchingShowClicked(it)) },
                            )
                        }
                    }

                    listStyle == ContinueWatchingListStyle.Detailed -> {
                        if (hasNoItems) {
                            EmptyStateView(
                                modifier = Modifier.testTag(MyShowsTestTags.EMPTY_STATE_TEST_TAG),
                                imageVector = Icons.Outlined.Inbox,
                                title = state.labels.emptyTitle,
                                message = state.labels.emptyResultMessage.ifBlank { null },
                            )
                        } else {
                            SectionedContinueWatchingDetailedContent(
                                watchNextTitle = state.labels.watchingTitle,
                                staleTitle = state.labels.staleTitle,
                                watchNextItems = state.watchNextItems,
                                staleItems = state.staleItems,
                                scrollBehavior = scrollBehavior,
                                onItemClicked = { onAction(ContinueWatchingShowClicked(it)) },
                                onEpisodeClicked = { onAction(ContinueWatchingEpisodeClicked(it)) },
                            )
                        }
                    }

                    else -> {
                        if (hasNoEpisodes) {
                            EmptyStateView(
                                imageVector = Icons.Outlined.CheckCircle,
                                title = state.labels.upToDate,
                            )
                        } else {
                            SectionedUpNextListContent(
                                watchNextTitle = state.labels.watchingTitle,
                                staleTitle = state.labels.staleTitle,
                                premiereLabel = state.labels.premiereBadge,
                                newLabel = state.labels.newBadge,
                                watchNextEpisodes = state.watchNextEpisodes,
                                staleEpisodes = state.staleEpisodes,
                                updatingEpisodeIds = state.updatingEpisodeIds,
                                scrollBehavior = scrollBehavior,
                                onEpisodeClicked = { episodeId ->
                                    onAction(ContinueWatchingEpisodeClicked(episodeId))
                                },
                                onShowTitleClicked = { showId ->
                                    onAction(ShowTitleClicked(showId))
                                },
                                onMarkWatched = { episode ->
                                    onAction(
                                        MarkUpNextEpisodeWatched(
                                            showId = episode.showId,
                                            episodeId = episode.episodeId,
                                            seasonNumber = episode.seasonNumber,
                                            episodeNumber = episode.episodeNumber,
                                        ),
                                    )
                                },
                                onMenuItemClick = { episode, item ->
                                    onAction(ContinueWatchingAction.EpisodeMenuItemClicked(episode.episodeId, item))
                                },
                                onMarkWatchedLongPress = { episode ->
                                    onAction(
                                        MarkUpNextEpisodeWatchedLongPressed(
                                            showId = episode.showId,
                                            episodeId = episode.episodeId,
                                            seasonNumber = episode.seasonNumber,
                                            episodeNumber = episode.episodeNumber,
                                        ),
                                    )
                                },
                            )
                        }
                    }
                }
            }
        }

        TvManiacSnackBarHost(
            message = state.message?.message,
            messageId = state.message?.id,
            style = SnackBarStyle.Error,
            onDismiss = { state.message?.let { onAction(ContinueWatchingMessageShown(it.id)) } },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SectionedContinueWatchingGridContent(
    watchNextTitle: String,
    staleTitle: String,
    watchNextItems: ImmutableList<ContinueWatchingItem>,
    staleItems: ImmutableList<ContinueWatchingItem>,
    scrollBehavior: TopAppBarScrollBehavior,
    onItemClicked: (Long) -> Unit,
) {
    val chunkedWatchNext = remember(watchNextItems) {
        watchNextItems.chunked(3).map { it.toImmutableList() }.toImmutableList()
    }
    val chunkedStale = remember(staleItems) {
        staleItems.chunked(3).map { it.toImmutableList() }.toImmutableList()
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(ImageDimens.GridItemSpacing),
        modifier = Modifier
            .testTag(MyShowsTestTags.MY_SHOWS_GRID_TEST_TAG)
            .nestedScroll(scrollBehavior.nestedScrollConnection)
            .padding(horizontal = ImageDimens.GridItemSpacing),
    ) {
        if (chunkedWatchNext.isNotEmpty()) {
            stickyHeader(key = "grid_header_watch_next") {
                SectionHeader(title = watchNextTitle)
            }
            items(
                items = chunkedWatchNext,
                key = { "watchnext_row_${it.first().showId}" },
                contentType = { "WatchnextRow" },
            ) { rowItems ->
                GridRow(
                    items = rowItems,
                    onItemClicked = onItemClicked,
                )
            }
        }

        if (chunkedStale.isNotEmpty()) {
            stickyHeader(key = "grid_header_stale") {
                SectionHeader(title = staleTitle)
            }
            items(
                items = chunkedStale,
                key = { "stale_row_${it.first().showId}" },
                contentType = { "StaleRow" },
            ) { rowItems ->
                GridRow(
                    items = rowItems,
                    onItemClicked = onItemClicked,
                )
            }
        }

        item {
            Spacer(modifier = Modifier.navigationBarsPadding())
        }
    }
}

@Composable
private fun GridRow(
    items: ImmutableList<ContinueWatchingItem>,
    onItemClicked: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ImageDimens.GridItemSpacing),
    ) {
        items.forEach { show ->
            ContinueWatchingGridItem(
                show = show,
                onItemClicked = onItemClicked,
                modifier = Modifier.weight(1f),
            )
        }
        repeat(3 - items.size) {
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun ContinueWatchingGridItem(
    show: ContinueWatchingItem,
    onItemClicked: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.BottomCenter,
    ) {
        PosterCard(
            imageUrl = show.posterImageUrl,
            onClick = { onItemClicked(show.showId) },
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .testTag(MyShowsTestTags.showCard(show.showId)),
            title = show.title.orEmpty(),
            shape = RectangleShape,
        )
        ShowLinearProgressIndicator(
            progress = show.watchProgress,
            modifier = Modifier
                .height(8.dp)
                .fillMaxWidth(),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SectionedContinueWatchingCompactContent(
    watchNextTitle: String,
    staleTitle: String,
    watchNextItems: ImmutableList<ContinueWatchingItem>,
    staleItems: ImmutableList<ContinueWatchingItem>,
    scrollBehavior: TopAppBarScrollBehavior,
    onItemClicked: (Long) -> Unit,
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.small),
        modifier = Modifier
            .testTag(MyShowsTestTags.MY_SHOWS_COMPACT_TEST_TAG)
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
    ) {
        if (watchNextItems.isNotEmpty()) {
            stickyHeader(key = "compact_header_watch_next") { SectionHeader(title = watchNextTitle) }
            items(
                items = watchNextItems,
                key = { "compact_watchnext_${it.showId}" },
                contentType = { "ContinueWatchingCompactItem" },
            ) { show ->
                ContinueWatchingCompactItem(
                    item = show,
                    onItemClicked = onItemClicked,
                    modifier = Modifier.testTag(MyShowsTestTags.showCard(show.showId)),
                )
            }
        }

        if (staleItems.isNotEmpty()) {
            stickyHeader(key = "compact_header_stale") { SectionHeader(title = staleTitle) }
            items(
                items = staleItems,
                key = { "compact_stale_${it.showId}" },
                contentType = { "ContinueWatchingCompactItem" },
            ) { show ->
                ContinueWatchingCompactItem(
                    item = show,
                    onItemClicked = onItemClicked,
                    modifier = Modifier.testTag(MyShowsTestTags.showCard(show.showId)),
                )
            }
        }

        item {
            Spacer(modifier = Modifier.navigationBarsPadding())
        }
    }
}

@Composable
private fun ContinueWatchingCompactItem(
    item: ContinueWatchingItem,
    onItemClicked: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    CompactShowRow(
        title = item.title,
        metadata = buildShowMetadata(item),
        imageUrl = item.posterImageUrl,
        onClick = { onItemClicked(item.showId) },
        modifier = modifier,
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SectionedContinueWatchingDetailedContent(
    watchNextTitle: String,
    staleTitle: String,
    watchNextItems: ImmutableList<ContinueWatchingItem>,
    staleItems: ImmutableList<ContinueWatchingItem>,
    scrollBehavior: TopAppBarScrollBehavior,
    onItemClicked: (Long) -> Unit,
    onEpisodeClicked: (Long) -> Unit,
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.small),
        modifier = Modifier
            .testTag(MyShowsTestTags.MY_SHOWS_DETAILED_TEST_TAG)
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
    ) {
        if (watchNextItems.isNotEmpty()) {
            stickyHeader(key = "detailed_header_watch_next") { SectionHeader(title = watchNextTitle) }
            items(
                items = watchNextItems,
                key = { "detailed_watchnext_${it.showId}" },
                contentType = { "ContinueWatchingDetailedItem" },
            ) { show ->
                ContinueWatchingDetailedItem(
                    item = show,
                    onItemClicked = onItemClicked,
                    onEpisodeClicked = onEpisodeClicked,
                    modifier = Modifier.testTag(MyShowsTestTags.showCard(show.showId)),
                )
            }
        }

        if (staleItems.isNotEmpty()) {
            stickyHeader(key = "detailed_header_stale") { SectionHeader(title = staleTitle) }
            items(
                items = staleItems,
                key = { "detailed_stale_${it.showId}" },
                contentType = { "ContinueWatchingDetailedItem" },
            ) { show ->
                ContinueWatchingDetailedItem(
                    item = show,
                    onItemClicked = onItemClicked,
                    onEpisodeClicked = onEpisodeClicked,
                    modifier = Modifier.testTag(MyShowsTestTags.showCard(show.showId)),
                )
            }
        }

        item {
            Spacer(modifier = Modifier.navigationBarsPadding())
        }
    }
}

@Composable
private fun ContinueWatchingDetailedItem(
    item: ContinueWatchingItem,
    onItemClicked: (Long) -> Unit,
    onEpisodeClicked: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    DetailedShowCard(
        title = item.title,
        subtitle = item.nextEpisode?.let {
            metadataWithAccentDots(listOf(it.episodeNumberFormatted, it.episodeTitle))
        },
        imageUrl = item.posterImageUrl,
        progress = item.watchProgress,
        onClick = { item.nextEpisode?.let { onEpisodeClicked(it.episodeId) } ?: onItemClicked(item.showId) },
        modifier = modifier,
    )
}

@Composable
private fun buildShowMetadata(item: ContinueWatchingItem): AnnotatedString? {
    val parts = listOfNotNull(item.year, item.status)
    return if (parts.isEmpty()) null else metadataWithAccentDots(parts)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SectionedUpNextListContent(
    watchNextTitle: String,
    staleTitle: String,
    premiereLabel: String,
    newLabel: String,
    watchNextEpisodes: ImmutableList<UpNextEpisodeItem>,
    staleEpisodes: ImmutableList<UpNextEpisodeItem>,
    updatingEpisodeIds: ImmutableSet<Long>,
    scrollBehavior: TopAppBarScrollBehavior,
    onEpisodeClicked: (Long) -> Unit,
    onShowTitleClicked: (Long) -> Unit,
    onMarkWatched: (UpNextEpisodeItem) -> Unit,
    onMenuItemClick: (UpNextEpisodeItem, EpisodeMenuItem) -> Unit,
    onMarkWatchedLongPress: ((UpNextEpisodeItem) -> Unit)? = null,
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.xSmall),
        modifier = Modifier
            .testTag(MyShowsTestTags.MY_SHOWS_LIST_TEST_TAG)
            .nestedScroll(scrollBehavior.nestedScrollConnection),
    ) {
        if (watchNextEpisodes.isNotEmpty()) {
            stickyHeader(key = "header_watch_next") {
                SectionHeader(
                    title = watchNextTitle,
                    modifier = Modifier.animateItem(),
                )
            }
            items(
                items = watchNextEpisodes,
                key = { "watchnext_${it.showId}" },
                contentType = { "WatchnextEpisode" },
            ) { episode ->
                ContinueWatchingEpisodeRow(
                    item = episode,
                    premiereLabel = premiereLabel,
                    newLabel = newLabel,
                    onClick = { onEpisodeClicked(episode.episodeId) },
                    onShowTitleClick = { onShowTitleClicked(episode.showId) },
                    onMarkWatched = { onMarkWatched(episode) },
                    onMarkWatchedLongPress = onMarkWatchedLongPress?.let { { it(episode) } },
                    onMenuItemClick = { onMenuItemClick(episode, it) },
                    modifier = Modifier.animateItem(),
                    isUpdating = episode.episodeId in updatingEpisodeIds,
                )
            }
        }

        if (staleEpisodes.isNotEmpty()) {
            stickyHeader(key = "header_stale") {
                SectionHeader(
                    title = staleTitle,
                    modifier = Modifier.animateItem(),
                )
            }
            items(
                items = staleEpisodes,
                key = { "stale_${it.showId}" },
                contentType = { "StaleEpisode" },
            ) { episode ->
                ContinueWatchingEpisodeRow(
                    item = episode,
                    premiereLabel = premiereLabel,
                    newLabel = newLabel,
                    onClick = { onEpisodeClicked(episode.episodeId) },
                    onShowTitleClick = { onShowTitleClicked(episode.showId) },
                    onMarkWatched = { onMarkWatched(episode) },
                    onMarkWatchedLongPress = onMarkWatchedLongPress?.let { { it(episode) } },
                    onMenuItemClick = { onMenuItemClick(episode, it) },
                    modifier = Modifier.animateItem(),
                    isUpdating = episode.episodeId in updatingEpisodeIds,
                )
            }
        }

        item {
            Spacer(modifier = Modifier.navigationBarsPadding())
        }
    }
}

@Composable
private fun ContinueWatchingEpisodeRow(
    item: UpNextEpisodeItem,
    premiereLabel: String,
    newLabel: String,
    onClick: () -> Unit,
    onShowTitleClick: () -> Unit,
    onMarkWatched: () -> Unit,
    onMenuItemClick: (EpisodeMenuItem) -> Unit,
    modifier: Modifier = Modifier,
    onMarkWatchedLongPress: (() -> Unit)? = null,
    isUpdating: Boolean = false,
) {
    val menuItems = item.menuItems.map { model ->
        EpisodeRowMenuItem(model.item.name, model.label, model.isDestructive, model.startsGroup) { onMenuItemClick(model.item) }
    }.toImmutableList()

    BadgeEpisodeRow(
        episodeId = item.episodeId,
        showName = item.showName,
        episodeNumber = item.episodeNumberFormatted,
        remainingEpisodes = item.remainingEpisodes.toLong(),
        episodeTitle = item.episodeTitle,
        imageUrl = item.stillImage ?: item.showPoster,
        premiereLabel = premiereLabel.takeIf { item.badge == EpisodeBadge.PREMIERE },
        newLabel = newLabel.takeIf { item.badge == EpisodeBadge.NEW },
        watchedLabel = item.watchedLabel,
        menuItems = menuItems,
        testTag = MyShowsTestTags.showCard(item.showId),
        onClick = onClick,
        onShowTitleClick = onShowTitleClick,
        onMarkWatched = onMarkWatched,
        modifier = modifier,
        onMarkWatchedLongPress = onMarkWatchedLongPress,
        isUpdating = isUpdating,
    )
}

@Composable
private fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = TvManiacSpacing.small),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
        ) {
            Text(
                text = title.uppercase(LocalLocale.current.platformLocale),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = TvManiacSpacing.medium, vertical = TvManiacSpacing.xSmall),
            )
        }
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun ContinueWatchingScreenPreview(
    @PreviewParameter(ContinueWatchingPreviewParameterProvider::class) state: ContinueWatchingState,
) {
    ContinueWatchingScreen(
        state = state,
        onAction = {},
    )
}
