package com.thomaskioko.tvmaniac.discover.presenter.upnext

public sealed interface DiscoverUpNextAction

public data class DiscoverEpisodeClicked(val episodeId: Long) : DiscoverUpNextAction

public data class DiscoverEpisodeLongPressed(val episodeId: Long) : DiscoverUpNextAction

public data object UpNextMoreClicked : DiscoverUpNextAction
