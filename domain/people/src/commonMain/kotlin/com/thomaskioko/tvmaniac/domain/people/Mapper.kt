package com.thomaskioko.tvmaniac.domain.people

import com.thomaskioko.tvmaniac.db.Person
import com.thomaskioko.tvmaniac.db.PersonShowCredits
import com.thomaskioko.tvmaniac.domain.people.model.PersonDetails
import com.thomaskioko.tvmaniac.domain.people.model.PersonShow

internal fun Person.toPersonDetails(credits: List<PersonShowCredits>): PersonDetails =
    PersonDetails(
        id = id.id,
        name = name,
        biography = biography?.ifBlank { null },
        birthday = birthday?.ifBlank { null },
        placeOfBirth = place_of_birth?.ifBlank { null },
        profileUrl = profile_path,
        shows = credits.map { it.toPersonShow() },
    )

private fun PersonShowCredits.toPersonShow(): PersonShow =
    PersonShow(
        showTmdbId = show_tmdb_id,
        title = title,
        posterUrl = poster_path,
        role = role?.ifBlank { null },
        episodeCount = episode_count,
        firstAirYear = first_air_year,
    )
