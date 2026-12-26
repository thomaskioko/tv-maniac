package com.thomaskioko.tvmaniac.castlist.presenter

import com.thomaskioko.tvmaniac.castlist.presenter.model.CastListCastModel
import com.thomaskioko.tvmaniac.castlist.presenter.model.CastListCrewModel
import com.thomaskioko.tvmaniac.castlist.presenter.model.CastListDepartmentModel
import com.thomaskioko.tvmaniac.domain.showdetails.model.Casts
import com.thomaskioko.tvmaniac.domain.showdetails.model.CrewDepartment
import com.thomaskioko.tvmaniac.domain.showdetails.model.CrewMember
import com.thomaskioko.tvmaniac.domain.showdetails.model.groupByDepartment
import com.thomaskioko.tvmaniac.i18n.PluralsResourceKey
import com.thomaskioko.tvmaniac.i18n.StringResourceKey
import com.thomaskioko.tvmaniac.i18n.api.Localizer
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

internal fun List<Casts>.matchingNameOrCharacter(query: String): List<Casts> =
    filter { it.name.contains(query, ignoreCase = true) || it.characterName.contains(query, ignoreCase = true) }

internal fun List<CrewMember>.matchingNameOrJob(query: String): List<CrewMember> =
    filter { it.name.contains(query, ignoreCase = true) || it.job.contains(query, ignoreCase = true) }

internal fun List<Casts>.toCastListCastModels(localizer: Localizer): ImmutableList<CastListCastModel> =
    map {
        CastListCastModel(
            id = it.id,
            name = it.name,
            profileUrl = it.profileUrl,
            characterName = it.characterName,
            episodeCount = it.episodeCount
                ?.takeIf { count -> count > 0 }
                ?.let { count -> localizer.getPlural(PluralsResourceKey.EpisodeCount, count.toInt()) },
        )
    }.toImmutableList()

internal fun List<CrewMember>.toCastListDepartmentModels(localizer: Localizer): ImmutableList<CastListDepartmentModel> =
    groupByDepartment().map { (department, members) ->
        CastListDepartmentModel(
            title = localizer.getString(department.titleKey()),
            members = members.map { it.toCastListCrewModel() }.toImmutableList(),
        )
    }.toImmutableList()

private fun CrewDepartment.titleKey(): StringResourceKey =
    when (this) {
        CrewDepartment.Directing -> StringResourceKey.LabelDepartmentDirecting
        CrewDepartment.Writing -> StringResourceKey.LabelDepartmentWriting
        CrewDepartment.Production -> StringResourceKey.LabelDepartmentProduction
    }

private fun CrewMember.toCastListCrewModel(): CastListCrewModel =
    CastListCrewModel(
        id = id,
        name = name,
        profileUrl = profileUrl,
        job = job,
    )
