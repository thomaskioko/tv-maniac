package com.thomaskioko.tvmaniac.discover.presenter.upnext

import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeMenuItem

public sealed interface DiscoverUpNextAction {
    public data class EpisodeMenuItemClicked(val episodeId: Long, val item: EpisodeMenuItem) : DiscoverUpNextAction
}

public data class DiscoverEpisodeLongPressed(val showId: Long, val episodeId: Long) : DiscoverUpNextAction

public data object UpNextMoreClicked : DiscoverUpNextAction
