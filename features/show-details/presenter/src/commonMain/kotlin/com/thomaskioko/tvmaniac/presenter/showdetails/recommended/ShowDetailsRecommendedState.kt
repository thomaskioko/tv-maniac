package com.thomaskioko.tvmaniac.presenter.showdetails.recommended

import com.thomaskioko.tvmaniac.core.view.UiMessage
import com.thomaskioko.tvmaniac.presenter.showdetails.model.ShowModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

public data class ShowDetailsRecommendedState(
    val recommendedShows: ImmutableList<ShowModel> = persistentListOf(),
    val isRefreshing: Boolean = false,
    val message: UiMessage? = null,
)
