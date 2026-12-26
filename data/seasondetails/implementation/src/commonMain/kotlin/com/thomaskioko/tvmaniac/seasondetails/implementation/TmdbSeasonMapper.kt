package com.thomaskioko.tvmaniac.seasondetails.implementation

import com.thomaskioko.tvmaniac.db.Episode
import com.thomaskioko.tvmaniac.db.EpisodeCreditKind
import com.thomaskioko.tvmaniac.db.Episode_credit
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.Season
import com.thomaskioko.tvmaniac.db.ShowId
import com.thomaskioko.tvmaniac.tmdb.api.model.EpisodesResponse
import com.thomaskioko.tvmaniac.tmdb.api.model.TmdbSeasonDetailsResponse
import com.thomaskioko.tvmaniac.util.api.DateTimeProvider
import com.thomaskioko.tvmaniac.util.api.FormatterUtil
import dev.zacsweers.metro.Inject

@Inject
public class TmdbSeasonMapper(
    private val formatterUtil: FormatterUtil,
    private val dateTimeProvider: DateTimeProvider,
) {

    public fun mapToSeason(response: TmdbSeasonDetailsResponse, showId: Id<ShowId>): Season =
        Season(
            id = Id(response.id.toLong()),
            show_id = showId,
            season_number = response.seasonNumber.toLong(),
            episode_count = response.episodes.size.toLong(),
            title = response.name,
            overview = response.overview,
            image_url = response.posterPath?.let { formatterUtil.formatTmdbPosterPath(it) },
        )

    public fun mapToEpisodes(response: TmdbSeasonDetailsResponse, showId: Id<ShowId>): List<Episode> =
        response.episodes.map { episode ->
            Episode(
                id = Id(episode.id.toLong()),
                season_id = Id(response.id.toLong()),
                show_id = showId,
                episode_number = episode.episodeNumber.toLong(),
                title = episode.name,
                overview = episode.overview,
                runtime = episode.runtime?.toLong() ?: 0L,
                vote_count = episode.voteCount.toLong(),
                ratings = episode.voteAverage,
                image_url = episode.stillPath?.let { formatterUtil.formatTmdbPosterPath(it) },
                first_aired = dateTimeProvider.isoDateToEpoch(episode.airDate),
            )
        }

    public fun mapToEpisodeCredits(episode: EpisodesResponse): List<Episode_credit> {
        val guestStars = episode.guestStars.orEmpty()
            .sortedBy { it.order ?: Int.MAX_VALUE }
            .mapIndexedNotNull { index, guest ->
                episodeCredit(
                    episodeId = episode.id,
                    personId = guest.id,
                    kind = EpisodeCreditKind.GuestStar,
                    name = guest.name,
                    role = guest.character.orEmpty(),
                    profilePath = guest.profilePath,
                    displayOrder = index,
                )
            }
        val crew = episode.crew.orEmpty()
            .filter { it.job in EPISODE_CREW_JOBS }
            .mapIndexedNotNull { index, member ->
                episodeCredit(
                    episodeId = episode.id,
                    personId = member.id,
                    kind = EpisodeCreditKind.Crew,
                    name = member.name,
                    role = member.job.orEmpty(),
                    profilePath = member.profilePath,
                    displayOrder = index,
                )
            }
        return guestStars + crew
    }

    private fun episodeCredit(
        episodeId: Int,
        personId: Long?,
        kind: EpisodeCreditKind,
        name: String?,
        role: String,
        profilePath: String?,
        displayOrder: Int,
    ): Episode_credit? {
        if (personId == null || name == null) return null
        return Episode_credit(
            episode_id = Id(episodeId.toLong()),
            person_id = Id(personId),
            kind = kind,
            name = name,
            role = role,
            profile_path = profilePath?.let { formatterUtil.formatTmdbPosterPath(it) },
            display_order = displayOrder.toLong(),
        )
    }
}

private val EPISODE_CREW_JOBS = setOf("Director", "Writer", "Teleplay", "Screenplay", "Story")
