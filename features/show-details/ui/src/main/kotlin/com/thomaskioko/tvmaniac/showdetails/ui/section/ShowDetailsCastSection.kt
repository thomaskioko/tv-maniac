package com.thomaskioko.tvmaniac.showdetails.ui.section

import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.thomaskioko.tvmaniac.compose.components.CastCard
import com.thomaskioko.tvmaniac.compose.components.CastRow
import com.thomaskioko.tvmaniac.compose.components.FilledTextButton
import com.thomaskioko.tvmaniac.compose.components.IconChip
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.presenter.showdetails.cast.ShowDetailsCastAction
import com.thomaskioko.tvmaniac.presenter.showdetails.cast.ShowDetailsCastListStyleToggled
import com.thomaskioko.tvmaniac.presenter.showdetails.cast.ShowDetailsCastPersonClicked
import com.thomaskioko.tvmaniac.presenter.showdetails.cast.ShowDetailsCastPresenter
import com.thomaskioko.tvmaniac.presenter.showdetails.cast.ShowDetailsCastSeeAllClicked
import com.thomaskioko.tvmaniac.presenter.showdetails.cast.ShowDetailsCastState
import com.thomaskioko.tvmaniac.presenter.showdetails.cast.ShowDetailsCastTabSelected
import com.thomaskioko.tvmaniac.presenter.showdetails.model.CastModel
import com.thomaskioko.tvmaniac.presenter.showdetails.model.CastTab
import com.thomaskioko.tvmaniac.presenter.showdetails.model.CrewDepartmentModel
import com.thomaskioko.tvmaniac.showdetails.ui.previewCastListState
import com.thomaskioko.tvmaniac.showdetails.ui.previewCastState
import com.thomaskioko.tvmaniac.showdetails.ui.previewCrewState
import com.thomaskioko.tvmaniac.testtags.showdetails.ShowDetailsTestTags
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@Composable
internal fun ShowDetailsCastSection(presenter: ShowDetailsCastPresenter) {
    val state by presenter.state.collectAsState()
    ShowDetailsCastSection(state = state, onAction = presenter::dispatch)
}

@Composable
internal fun ShowDetailsCastSection(
    state: ShowDetailsCastState,
    onAction: (ShowDetailsCastAction) -> Unit,
) {
    val hasCast = state.castsList.isNotEmpty()
    val hasCrew = state.crew.isNotEmpty()
    if (!hasCast && !hasCrew) return

    val shownTab = when {
        !hasCrew -> CastTab.CAST
        !hasCast -> CastTab.CREW
        else -> state.selectedTab
    }

    Column(modifier = Modifier.testTag(ShowDetailsTestTags.CAST_LIST_TEST_TAG)) {
        CastHeader(
            title = state.title,
            showListStyleButton = shownTab == CastTab.CAST,
            isListStyle = state.isListStyle,
            listStyleLabel = state.listStyleLabel,
            onListStyleClicked = { onAction(ShowDetailsCastListStyleToggled) },
            seeAllLabel = state.seeAllLabel,
            onSeeAllClicked = { onAction(ShowDetailsCastSeeAllClicked) },
        )

        if (hasCast && hasCrew) {
            CastTabs(
                selectedTab = shownTab,
                castLabel = state.castLabel,
                crewLabel = state.crewLabel,
                onTabClicked = { onAction(ShowDetailsCastTabSelected(it)) },
            )
        }

        val onPersonClicked: (Long) -> Unit = { onAction(ShowDetailsCastPersonClicked(it)) }
        when {
            shownTab == CastTab.CREW -> CrewList(departments = state.crew, onPersonClicked = onPersonClicked)
            state.isListStyle -> CastList(castsList = state.castsList, onPersonClicked = onPersonClicked)
            else -> CastCards(castsList = state.castsList, onPersonClicked = onPersonClicked)
        }
    }
}

@Composable
private fun CastHeader(
    title: String,
    showListStyleButton: Boolean,
    isListStyle: Boolean,
    listStyleLabel: String,
    onListStyleClicked: () -> Unit,
    seeAllLabel: String,
    onSeeAllClicked: () -> Unit,
) {
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = TvManiacSpacing.xxLarge)
            .padding(start = TvManiacSpacing.medium, end = TvManiacSpacing.xxSmall),
        horizontalArrangement = Arrangement.End,
        verticalArrangement = Arrangement.Center,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
            ),
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            FilledTextButton(
                onClick = onSeeAllClicked,
                shape = MaterialTheme.shapes.small,
                buttonColors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.secondary),
                modifier = Modifier.testTag(ShowDetailsTestTags.CAST_SEE_ALL_BUTTON_TEST_TAG),
            ) {
                Text(text = seeAllLabel)
            }

            if (showListStyleButton) {
                IconButton(
                    onClick = onListStyleClicked,
                    modifier = Modifier.testTag(ShowDetailsTestTags.CAST_LIST_STYLE_BUTTON_TEST_TAG),
                ) {
                    Icon(
                        imageVector = if (isListStyle) Icons.Outlined.GridView else Icons.AutoMirrored.Outlined.List,
                        contentDescription = listStyleLabel,
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun CastTabs(
    selectedTab: CastTab,
    castLabel: String,
    crewLabel: String,
    onTabClicked: (CastTab) -> Unit,
) {
    Row(
        modifier = Modifier.padding(horizontal = TvManiacSpacing.medium),
        horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.xSmall),
    ) {
        IconChip(
            icon = Icons.Filled.People,
            text = castLabel,
            selected = selectedTab == CastTab.CAST,
            onClick = { onTabClicked(CastTab.CAST) },
            modifier = Modifier.testTag(ShowDetailsTestTags.CAST_TAB_CHIP_TEST_TAG),
        )
        IconChip(
            icon = Icons.Filled.Videocam,
            text = crewLabel,
            selected = selectedTab == CastTab.CREW,
            onClick = { onTabClicked(CastTab.CREW) },
            modifier = Modifier.testTag(ShowDetailsTestTags.CREW_TAB_CHIP_TEST_TAG),
        )
    }
}

@Composable
private fun CastCards(
    castsList: ImmutableList<CastModel>,
    onPersonClicked: (Long) -> Unit,
) {
    val lazyListState = rememberLazyListState()

    LazyRow(
        state = lazyListState,
        flingBehavior = rememberSnapFlingBehavior(lazyListState, SnapPosition.Start),
        contentPadding = PaddingValues(horizontal = TvManiacSpacing.medium),
        horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.xSmall),
    ) {
        items(
            items = castsList,
            key = { it.id },
            contentType = { "Cast" },
        ) { cast ->
            CastCard(
                profileUrl = cast.profileUrl,
                name = cast.name,
                characterName = cast.characterName,
                episodeCount = cast.episodeCount,
                onClick = { onPersonClicked(cast.id) },
            )
        }
    }
}

@Composable
private fun CastList(
    castsList: ImmutableList<CastModel>,
    onPersonClicked: (Long) -> Unit,
) {
    Column(
        modifier = Modifier.padding(horizontal = TvManiacSpacing.medium, vertical = TvManiacSpacing.xxSmall),
        verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.xxSmall),
    ) {
        castsList.forEach { cast ->
            key(cast.id) {
                CastRow(
                    profileUrl = cast.profileUrl,
                    name = cast.name,
                    details = persistentListOf(cast.characterName, cast.episodeCount.orEmpty()),
                    onClick = { onPersonClicked(cast.id) },
                )
            }
        }
    }
}

@Composable
private fun CrewList(
    departments: ImmutableList<CrewDepartmentModel>,
    onPersonClicked: (Long) -> Unit,
) {
    Column(
        modifier = Modifier.padding(horizontal = TvManiacSpacing.medium),
        verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.xxSmall),
    ) {
        departments.forEach { department ->
            key(department.title) {
                Text(
                    text = department.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .padding(top = TvManiacSpacing.xSmall)
                        .semantics { heading() },
                )

                department.members.forEach { member ->
                    key(member.id) {
                        CastRow(
                            profileUrl = member.profileUrl,
                            name = member.name,
                            details = persistentListOf(member.job),
                            onClick = { onPersonClicked(member.id) },
                        )
                    }
                }
            }
        }
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun ShowDetailsCastSectionPreview() {
    Column {
        ShowDetailsCastSection(state = previewCastState, onAction = {})
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun ShowDetailsCastSectionListPreview() {
    Column {
        ShowDetailsCastSection(state = previewCastListState, onAction = {})
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun ShowDetailsCastSectionCrewPreview() {
    Column {
        ShowDetailsCastSection(state = previewCrewState, onAction = {})
    }
}
