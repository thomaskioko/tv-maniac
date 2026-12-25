package com.thomaskioko.tvmaniac.presenter.showdetails.cast

import com.thomaskioko.tvmaniac.core.view.UiMessage
import com.thomaskioko.tvmaniac.presenter.showdetails.model.CastModel
import com.thomaskioko.tvmaniac.presenter.showdetails.model.CastTab
import com.thomaskioko.tvmaniac.presenter.showdetails.model.CrewDepartmentModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

public data class ShowDetailsCastState(
    val castsList: ImmutableList<CastModel> = persistentListOf(),
    val crew: ImmutableList<CrewDepartmentModel> = persistentListOf(),
    val selectedTab: CastTab = CastTab.CAST,
    val isListStyle: Boolean = false,
    val title: String = "",
    val castLabel: String = "",
    val crewLabel: String = "",
    val listStyleLabel: String = "",
    val seeAllLabel: String = "",
    val isRefreshing: Boolean = false,
    val message: UiMessage? = null,
)
