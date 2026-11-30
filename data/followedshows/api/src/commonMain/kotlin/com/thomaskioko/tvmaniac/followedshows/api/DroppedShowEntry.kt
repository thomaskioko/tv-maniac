package com.thomaskioko.tvmaniac.followedshows.api

import kotlin.time.Instant

public data class DroppedShowEntry(
    val id: Long = 0,
    val showId: Long,
    val traktId: Long? = null,
    val simklId: Long? = null,
    val droppedAt: Instant,
    val pendingAction: PendingAction = PendingAction.NOTHING,
)
