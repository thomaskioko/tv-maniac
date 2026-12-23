package com.thomaskioko.tvmaniac.core.view

import kotlinx.atomicfu.atomic
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

public enum class UiMessageType {
    Error,
    Success,
}

public data class UiMessage(
    val message: String,
    val id: Long = nextUiMessageId(),
    val sourceId: String? = null,
    val type: UiMessageType = UiMessageType.Error,
)

public fun oldestMessage(vararg messages: UiMessage?): UiMessage? = messages.filterNotNull().minByOrNull { it.id }

private fun UiMessage.isEqualTo(other: UiMessage): Boolean = message == other.message && type == other.type

internal const val DEFAULT_ERROR_MESSAGE = "Something went wrong. Try again."

private val uiMessageIds = atomic(0L)

internal fun nextUiMessageId(): Long = uiMessageIds.incrementAndGet()

public class UiMessageManager {
    private val _messages = MutableStateFlow(emptyList<UiMessage>())

    public val message: Flow<UiMessage?> = _messages.map { it.firstOrNull() }.distinctUntilChanged()

    public fun emitMessage(message: UiMessage) {
        _messages.update { it + message }
    }

    public fun emitMessageIfAbsent(message: UiMessage) {
        _messages.update { queued ->
            if (queued.any { it.message == message.message }) queued else queued + message
        }
    }

    public fun clearMessagesLike(id: Long, shown: UiMessage?) {
        _messages.update { queued ->
            queued.filterNot { it.id == id || (shown != null && it.isEqualTo(shown)) }
        }
    }

    public fun clearMessages() {
        _messages.value = emptyList()
    }

    public suspend fun clearMessage(id: Long) {
        _messages.update { queued -> queued.filterNot { it.id == id } }
    }
}
