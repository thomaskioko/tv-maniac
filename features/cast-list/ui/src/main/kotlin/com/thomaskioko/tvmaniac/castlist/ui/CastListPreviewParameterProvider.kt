package com.thomaskioko.tvmaniac.castlist.ui

import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.thomaskioko.tvmaniac.castlist.presenter.CastListState
import com.thomaskioko.tvmaniac.castlist.presenter.model.CastListCastModel
import com.thomaskioko.tvmaniac.castlist.presenter.model.CastListCrewModel
import com.thomaskioko.tvmaniac.castlist.presenter.model.CastListDepartmentModel
import com.thomaskioko.tvmaniac.castlist.presenter.model.CastListTab
import kotlinx.collections.immutable.persistentListOf

internal val previewCastState = CastListState(
    showTitle = "Loki",
    isShowingTabs = true,
    cast = persistentListOf(
        CastListCastModel(id = 1L, name = "Tom Hiddleston", profileUrl = null, characterName = "Loki", episodeCount = "12 Episodes"),
        CastListCastModel(id = 2L, name = "Sophia Di Martino", profileUrl = null, characterName = "Sylvie", episodeCount = "8 Episodes"),
        CastListCastModel(id = 3L, name = "Owen Wilson", profileUrl = null, characterName = "Mobius", episodeCount = null),
    ),
    crew = persistentListOf(
        CastListDepartmentModel(
            title = "Directing",
            members = persistentListOf(CastListCrewModel(id = 4L, name = "Kate Herron", profileUrl = null, job = "Director")),
        ),
        CastListDepartmentModel(
            title = "Writing",
            members = persistentListOf(
                CastListCrewModel(id = 5L, name = "Michael Waldron", profileUrl = null, job = "Writer"),
                CastListCrewModel(id = 6L, name = "Eric Martin", profileUrl = null, job = "Story Editor"),
            ),
        ),
    ),
    title = "Cast & crew",
    castLabel = "Cast",
    crewLabel = "Crew",
    closeLabel = "Dismiss",
    searchHint = "Actor or character",
    clearLabel = "Clear Text",
)

internal val previewCrewState = previewCastState.copy(selectedTab = CastListTab.Crew)

internal val previewQueryState = previewCastState.copy(
    query = "Sylvie",
    cast = persistentListOf(previewCastState.cast[1]),
    crew = persistentListOf(),
)

internal val previewNoResultsState = previewCastState.copy(
    query = "Thanos",
    cast = persistentListOf(),
    crew = persistentListOf(),
    emptyLabel = "No results found. Try another search.",
)

internal val previewCrewOnlyState = previewCrewState.copy(
    showTitle = "",
    isShowingTabs = false,
    cast = persistentListOf(),
)

internal val previewCrewQueryState = previewCrewState.copy(
    query = "Director",
    cast = persistentListOf(),
    crew = persistentListOf(previewCastState.crew[0]),
)

internal class CastListPreviewParameterProvider : PreviewParameterProvider<CastListState> {
    override val values: Sequence<CastListState>
        get() = sequenceOf(
            previewCastState,
            previewCrewState,
            previewQueryState,
            previewNoResultsState,
            previewCrewOnlyState,
            previewCrewQueryState,
        )
}
