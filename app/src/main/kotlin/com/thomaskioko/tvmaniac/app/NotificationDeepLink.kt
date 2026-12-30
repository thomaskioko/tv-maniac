package com.thomaskioko.tvmaniac.app

import android.content.Intent
import com.thomaskioko.tvmaniac.core.deeplink.api.DeepLink
import com.thomaskioko.tvmaniac.core.notifications.api.NotificationManager.Companion.EXTRA_EPISODE_NUMBER
import com.thomaskioko.tvmaniac.core.notifications.api.NotificationManager.Companion.EXTRA_FROM_NOTIFICATION
import com.thomaskioko.tvmaniac.core.notifications.api.NotificationManager.Companion.EXTRA_SEASON_NUMBER
import com.thomaskioko.tvmaniac.core.notifications.api.NotificationManager.Companion.EXTRA_SHOW_ID

internal fun Intent.notificationDeepLink(): DeepLink? {
    if (!getBooleanExtra(EXTRA_FROM_NOTIFICATION, false)) return null
    val showId = getLongExtra(EXTRA_SHOW_ID, MISSING)
    if (showId == MISSING) return null

    val seasonNumber = getLongExtra(EXTRA_SEASON_NUMBER, MISSING)
    val episodeNumber = getLongExtra(EXTRA_EPISODE_NUMBER, MISSING)
    return if (seasonNumber == MISSING || episodeNumber == MISSING) {
        DeepLink.ShowDetails(showId = showId)
    } else {
        DeepLink.Episode(showId = showId, seasonNumber = seasonNumber, episodeNumber = episodeNumber)
    }
}

private const val MISSING = -1L
