package com.thomaskioko.tvmaniac.presentation.upnext

import com.thomaskioko.tvmaniac.domain.continuewatching.model.UpNextResult
import com.thomaskioko.tvmaniac.domain.continuewatching.model.keepOrderOf
import com.thomaskioko.tvmaniac.domain.episode.MarkedList
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.scan

internal enum class OrderRequest { Keep, Sort }

private data class KeptOrder(
    val newest: MarkedList<UpNextResult>? = null,
    val shown: UpNextResult? = null,
    val isKept: Boolean = false,
)

internal fun Flow<MarkedList<UpNextResult>>.keepOrderAfterMark(requests: Flow<OrderRequest>): Flow<MarkedList<UpNextResult>> =
    merge(
        map { newest -> { order: KeptOrder -> order.next(newest) } },
        requests.map { request -> { order: KeptOrder -> order.answer(request) } },
    )
        .scan(KeptOrder()) { order, change -> change(order) }
        .mapNotNull { order -> order.shown?.let { order.newest?.copy(list = it) } }

private fun KeptOrder.answer(request: OrderRequest): KeptOrder {
    val isSorted = request == OrderRequest.Sort && newest?.markedEpisodeIds.isNullOrEmpty()
    return copy(shown = if (isSorted) newest?.list else shown, isKept = request == OrderRequest.Keep)
}

private fun KeptOrder.next(next: MarkedList<UpNextResult>): KeptOrder {
    val isNewMark = (next.markedEpisodeIds - newest?.markedEpisodeIds.orEmpty()).isNotEmpty()
    val isGreenShown = next.markedEpisodeIds.isNotEmpty()
    val isSameSort = next.list.sortOption == shown?.sortOption
    val keepsOrder = isSameSort && (isKept || isGreenShown)
    return KeptOrder(
        newest = next,
        shown = shown?.takeIf { keepsOrder }?.let { next.list.keepOrderAndGroupsOf(it) } ?: next.list,
        isKept = isNewMark || (isKept && isSameSort),
    )
}

private fun UpNextResult.keepOrderAndGroupsOf(previous: UpNextResult): UpNextResult {
    val groups = previous.episodes.associate { it.showId to it.isStarted }
    val ordered = keepOrderOf(previous)
    return ordered.copy(episodes = ordered.episodes.map { it.copy(isStarted = groups[it.showId] ?: it.isStarted) })
}
