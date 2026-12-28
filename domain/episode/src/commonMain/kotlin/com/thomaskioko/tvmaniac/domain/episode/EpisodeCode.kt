package com.thomaskioko.tvmaniac.domain.episode

public fun episodeCode(seasonNumber: Long, episodeNumber: Long): String =
    "S${seasonNumber.toString().padStart(2, '0')}E${episodeNumber.toString().padStart(2, '0')}"
