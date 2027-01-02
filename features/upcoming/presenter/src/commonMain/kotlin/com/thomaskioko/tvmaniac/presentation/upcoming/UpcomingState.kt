package com.thomaskioko.tvmaniac.presentation.upcoming

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

public data class UpcomingState(
    val isLoading: Boolean = true,
    val groups: ImmutableList<UpcomingGroup> = persistentListOf(),
) {
    val isEmpty: Boolean
        get() = groups.isEmpty()
}

public data class UpcomingGroup(
    val title: String,
    val shows: ImmutableList<UpcomingShowUiModel>,
)

public data class UpcomingShowUiModel(
    val showId: Long,
    val showName: String,
    val posterUrl: String?,
    val episodeText: String,
    val daysNumber: String?,
    val daysText: String,
    val contentDescription: String,
)
