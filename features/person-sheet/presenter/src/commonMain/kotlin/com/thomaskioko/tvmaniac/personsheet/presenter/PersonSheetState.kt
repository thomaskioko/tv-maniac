package com.thomaskioko.tvmaniac.personsheet.presenter

import com.thomaskioko.tvmaniac.core.view.UiMessage
import com.thomaskioko.tvmaniac.personsheet.presenter.model.PersonShowModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

public data class PersonSheetState(
    val name: String = "",
    val profileUrl: String? = null,
    val roleInShow: String? = null,
    val episodesInShow: String? = null,
    val bornLine: String? = null,
    val biography: String? = null,
    val otherShows: ImmutableList<PersonShowModel> = persistentListOf(),
    val otherShowsTitle: String = "",
    val closeLabel: String = "",
    val showMoreLabel: String = "",
    val showLessLabel: String = "",
    val isLoading: Boolean = true,
    val message: UiMessage? = null,
)
