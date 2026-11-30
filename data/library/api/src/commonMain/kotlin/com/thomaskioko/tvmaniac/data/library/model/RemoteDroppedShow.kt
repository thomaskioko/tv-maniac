package com.thomaskioko.tvmaniac.data.library.model

import kotlin.time.Instant

public data class RemoteDroppedShow(
    val tmdbId: Long,
    val droppedAt: Instant,
)
