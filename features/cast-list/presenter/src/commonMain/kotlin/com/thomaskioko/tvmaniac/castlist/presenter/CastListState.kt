package com.thomaskioko.tvmaniac.castlist.presenter

import com.thomaskioko.tvmaniac.castlist.presenter.model.CastListCastModel
import com.thomaskioko.tvmaniac.castlist.presenter.model.CastListDepartmentModel
import com.thomaskioko.tvmaniac.castlist.presenter.model.CastListTab
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

public data class CastListState(
    val showTitle: String = "",
    val query: String = "",
    val selectedTab: CastListTab = CastListTab.Cast,
    val isShowingTabs: Boolean = false,
    val cast: ImmutableList<CastListCastModel> = persistentListOf(),
    val crew: ImmutableList<CastListDepartmentModel> = persistentListOf(),
    val title: String = "",
    val castLabel: String = "",
    val crewLabel: String = "",
    val closeLabel: String = "",
    val searchHint: String = "",
    val clearLabel: String = "",
    val emptyLabel: String? = null,
)
