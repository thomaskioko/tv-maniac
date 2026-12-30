package com.thomaskioko.tvmaniac.domain.episode

import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

public val MARKED_ROW_DURATION: Duration = 2400.milliseconds

public data class MarkedList<T>(
    val list: T,
    val markedEpisodeIds: Set<Long> = emptySet(),
)

public fun <T> Flow<T>.holdWhileMarked(
    events: SharedFlow<EpisodeMarkEvent>,
    duration: Duration,
    savingEpisodeIds: Flow<Set<Long>>,
    episodeIds: (T) -> List<Long?>,
    viewKey: (T) -> Any? = { null },
    isMarkShown: (T, Long) -> Boolean = { _, _ -> true },
    limitAfterSave: Duration? = null,
): Flow<MarkedList<T>> {
    val source = this
    return channelFlow {
        val marks = Channel<EpisodeMarkEvent>(Channel.UNLIMITED)
        launch(Dispatchers.Unconfined, start = CoroutineStart.UNDISPATCHED) { events.collect(marks::send) }
        val lists = Channel<T>()
        launch { source.collect(lists::send) }

        var newest = lists.receive()
        var shown = newest
        var markedIds = emptySet<Long>()
        val unshownIds = MutableStateFlow(emptySet<Long>())
        val unsavedIds = MutableStateFlow(emptySet<Long>())
        var wait: Job? = null
        while (true) {
            send(MarkedList(shown, markedIds))
            select<Unit> {
                marks.onReceive { event ->
                    when (event) {
                        is EpisodeMarkEvent.Saved -> unsavedIds.value -= event.episodeId
                        is EpisodeMarkEvent.Failed -> {
                            unsavedIds.value -= event.episodeId
                            markedIds = markedIds - event.episodeId
                        }
                        is EpisodeMarkEvent.Marked -> if (event.episodeId in episodeIds(shown)) {
                            markedIds = markedIds + event.episodeId
                            unshownIds.value += event.episodeId
                            unsavedIds.value += event.episodeId
                            wait?.cancel()
                            val waitingIds = markedIds
                            wait = launch {
                                delay(duration)
                                savingEpisodeIds.first { savingIds -> savingIds.none { it in waitingIds } }
                                if (limitAfterSave != null) unsavedIds.first { it.isEmpty() }
                                withTimeoutOrNull(limitAfterSave ?: Duration.INFINITE) { unshownIds.first { it.isEmpty() } }
                            }
                        }
                    }
                }
                lists.onReceive { list ->
                    newest = list
                    if (viewKey(list) != viewKey(shown)) markedIds = emptySet()
                }
                wait?.run { onJoin { markedIds = emptySet() } }
            }
            unshownIds.value = unshownIds.value.filterTo(mutableSetOf()) { it in markedIds && !isMarkShown(newest, it) }
            if (markedIds.isEmpty()) {
                wait?.cancel()
                wait = null
                shown = newest
            }
        }
    }.distinctUntilChanged()
}
