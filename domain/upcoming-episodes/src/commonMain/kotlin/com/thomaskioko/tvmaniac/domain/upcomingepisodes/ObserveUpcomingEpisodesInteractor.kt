package com.thomaskioko.tvmaniac.domain.upcomingepisodes

import com.thomaskioko.tvmaniac.core.base.interactor.SubjectInteractor
import com.thomaskioko.tvmaniac.domain.upcomingepisodes.model.AiringPeriod
import com.thomaskioko.tvmaniac.domain.upcomingepisodes.model.NextAiringGroup
import com.thomaskioko.tvmaniac.domain.upcomingepisodes.model.NextAiringShow
import com.thomaskioko.tvmaniac.episodes.api.EpisodeRepository
import com.thomaskioko.tvmaniac.episodes.api.model.TrackedShowEpisode
import com.thomaskioko.tvmaniac.util.api.DateTimeProvider
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

@Inject
public class ObserveUpcomingEpisodesInteractor(
    private val episodeRepository: EpisodeRepository,
    private val dateTimeProvider: DateTimeProvider,
) : SubjectInteractor<Unit, List<NextAiringGroup>>() {

    override fun createObservable(params: Unit): Flow<List<NextAiringGroup>> =
        episodeRepository.observeUpcomingEpisodesOfTrackedShows().map(::groupByPeriod)

    private fun groupByPeriod(episodes: List<TrackedShowEpisode>): List<NextAiringGroup> {
        val now = dateTimeProvider.now()
        val timeZone = dateTimeProvider.getTimeZone()
        val today = now.toLocalDateTime(timeZone).date

        return episodes
            .filter { if (it.hasAirTime) it.airInstant() > now else it.airDay(timeZone) >= today }
            .groupBy { it.showId }
            .values
            .map { it.toNextAiringShow(today, timeZone) }
            .sortedWith(compareBy({ it.date }, { it.airTime ?: 0L }, { it.showName }))
            .groupBy { it.date.toPeriod(today) }
            .map { (period, shows) -> NextAiringGroup(period, shows) }
    }

    private fun List<TrackedShowEpisode>.toNextAiringShow(today: LocalDate, timeZone: TimeZone): NextAiringShow {
        val first = minWith(compareBy({ it.airDay(timeZone) }, { it.seasonNumber }, { it.episodeNumber }))
        val date = first.airDay(timeZone)
        return NextAiringShow(
            showId = first.showId,
            showName = first.showName,
            posterUrl = first.showPoster,
            seasonNumber = first.seasonNumber,
            firstEpisodeNumber = first.episodeNumber,
            lastEpisodeNumber = filter { it.seasonNumber == first.seasonNumber && it.airDay(timeZone) == date }
                .maxOf { it.episodeNumber },
            date = date,
            daysLeft = today.daysUntil(date),
            airTime = first.airDate.takeIf { first.hasAirTime },
        )
    }

    private fun TrackedShowEpisode.airInstant(): Instant = Instant.fromEpochMilliseconds(airDate)

    private fun TrackedShowEpisode.airDay(timeZone: TimeZone): LocalDate =
        airInstant().toLocalDateTime(if (hasAirTime) timeZone else TimeZone.UTC).date

    private fun LocalDate.toPeriod(today: LocalDate): AiringPeriod {
        val nextMonday = today.plus(DAYS_IN_WEEK + 1 - today.dayOfWeek.isoDayNumber, DateTimeUnit.DAY)
        return when {
            this < nextMonday -> AiringPeriod.ThisWeek
            this < nextMonday.plus(DAYS_IN_WEEK, DateTimeUnit.DAY) -> AiringPeriod.NextWeek
            else -> AiringPeriod.Month(isoMonth = toString().substringBeforeLast('-'))
        }
    }

    private companion object {
        private const val DAYS_IN_WEEK = 7
    }
}
