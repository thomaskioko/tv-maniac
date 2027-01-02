package com.thomaskioko.tvmaniac.core.paging

import androidx.paging.LoadType
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.PagingSource
import androidx.paging.PagingState
import androidx.paging.RemoteMediator
import com.thomaskioko.tvmaniac.core.logger.Logger
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow

/**
 * Paging ignores a request for the next page while the page before it still loads, and never repeats it. The stored rows
 * change before that load returns, so the request after the last stored row waits for it to return.
 */
public fun <T : Any> remotePagingFlow(
    config: PagingConfig,
    logger: Logger,
    source: String,
    pagingSourceFactory: () -> PagingSource<Int, T>,
    fetch: suspend (page: Long) -> FetchResult,
): Flow<PagingData<T>> = flow {
    val isAppending = MutableStateFlow(false)
    val pager = Pager(
        config = config,
        remoteMediator = AppendTrackingMediator(
            mediator = PaginatedRemoteMediator(logger = logger, source = source, fetch = fetch),
            isAppending = isAppending,
        ),
        pagingSourceFactory = { AppendAwarePagingSource(source = pagingSourceFactory(), isAppending = isAppending) },
    )
    emitAll(pager.flow)
}

private class AppendTrackingMediator<T : Any>(
    private val mediator: RemoteMediator<Int, T>,
    private val isAppending: MutableStateFlow<Boolean>,
) : RemoteMediator<Int, T>() {

    override suspend fun load(loadType: LoadType, state: PagingState<Int, T>): MediatorResult {
        isAppending.value = loadType == LoadType.APPEND
        return try {
            mediator.load(loadType, state)
        } finally {
            isAppending.value = false
        }
    }
}

private class AppendAwarePagingSource<T : Any>(
    private val source: PagingSource<Int, T>,
    private val isAppending: MutableStateFlow<Boolean>,
) : PagingSource<Int, T>() {

    init {
        source.registerInvalidatedCallback(::invalidate)
        registerInvalidatedCallback(source::invalidate)
    }

    override val jumpingSupported: Boolean get() = source.jumpingSupported

    override val keyReuseSupported: Boolean get() = source.keyReuseSupported

    override fun getRefreshKey(state: PagingState<Int, T>): Int? = source.getRefreshKey(state)

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, T> {
        val wasAppending = isAppending.value
        val result = source.load(params)
        val endsDuringAppend = wasAppending && result is LoadResult.Page && result.nextKey == null
        return when {
            !endsDuringAppend || result.itemsBefore == LoadResult.Page.COUNT_UNDEFINED -> result
            params is LoadParams.Append && result.data.isEmpty() -> {
                isAppending.first { !it }
                source.load(params)
            }
            else -> result.copy(nextKey = result.itemsBefore + result.data.size)
        }
    }
}
