package com.thomaskioko.tvmaniac.castlist.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.thomaskioko.tvmaniac.castlist.presenter.CastListAction
import com.thomaskioko.tvmaniac.castlist.presenter.CastListPresenter
import com.thomaskioko.tvmaniac.castlist.presenter.CastListState
import com.thomaskioko.tvmaniac.castlist.presenter.model.CastListTab
import com.thomaskioko.tvmaniac.compose.components.CastRow
import com.thomaskioko.tvmaniac.compose.components.IconChip
import com.thomaskioko.tvmaniac.compose.components.SearchTextContainer
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.core.base.ActivityScope
import com.thomaskioko.tvmaniac.testtags.castlist.CastListTestTags
import io.github.thomaskioko.codegen.annotations.SheetUi
import kotlinx.collections.immutable.persistentListOf

@SheetUi(presenter = CastListPresenter::class, parentScope = ActivityScope::class)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun CastListSheet(
    presenter: CastListPresenter,
    modifier: Modifier = Modifier,
) {
    val state by presenter.state.collectAsState()

    ModalBottomSheet(
        onDismissRequest = { presenter.dispatch(CastListAction.Dismissed) },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier,
    ) {
        CastListSheet(state = state, onAction = presenter::dispatch)
    }
}

@Composable
internal fun CastListSheet(
    state: CastListState,
    onAction: (CastListAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberSaveable(state.query, state.selectedTab, saver = LazyListState.Saver) { LazyListState() }
    val focusManager = LocalFocusManager.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag(CastListTestTags.SHEET_TEST_TAG),
    ) {
        CastListHeader(
            title = state.title,
            showTitle = state.showTitle,
            closeLabel = state.closeLabel,
            onCloseClicked = { onAction(CastListAction.Dismissed) },
        )

        if (state.isShowingTabs) {
            CastListTabs(
                selectedTab = state.selectedTab,
                castLabel = state.castLabel,
                crewLabel = state.crewLabel,
                onTabClicked = { onAction(CastListAction.TabSelected(it)) },
            )
        }

        SearchTextContainer(
            query = state.query,
            hint = state.searchHint,
            scrollableState = listState,
            onQueryChanged = { onAction(CastListAction.QueryChanged(it)) },
            onClearQuery = { onAction(CastListAction.QueryChanged("")) },
            textFieldModifier = Modifier.testTag(CastListTestTags.SEARCH_FIELD_TEST_TAG),
            clearLabel = state.clearLabel,
        ) {
            CastListRows(
                state = state,
                listState = listState,
                onPersonClicked = {
                    focusManager.clearFocus()
                    onAction(CastListAction.PersonClicked(it))
                },
            )
        }
    }
}

@Composable
private fun CastListHeader(
    title: String,
    showTitle: String,
    closeLabel: String,
    onCloseClicked: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = TvManiacSpacing.medium, end = TvManiacSpacing.xxSmall, bottom = TvManiacSpacing.xSmall),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() },
            )
            if (showTitle.isNotEmpty()) {
                Text(
                    text = showTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        IconButton(
            onClick = onCloseClicked,
            modifier = Modifier.testTag(CastListTestTags.CLOSE_BUTTON_TEST_TAG),
        ) {
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = closeLabel,
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun CastListTabs(
    selectedTab: CastListTab,
    castLabel: String,
    crewLabel: String,
    onTabClicked: (CastListTab) -> Unit,
) {
    Row(
        modifier = Modifier.padding(horizontal = TvManiacSpacing.medium),
        horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.xSmall),
    ) {
        IconChip(
            icon = Icons.Filled.People,
            text = castLabel,
            selected = selectedTab == CastListTab.Cast,
            onClick = { onTabClicked(CastListTab.Cast) },
            modifier = Modifier.testTag(CastListTestTags.CAST_TAB_CHIP_TEST_TAG),
        )
        IconChip(
            icon = Icons.Filled.Videocam,
            text = crewLabel,
            selected = selectedTab == CastListTab.Crew,
            onClick = { onTabClicked(CastListTab.Crew) },
            modifier = Modifier.testTag(CastListTestTags.CREW_TAB_CHIP_TEST_TAG),
        )
    }
}

@Composable
private fun CastListRows(
    state: CastListState,
    listState: LazyListState,
    onPersonClicked: (Long) -> Unit,
) {
    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .testTag(CastListTestTags.LIST_TEST_TAG),
        contentPadding = PaddingValues(horizontal = TvManiacSpacing.medium, vertical = TvManiacSpacing.xSmall),
        verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.xxSmall),
    ) {
        state.emptyLabel?.let { emptyLabel ->
            item(key = "empty") {
                Text(
                    text = emptyLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = TvManiacSpacing.large)
                        .testTag(CastListTestTags.EMPTY_LABEL_TEST_TAG),
                )
            }
        }

        when (state.selectedTab) {
            CastListTab.Cast -> items(
                items = state.cast,
                key = { it.id },
                contentType = { "Row" },
            ) { cast ->
                CastRow(
                    profileUrl = cast.profileUrl,
                    name = cast.name,
                    details = persistentListOf(cast.characterName, cast.episodeCount.orEmpty()),
                    onClick = { onPersonClicked(cast.id) },
                    modifier = Modifier.testTag(CastListTestTags.row(cast.id)),
                )
            }

            CastListTab.Crew -> state.crew.forEach { department ->
                item(key = department.title, contentType = "Department") {
                    Text(
                        text = department.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .padding(top = TvManiacSpacing.xSmall)
                            .semantics { heading() },
                    )
                }
                items(
                    items = department.members,
                    key = { "${department.title}_${it.id}" },
                    contentType = { "Row" },
                ) { member ->
                    CastRow(
                        profileUrl = member.profileUrl,
                        name = member.name,
                        details = persistentListOf(member.job),
                        onClick = { onPersonClicked(member.id) },
                        modifier = Modifier.testTag(CastListTestTags.row(member.id)),
                    )
                }
            }
        }
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun CastListSheetPreview(
    @PreviewParameter(CastListPreviewParameterProvider::class) state: CastListState,
) {
    CastListSheet(state = state, onAction = {})
}
