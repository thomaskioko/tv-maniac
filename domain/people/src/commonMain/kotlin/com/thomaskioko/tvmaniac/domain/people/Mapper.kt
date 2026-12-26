package com.thomaskioko.tvmaniac.domain.people

import com.thomaskioko.tvmaniac.db.Person
import com.thomaskioko.tvmaniac.db.PersonShowCredits
import com.thomaskioko.tvmaniac.db.ShowCast
import com.thomaskioko.tvmaniac.domain.people.model.PersonDetails
import com.thomaskioko.tvmaniac.domain.people.model.PersonShow

internal fun Person.toPersonDetails(credits: List<PersonShowCredits>, showId: Long, castRow: ShowCast?): PersonDetails {
    val credit = credits.firstOrNull { it.show_tmdb_id == showId }
    return PersonDetails(
        id = id.id,
        name = name,
        biography = biography?.ifBlank { null },
        birthday = birthday?.ifBlank { null },
        placeOfBirth = place_of_birth?.ifBlank { null },
        profileUrl = profile_path,
        roleInShow = (if (castRow != null) castRow.character_name else credit?.role)?.ifBlank { null },
        episodesInShow = if (castRow != null) castRow.episode_count else credit?.episode_count,
        shows = credits.map { it.toPersonShow() },
    )
}

private fun PersonShowCredits.toPersonShow(): PersonShow =
    PersonShow(
        showTmdbId = show_tmdb_id,
        title = title,
        posterUrl = poster_path,
        role = role?.ifBlank { null },
        episodeCount = episode_count,
        firstAirYear = first_air_year,
    )
