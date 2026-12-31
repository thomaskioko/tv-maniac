package com.thomaskioko.tvmaniac.domain.episode

import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.selects.select
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

public val MARKED_ROW_DURATION: Duration = 800.milliseconds
private val UNDONE_MARK_LIMIT = 10.seconds

public data class MarkedList<T>(
    val list: T,
    val markedEpisodeIds: Set<Long> = emptySet(),
)

public fun <T> Flow<T>.holdWhileMarked(
    episodeMarkEvents: EpisodeMarkEvents,
    episodeIds: (T) -> List<Long?>,
    duration: suspend () -> Duration = { MARKED_ROW_DURATION },
    viewKey: (T) -> Any? = { null },
    isMarkShown: (T, Long) -> Boolean = { list, markedId -> markedId !in episodeIds(list) },
): Flow<MarkedList<T>> {
    val source = this
    return channelFlow {
        val events = Channel<EpisodeMarkEvent>(Channel.UNLIMITED)
        launch(Dispatchers.Unconfined, start = CoroutineStart.UNDISPATCHED) { episodeMarkEvents.events.collect(events::send) }
        val unstoredIds = episodeMarkEvents.unstoredEpisodeIds
        val lists = Channel<T>()
        var reader = launch { source.collect(lists::send) }

        var newest = lists.receive()
        var shown = newest
        var markedIds = unstoredIds.filterTo(mutableSetOf()) { it in episodeIds(shown) }.toSet()
        var listedIds = markedIds.filterTo(mutableSetOf()) { isMarkShown(newest, it) }.toSet()
        var hold: Job? = if (markedIds.isEmpty()) null else launch { delay(duration()) }
        var undoneMarkWait: Job? = null
        while (true) {
            send(MarkedList(shown, markedIds))
            select<Unit> {
                events.onReceive { event ->
                    when (event) {
                        is EpisodeMarkEvent.Marked -> if (event.episodeId in episodeIds(shown)) {
                            markedIds = markedIds + event.episodeId
                            listedIds = listedIds - event.episodeId
                            hold?.cancel()
                            hold = launch { delay(duration()) }
                        }
                        is EpisodeMarkEvent.Saved -> if (event.episodeId in markedIds) {
                            undoneMarkWait?.cancel()
                            undoneMarkWait = null
                            reader.cancel()
                            reader = launch { source.collect(lists::send) }
                        }
                        is EpisodeMarkEvent.Failed -> if (event.episodeId !in episodeMarkEvents.unstoredEpisodeIds) {
                            markedIds = markedIds - event.episodeId
                        }
                    }
                }
                lists.onReceive { list ->
                    newest = list
                    if (viewKey(list) != viewKey(shown)) {
                        shown = list
                        markedIds = (markedIds + episodeMarkEvents.unstoredEpisodeIds).filterTo(mutableSetOf()) { it in episodeIds(list) }
                    }
                    val isMarkMissing = markedIds.any {
                        it !in episodeMarkEvents.unstoredEpisodeIds && it !in listedIds && !isMarkShown(list, it)
                    }
                    if (isMarkMissing && undoneMarkWait == null) undoneMarkWait = launch { delay(UNDONE_MARK_LIMIT) }
                }
                hold?.run { onJoin { hold = null } }
                undoneMarkWait?.run {
                    onJoin {
                        undoneMarkWait = null
                        listedIds = listedIds + (markedIds - episodeMarkEvents.unstoredEpisodeIds.toSet())
                    }
                }
            }
            listedIds = listedIds + markedIds.filter { isMarkShown(newest, it) }
            if (hold == null && markedIds.all { it in listedIds && it !in episodeMarkEvents.unstoredEpisodeIds }) {
                markedIds = emptySet()
            }
            if (markedIds.isEmpty()) {
                listedIds = emptySet()
                hold?.cancel()
                hold = null
                undoneMarkWait?.cancel()
                undoneMarkWait = null
                shown = newest
            }
        }
    }.distinctUntilChanged()
}
