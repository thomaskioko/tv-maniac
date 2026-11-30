package com.thomaskioko.tvmaniac.data.library.model

public data class RemoteLibrary(
    val followedShows: List<RemoteFollowedShow>,
    val droppedShows: List<RemoteDroppedShow>,
)
