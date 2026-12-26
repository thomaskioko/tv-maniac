package com.thomaskioko.tvmaniac.episodetracking.presenter

internal fun episodeCode(seasonNumber: Long, episodeNumber: Long): String =
    "S${seasonNumber.toString().padStart(2, '0')}E${episodeNumber.toString().padStart(2, '0')}"
