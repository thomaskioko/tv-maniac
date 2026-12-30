package com.thomaskioko.tvmaniac.domain.episode

import com.thomaskioko.tvmaniac.domain.episode.EpisodeMarkEvent.Failed
import com.thomaskioko.tvmaniac.domain.episode.EpisodeMarkEvent.Marked
import com.thomaskioko.tvmaniac.domain.episode.EpisodeMarkEvent.Saved
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class HoldWhileMarkedTest {

    private val episodeMarkEvents = DefaultEpisodeMarkEvents()
    private val list = MutableStateFlow(FIRST_LIST)
    private val savingEpisodeIds = MutableStateFlow(emptySet<Long>())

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
        list.value = SECOND_LIST
        advanceTimeBy(500)
        episodeMarkEvents.emit(Failed(showId = 1, episodeId = 1))
        runCurrent()

        shown.value shouldBe MarkedList(FIRST_LIST, setOf(2L))

        advanceTimeBy(300)
        runCurrent()

        shown.value shouldBe MarkedList(SECOND_LIST)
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
        episodeMarkEvents.emit(Saved(showId = 4, episodeId = 4))
        advanceTimeBy(799)
        runCurrent()

        shown.value shouldBe MarkedList(THIRD_LIST, setOf(4L))

        advanceTimeBy(1)
        runCurrent()

        shown.value shouldBe MarkedList(THIRD_LIST)
    }

    @Test
    fun `should show the newest list without a label given it is collected again`() = runTest {
        val marked = list.holdWhileMarked(episodeMarkEvents.events, MARKED_ROW_DURATION, savingEpisodeIds, episodeIds = { it })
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
    fun `should keep the marked row until the save ends given a save longer than the wait`() = runTest {
        val shown = show()

        savingEpisodeIds.value = setOf(1L)
        episodeMarkEvents.emit(Marked(showId = 1, episodeId = 1))
        advanceTimeBy(10_000)
        runCurrent()

        shown.value shouldBe MarkedList(FIRST_LIST, setOf(1L))

        list.value = SECOND_LIST
        savingEpisodeIds.value = emptySet()
        episodeMarkEvents.emit(Saved(showId = 1, episodeId = 1))
        runCurrent()

        shown.value shouldBe MarkedList(SECOND_LIST)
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
        val shown = show(lists.holdWhileMarked(episodeMarkEvents.events, MARKED_ROW_DURATION, savingEpisodeIds, episodeIds = { it }))

        episodeMarkEvents.emit(Marked(showId = 1, episodeId = 1))
        lists.emit(FIRST_LIST)
        runCurrent()

        shown.value shouldBe MarkedList(FIRST_LIST, setOf(1L))
    }

    private fun TestScope.show(
        viewKey: (List<Long>) -> Any? = { null },
    ): StateFlow<MarkedList<List<Long>>?> =
        show(list.holdWhileMarked(episodeMarkEvents.events, MARKED_ROW_DURATION, savingEpisodeIds, episodeIds = { it }, viewKey = viewKey))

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
