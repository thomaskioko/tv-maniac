package com.thomaskioko.tvmaniac.episodetracking.nav

import kotlin.experimental.ExperimentalObjCRefinement
import kotlin.native.HiddenFromObjC

@OptIn(ExperimentalObjCRefinement::class)
@HiddenFromObjC
public data class EpisodeTrackingTarget(
    val showId: Long,
    val seasonId: Long,
    val episodeId: Long,
    val seasonNumber: Long,
    val episodeNumber: Long,
    val isWatched: Boolean,
    val hasAired: Boolean,
    val isShowFollowed: Boolean,
    val canOpenSeason: Boolean,
    val canOpenShow: Boolean,
)
