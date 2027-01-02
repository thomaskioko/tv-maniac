package com.thomaskioko.tvmaniac.presentation.upcoming

import com.thomaskioko.tvmaniac.domain.upcomingepisodes.model.AiringPeriod
import com.thomaskioko.tvmaniac.domain.upcomingepisodes.model.NextAiringGroup
import com.thomaskioko.tvmaniac.domain.upcomingepisodes.model.NextAiringShow
import com.thomaskioko.tvmaniac.i18n.PluralsResourceKey
import com.thomaskioko.tvmaniac.i18n.StringResourceKey
import com.thomaskioko.tvmaniac.i18n.api.Localizer
import com.thomaskioko.tvmaniac.util.api.DateTimeProvider
import com.thomaskioko.tvmaniac.util.api.FormatterUtil
import com.thomaskioko.tvmaniac.util.api.formatMonth
import dev.zacsweers.metro.Inject
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn

@Inject
internal class UpcomingStateMapper(
    private val localizer: Localizer,
    private val formatterUtil: FormatterUtil,
    private val dateTimeProvider: DateTimeProvider,
) {

    private val languageTag: String
        get() = localizer.getString(StringResourceKey.LanguageTag)

    internal fun toGroups(groups: List<NextAiringGroup>): ImmutableList<UpcomingGroup> = groups.map { group ->
        UpcomingGroup(
            title = group.period.title(),
            shows = group.shows.map { it.toUiModel() }.toImmutableList(),
        )
    }.toImmutableList()

    private fun AiringPeriod.title(): String = when (this) {
        AiringPeriod.ThisWeek -> localizer.getString(StringResourceKey.LabelUpcomingThisWeek)
        AiringPeriod.NextWeek -> localizer.getString(StringResourceKey.LabelUpcomingNextWeek)
        is AiringPeriod.Month -> formatterUtil.formatMonth(
            isoMonth = isoMonth,
            today = dateTimeProvider.todayAsIsoDate(dateTimeProvider.getTimeZone()),
            languageTag = languageTag,
        )
    }

    private fun NextAiringShow.toUiModel(): UpcomingShowUiModel {
        val episodeText = listOfNotNull(episodeNumbers(), formattedDate(), formattedTime()).joinToString(" · ")
        val namedDay = when (daysLeft) {
            0 -> localizer.getString(StringResourceKey.LabelCalendarToday)
            1 -> localizer.getString(StringResourceKey.LabelCalendarTomorrow)
            else -> null
        }
        return UpcomingShowUiModel(
            showId = showId,
            showName = showName,
            posterUrl = posterUrl,
            episodeText = episodeText,
            daysNumber = if (namedDay == null) "$daysLeft" else null,
            daysText = namedDay ?: localizer.getPlural(PluralsResourceKey.DayLabel, daysLeft),
            contentDescription = listOf(
                showName,
                episodeText.replace(" · ", ", "),
                namedDay ?: localizer.getPlural(PluralsResourceKey.DayCount, daysLeft, daysLeft),
            ).joinToString(", "),
        )
    }

    private fun NextAiringShow.episodeNumbers(): String {
        val first = "S${seasonNumber.twoDigits()}E${firstEpisodeNumber.twoDigits()}"
        return if (lastEpisodeNumber > firstEpisodeNumber) "$first - E${lastEpisodeNumber.twoDigits()}" else first
    }

    private fun NextAiringShow.formattedDate(): String = formatterUtil.formatLocalizedDate(
        epochMillis = date.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds(),
        skeleton = DATE_SKELETON,
        languageTag = languageTag,
    )

    private fun NextAiringShow.formattedTime(): String? = airTime?.let {
        formatterUtil.formatDateTime(epochMillis = it, pattern = TIME_PATTERN, timeZone = dateTimeProvider.getTimeZone())
    }

    private fun Long.twoDigits(): String = toString().padStart(2, '0')

    private companion object {
        private const val DATE_SKELETON = "MMMEd"
        private const val TIME_PATTERN = "HH:mm"
    }
}
