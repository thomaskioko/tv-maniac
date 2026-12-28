package com.thomaskioko.tvmaniac.presenter.showdetails.model

import kotlinx.collections.immutable.ImmutableList

public data class CrewDepartmentModel(
    val title: String,
    val members: ImmutableList<CrewMemberModel>,
)
