package com.thomaskioko.tvmaniac.core.view

import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class UiMessageManagerTest {

    private val manager = UiMessageManager()

    @Test
    fun `should show each of two equal errors one after the other`() = runTest {
        val first = UiMessage("Couldn't save.")
        val second = UiMessage("Couldn't save.")
        val other = UiMessage("Couldn't load.")
        manager.emitMessage(first)
        manager.emitMessage(second)
        manager.emitMessage(other)

        manager.message.first() shouldBe first
        manager.clearMessage(first.id)
        manager.message.first() shouldBe second
        manager.clearMessage(second.id)
        manager.message.first() shouldBe other
    }

    @Test
    fun `should skip an equal text given the text waits and emitted if absent`() = runTest {
        val first = UiMessage("Couldn't save.")
        val other = UiMessage("Couldn't load.")
        manager.emitMessageIfAbsent(first)
        manager.emitMessageIfAbsent(UiMessage("Couldn't save."))
        manager.emitMessageIfAbsent(other)

        manager.message.first() shouldBe first
        manager.clearMessage(first.id)
        manager.message.first() shouldBe other
        manager.clearMessage(other.id)
        manager.message.first() shouldBe null
    }

    @Test
    fun `should accept the same text again given it was cleared`() = runTest {
        val first = UiMessage("Couldn't save.")
        manager.emitMessage(first)
        manager.clearMessage(first.id)

        val again = UiMessage("Couldn't save.")
        manager.emitMessage(again)

        manager.message.first() shouldBe again
    }

    @Test
    fun `should keep a success message given an error with the same text waits`() = runTest {
        val error = UiMessage("Done.")
        val success = UiMessage("Done.", type = UiMessageType.Success)
        manager.emitMessage(error)
        manager.emitMessage(success)

        manager.clearMessage(error.id)

        manager.message.first() shouldBe success
    }

    @Test
    fun `should clear each message with the text and type of the shown one`() = runTest {
        val shown = UiMessage("Couldn't save.")
        val equalFromAnotherSource = UiMessage("Couldn't save.", sourceId = "Other")
        val success = UiMessage("Couldn't save.", type = UiMessageType.Success)
        manager.emitMessage(shown)
        manager.emitMessage(success)

        manager.clearMessagesLike(id = equalFromAnotherSource.id, shown = shown)

        manager.message.first() shouldBe success
    }

    @Test
    fun `should clear by id given the shown message is unknown`() = runTest {
        val first = UiMessage("Couldn't save.")
        val second = UiMessage("Couldn't load.")
        manager.emitMessage(first)
        manager.emitMessage(second)

        manager.clearMessagesLike(id = first.id, shown = null)

        manager.message.first() shouldBe second
    }
}
