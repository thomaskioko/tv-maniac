package com.thomaskioko.tvmaniac.episodetracking.nav

import com.thomaskioko.tvmaniac.core.view.UiMessage
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlin.experimental.ExperimentalObjCRefinement
import kotlin.native.HiddenFromObjC

@OptIn(ExperimentalObjCRefinement::class)
@HiddenFromObjC
public interface EpisodeTracking {
    public val updatingEpisodeIds: StateFlow<ImmutableSet<Long>>
    public val message: Flow<UiMessage?>

    public fun menuItems(target: EpisodeTrackingTarget): ImmutableList<EpisodeMenuItemModel>

    public fun onCheckClicked(target: EpisodeTrackingTarget)

    public fun onCheckHeld(target: EpisodeTrackingTarget)

    public fun onMenuItemClicked(target: EpisodeTrackingTarget, item: EpisodeMenuItem)
}
