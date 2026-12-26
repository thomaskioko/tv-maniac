package com.thomaskioko.tvmaniac.db

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToOneOrNull
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlin.coroutines.CoroutineContext

@OptIn(ExperimentalCoroutinesApi::class)
public fun <T> TvManiacDatabase.observeForShow(
    tmdbId: Long,
    context: CoroutineContext,
    valueWhenMissing: T,
    observe: (Id<ShowId>) -> Flow<T>,
): Flow<T> = tvShowQueries.getShowIdByTmdbId(Id(tmdbId))
    .asFlow()
    .mapToOneOrNull(context)
    .distinctUntilChanged()
    .flatMapLatest { showId -> if (showId == null) flowOf(valueWhenMissing) else observe(showId) }
