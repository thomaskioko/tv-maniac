package com.thomaskioko.tvmaniac.domain.continuewatching.model

import com.thomaskioko.tvmaniac.upnext.api.model.UpNextEpisode

public data class UpNextResult(
    val sortOption: UpNextSortOption,
    val episodes: List<UpNextEpisode>,
)

public fun UpNextResult.keepOrderOf(previous: UpNextResult): UpNextResult {
    if (sortOption != previous.sortOption) return this

    val places = previous.episodes.withIndex().associate { (place, episode) -> episode.showId to place }
    val (known, new) = episodes.withIndex().partition { it.value.showId in places }
    val ordered = known.map { it.value }.sortedBy { places.getValue(it.showId) }.toMutableList()
    new.forEach { (place, episode) -> ordered.add(place.coerceAtMost(ordered.size), episode) }
    return copy(episodes = ordered)
}
