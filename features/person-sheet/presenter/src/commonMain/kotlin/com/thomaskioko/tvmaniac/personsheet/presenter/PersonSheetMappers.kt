package com.thomaskioko.tvmaniac.personsheet.presenter

import com.thomaskioko.tvmaniac.domain.people.model.PersonDetails
import com.thomaskioko.tvmaniac.domain.people.model.PersonShow
import com.thomaskioko.tvmaniac.i18n.PluralsResourceKey
import com.thomaskioko.tvmaniac.i18n.StringResourceKey
import com.thomaskioko.tvmaniac.i18n.api.Localizer
import com.thomaskioko.tvmaniac.personsheet.presenter.model.PersonShowModel
import com.thomaskioko.tvmaniac.util.api.DateTimeProvider
import kotlinx.collections.immutable.toImmutableList
import kotlinx.datetime.LocalDate

internal fun PersonSheetState.withPerson(
    person: PersonDetails,
    showId: Long,
    localizer: Localizer,
    dateTimeProvider: DateTimeProvider,
): PersonSheetState {
    val creditInShow = person.shows.firstOrNull { it.showTmdbId == showId }
    return copy(
        name = person.name,
        profileUrl = person.profileUrl,
        roleInShow = creditInShow?.role,
        episodesInShow = creditInShow?.episodeCount
            ?.takeIf { it > 0 }
            ?.let { localizer.getPlural(PluralsResourceKey.EpisodeCount, it.toInt()) },
        bornLine = person.bornLine(localizer, dateTimeProvider),
        biography = person.biography,
        otherShows = person.shows.filter { it.showTmdbId != showId }.map { it.toPersonShowModel() }.toImmutableList(),
    )
}

private fun PersonDetails.bornLine(localizer: Localizer, dateTimeProvider: DateTimeProvider): String? {
    val birthDate = birthday?.let { LocalDate.Formats.ISO.parseOrNull(it) } ?: return null
    val date = dateTimeProvider.formatDisplayDate(birthDate)
    return placeOfBirth
        ?.let { localizer.getString(StringResourceKey.LabelPersonBornIn, date, it) }
        ?: localizer.getString(StringResourceKey.LabelPersonBorn, date)
}

private fun PersonShow.toPersonShowModel(): PersonShowModel =
    PersonShowModel(
        id = showTmdbId,
        title = title,
        posterUrl = posterUrl,
        role = role,
        year = firstAirYear?.toString(),
    )
