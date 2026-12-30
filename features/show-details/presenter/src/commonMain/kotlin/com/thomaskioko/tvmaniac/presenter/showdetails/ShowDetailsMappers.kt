package com.thomaskioko.tvmaniac.presenter.showdetails

import com.thomaskioko.tvmaniac.domain.episode.episodeCode
import com.thomaskioko.tvmaniac.domain.showdetails.model.CrewDepartment
import com.thomaskioko.tvmaniac.domain.showdetails.model.groupByDepartment
import com.thomaskioko.tvmaniac.i18n.PluralsResourceKey
import com.thomaskioko.tvmaniac.i18n.StringResourceKey
import com.thomaskioko.tvmaniac.i18n.api.Localizer
import com.thomaskioko.tvmaniac.presenter.showdetails.header.ShowDetailsHeaderState
import com.thomaskioko.tvmaniac.presenter.showdetails.model.CastModel
import com.thomaskioko.tvmaniac.presenter.showdetails.model.ContinueTrackingEpisodeModel
import com.thomaskioko.tvmaniac.presenter.showdetails.model.CrewDepartmentModel
import com.thomaskioko.tvmaniac.presenter.showdetails.model.CrewMemberModel
import com.thomaskioko.tvmaniac.presenter.showdetails.model.EpisodeCardBadge
import com.thomaskioko.tvmaniac.presenter.showdetails.model.EpisodeCardBadgeType
import com.thomaskioko.tvmaniac.presenter.showdetails.model.ProviderModel
import com.thomaskioko.tvmaniac.presenter.showdetails.model.SeasonModel
import com.thomaskioko.tvmaniac.presenter.showdetails.model.ShowModel
import com.thomaskioko.tvmaniac.presenter.showdetails.model.TrailerModel
import com.thomaskioko.tvmaniac.seasondetails.api.model.EpisodeDetails
import com.thomaskioko.tvmaniac.util.api.DateTimeProvider
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.math.roundToInt
import kotlin.time.Instant
import com.thomaskioko.tvmaniac.domain.showdetails.model.Casts as DomainCasts
import com.thomaskioko.tvmaniac.domain.showdetails.model.CrewMember as DomainCrewMember
import com.thomaskioko.tvmaniac.domain.showdetails.model.Providers as DomainProviders
import com.thomaskioko.tvmaniac.domain.showdetails.model.Season as DomainSeason
import com.thomaskioko.tvmaniac.domain.showdetails.model.Show as DomainShow
import com.thomaskioko.tvmaniac.domain.showdetails.model.ShowDetails as DomainShowDetails
import com.thomaskioko.tvmaniac.domain.showdetails.model.Trailer as DomainTrailer

internal fun DomainShowDetails.toHeaderState(localizer: Localizer): ShowDetailsHeaderState =
    ShowDetailsHeaderState(
        tmdbId = tmdbId,
        title = title,
        overview = overview,
        language = language,
        posterImageUrl = posterImageUrl,
        backdropImageUrl = backdropImageUrl,
        year = year,
        status = status?.localizeStatus(localizer),
        votes = votes,
        rating = rating,
        isInLibrary = isInLibrary,
        genres = genres.toImmutableList(),
    )

internal fun List<DomainCasts>.toCastModels(localizer: Localizer): ImmutableList<CastModel> =
    map {
        CastModel(
            id = it.id,
            name = it.name,
            profileUrl = it.profileUrl,
            characterName = it.characterName,
            episodeCount = it.episodeCount
                ?.takeIf { count -> count > 0 }
                ?.let { count -> localizer.getPlural(PluralsResourceKey.EpisodeCount, count.toInt()) },
        )
    }.toImmutableList()

private const val CREW_DEPARTMENT_LIMIT = 5

internal fun List<DomainCrewMember>.toCrewDepartmentModels(localizer: Localizer): ImmutableList<CrewDepartmentModel> =
    groupByDepartment().map { (department, members) ->
        CrewDepartmentModel(
            title = localizer.getString(department.titleKey()),
            members = members.take(CREW_DEPARTMENT_LIMIT).map { it.toCrewMemberModel() }.toImmutableList(),
        )
    }.toImmutableList()

private fun CrewDepartment.titleKey(): StringResourceKey =
    when (this) {
        CrewDepartment.Directing -> StringResourceKey.LabelDepartmentDirecting
        CrewDepartment.Writing -> StringResourceKey.LabelDepartmentWriting
        CrewDepartment.Production -> StringResourceKey.LabelDepartmentProduction
    }

private fun DomainCrewMember.toCrewMemberModel(): CrewMemberModel =
    CrewMemberModel(
        id = id,
        name = name,
        profileUrl = profileUrl,
        job = job,
    )

internal fun List<DomainProviders>.toProviderModels(): ImmutableList<ProviderModel> =
    map {
        ProviderModel(
            id = it.id,
            name = it.name,
            logoUrl = it.logoUrl,
        )
    }.toImmutableList()

internal fun List<DomainSeason>.toSeasonModels(): ImmutableList<SeasonModel> =
    map {
        SeasonModel(
            seasonId = it.seasonId,
            tvShowId = it.tvShowId,
            name = it.name,
            seasonNumber = it.seasonNumber,
            watchedCount = it.watchedCount,
            totalCount = it.totalCount,
        )
    }.toImmutableList()

internal fun List<DomainShow>.toShowModels(): ImmutableList<ShowModel> =
    map {
        ShowModel(
            showId = it.showId,
            title = it.title,
            posterImageUrl = it.posterImageUrl,
            backdropImageUrl = it.backdropImageUrl,
            isInLibrary = it.isInLibrary,
        )
    }.toImmutableList()

internal fun List<DomainTrailer>.toTrailerModels(): ImmutableList<TrailerModel> =
    map {
        TrailerModel(
            showId = it.showId,
            key = it.key,
            name = it.name,
            youtubeThumbnailUrl = it.youtubeThumbnailUrl,
        )
    }.toImmutableList()

internal fun ImmutableList<EpisodeDetails>.toContinueTrackingModels(
    showId: Long,
    markedEpisodeIds: Set<Long>,
    localizer: Localizer,
    dateTimeProvider: DateTimeProvider,
): ImmutableList<ContinueTrackingEpisodeModel> {
    val episodes = map { if (it.id in markedEpisodeIds) it.copy(isWatched = true) else it }.toImmutableList()
    val nextIndex = episodes.toScrollIndex()
    return episodes.mapIndexed { index, episode ->
        episode.toContinueTrackingModel(showId, dateTimeProvider).copy(
            badge = episode.toBadge(isNext = index == nextIndex, localizer = localizer),
            isMarkPending = episode.id in markedEpisodeIds,
            watchedLabel = if (episode.id in markedEpisodeIds) episode.toWatchedLabel(localizer) else null,
        )
    }.toImmutableList()
}

internal fun ImmutableList<EpisodeDetails>.toScrollIndex(): Int {
    val nextAfterLastWatched = indexOfLast { it.isWatched } + 1
    if (nextAfterLastWatched < size) return nextAfterLastWatched

    return indexOfFirst { !it.isWatched }.coerceAtLeast(0)
}

private fun EpisodeDetails.toContinueTrackingModel(
    showId: Long,
    dateTimeProvider: DateTimeProvider,
): ContinueTrackingEpisodeModel {
    val seasonStr = "S${seasonNumber.toString().padStart(2, '0')}"
    val episodeStr = "E${episodeNumber.toString().padStart(2, '0')}"
    return ContinueTrackingEpisodeModel(
        episodeId = id,
        seasonId = seasonId,
        showId = showId,
        episodeNumber = episodeNumber,
        seasonNumber = seasonNumber,
        episodeNumberFormatted = "$seasonStr | $episodeStr",
        episodeTitle = name,
        imageUrl = stillPath,
        isWatched = isWatched,
        daysUntilAir = daysUntilAir,
        hasAired = hasAired,
        airDate = firstAired?.let(dateTimeProvider::formatAirDate),
        overview = overview.ifBlank { null },
        runtime = runtime.takeIf { it > 0 }?.let { "${it}m" },
        rating = ((voteAverage * 10).roundToInt() / 10.0).takeIf { it > 0 },
    )
}

private fun EpisodeDetails.toBadge(isNext: Boolean, localizer: Localizer): EpisodeCardBadge? = when {
    isWatched -> EpisodeCardBadge(EpisodeCardBadgeType.WATCHED, localizer.getString(StringResourceKey.LabelWatched))
    isNext && hasAired -> EpisodeCardBadge(EpisodeCardBadgeType.UP_NEXT, localizer.getString(StringResourceKey.LabelDiscoverUpNext))
    else -> null
}

private fun EpisodeDetails.toWatchedLabel(localizer: Localizer): String {
    val code = episodeCode(seasonNumber, episodeNumber)
    return if (name.isBlank()) {
        localizer.getString(StringResourceKey.LabelEpisodeWatchedWithoutName, code)
    } else {
        localizer.getString(StringResourceKey.LabelEpisodeWatched, code, name)
    }
}

private fun DateTimeProvider.formatAirDate(millis: Long): String {
    val instant = Instant.fromEpochMilliseconds(millis)
    val utc = instant.toLocalDateTime(TimeZone.UTC)
    val aired = if (utc.time == LocalTime(0, 0)) utc else instant.toLocalDateTime(getTimeZone())
    return formatDisplayDate(aired.date)
}

private fun String.localizeStatus(localizer: Localizer): String {
    val key = when (lowercase()) {
        "returning series" -> StringResourceKey.LabelLibraryStatusReturning
        "planned" -> StringResourceKey.LabelLibraryStatusPlanned
        "in production" -> StringResourceKey.LabelLibraryStatusInProduction
        "ended" -> StringResourceKey.LabelLibraryStatusEnded
        "canceled", "cancelled" -> StringResourceKey.LabelLibraryStatusCanceled
        else -> return capitalizeFirstCharacter()
    }
    return localizer.getString(key)
}

private fun String.capitalizeFirstCharacter(): String = replaceFirstChar { char -> char.uppercase() }
