package com.thomaskioko.tvmaniac.domain.calendar

import com.thomaskioko.tvmaniac.util.api.FormatterUtil
import dev.zacsweers.metro.Inject
import kotlinx.datetime.TimeZone

@Inject
public class CalendarEpisodeFormatter(
    private val formatterUtil: FormatterUtil,
) {

    public fun formatEpisodeInfo(
        seasonNumber: Int,
        episodeNumber: Int,
        episodeTitle: String?,
    ): String {
        val seasonStr = seasonNumber.toString().padStart(2, '0')
        val episodeStr = episodeNumber.toString().padStart(2, '0')
        val title = episodeTitle ?: ""
        return if (title.isNotBlank()) {
            "S${seasonStr}E$episodeStr · $title"
        } else {
            "S${seasonStr}E$episodeStr"
        }
    }

    public fun formatAirTime(epochMillis: Long, timeZone: TimeZone): String? {
        return runCatching {
            formatterUtil.formatDateTime(epochMillis = epochMillis, pattern = "HH:mm", timeZone = timeZone)
        }.getOrNull()
    }

    public fun formatFullAirDate(epochMillis: Long, hasAirTime: Boolean, timeZone: TimeZone): String? {
        val pattern = if (hasAirTime) "EEEE, MMMM d, yyyy 'at' HH:mm" else "EEEE, MMMM d, yyyy"
        return runCatching {
            formatterUtil.formatDateTime(epochMillis = epochMillis, pattern = pattern, timeZone = timeZone)
        }.getOrNull()
    }
}
