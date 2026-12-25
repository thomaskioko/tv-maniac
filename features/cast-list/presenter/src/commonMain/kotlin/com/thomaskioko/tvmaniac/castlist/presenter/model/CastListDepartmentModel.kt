package com.thomaskioko.tvmaniac.castlist.presenter.model

import kotlinx.collections.immutable.ImmutableList

public data class CastListDepartmentModel(
    val title: String,
    val members: ImmutableList<CastListCrewModel>,
)
