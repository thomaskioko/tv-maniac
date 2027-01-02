package com.thomaskioko.tvmaniac.presentation.upnext

import com.thomaskioko.tvmaniac.domain.continuewatching.model.UpNextResult
import com.thomaskioko.tvmaniac.domain.episode.MarkedList
import com.thomaskioko.tvmaniac.upnext.api.model.UpNextEpisode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.scan

private data class KeptPlaces(
    val newest: MarkedList<UpNextResult>? = null,
    val shown: List<UpNextEpisode> = emptyList(),
    val keptShowIds: Set<Long> = emptySet(),
)

internal fun Flow<MarkedList<UpNextResult>>.keepMarkedPlaces(releases: Flow<Unit>): Flow<MarkedList<UpNextResult>> =
    merge(map { newest -> { places: KeptPlaces -> places.next(newest) } }, releases.map { KeptPlaces::release })
        .scan(KeptPlaces()) { places, change -> change(places) }
        .mapNotNull { places -> places.newest?.run { copy(list = list.copy(episodes = places.shown)) } }

private fun KeptPlaces.release(): KeptPlaces =
    copy(shown = newest?.list?.episodes.orEmpty(), keptShowIds = newest?.markedShowIds().orEmpty())

private fun MarkedList<UpNextResult>.markedShowIds(): Set<Long> =
    list.episodes.filter { it.episodeId in markedEpisodeIds }.mapTo(mutableSetOf()) { it.showId }

private fun KeptPlaces.next(next: MarkedList<UpNextResult>): KeptPlaces {
    val episodes = next.list.episodes
    if (newest?.list?.sortOption != next.list.sortOption) return KeptPlaces(next, episodes, next.markedShowIds())

    val keptIds = keptShowIds + next.markedShowIds()
    val arranged = episodes.filterTo(mutableListOf()) { it.showId !in keptIds || shown.none { row -> row.showId == it.showId } }
    shown.forEachIndexed { index, row ->
        if (row.showId !in keptIds) return@forEachIndexed
        val episode = episodes.firstOrNull { it.showId == row.showId } ?: return@forEachIndexed
        val rowsAbove = shown.take(index).map { it.showId }
        val place = rowsAbove.asReversed().firstNotNullOfOrNull { id -> arranged.indexOfFirst { it.showId == id }.takeIf { it >= 0 } }
        arranged.add(place?.plus(1) ?: 0, episode.copy(isStarted = row.isStarted))
    }
    return KeptPlaces(next, arranged, keptIds)
}
