package com.thomaskioko.tvmaniac.sectionbrowse.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.IntOffset
import com.thomaskioko.tvmaniac.compose.components.EmptyStateView
import com.thomaskioko.tvmaniac.compose.components.InlineSectionError
import com.thomaskioko.tvmaniac.compose.components.PosterCaptionCard
import com.thomaskioko.tvmaniac.compose.components.PosterCaptionLoadingRow
import com.thomaskioko.tvmaniac.compose.components.PosterCaptionRow
import com.thomaskioko.tvmaniac.compose.components.ScrimButton
import com.thomaskioko.tvmaniac.compose.components.SnackBarStyle
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.components.TvManiacSnackBarHost
import com.thomaskioko.tvmaniac.compose.components.TvManiacTopBar
import com.thomaskioko.tvmaniac.compose.components.rememberReduceMotionEnabled
import com.thomaskioko.tvmaniac.compose.components.rememberShowAppBarBackground
import com.thomaskioko.tvmaniac.core.base.ActivityScope
import com.thomaskioko.tvmaniac.i18n.MR
import com.thomaskioko.tvmaniac.i18n.generic_empty_content
import com.thomaskioko.tvmaniac.i18n.resolve
import com.thomaskioko.tvmaniac.sectionbrowse.presenter.RefreshSection
import com.thomaskioko.tvmaniac.sectionbrowse.presenter.RetrySection
import com.thomaskioko.tvmaniac.sectionbrowse.presenter.RowRetryClicked
import com.thomaskioko.tvmaniac.sectionbrowse.presenter.RowSeeAllClicked
import com.thomaskioko.tvmaniac.sectionbrowse.presenter.SectionBackClicked
import com.thomaskioko.tvmaniac.sectionbrowse.presenter.SectionBrowseAction
import com.thomaskioko.tvmaniac.sectionbrowse.presenter.SectionBrowsePresenter
import com.thomaskioko.tvmaniac.sectionbrowse.presenter.SectionBrowseState
import com.thomaskioko.tvmaniac.sectionbrowse.presenter.SectionMessageShown
import com.thomaskioko.tvmaniac.sectionbrowse.presenter.SectionShowClicked
import com.thomaskioko.tvmaniac.sectionbrowse.presenter.VisibleRowsChanged
import com.thomaskioko.tvmaniac.sectionbrowse.presenter.model.SectionBrowseLabels
import com.thomaskioko.tvmaniac.sectionbrowse.presenter.model.SectionRowModel
import com.thomaskioko.tvmaniac.testtags.sectionbrowse.SectionBrowseTestTags
import io.github.thomaskioko.codegen.annotations.ScreenUi
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private const val HEADER_KEY = "header"
private const val CHIPS_KEY = "chips"
private const val ROW_TYPE = "row"
private const val FIRST_ROW_INDEX = 2
private const val LOADING_ROWS = 2
private const val STATUS_HEIGHT = 0.5f

@ScreenUi(presenter = SectionBrowsePresenter::class, parentScope = ActivityScope::class)
@Composable
public fun SectionBrowseScreen(
    presenter: SectionBrowsePresenter,
    modifier: Modifier = Modifier,
) {
    val state by presenter.state.collectAsState()

    SectionBrowseScreen(
        state = state,
        onAction = presenter::dispatch,
        modifier = modifier,
    )
}

@Composable
internal fun SectionBrowseScreen(
    state: SectionBrowseState,
    onAction: (SectionBrowseAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()

    Scaffold(
        modifier = modifier.testTag(SectionBrowseTestTags.SCREEN_TEST_TAG),
        topBar = {
            SectionBrowseTopBar(
                title = state.title,
                backLabel = state.labels.back,
                listState = listState,
                onBackClicked = { onAction(SectionBackClicked) },
            )
        },
    ) { contentPadding ->
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { onAction(RefreshSection) },
            modifier = Modifier.fillMaxSize(),
        ) {
            SectionBrowseList(
                state = state,
                listState = listState,
                contentPadding = contentPadding,
                onAction = onAction,
            )
        }

        TvManiacSnackBarHost(
            modifier = Modifier.padding(contentPadding),
            message = state.message?.message,
            messageId = state.message?.id,
            style = SnackBarStyle.Error,
            onDismiss = { state.message?.let { onAction(SectionMessageShown(it.id)) } },
        )
    }
}

@Composable
private fun SectionBrowseTopBar(
    title: String,
    backLabel: String,
    listState: LazyListState,
    onBackClicked: () -> Unit,
) {
    val barHeight = with(LocalDensity.current) { TopAppBarDefaults.TopAppBarExpandedHeight.roundToPx() } +
        TopAppBarDefaults.windowInsets.getTop(LocalDensity.current)
    val isCollapsed by rememberShowAppBarBackground(listState) { barHeight }
    val background = MaterialTheme.colorScheme.background
    val containerColor by animateColorAsState(
        targetValue = if (isCollapsed) background else background.copy(alpha = 0f),
        label = "topBarColor",
    )

    TvManiacTopBar(
        title = {
            Crossfade(targetState = isCollapsed, label = "topBarTitle") { isShown ->
                if (isShown) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        },
        navigationIcon = {
            ScrimButton(
                show = isCollapsed,
                onClick = onBackClicked,
                modifier = Modifier.testTag(SectionBrowseTestTags.BACK_BUTTON_TEST_TAG),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = backLabel,
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = containerColor,
            scrolledContainerColor = containerColor,
        ),
    )
}

@Composable
private fun SectionBrowseList(
    state: SectionBrowseState,
    listState: LazyListState,
    contentPadding: PaddingValues,
    onAction: (SectionBrowseAction) -> Unit,
) {
    val context = LocalContext.current
    val barHeight = with(LocalDensity.current) { contentPadding.calculateTopPadding().toPx().roundToInt() }
    val chipSelection = rememberChipSelection(listState = listState, barHeight = barHeight)
    val currentOnAction by rememberUpdatedState(onAction)
    val scope = rememberCoroutineScope()
    val hasShows = state.rows.any { it.shows.isNotEmpty() }
    val loadError = state.loadError

    LaunchedEffect(listState) {
        snapshotFlow { listState.visibleRowIds() }
            .filter { it.isNotEmpty() }
            .collect { currentOnAction(VisibleRowsChanged(it)) }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .testTag(SectionBrowseTestTags.LIST_TEST_TAG),
        contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding()),
    ) {
        item(key = HEADER_KEY, contentType = HEADER_KEY) {
            SectionBrowseHeader(
                title = state.title,
                subtitle = state.subtitle,
                icon = state.icon,
                imageUrl = state.headerImageUrl,
            )
        }

        when {
            loadError != null && !hasShows -> pageStatus {
                EmptyStateView(
                    title = loadError,
                    imageVector = Icons.Outlined.Warning,
                    buttonText = state.labels.retry,
                    buttonTestTag = SectionBrowseTestTags.PAGE_RETRY_TEST_TAG,
                    onClick = { onAction(RetrySection) },
                    modifier = Modifier.fillParentMaxHeight(STATUS_HEIGHT),
                )
            }
            state.rows.isEmpty() && !state.isLoadingRows -> pageStatus {
                EmptyStateView(
                    title = MR.strings.generic_empty_content.resolve(context),
                    modifier = Modifier.fillParentMaxHeight(STATUS_HEIGHT),
                )
            }
            else -> {
                stickyHeader(key = CHIPS_KEY, contentType = CHIPS_KEY) {
                    SectionBrowseChips(
                        rows = state.rows,
                        selectedId = chipSelection.selectedId(state.rows),
                        isLoading = state.isLoadingRows,
                        onChipClicked = { id ->
                            scope.launch { chipSelection.select(id = id, index = state.rows.indexOfFirst { it.id == id }) }
                        },
                        modifier = Modifier.offset {
                            val chipsTop = listState.itemInfo(CHIPS_KEY)?.offset ?: barHeight
                            IntOffset(x = 0, y = (barHeight - chipsTop).coerceIn(0, barHeight))
                        },
                    )
                }

                items(items = state.rows, key = { it.id }, contentType = { ROW_TYPE }) { row ->
                    SectionRow(row = row, labels = state.labels, onAction = onAction)
                }

                if (state.isLoadingRows) {
                    items(LOADING_ROWS) { PosterCaptionLoadingRow() }
                }

                if (loadError != null) {
                    item {
                        InlineSectionError(
                            message = loadError,
                            retryLabel = state.labels.retry,
                            onRetry = { onAction(RetrySection) },
                            retryModifier = Modifier.testTag(SectionBrowseTestTags.PAGE_RETRY_TEST_TAG),
                        )
                    }
                }
            }
        }
    }
}

private fun LazyListScope.pageStatus(content: @Composable LazyItemScope.() -> Unit) {
    item(key = "status", content = content)
}

@Composable
private fun SectionRow(
    row: SectionRowModel,
    labels: SectionBrowseLabels,
    onAction: (SectionBrowseAction) -> Unit,
) {
    PosterCaptionRow(
        title = row.title,
        seeAllLabel = labels.seeAll,
        shows = row.shows,
        showKey = { it.showId },
        onSeeAllClicked = { onAction(RowSeeAllClicked(row.id)) },
        modifier = Modifier.testTag(SectionBrowseTestTags.row(row.id)),
        seeAllModifier = Modifier.testTag(SectionBrowseTestTags.seeAll(row.id)),
        isLoading = row.isLoading,
        error = row.error,
        retryLabel = labels.retry,
        onRetry = { onAction(RowRetryClicked(row.id)) },
        retryModifier = Modifier.testTag(SectionBrowseTestTags.rowRetry(row.id)),
    ) { show ->
        PosterCaptionCard(
            imageUrl = show.posterUrl,
            title = show.title,
            onClick = { onAction(SectionShowClicked(show.showId)) },
            modifier = Modifier.testTag(SectionBrowseTestTags.showCard(row.id, show.showId)),
            score = show.score,
            isInLibrary = show.inLibrary,
        )
    }
}

@Composable
private fun rememberChipSelection(listState: LazyListState, barHeight: Int): ChipSelection {
    val isReduceMotion = rememberReduceMotionEnabled()
    val selection = remember(listState, barHeight, isReduceMotion) { ChipSelection(listState, barHeight, isReduceMotion) }

    LaunchedEffect(selection) {
        snapshotFlow { listState.isScrollInProgress && !selection.isScrolling }
            .filter { it }
            .collect { selection.clear() }
    }
    return selection
}

private class ChipSelection(
    private val listState: LazyListState,
    private val barHeight: Int,
    private val isReduceMotion: Boolean,
) {
    private var tappedId by mutableStateOf<String?>(null)
    private val topRowId by derivedStateOf {
        val chips = listState.itemInfo(CHIPS_KEY)
        val chipsBottom = chips?.let { maxOf(it.offset, barHeight) + it.size } ?: barHeight
        listState.layoutInfo.visibleItemsInfo
            .firstOrNull { it.contentType == ROW_TYPE && it.offset + it.size > chipsBottom }
            ?.key as? String
    }

    var isScrolling by mutableStateOf(false)
        private set

    fun selectedId(rows: List<SectionRowModel>): String? =
        (tappedId ?: topRowId)?.takeIf { id -> rows.any { it.id == id } } ?: rows.firstOrNull()?.id

    fun clear() {
        tappedId = null
    }

    suspend fun select(id: String, index: Int) {
        if (index < 0) return
        val chipsHeight = listState.itemInfo(CHIPS_KEY)?.size ?: 0
        val offset = -(barHeight + chipsHeight)
        tappedId = id
        isScrolling = true
        try {
            if (isReduceMotion) {
                listState.scrollToItem(FIRST_ROW_INDEX + index, offset)
            } else {
                listState.animateScrollToItem(FIRST_ROW_INDEX + index, offset)
            }
        } finally {
            isScrolling = false
        }
    }
}

private fun LazyListState.itemInfo(key: String) = layoutInfo.visibleItemsInfo.firstOrNull { it.key == key }

private fun LazyListState.visibleRowIds(): List<String> =
    layoutInfo.visibleItemsInfo.filter { it.contentType == ROW_TYPE }.mapNotNull { it.key as? String }

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun SectionBrowseScreenPreview(
    @PreviewParameter(SectionBrowsePreviewParameterProvider::class) state: SectionBrowseState,
) {
    SectionBrowseScreen(state = state, onAction = {})
}
