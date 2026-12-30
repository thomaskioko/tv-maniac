package com.thomaskioko.tvmaniac.domain.episode

import com.thomaskioko.tvmaniac.i18n.StringResourceKey
import com.thomaskioko.tvmaniac.i18n.api.Localizer

public fun Localizer.watchedLabel(episodeCode: String, episodeName: String?): String =
    if (episodeName.isNullOrBlank()) {
        getString(StringResourceKey.LabelEpisodeWatchedWithoutName, episodeCode)
    } else {
        getString(StringResourceKey.LabelEpisodeWatched, episodeCode, episodeName)
    }
