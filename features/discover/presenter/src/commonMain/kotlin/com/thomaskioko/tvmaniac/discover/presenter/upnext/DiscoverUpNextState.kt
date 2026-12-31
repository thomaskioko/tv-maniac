package com.thomaskioko.tvmaniac.discover.presenter.upnext

import com.thomaskioko.tvmaniac.discover.presenter.model.DiscoverCardStyle
import com.thomaskioko.tvmaniac.discover.presenter.model.NextEpisodeUiModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf

public data class DiscoverUpNextState(
    val nextEpisodes: ImmutableList<NextEpisodeUiModel> = persistentListOf(),
    val cardStyle: DiscoverCardStyle = DiscoverCardStyle.Detailed,
    val cardStyleLabel: String = "",
    val updatingEpisodeIds: ImmutableSet<Long> = persistentSetOf(),
)
