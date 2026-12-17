package com.thomaskioko.tvmaniac.ui.library

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.outlined.ViewHeadline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.components.EmptyStateView
import com.thomaskioko.tvmaniac.compose.components.LoadingIndicator
import com.thomaskioko.tvmaniac.compose.components.PosterCard
import com.thomaskioko.tvmaniac.compose.components.PremiumOverlay
import com.thomaskioko.tvmaniac.compose.components.SearchBar
import com.thomaskioko.tvmaniac.compose.components.SnackBarStyle
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.components.TvManiacSnackBarHost
import com.thomaskioko.tvmaniac.compose.components.TvManiacTopBar
import com.thomaskioko.tvmaniac.compose.extensions.copy
import com.thomaskioko.tvmaniac.compose.theme.ImageDimens
import com.thomaskioko.tvmaniac.compose.theme.Layout
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.core.base.ActivityScope
import com.thomaskioko.tvmaniac.i18n.MR
import com.thomaskioko.tvmaniac.i18n.cd_filter
import com.thomaskioko.tvmaniac.i18n.cd_search
import com.thomaskioko.tvmaniac.i18n.cd_toggle_list_style
import com.thomaskioko.tvmaniac.i18n.generic_empty_content
import com.thomaskioko.tvmaniac.i18n.label_layout_compact
import com.thomaskioko.tvmaniac.i18n.label_layout_detailed
import com.thomaskioko.tvmaniac.i18n.label_layout_grid
import com.thomaskioko.tvmaniac.i18n.label_layout_list
import com.thomaskioko.tvmaniac.i18n.label_layouts_locked_message
import com.thomaskioko.tvmaniac.i18n.label_layouts_locked_title
import com.thomaskioko.tvmaniac.i18n.label_premium_badge
import com.thomaskioko.tvmaniac.i18n.label_upgrade_to_premium
import com.thomaskioko.tvmaniac.i18n.label_watchlist_empty_result
import com.thomaskioko.tvmaniac.i18n.menu_item_library
import com.thomaskioko.tvmaniac.i18n.msg_search_show_hint
import com.thomaskioko.tvmaniac.i18n.resolve
import com.thomaskioko.tvmaniac.presentation.library.ChangeListStyleClicked
import com.thomaskioko.tvmaniac.presentation.library.ChangeSortOption
import com.thomaskioko.tvmaniac.presentation.library.ClearFilters
import com.thomaskioko.tvmaniac.presentation.library.ClearLibraryQuery
import com.thomaskioko.tvmaniac.presentation.library.LibraryAction
import com.thomaskioko.tvmaniac.presentation.library.LibraryListStyle
import com.thomaskioko.tvmaniac.presentation.library.LibraryPresenter
import com.thomaskioko.tvmaniac.presentation.library.LibraryQueryChanged
import com.thomaskioko.tvmaniac.presentation.library.LibraryShowClicked
import com.thomaskioko.tvmaniac.presentation.library.LibraryState
import com.thomaskioko.tvmaniac.presentation.library.LibraryUpgradeClicked
import com.thomaskioko.tvmaniac.presentation.library.MessageShown
import com.thomaskioko.tvmaniac.presentation.library.ToggleGenreFilter
import com.thomaskioko.tvmaniac.presentation.library.ToggleSearchActive
import com.thomaskioko.tvmaniac.presentation.library.ToggleStatusFilter
import com.thomaskioko.tvmaniac.presentation.library.model.LibraryShowItem
import com.thomaskioko.tvmaniac.testtags.library.LibraryTestTags
import com.thomaskioko.tvmaniac.ui.library.preview.LibraryStatePreviewParameterProvider
import io.github.thomaskioko.codegen.annotations.TabUi
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.launch

private val PremiumLockCardWidth = 280.dp
private val PremiumLockCardMinHeight = 240.dp

@TabUi(presenter = LibraryPresenter::class, parentScope = ActivityScope::class)
@Composable
public fun LibraryScreen(
    presenter: LibraryPresenter,
    modifier: Modifier = Modifier,
) {
    val libraryState by presenter.state.collectAsState()

    LibraryScreen(
        modifier = modifier,
        state = libraryState,
        onAction = presenter::dispatch,
    )

    TvManiacSnackBarHost(
        message = libraryState.message?.message,
        style = SnackBarStyle.Error,
        onDismiss = { libraryState.message?.let { presenter.dispatch(MessageShown(it.id)) } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LibraryScreen(
    state: LibraryState,
    modifier: Modifier = Modifier,
    onAction: (LibraryAction) -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    var showSortOptions by remember { mutableStateOf(false) }
    var layoutMenuExpanded by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState()
    val scope = rememberCoroutineScope()

    Scaffold(
        modifier = modifier
            .statusBarsPadding()
            .testTag(LibraryTestTags.SCREEN_TEST_TAG),
        topBar = {
            TopBar(
                onAction = onAction,
                state = state,
                scrollBehavior = scrollBehavior,
                onFilterClick = { showSortOptions = true },
                layoutMenuExpanded = layoutMenuExpanded,
                onLayoutMenuExpandedChange = { layoutMenuExpanded = it },
            )
        },
        content = { contentPadding ->
            val context = LocalContext.current
            AnimatedContent(
                modifier = Modifier
                    .padding(contentPadding.copy(copyBottom = false))
                    .padding(horizontal = TvManiacSpacing.xSmall),
                targetState = state.listStyle,
                transitionSpec = {
                    (scaleIn(animationSpec = spring()) + fadeIn()) togetherWith
                        (scaleOut(animationSpec = spring()) + fadeOut())
                },
                label = "list_style_animation",
            ) { listStyle ->
                when {
                    state.showLoading -> {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            LoadingIndicator()
                        }
                    }
                    state.isEmpty -> {
                        val message = if (state.query.isNotBlank()) {
                            MR.strings.label_watchlist_empty_result.resolve(context).format(state.query)
                        } else {
                            null
                        }
                        EmptyStateView(
                            modifier = Modifier.testTag(LibraryTestTags.EMPTY_STATE_TEST_TAG),
                            imageVector = Icons.Outlined.Inbox,
                            title = MR.strings.generic_empty_content.resolve(context),
                            message = message,
                        )
                    }
                    listStyle == LibraryListStyle.Grid -> {
                        LibraryGridContent(
                            items = state.items,
                            scrollBehavior = scrollBehavior,
                            onItemClicked = { onAction(LibraryShowClicked(it)) },
                        )
                    }
                    listStyle == LibraryListStyle.List -> {
                        LibraryListContent(
                            items = state.items,
                            scrollBehavior = scrollBehavior,
                            onItemClicked = { onAction(LibraryShowClicked(it)) },
                        )
                    }
                    listStyle == LibraryListStyle.Compact -> {
                        LibraryCompactContent(
                            items = state.items,
                            scrollBehavior = scrollBehavior,
                            onItemClicked = { onAction(LibraryShowClicked(it)) },
                        )
                    }
                    else -> {
                        LibraryDetailedContent(
                            items = state.items,
                            scrollBehavior = scrollBehavior,
                            onItemClicked = { onAction(LibraryShowClicked(it)) },
                        )
                    }
                }
            }
        },
    )

    if (showSortOptions) {
        ModalBottomSheet(
            onDismissRequest = { showSortOptions = false },
            sheetState = sheetState,
        ) {
            SortOptionsContent(
                state = state,
                onSortOptionSelected = { sortOption ->
                    onAction(ChangeSortOption(sortOption))
                },
                onGenreToggle = { genre ->
                    onAction(ToggleGenreFilter(genre))
                },
                onStatusToggle = { status ->
                    onAction(ToggleStatusFilter(status))
                },
                onClearFilters = {
                    onAction(ClearFilters)
                },
                onApplyFilters = {
                    scope.launch {
                        sheetState.hide()
                        showSortOptions = false
                    }
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TopBar(
    onAction: (LibraryAction) -> Unit,
    state: LibraryState,
    scrollBehavior: TopAppBarScrollBehavior,
    onFilterClick: () -> Unit,
    layoutMenuExpanded: Boolean,
    onLayoutMenuExpandedChange: (Boolean) -> Unit,
) {
    val context = LocalContext.current

    BackHandler(enabled = state.isSearchActive) {
        onAction(ClearLibraryQuery)
        onAction(ToggleSearchActive)
    }

    TvManiacTopBar(
        title = {
            AnimatedContent(
                targetState = state.isSearchActive,
                transitionSpec = {
                    (scaleIn(animationSpec = spring()) + fadeIn()) togetherWith
                        (scaleOut(animationSpec = spring()) + fadeOut())
                },
                label = "search_expansion_animation",
            ) { expanded ->
                if (expanded) {
                    SearchBar(
                        modifier = Modifier.testTag(LibraryTestTags.SEARCH_BAR_TEST_TAG),
                        query = state.query,
                        hint = MR.strings.msg_search_show_hint.resolve(context),
                        onQueryChanged = { onAction(LibraryQueryChanged(it)) },
                        onCloseClick = {
                            onAction(ClearLibraryQuery)
                            onAction(ToggleSearchActive)
                        },
                    )
                } else {
                    CollapsedTopBarContent(
                        state = state,
                        onAction = onAction,
                        onSearchClick = { onAction(ToggleSearchActive) },
                        onFilterClick = onFilterClick,
                        layoutMenuExpanded = layoutMenuExpanded,
                        onLayoutMenuExpandedChange = onLayoutMenuExpandedChange,
                    )
                }
            }
        },
        scrollBehavior = scrollBehavior,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            scrolledContainerColor = MaterialTheme.colorScheme.background,
        ),
    )
}

@Composable
private fun CollapsedTopBarContent(
    state: LibraryState,
    onAction: (LibraryAction) -> Unit,
    onSearchClick: () -> Unit,
    onFilterClick: () -> Unit,
    layoutMenuExpanded: Boolean,
    onLayoutMenuExpandedChange: (Boolean) -> Unit,
) {
    val context = LocalContext.current

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LayoutMenu(
            currentStyle = state.listStyle,
            isLocked = state.isListStyleLocked,
            expanded = layoutMenuExpanded,
            onExpandedChange = onLayoutMenuExpandedChange,
            onAction = onAction,
            modifier = Modifier.padding(end = TvManiacSpacing.xSmall),
        )

        Text(
            text = MR.strings.menu_item_library.resolve(context),
            style = MaterialTheme.typography.titleLarge.copy(
                color = MaterialTheme.colorScheme.onSurface,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        Row(
            modifier = Modifier.padding(end = TvManiacSpacing.xSmall),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.xxSmall),
        ) {
            IconButton(onClick = onSearchClick, modifier = Modifier.testTag(LibraryTestTags.SEARCH_BUTTON_TEST_TAG)) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = MR.strings.cd_search.resolve(context),
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }

            IconButton(onClick = onFilterClick, modifier = Modifier.testTag(LibraryTestTags.FILTER_BUTTON_TEST_TAG)) {
                Icon(
                    imageVector = Icons.Outlined.FilterList,
                    contentDescription = MR.strings.cd_filter.resolve(context),
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }

            AnimatedVisibility(visible = state.isRefreshing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = MaterialTheme.colorScheme.secondary,
                    strokeWidth = 2.dp,
                )
            }
        }
    }
}

@Composable
internal fun LayoutMenu(
    currentStyle: LibraryListStyle,
    isLocked: Boolean,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onAction: (LibraryAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    Box(modifier = modifier) {
        IconButton(
            onClick = { onExpandedChange(true) },
            modifier = Modifier.testTag(LibraryTestTags.LAYOUT_MENU_BUTTON_TEST_TAG),
        ) {
            Icon(
                imageVector = currentStyle.icon(),
                contentDescription = MR.strings.cd_toggle_list_style.resolve(context),
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) },
            modifier = Modifier.testTag(LibraryTestTags.LAYOUT_MENU_TEST_TAG),
        ) {
            LayoutMenuItem(
                label = MR.strings.label_layout_grid.resolve(context),
                style = LibraryListStyle.Grid,
                currentStyle = currentStyle,
                tag = LibraryTestTags.LAYOUT_MENU_ITEM_GRID_TEST_TAG,
                onClick = {
                    onAction(ChangeListStyleClicked(LibraryListStyle.Grid))
                    onExpandedChange(false)
                },
            )
            LayoutMenuItem(
                label = MR.strings.label_layout_list.resolve(context),
                style = LibraryListStyle.List,
                currentStyle = currentStyle,
                tag = LibraryTestTags.LAYOUT_MENU_ITEM_LIST_TEST_TAG,
                onClick = {
                    onAction(ChangeListStyleClicked(LibraryListStyle.List))
                    onExpandedChange(false)
                },
            )

            PremiumOverlay(
                locked = isLocked,
                badgeText = MR.strings.label_premium_badge.resolve(context),
                title = MR.strings.label_layouts_locked_title.resolve(context),
                message = MR.strings.label_layouts_locked_message.resolve(context),
                actionText = MR.strings.label_upgrade_to_premium.resolve(context),
                onActionClick = {
                    onAction(LibraryUpgradeClicked)
                    onExpandedChange(false)
                },
                modifier = Modifier
                    .width(PremiumLockCardWidth)
                    .testTag(LibraryTestTags.LAYOUT_MENU_LOCKED_SECTION_TEST_TAG)
                    .then(if (isLocked) Modifier.heightIn(min = PremiumLockCardMinHeight) else Modifier),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    LayoutMenuItem(
                        label = MR.strings.label_layout_compact.resolve(context),
                        style = LibraryListStyle.Compact,
                        currentStyle = currentStyle,
                        tag = LibraryTestTags.LAYOUT_MENU_ITEM_COMPACT_TEST_TAG,
                        onClick = {
                            onAction(ChangeListStyleClicked(LibraryListStyle.Compact))
                            onExpandedChange(false)
                        },
                    )
                    LayoutMenuItem(
                        label = MR.strings.label_layout_detailed.resolve(context),
                        style = LibraryListStyle.Detailed,
                        currentStyle = currentStyle,
                        tag = LibraryTestTags.LAYOUT_MENU_ITEM_DETAILED_TEST_TAG,
                        onClick = {
                            onAction(ChangeListStyleClicked(LibraryListStyle.Detailed))
                            onExpandedChange(false)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun LayoutMenuItem(
    label: String,
    style: LibraryListStyle,
    currentStyle: LibraryListStyle,
    tag: String,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = { Text(text = label) },
        leadingIcon = { Icon(imageVector = style.icon(), contentDescription = null) },
        trailingIcon = if (style == currentStyle) {
            { Icon(imageVector = Icons.Filled.Check, contentDescription = null) }
        } else {
            null
        },
        onClick = onClick,
        modifier = Modifier.testTag(tag),
    )
}

private fun LibraryListStyle.icon(): ImageVector = when (this) {
    LibraryListStyle.Grid -> Icons.Outlined.GridView
    LibraryListStyle.List -> Icons.AutoMirrored.Outlined.List
    LibraryListStyle.Compact -> Icons.Outlined.ViewHeadline
    LibraryListStyle.Detailed -> Icons.Outlined.ViewAgenda
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun LibraryGridContent(
    items: ImmutableList<LibraryShowItem>,
    scrollBehavior: TopAppBarScrollBehavior,
    onItemClicked: (Long) -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(Layout.posterColumns),
        verticalArrangement = Arrangement.spacedBy(ImageDimens.GridItemSpacing),
        horizontalArrangement = Arrangement.spacedBy(ImageDimens.GridItemSpacing),
        modifier = Modifier
            .testTag(LibraryTestTags.LIBRARY_LIST_TEST_TAG)
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection)
            .padding(horizontal = ImageDimens.GridItemSpacing),
    ) {
        items(
            items = items,
            key = { it.showId },
            contentType = { "LibraryGridItem" },
        ) { item ->
            LibraryGridItem(
                item = item,
                onItemClicked = onItemClicked,
                modifier = Modifier.testTag(LibraryTestTags.showRow(item.showId)),
            )
        }

        item {
            Spacer(modifier = Modifier.navigationBarsPadding())
        }
    }
}

@Composable
private fun LibraryGridItem(
    item: LibraryShowItem,
    onItemClicked: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    PosterCard(
        imageUrl = item.posterImageUrl,
        onClick = { onItemClicked(item.showId) },
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(2f / 3f),
        title = item.title,
        shape = RectangleShape,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LibraryListContent(
    items: ImmutableList<LibraryShowItem>,
    scrollBehavior: TopAppBarScrollBehavior,
    onItemClicked: (Long) -> Unit,
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.xSmall),
        contentPadding = PaddingValues(top = TvManiacSpacing.xSmall),
        modifier = Modifier
            .testTag(LibraryTestTags.LIBRARY_LIST_TEST_TAG)
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
    ) {
        items(
            count = items.size,
            key = { items[it].showId },
            contentType = { "LibraryListItem" },
        ) { index ->
            LibraryListItem(
                item = items[index],
                onItemClicked = onItemClicked,
                modifier = Modifier.testTag(LibraryTestTags.showRow(items[index].showId)),
            )
        }

        item {
            Spacer(modifier = Modifier.navigationBarsPadding())
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LibraryCompactContent(
    items: ImmutableList<LibraryShowItem>,
    scrollBehavior: TopAppBarScrollBehavior,
    onItemClicked: (Long) -> Unit,
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.small),
        contentPadding = PaddingValues(vertical = TvManiacSpacing.xSmall),
        modifier = Modifier
            .testTag(LibraryTestTags.LIBRARY_COMPACT_LIST_TEST_TAG)
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
    ) {
        items(
            count = items.size,
            key = { items[it].showId },
            contentType = { "LibraryCompactItem" },
        ) { index ->
            LibraryCompactItem(
                item = items[index],
                onItemClicked = onItemClicked,
                modifier = Modifier.testTag(LibraryTestTags.showRow(items[index].showId)),
            )
        }

        item {
            Spacer(modifier = Modifier.navigationBarsPadding())
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LibraryDetailedContent(
    items: ImmutableList<LibraryShowItem>,
    scrollBehavior: TopAppBarScrollBehavior,
    onItemClicked: (Long) -> Unit,
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.small),
        contentPadding = PaddingValues(top = TvManiacSpacing.xSmall),
        modifier = Modifier
            .testTag(LibraryTestTags.LIBRARY_DETAILED_LIST_TEST_TAG)
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
    ) {
        items(
            count = items.size,
            key = { items[it].showId },
            contentType = { "LibraryDetailedItem" },
        ) { index ->
            LibraryDetailedItem(
                item = items[index],
                onItemClicked = onItemClicked,
                modifier = Modifier.testTag(LibraryTestTags.showRow(items[index].showId)),
            )
        }

        item {
            Spacer(modifier = Modifier.navigationBarsPadding())
        }
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun LibraryScreenPreview(
    @PreviewParameter(LibraryStatePreviewParameterProvider::class) state: LibraryState,
) {
    LibraryScreen(
        state = state,
        onAction = {},
    )
}
