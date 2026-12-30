package com.thomaskioko.tvmaniac.domain.episode

import com.thomaskioko.tvmaniac.domain.episode.EpisodeMarkEvent.Failed
import com.thomaskioko.tvmaniac.domain.episode.EpisodeMarkEvent.Marked
import com.thomaskioko.tvmaniac.domain.episode.EpisodeMarkEvent.Saved
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

class HoldWhileMarkedTest {

    private val episodeMarkEvents = DefaultEpisodeMarkEvents()
    private val list = MutableStateFlow(FIRST_LIST)
    private val watchedIds = MutableStateFlow(emptySet<Long>())
    private var readTime = Duration.ZERO

    @Test
    fun `should keep the old list for 800 milliseconds given a listed episode is marked`() = runTest {
        val shown = show()

        episodeMarkEvents.emit(Marked(showId = 1, episodeId = 1))
        episodeMarkEvents.emit(Saved(showId = 1, episodeId = 1))
        list.value = SECOND_LIST
        advanceTimeBy(799)
        runCurrent()

        shown.value shouldBe MarkedList(FIRST_LIST, setOf(1L))

        advanceTimeBy(1)
        runCurrent()

        shown.value shouldBe MarkedList(SECOND_LIST)
    }

    @Test
    fun `should start the wait again given a second episode is marked`() = runTest {
        val shown = show()

        episodeMarkEvents.emit(Marked(showId = 1, episodeId = 1))
        episodeMarkEvents.emit(Saved(showId = 1, episodeId = 1))
        list.value = SECOND_LIST
        advanceTimeBy(500)
        episodeMarkEvents.emit(Marked(showId = 2, episodeId = 2))
        episodeMarkEvents.emit(Saved(showId = 2, episodeId = 2))
        list.value = THIRD_LIST
        advanceTimeBy(799)
        runCurrent()

        shown.value shouldBe MarkedList(FIRST_LIST, setOf(1L, 2L))

        advanceTimeBy(1)
        runCurrent()

        shown.value shouldBe MarkedList(THIRD_LIST)
    }

    @Test
    fun `should show the newest list at once given the save fails`() = runTest {
        val shown = show()

        episodeMarkEvents.emit(Marked(showId = 1, episodeId = 1))
        list.value = SECOND_LIST
        runCurrent()
        episodeMarkEvents.emit(Failed(showId = 1, episodeId = 1))
        runCurrent()

        shown.value shouldBe MarkedList(SECOND_LIST)
    }

    @Test
    fun `should keep the other label until its time given one of two saves fails`() = runTest {
        val shown = show()

        episodeMarkEvents.emit(Marked(showId = 1, episodeId = 1))
        episodeMarkEvents.emit(Marked(showId = 2, episodeId = 2))
        episodeMarkEvents.emit(Saved(showId = 2, episodeId = 2))
        list.value = THIRD_LIST
        advanceTimeBy(500)
        episodeMarkEvents.emit(Failed(showId = 1, episodeId = 1))
        runCurrent()

        shown.value shouldBe MarkedList(FIRST_LIST, setOf(2L))

        advanceTimeBy(300)
        runCurrent()

        shown.value shouldBe MarkedList(THIRD_LIST)
    }

    @Test
    fun `should show a new list at once given no episode is marked`() = runTest {
        val shown = show()

        list.value = SECOND_LIST
        runCurrent()

        shown.value shouldBe MarkedList(SECOND_LIST)
    }

    @Test
    fun `should show a new list at once given the marked episode is not listed`() = runTest {
        val shown = show()

        episodeMarkEvents.emit(Marked(showId = 9, episodeId = 9))
        list.value = SECOND_LIST
        runCurrent()

        shown.value shouldBe MarkedList(SECOND_LIST)
    }

    @Test
    fun `should not start the wait again given an episode that is not listed is marked`() = runTest {
        val shown = show()

        episodeMarkEvents.emit(Marked(showId = 1, episodeId = 1))
        episodeMarkEvents.emit(Saved(showId = 1, episodeId = 1))
        list.value = SECOND_LIST
        advanceTimeBy(500)
        episodeMarkEvents.emit(Marked(showId = 9, episodeId = 9))
        advanceTimeBy(300)
        runCurrent()

        shown.value shouldBe MarkedList(SECOND_LIST)
    }

    @Test
    fun `should keep the old list given the new list arrives in the same dispatch as the mark`() = runTest {
        val shown = show()

        list.value = FIRST_LIST + 4L
        episodeMarkEvents.emit(Marked(showId = 1, episodeId = 1))
        list.value = SECOND_LIST
        runCurrent()

        shown.value shouldBe MarkedList(FIRST_LIST, setOf(1L))
    }

    @Test
    fun `should show the newest list at once given the view of the list changes`() = runTest {
        val shown = show(viewKey = { it.size })

        episodeMarkEvents.emit(Marked(showId = 1, episodeId = 1))
        list.value = SECOND_LIST
        runCurrent()

        shown.value shouldBe MarkedList(FIRST_LIST, setOf(1L))

        list.value = THIRD_LIST
        runCurrent()

        shown.value shouldBe MarkedList(THIRD_LIST)
    }

    @Test
    fun `should not wait for a save from an earlier view given an episode of the new view is saved`() = runTest {
        val shown = show(viewKey = { it.size })

        episodeMarkEvents.emit(Marked(showId = 1, episodeId = 1))
        list.value = THIRD_LIST
        runCurrent()
        episodeMarkEvents.emit(Marked(showId = 4, episodeId = 4))
        list.value = listOf(3L, 5L, 6L)
        episodeMarkEvents.emit(Saved(showId = 4, episodeId = 4))
        advanceTimeBy(799)
        runCurrent()

        shown.value shouldBe MarkedList(THIRD_LIST, setOf(4L))

        advanceTimeBy(1)
        runCurrent()

        shown.value shouldBe MarkedList(listOf(3L, 5L, 6L))
    }

    @Test
    fun `should show the newest list without a label given it no longer holds the marked episode when it is collected again`() = runTest {
        val marked = list.holdWhileMarked(episodeMarkEvents, MARKED_ROW_DURATION, episodeIds = { it })
        val first = mutableListOf<MarkedList<List<Long>>>()
        val firstCollector = launch { marked.collect(first::add) }
        runCurrent()
        episodeMarkEvents.emit(Marked(showId = 1, episodeId = 1))
        runCurrent()
        first.last() shouldBe MarkedList(FIRST_LIST, setOf(1L))
        firstCollector.cancel()
        list.value = SECOND_LIST

        val second = show(marked)

        second.value shouldBe MarkedList(SECOND_LIST)
    }

    @Test
    fun `should keep the marked row until the save ends given another screen saves the mark`() = runTest {
        val shown = show()

        episodeMarkEvents.emit(Marked(showId = 1, episodeId = 1))
        advanceTimeBy(10_000)
        runCurrent()

        shown.value shouldBe MarkedList(FIRST_LIST, setOf(1L))

        list.value = SECOND_LIST
        episodeMarkEvents.emit(Saved(showId = 1, episodeId = 1))
        runCurrent()

        shown.value shouldBe MarkedList(SECOND_LIST)
    }

    @Test
    fun `should give the row a label given the episode is marked while the list loads again`() = runTest {
        val lists = MutableSharedFlow<List<Long>>()
        val shown = show(lists.holdWhileMarked(episodeMarkEvents, MARKED_ROW_DURATION, episodeIds = { it }))

        episodeMarkEvents.emit(Marked(showId = 1, episodeId = 1))
        lists.emit(FIRST_LIST)
        runCurrent()

        shown.value shouldBe MarkedList(FIRST_LIST, setOf(1L))
    }

    @Test
    fun `should keep the mark until the list arrives given the read after the save takes longer than the limit`() = runTest {
        val shown = showWatched()
        episodeMarkEvents.emit(Marked(showId = 1, episodeId = 1))
        runCurrent()

        readTime = 11.seconds
        watchedIds.value = setOf(1L)
        episodeMarkEvents.emit(Saved(showId = 1, episodeId = 1))
        advanceTimeBy(10_999)
        runCurrent()
        shown.value shouldBe MarkedList(emptySet(), setOf(1L))

        advanceTimeBy(1)
        runCurrent()
        shown.value shouldBe MarkedList(setOf(1L))
    }

    @Test
    fun `should release the mark ten seconds after the new read given the mark is undone elsewhere`() = runTest {
        val shown = showWatched()
        episodeMarkEvents.emit(Marked(showId = 1, episodeId = 1))
        runCurrent()

        readTime = 1.seconds
        episodeMarkEvents.emit(Saved(showId = 1, episodeId = 1))
        advanceTimeBy(10_999)
        runCurrent()
        shown.value shouldBe MarkedList(emptySet(), setOf(1L))

        advanceTimeBy(1)
        runCurrent()
        shown.value shouldBe MarkedList(emptySet())
    }

    @Test
    fun `should start with the mark given its save runs before the list is read`() = runTest {
        episodeMarkEvents.emit(Marked(showId = 1, episodeId = 1))
        val shown = showWatched()
        advanceTimeBy(10_000)
        runCurrent()
        shown.value shouldBe MarkedList(emptySet(), setOf(1L))

        watchedIds.value = setOf(1L)
        episodeMarkEvents.emit(Saved(showId = 1, episodeId = 1))
        runCurrent()
        shown.value shouldBe MarkedList(setOf(1L))
    }

    @Test
    fun `should keep the mark given one of two saves of the episode fails`() = runTest {
        watchedIds.value = setOf(1L)
        val shown = showWatched()
        episodeMarkEvents.emit(Marked(showId = 1, episodeId = 1))
        episodeMarkEvents.emit(Marked(showId = 1, episodeId = 1))
        episodeMarkEvents.emit(Failed(showId = 1, episodeId = 1))
        advanceTimeBy(10_000)
        runCurrent()
        shown.value shouldBe MarkedList(setOf(1L), setOf(1L))

        episodeMarkEvents.emit(Saved(showId = 1, episodeId = 1))
        runCurrent()
        shown.value shouldBe MarkedList(setOf(1L))
    }

    @Test
    fun `should keep the marked row until the list drops it given the list arrives after the save`() = runTest {
        val shown = show()
        episodeMarkEvents.emit(Marked(showId = 1, episodeId = 1))
        advanceTimeBy(1_000)
        episodeMarkEvents.emit(Saved(showId = 1, episodeId = 1))
        advanceTimeBy(500)
        runCurrent()
        shown.value shouldBe MarkedList(FIRST_LIST, setOf(1L))

        list.value = SECOND_LIST
        runCurrent()
        shown.value shouldBe MarkedList(SECOND_LIST)
    }

    @Test
    fun `should keep the label in the new view given the view changes during the save`() = runTest {
        val newView = listOf(3L, 4L, 1L)
        val shown = show(viewKey = { it.size })
        episodeMarkEvents.emit(Marked(showId = 1, episodeId = 1))
        list.value = newView
        advanceTimeBy(10_000)
        runCurrent()
        shown.value shouldBe MarkedList(newView, setOf(1L))

        list.value = THIRD_LIST
        episodeMarkEvents.emit(Saved(showId = 1, episodeId = 1))
        runCurrent()
        shown.value shouldBe MarkedList(THIRD_LIST)
    }

    @Test
    fun `should keep the mark for 800 milliseconds given the list is collected again during the save`() = runTest {
        episodeMarkEvents.emit(Marked(showId = 1, episodeId = 1))
        val shown = showWatched()
        watchedIds.value = setOf(1L)
        episodeMarkEvents.emit(Saved(showId = 1, episodeId = 1))
        advanceTimeBy(799)
        runCurrent()
        shown.value shouldBe MarkedList(emptySet(), setOf(1L))

        advanceTimeBy(1)
        runCurrent()
        shown.value shouldBe MarkedList(setOf(1L))
    }

    @Test
    fun `should read the list again given the save ends during the first read`() = runTest {
        val snapshots = flow {
            val ids = watchedIds.value
            delay(1.seconds)
            emit(ids)
        }
        episodeMarkEvents.emit(Marked(showId = 1, episodeId = 1))
        val shown = showWatched(snapshots)
        watchedIds.value = setOf(1L)
        episodeMarkEvents.emit(Saved(showId = 1, episodeId = 1))
        advanceTimeBy(1_000)
        runCurrent()
        shown.value shouldBe MarkedList(emptySet(), setOf(1L))

        advanceTimeBy(1_000)
        runCurrent()
        shown.value shouldBe MarkedList(setOf(1L))
    }

    @Test
    fun `should keep the second mark until the list shows it given the first mark is undone elsewhere`() = runTest {
        val shown = showWatched()
        episodeMarkEvents.emit(Marked(showId = 1, episodeId = 1))
        episodeMarkEvents.emit(Saved(showId = 1, episodeId = 1))
        advanceTimeBy(1_000)
        episodeMarkEvents.emit(Marked(showId = 1, episodeId = 2))
        advanceTimeBy(10_000)

        readTime = 5.seconds
        watchedIds.value = setOf(2L)
        episodeMarkEvents.emit(Saved(showId = 1, episodeId = 2))
        advanceTimeBy(4_999)
        runCurrent()
        shown.value?.markedEpisodeIds shouldBe setOf(1L, 2L)

        advanceTimeBy(1)
        runCurrent()
        shown.value shouldBe MarkedList(setOf(2L))
    }

    private fun TestScope.showWatched(
        source: Flow<Set<Long>> = flow {
            delay(readTime)
            emitAll(watchedIds)
        },
    ): StateFlow<MarkedList<Set<Long>>?> {
        val shown = source
            .holdWhileMarked(
                episodeMarkEvents = episodeMarkEvents,
                duration = MARKED_ROW_DURATION,
                episodeIds = { listOf(1L, 2L) },
                isMarkShown = { ids, markedId -> markedId in ids },
            )
            .stateIn(backgroundScope, SharingStarted.Eagerly, null)
        runCurrent()
        return shown
    }

    private fun TestScope.show(
        viewKey: (List<Long>) -> Any? = { null },
    ): StateFlow<MarkedList<List<Long>>?> =
        show(list.holdWhileMarked(episodeMarkEvents, MARKED_ROW_DURATION, episodeIds = { it }, viewKey = viewKey))

    private fun TestScope.show(marked: Flow<MarkedList<List<Long>>>): StateFlow<MarkedList<List<Long>>?> {
        val shown = marked.stateIn(backgroundScope, SharingStarted.Eagerly, null)
        runCurrent()
        return shown
    }

    private companion object {
        private val FIRST_LIST = listOf(1L, 2L)
        private val SECOND_LIST = listOf(3L, 2L)
        private val THIRD_LIST = listOf(3L, 4L, 5L)
    }
}
