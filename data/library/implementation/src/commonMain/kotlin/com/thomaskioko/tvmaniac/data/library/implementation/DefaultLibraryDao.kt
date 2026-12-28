package com.thomaskioko.tvmaniac.data.library.implementation

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.data.library.LibraryDao
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.LibraryShows
import com.thomaskioko.tvmaniac.db.TmdbId
import com.thomaskioko.tvmaniac.db.TvManiacDatabase
import com.thomaskioko.tvmaniac.util.api.DateTimeProvider
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
public class DefaultLibraryDao(
    private val database: TvManiacDatabase,
    private val dispatchers: AppCoroutineDispatchers,
    private val dateTimeProvider: DateTimeProvider,
) : LibraryDao {

    override fun observeLibrary(followedOnly: Boolean): Flow<List<LibraryShows>> =
        observeLibraryShows(query = null, followedOnly = if (followedOnly) 1L else 0L)

    override fun searchLibrary(query: String): Flow<List<LibraryShows>> =
        observeLibraryShows(query = query, followedOnly = 0L)

    private fun observeLibraryShows(query: String?, followedOnly: Long): Flow<List<LibraryShows>> {
        fun libraryQuery() = database.libraryQueries.libraryShows(
            query = query,
            followedOnly = followedOnly,
            nowMillis = dateTimeProvider.nowMillis(),
        )
        return libraryQuery()
            .asFlow()
            .map { libraryQuery() }
            .mapToList(dispatchers.io)
    }

    override suspend fun hasWatchedEpisode(tmdbId: Long): Boolean = withContext(dispatchers.databaseRead) {
        val showId = database.tvShowQueries.getShowIdByTmdbId(Id<TmdbId>(tmdbId)).executeAsOneOrNull()
            ?: return@withContext false
        database.watchedEpisodesQueries.getWatchedEpisodesCountForShow(showId).executeAsOne() > 0
    }
}
