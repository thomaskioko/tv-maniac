package com.thomaskioko.tvmaniac.core.view

import com.thomaskioko.tvmaniac.core.logger.Logger
import com.thomaskioko.tvmaniac.core.networkutil.api.model.SyncError
import com.thomaskioko.tvmaniac.core.networkutil.api.model.toSyncError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update

public class ObservableLoadingCounter {
    private val loadingState = MutableStateFlow(0)

    public val observable: Flow<Boolean>
        get() = loadingState.map { it > 0 }.distinctUntilChanged()

    public fun addLoader() {
        loadingState.update { it + 1 }
    }

    public fun removeLoader() {
        loadingState.update { it - 1 }
    }
}

public fun Flow<InvokeStatus>.onEachStatus(
    counter: ObservableLoadingCounter,
    logger: Logger? = null,
    uiMessageManager: UiMessageManager? = null,
    sourceId: String? = null,
    errorToStringMapper: ErrorToStringMapper? = null,
    successMessage: String? = null,
    errorAction: ErrorAction? = null,
): Flow<InvokeStatus> = onEach { status ->
    when (status) {
        InvokeStarted -> Unit
        InvokeSuccess -> {
            if (uiMessageManager != null && successMessage != null) {
                uiMessageManager.emitMessage(
                    UiMessage(message = successMessage, sourceId = sourceId, type = UiMessageType.Success),
                )
            }
        }
        is InvokeError -> {
            val source = status.source ?: sourceId
            val tag = source ?: "@InvokeError"
            when (status.throwable.toSyncError()) {
                is SyncError.Retryable.NetworkError, is SyncError.Retryable.Offline, is SyncError.Retryable.Timeout ->
                    logger?.warning(tag = tag, message = "@InvokeError", throwable = status.throwable)
                else -> logger?.error(tag = tag, message = "@InvokeError", throwable = status.throwable)
            }
            if (uiMessageManager != null) {
                val message = errorToStringMapper?.mapError(status.throwable, errorAction) ?: DEFAULT_ERROR_MESSAGE
                uiMessageManager.emitMessage(UiMessage(message = message, sourceId = sourceId))
            }
        }
    }
}.countLoader(counter)

private fun Flow<InvokeStatus>.countLoader(counter: ObservableLoadingCounter): Flow<InvokeStatus> = flow {
    var isLoading = false
    fun setLoading(loading: Boolean) {
        if (loading == isLoading) return
        isLoading = loading
        if (loading) counter.addLoader() else counter.removeLoader()
    }
    emitAll(
        onEach { status -> setLoading(status == InvokeStarted) }
            .onCompletion { setLoading(false) },
    )
}

public suspend inline fun Flow<InvokeStatus>.collectStatus(
    counter: ObservableLoadingCounter,
    logger: Logger? = null,
    uiMessageManager: UiMessageManager? = null,
    sourceId: String? = null,
    errorToStringMapper: ErrorToStringMapper? = null,
    successMessage: String? = null,
    errorAction: ErrorAction? = null,
): Unit = onEachStatus(counter, logger, uiMessageManager, sourceId, errorToStringMapper, successMessage, errorAction).collect()
