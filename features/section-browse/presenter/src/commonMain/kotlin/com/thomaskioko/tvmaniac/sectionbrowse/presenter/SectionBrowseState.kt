package com.thomaskioko.tvmaniac.sectionbrowse.presenter

import com.thomaskioko.tvmaniac.core.view.UiMessage
import com.thomaskioko.tvmaniac.sectionbrowse.presenter.model.SectionBrowseLabels
import com.thomaskioko.tvmaniac.sectionbrowse.presenter.model.SectionIcon
import com.thomaskioko.tvmaniac.sectionbrowse.presenter.model.SectionRowModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

public data class SectionBrowseState(
    val title: String = "",
    val subtitle: String = "",
    val icon: SectionIcon = SectionIcon.GENRE,
    val headerImageUrl: String? = null,
    val rows: ImmutableList<SectionRowModel> = persistentListOf(),
    val isLoadingRows: Boolean = true,
    val loadError: String? = null,
    val isRefreshing: Boolean = false,
    val message: UiMessage? = null,
    val labels: SectionBrowseLabels = SectionBrowseLabels(),
)
