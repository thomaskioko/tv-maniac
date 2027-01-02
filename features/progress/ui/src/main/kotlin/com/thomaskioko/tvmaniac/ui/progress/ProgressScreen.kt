package com.thomaskioko.tvmaniac.ui.progress

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.components.LoadingIndicator
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.components.TvManiacTopBar
import com.thomaskioko.tvmaniac.compose.extensions.copy
import com.thomaskioko.tvmaniac.core.base.ActivityScope
import com.thomaskioko.tvmaniac.home.nav.TabChild
import com.thomaskioko.tvmaniac.i18n.MR
import com.thomaskioko.tvmaniac.i18n.label_discover_up_next
import com.thomaskioko.tvmaniac.i18n.resolve
import com.thomaskioko.tvmaniac.i18n.title_calendar
import com.thomaskioko.tvmaniac.i18n.title_upcoming
import com.thomaskioko.tvmaniac.navigation.ui.LocalScreenContents
import com.thomaskioko.tvmaniac.presentation.progress.ProgressAction
import com.thomaskioko.tvmaniac.presentation.progress.ProgressPresenter
import com.thomaskioko.tvmaniac.progress.nav.ProgressPage
import com.thomaskioko.tvmaniac.testtags.progress.ProgressTestTags
import io.github.thomaskioko.codegen.annotations.TabUi
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.launch

private val tabTags = listOf(ProgressTestTags.UPNEXT_TAB, ProgressTestTags.UPCOMING_TAB, ProgressTestTags.CALENDAR_TAB)

@TabUi(presenter = ProgressPresenter::class, parentScope = ActivityScope::class)
@Composable
public fun ProgressScreen(
    presenter: ProgressPresenter,
    modifier: Modifier = Modifier,
) {
    val progressState by presenter.state.collectAsState()
    val context = LocalContext.current

    val tabs = remember(context) {
        persistentListOf(
            MR.strings.label_discover_up_next.resolve(context),
            MR.strings.title_upcoming.resolve(context),
            MR.strings.title_calendar.resolve(context),
        )
    }

    ProgressScreen(
        selectedPage = progressState.selectedPage,
        isLoading = progressState.isLoading,
        tabs = tabs,
        modifier = modifier,
        onSelectPage = { presenter.dispatch(ProgressAction.SelectPage(it)) },
        upNextContent = { ProgressPageContent(page = presenter.upNext) },
        upcomingContent = { ProgressPageContent(page = presenter.upcoming) },
        calendarContent = { ProgressPageContent(page = presenter.calendar) },
    )
}

@Composable
private fun ProgressPageContent(page: ProgressPage) {
    val child = remember(page) { TabChild(page) }
    val screenContent = LocalScreenContents.current.first { it.matches(child) }

    screenContent.content(child, Modifier.fillMaxSize())
}

@Composable
internal fun ProgressScreen(
    selectedPage: Int,
    isLoading: Boolean,
    tabs: ImmutableList<String>,
    modifier: Modifier = Modifier,
    onSelectPage: (Int) -> Unit = {},
    upNextContent: @Composable () -> Unit = {},
    upcomingContent: @Composable () -> Unit = {},
    calendarContent: @Composable () -> Unit = {},
) {
    val coroutineScope = rememberCoroutineScope()
    val pagerState = rememberPagerState(
        initialPage = selectedPage,
        pageCount = { tabs.size },
    )

    LaunchedEffect(pagerState) {
        pagerState.scrollToPage(pagerState.currentPage)
        snapshotFlow { pagerState.currentPage }.collect { page ->
            onSelectPage(page)
        }
    }

    Scaffold(
        modifier = modifier
            .statusBarsPadding()
            .testTag(ProgressTestTags.SCREEN_TEST_TAG),
        topBar = {
            TvManiacTopBar(
                title = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = MR.strings.label_discover_up_next.resolve(LocalContext.current),
                            modifier = Modifier.testTag(ProgressTestTags.PROGRESS_TITLE),
                            style = MaterialTheme.typography.titleLarge.copy(
                                color = MaterialTheme.colorScheme.onSurface,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )

                        if (isLoading) {
                            LoadingIndicator(
                                modifier = Modifier
                                    .testTag(ProgressTestTags.PROGRESS_INDICATOR)
                                    .padding(start = 8.dp)
                                    .size(20.dp),
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { contentPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding.copy(copyBottom = false)),
        ) {
            BoxWithConstraints {
                SecondaryScrollableTabRow(
                    selectedTabIndex = pagerState.currentPage,
                    edgePadding = 0.dp,
                    minTabWidth = maxWidth / tabs.size,
                    containerColor = MaterialTheme.colorScheme.background,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag(ProgressTestTags.TAB_ROW),
                    indicator = {
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(pagerState.currentPage),
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    },
                ) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            modifier = Modifier.testTag(tabTags[index]),
                            selected = pagerState.currentPage == index,
                            onClick = { coroutineScope.launch { pagerState.animateScrollToPage(index) } },
                            text = {
                                Text(
                                    text = title,
                                    maxLines = 1,
                                    style = MaterialTheme.typography.titleSmall,
                                )
                            },
                            selectedContentColor = MaterialTheme.colorScheme.secondary,
                            unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .testTag(ProgressTestTags.HORIZONTAL_PAGER)
                    .fillMaxWidth()
                    .weight(1f),
            ) { page ->
                when (page) {
                    0 -> upNextContent()
                    1 -> upcomingContent()
                    2 -> calendarContent()
                }
            }
        }
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun ProgressScreenPreview(
    @PreviewParameter(ProgressPreviewParameterProvider::class)
    selectedPage: Int,
) {
    ProgressScreen(
        selectedPage = selectedPage,
        isLoading = false,
        tabs = persistentListOf("Up Next", "Upcoming", "Calendar"),
        modifier = Modifier.fillMaxSize(),
    )
}

private class ProgressPreviewParameterProvider : PreviewParameterProvider<Int> {
    override val values: Sequence<Int> = sequenceOf(0, 1, 2)
}
