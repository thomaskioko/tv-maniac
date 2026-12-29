package com.thomaskioko.tvmaniac.episodedetails.presenter

import com.thomaskioko.tvmaniac.data.cast.api.model.EpisodeCredit
import com.thomaskioko.tvmaniac.db.EpisodeCreditKind
import com.thomaskioko.tvmaniac.domain.episode.episodeCode
import com.thomaskioko.tvmaniac.i18n.PluralsResourceKey
import com.thomaskioko.tvmaniac.i18n.StringResourceKey
import com.thomaskioko.tvmaniac.i18n.api.Localizer
import com.thomaskioko.tvmaniac.seasondetails.api.model.EpisodeDetails
import com.thomaskioko.tvmaniac.util.api.DateTimeProvider
import dev.zacsweers.metro.Inject
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.time.Instant

private const val PAGES_WITH_INFO = 3

@Inject
internal class EpisodeDetailsStateMapper(
    private val localizer: Localizer,
    private val dateTimeProvider: DateTimeProvider,
) {
    public fun map(snapshot: EpisodeDetailsSnapshot): EpisodeDetailsState {
        val (selectedEpisodeId, data, adjacent, status, picker) = snapshot
        val current = data?.takeIf { it.episode.episode_id.id == selectedEpisodeId }
        val pages = pages(data?.season?.episodes.orEmpty(), selectedEpisodeId)
        val loadError = if (status.flags.failedEpisodeId == selectedEpisodeId) {
            localizer.getString(StringResourceKey.ErrorGeneric)
        } else {
            status.flags.seasonError?.takeIf { pages.isEmpty() && it.season == current?.season?.param }?.message
        }

        return EpisodeDetailsState(
            isLoading = pages.isEmpty() && loadError == null && (current == null || status.isLoading),
            message = status.message,
            loadError = loadError,
            showName = data?.episode?.show_name.orEmpty(),
            selectedEpisodeId = selectedEpisodeId,
            episodes = pages,
            episode = current?.let { episodeInfo(it, isUpdating = selectedEpisodeId in status.updatingEpisodeIds) },
            watchHistory = current?.let(::watchHistory) ?: persistentListOf(),
            canWatchAgain = current?.isWatched == true && status.isMultiplePlaysEnabled,
            cast = current?.let(::cast) ?: persistentListOf(),
            crew = current?.let(::crew) ?: persistentListOf(),
            seasonLink = data?.takeIf { pages.isNotEmpty() }?.let { seasonLink(it.episode.season_number) }.orEmpty(),
            adjacentSeason = adjacent
                ?.takeIf { it.season == current?.adjacentSeason() }
                ?.let { AdjacentSeasonModel(label = adjacentLabel(it.season), episodeId = it.episodeId) },
            picker = data?.let { picker(it, picker, selectedEpisodeId) },
            removeWatchConfirmation = current?.takeIf { status.flags.isRemoveRequested }?.let(::removeWatchConfirmation),
            labels = labels(current),
        )
    }

    private fun pages(episodes: List<EpisodeDetails>, selectedEpisodeId: Long): ImmutableList<EpisodePageModel> {
        val selectedIndex = episodes.indexOfFirst { it.id == selectedEpisodeId }
        if (selectedIndex == -1) return persistentListOf()

        return episodes
            .mapIndexed { index, episode ->
                EpisodePageModel(
                    id = episode.id,
                    imageUrl = episode.stillPath,
                    info = episode.takeIf { abs(index - selectedIndex) <= PAGES_WITH_INFO }?.let(::pageInfo),
                )
            }
            .toImmutableList()
    }

    private fun picker(data: EpisodeData, picker: PickerData, selectedEpisodeId: Long): EpisodePickerState? {
        val selection = picker.selection
        val season = selection.season ?: return null
        val isCurrent = data.season.hasEpisodesOf(season)
        val loaded = picker.season?.takeIf { it.param == season && !isCurrent }
        val episodes = if (isCurrent) data.season.episodes else loaded?.episodes.orEmpty()

        return EpisodePickerState(
            seasons = pickerSeasons(data.season, selectedNumber = season.seasonNumber),
            isChoosingSeason = selection.isChoosingSeason,
            style = selection.style,
            episodes = episodes.map { pickerEpisode(it, selectedEpisodeId) }.toImmutableList(),
            isLoading = !isCurrent && loaded?.isLoading != false,
            error = loaded?.error,
        )
    }

    private fun pickerSeasons(season: SeasonData, selectedNumber: Long): ImmutableList<PickerSeasonModel> {
        val listed = season.showSeasons.map { Triple(it.season_number, it.season_title, it.episode_count) }
        val opened = Triple(season.param.seasonNumber, season.title, season.episodes.size.toLong())

        return (listed + opened)
            .distinctBy { (number) -> number }
            .sortedBy { (number) -> number }
            .map { (number, title, episodeCount) ->
                PickerSeasonModel(
                    seasonNumber = number,
                    title = title,
                    episodeCount = localizer.getPlural(PluralsResourceKey.EpisodeCount, episodeCount.toInt(), episodeCount.toInt()),
                    isSelected = number == selectedNumber,
                )
            }
            .toImmutableList()
    }

    private fun pickerEpisode(episode: EpisodeDetails, selectedEpisodeId: Long) = PickerEpisodeModel(
        id = episode.id,
        number = episode.episodeNumber,
        label = localizer.getString(StringResourceKey.LabelEpisodeNumber, episode.episodeNumber.toInt()),
        title = episode.name,
        imageUrl = episode.stillPath,
        isCurrent = episode.id == selectedEpisodeId,
    )

    private fun episodeInfo(data: EpisodeData, isUpdating: Boolean) = EpisodeInfoModel(
        code = episodeCode(data.episode.season_number, data.episode.episode_number),
        title = data.episode.title,
        rating = rating(data.episode.ratings),
        votes = votes(data.episode.vote_count),
        airDate = data.episode.first_aired?.let(::airDate),
        runtime = data.episode.runtime?.let(::runtime),
        overview = data.episode.overview.ifBlank { null },
        isWatched = data.isWatched,
        userRating = data.userRating,
        isUpdating = isUpdating,
    )

    private fun pageInfo(episode: EpisodeDetails) = EpisodeInfoModel(
        code = episodeCode(episode.seasonNumber, episode.episodeNumber),
        title = episode.name,
        rating = rating(episode.voteAverage),
        votes = votes(episode.voteCount),
        airDate = episode.firstAired?.let(::airDate),
        runtime = runtime(episode.runtime),
        overview = episode.overview.ifBlank { null },
        isWatched = episode.isWatched,
        userRating = null,
        isUpdating = false,
    )

    private fun rating(score: Double): Double? = score.takeIf { it > 0 }?.let { (it * 10).roundToInt() / 10.0 }

    private fun votes(count: Long): String? = count
        .takeIf { it > 0 }
        ?.let { localizer.getPlural(PluralsResourceKey.RatingVotesCount, it.toInt(), it.toInt()) }

    private fun runtime(minutes: Long): String? = minutes
        .takeIf { it > 0 }
        ?.let { localizer.getPlural(PluralsResourceKey.MinuteCount, it.toInt(), it.toInt()) }

    private fun removeWatchConfirmation(data: EpisodeData) = RemoveWatchConfirmation(
        title = localizer.getString(StringResourceKey.LabelRemoveWatchConfirmTitle),
        message = localizer.getString(
            if (data.history.size > 1) {
                StringResourceKey.DialogMessageRemoveEveryWatch
            } else {
                StringResourceKey.LabelRemoveWatchConfirmMessage
            },
            data.episode.title,
        ),
        confirmLabel = localizer.getString(StringResourceKey.DialogButtonYes),
        dismissLabel = localizer.getString(StringResourceKey.DialogButtonNo),
    )

    private fun airDate(millis: Long): String {
        val instant = Instant.fromEpochMilliseconds(millis)
        val utc = instant.toLocalDateTime(TimeZone.UTC)
        val aired = if (utc.time == LocalTime(0, 0)) utc else instant.toLocalDateTime(dateTimeProvider.getTimeZone())
        return dateTimeProvider.formatDisplayDate(aired.date)
    }

    private fun watchHistory(data: EpisodeData): ImmutableList<WatchModel> = data.history
        .map { watch ->
            WatchModel(
                id = watch.id,
                label = localizer.getString(if (watch.isRewatch) StringResourceKey.LabelWatchedAgain else StringResourceKey.LabelFirstWatch),
                date = watch.watchedAt
                    ?.let { dateTimeProvider.epochToDisplayDateTime(it, dateTimeProvider.getTimeZone()) }
                    ?: localizer.getString(StringResourceKey.LabelWatchedDateUnknownDisplay),
                canChangeDate = data.history.size == 1,
            )
        }
        .toImmutableList()

    private fun cast(data: EpisodeData): ImmutableList<EpisodeCreditModel> {
        val guestStars = data.credits.filter { it.kind == EpisodeCreditKind.GuestStar }.map(::creditModel)
        val seasonCast = data.season.cast.map {
            EpisodeCreditModel(id = it.id, name = it.name, role = it.characterName, profileUrl = it.profilePath)
        }
        return (guestStars + seasonCast).distinctBy { it.id }.toImmutableList()
    }

    private fun crew(data: EpisodeData): ImmutableList<EpisodeCreditModel> =
        data.credits.filter { it.kind == EpisodeCreditKind.Crew }.map(::creditModel).toImmutableList()

    private fun creditModel(credit: EpisodeCredit) =
        EpisodeCreditModel(id = credit.personId, name = credit.name, role = credit.role, profileUrl = credit.profilePath)

    private fun labels(current: EpisodeData?) = EpisodeDetailsLabels(
        back = localizer.getString(StringResourceKey.CdBack),
        toggleWatched = localizer.getString(
            if (current?.isWatched == true) {
                StringResourceKey.LabelEpisodeActionMarkUnwatched
            } else {
                StringResourceKey.LabelEpisodeActionMarkWatched
            },
        ),
        rate = localizer.getString(StringResourceKey.LabelActionRate),
        watchHistory = localizer.getString(StringResourceKey.LabelWatchHistory),
        watchAgain = localizer.getString(StringResourceKey.LabelActionWatchAgain),
        changeDate = localizer.getString(StringResourceKey.BtnChangeDate),
        removeFromHistory = localizer.getString(StringResourceKey.BtnRemoveFromHistory),
        more = localizer.getString(StringResourceKey.LabelActionMore),
        about = localizer.getString(StringResourceKey.TitleAboutEpisode),
        cast = localizer.getString(StringResourceKey.TitleCasts),
        crew = localizer.getString(StringResourceKey.LabelCrew),
        retry = localizer.getString(StringResourceKey.GenericRetry),
        previousEpisode = localizer.getString(StringResourceKey.CdPreviousEpisode),
        nextEpisode = localizer.getString(StringResourceKey.CdNextEpisode),
        goToEpisode = localizer.getString(StringResourceKey.TitleGoToEpisode),
        chooseSeason = localizer.getString(StringResourceKey.TitleChooseSeason),
        numbers = localizer.getString(StringResourceKey.LabelPickerNumbers),
        images = localizer.getString(StringResourceKey.LabelPickerImages),
        close = localizer.getString(StringResourceKey.CdDismiss),
        seasonUnaired = localizer.getString(StringResourceKey.LabelSeasonUnaired),
        watched = localizer.getString(StringResourceKey.LabelWatched),
    )

    private fun seasonLink(seasonNumber: Long): String = if (seasonNumber == 0L) {
        localizer.getString(StringResourceKey.TitleAllEpisodes)
    } else {
        localizer.getString(StringResourceKey.LabelSeasonEpisodes, seasonNumber.toInt())
    }

    private fun adjacentLabel(season: AdjacentSeason): String = localizer.getString(
        if (season.isNext) StringResourceKey.LabelNextSeason else StringResourceKey.LabelPreviousSeason,
    )
}
