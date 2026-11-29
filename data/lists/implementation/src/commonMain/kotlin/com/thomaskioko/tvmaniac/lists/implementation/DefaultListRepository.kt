package com.thomaskioko.tvmaniac.lists.implementation

import androidx.paging.Pager
import androidx.paging.PagingData
import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.networkutil.api.extensions.fresh
import com.thomaskioko.tvmaniac.core.networkutil.api.extensions.get
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.core.networkutil.api.model.SyncError
import com.thomaskioko.tvmaniac.core.networkutil.api.model.SyncException
import com.thomaskioko.tvmaniac.core.paging.CommonPagingConfig.pagingConfig
import com.thomaskioko.tvmaniac.followedshows.api.PendingAction
import com.thomaskioko.tvmaniac.lists.api.ListDao
import com.thomaskioko.tvmaniac.lists.api.ListRepository
import com.thomaskioko.tvmaniac.lists.api.ListShowDao
import com.thomaskioko.tvmaniac.lists.api.ListShowEntry
import com.thomaskioko.tvmaniac.lists.api.ListShowItem
import com.thomaskioko.tvmaniac.lists.api.ListShowRejectedException
import com.thomaskioko.tvmaniac.lists.api.UserList
import com.thomaskioko.tvmaniac.lists.api.UserListEntity
import com.thomaskioko.tvmaniac.shows.api.ShowTraktIdResolver
import com.thomaskioko.tvmaniac.shows.api.TvShowsDao
import com.thomaskioko.tvmaniac.syncstate.api.SyncObserver
import com.thomaskioko.tvmaniac.trakt.api.TraktListRemoteDataSource
import com.thomaskioko.tvmaniac.util.api.DateTimeProvider
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import com.thomaskioko.tvmaniac.syncstate.api.SyncError as SyncStateError

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
public class DefaultListRepository(
    private val traktListsStore: TraktListsStore,
    private val traktListItemsStore: TraktListItemsStore,
    private val listDao: ListDao,
    private val listShowDao: ListShowDao,
    private val traktListRemoteDataSource: TraktListRemoteDataSource,
    private val tvShowsDao: TvShowsDao,
    private val traktIdResolver: ShowTraktIdResolver,
    private val dateTimeProvider: DateTimeProvider,
    private val syncObserver: SyncObserver,
    private val dispatchers: AppCoroutineDispatchers,
) : ListRepository {

    private val listsMutex = Mutex()

    override fun observeLists(): Flow<List<UserListEntity>> =
        listDao.observeListsWithPosters().distinctUntilChanged()

    override fun observeListsForShow(showId: Long): Flow<List<UserList>> =
        combine(
            listDao.observeAll(),
            listShowDao.observeByShowId(showId),
            listShowDao.observeActiveCountByListId(),
        ) { lists, showEntries, activeCounts ->
            val activeEntryListIds = showEntries
                .filter { it.pendingAction != PendingAction.DELETE.value }
                .map { it.listId }
                .toSet()
            lists.map { list ->
                UserList(
                    id = list.id,
                    slug = list.slug,
                    name = list.name,
                    description = list.description,
                    itemCount = activeCounts[list.id] ?: 0L,
                    isShowInList = list.id in activeEntryListIds,
                )
            }
        }.distinctUntilChanged()

    override suspend fun fetchUserLists(slug: String, forceRefresh: Boolean) {
        fetchListMetadata(slug = slug, forceRefresh = forceRefresh)
        fetchListItems(slug = slug, forceRefresh = forceRefresh)
    }

    private suspend fun fetchListMetadata(slug: String, forceRefresh: Boolean) {
        withListsLock {
            if (forceRefresh) {
                traktListsStore.fresh(key = slug)
            } else {
                traktListsStore.get(key = slug)
            }
        }
    }

    private suspend fun fetchListItems(slug: String, forceRefresh: Boolean) {
        val listIds = withListsLock { listDao.observeAll().first().map { it.id } }
        listIds.forEach { listId ->
            withListsLock {
                val key = TraktListItemsKey(userSlug = slug, listId = listId)
                if (forceRefresh) {
                    traktListItemsStore.fresh(key = key)
                } else {
                    traktListItemsStore.get(key = key)
                }
            }
        }
    }

    override suspend fun createList(name: String, traktSlug: String?) {
        withListsLock {
            val localId = listDao.insertLocal(name = name, createdAt = dateTimeProvider.now().toString())
            if (traktSlug == null) return@withListsLock

            when (val response = traktListRemoteDataSource.createList(userSlug = traktSlug, name = name)) {
                is ApiResponse.Success -> listDao.markSynced(
                    id = localId,
                    traktId = response.body.ids.trakt.toLong(),
                    slug = response.body.ids.slug,
                )
                else -> Unit
            }
        }
    }

    override suspend fun renameList(listId: Long, name: String, traktSlug: String?) {
        withListsLock {
            listDao.rename(id = listId, name = name)
            val traktId = listDao.getTraktId(listId)
            if (traktSlug == null || traktId == null) return@withListsLock

            when (traktListRemoteDataSource.updateList(userSlug = traktSlug, listId = traktId, name = name)) {
                is ApiResponse.Success -> listDao.clearPendingAction(listId)
                else -> Unit
            }
        }
    }

    override suspend fun deleteList(listId: Long, traktSlug: String?) {
        withListsLock {
            val traktId = listDao.getTraktId(listId)
            if (traktId == null) {
                listDao.deleteById(listId)
                return@withListsLock
            }

            listDao.markPendingDelete(listId)
            if (traktSlug == null) return@withListsLock

            when (val response = traktListRemoteDataSource.deleteList(userSlug = traktSlug, listId = traktId)) {
                is ApiResponse.Success -> listDao.deleteById(listId)
                is ApiResponse.Error.HttpError -> if (response.code == HTTP_NOT_FOUND) {
                    listDao.deleteById(listId)
                }
                else -> Unit
            }
        }
    }

    override suspend fun toggleShowInList(listId: Long, showId: Long, isCurrentlyInList: Boolean, traktSlug: String?) {
        withListsLock {
            if (isCurrentlyInList) {
                listShowDao.updatePendingAction(
                    listId = listId,
                    tmdbId = showId,
                    pendingAction = PendingAction.DELETE.value,
                )
            } else {
                listShowDao.upsert(
                    listId = listId,
                    tmdbId = showId,
                    listedAt = "",
                    pendingAction = PendingAction.UPLOAD.value,
                )
            }

            if (traktSlug == null) return@withListsLock
            val listTraktId = listDao.getTraktId(listId) ?: return@withListsLock

            traktIdResolver.resolveMissingTraktIds(listOf(showId))
            val showTraktId = tvShowsDao.getTraktIdByTmdbId(showId) ?: return@withListsLock

            if (isCurrentlyInList) {
                val response = traktListRemoteDataSource.removeShowFromList(
                    userSlug = traktSlug,
                    listId = listTraktId,
                    showId = showTraktId,
                )
                when (response) {
                    is ApiResponse.Success -> listShowDao.deleteByListIdAndTmdbId(listId = listId, tmdbId = showId)
                    else -> Unit
                }
            } else {
                val response = traktListRemoteDataSource.addShowToList(
                    userSlug = traktSlug,
                    listId = listTraktId,
                    showId = showTraktId,
                )
                when (response) {
                    is ApiResponse.Success -> {
                        listShowDao.updatePendingAction(
                            listId = listId,
                            tmdbId = showId,
                            pendingAction = PendingAction.NOTHING.value,
                        )
                        val rejectedCount = response.body.notFound.shows.size
                        if (rejectedCount > 0) {
                            throw ListShowRejectedException(showCount = rejectedCount, provider = SyncProviderSource.TRAKT)
                        }
                    }
                    else -> Unit
                }
            }
        }
    }

    override suspend fun syncPendingLists(slug: String) {
        withContext(dispatchers.io) {
            listsMutex.withLock {
                if (!pushPendingListDeletes(slug)) return@withLock
                if (!pushPendingListCreations(slug)) return@withLock
                if (!pushPendingListRenames(slug)) return@withLock
                pushPendingListItems(slug)
            }
        }
    }

    private suspend fun <T> withListsLock(block: suspend () -> T): T =
        withContext(dispatchers.io) {
            listsMutex.withLock { block() }
        }

    private suspend fun pushPendingListDeletes(slug: String): Boolean {
        val pendingDeletes = listDao.selectPendingDeletes()
        for (pending in pendingDeletes) {
            val traktId = pending.traktId
            if (traktId == null) {
                listDao.deleteById(pending.id)
                continue
            }
            when (val response = traktListRemoteDataSource.deleteList(userSlug = slug, listId = traktId)) {
                is ApiResponse.Success -> listDao.deleteById(pending.id)
                is ApiResponse.Error.HttpError -> if (response.code == HTTP_NOT_FOUND) {
                    listDao.deleteById(pending.id)
                } else {
                    return false
                }
                else -> return false
            }
        }
        return true
    }

    private suspend fun pushPendingListRenames(slug: String): Boolean {
        val pendingRenames = listDao.selectPendingRenames()
        for (pending in pendingRenames) {
            when (traktListRemoteDataSource.updateList(userSlug = slug, listId = pending.traktId, name = pending.name)) {
                is ApiResponse.Success -> listDao.clearPendingAction(pending.id)
                else -> return false
            }
        }
        return true
    }

    private suspend fun pushPendingListCreations(slug: String): Boolean {
        val pendingLists = listDao.selectPendingUploadLists()
        if (pendingLists.isEmpty()) return true

        val remoteLists = when (val response = traktListRemoteDataSource.getUserList(slug)) {
            is ApiResponse.Success -> response.body
            else -> return false
        }.toMutableList()

        for (pending in pendingLists) {
            val match = remoteLists.firstOrNull { it.name.trim() == pending.name.trim() }
            if (match != null) {
                remoteLists.remove(match)
                listDao.markSynced(id = pending.id, traktId = match.ids.trakt.toLong(), slug = match.ids.slug)
                continue
            }

            when (val response = traktListRemoteDataSource.createList(userSlug = slug, name = pending.name)) {
                is ApiResponse.Success -> listDao.markSynced(
                    id = pending.id,
                    traktId = response.body.ids.trakt.toLong(),
                    slug = response.body.ids.slug,
                )
                else -> return false
            }
        }
        return true
    }

    private suspend fun pushPendingListItems(slug: String) {
        val pending = listShowDao.selectPendingForSyncedLists()
        if (pending.isEmpty()) return

        traktIdResolver.resolveMissingTraktIds(pending.map { it.tmdbId }.distinct())

        logRejectedShows(rejectedCount = pushListItems(slug = slug, pending = pending))
    }

    private suspend fun logRejectedShows(rejectedCount: Int) {
        if (rejectedCount > 0) {
            syncObserver.log(
                SyncStateError.ListShowRejected(
                    showCount = rejectedCount,
                    cause = SyncException(
                        SyncError.Permanent.NotFound(message = "$rejectedCount shows could not be added to your list."),
                    ),
                ),
            )
        }
    }

    private suspend fun pushListItems(slug: String, pending: List<ListShowEntry>): Int {
        var rejectedCount = 0
        for (entry in pending) {
            val listTraktId = listDao.getTraktId(entry.listId) ?: continue
            val showTraktId = tvShowsDao.getTraktIdByTmdbId(entry.tmdbId) ?: continue

            if (entry.pendingAction == PendingAction.DELETE.value) {
                val response = traktListRemoteDataSource.removeShowFromList(
                    userSlug = slug,
                    listId = listTraktId,
                    showId = showTraktId,
                )
                when (response) {
                    is ApiResponse.Success -> listShowDao.deleteByListIdAndTmdbId(listId = entry.listId, tmdbId = entry.tmdbId)
                    else -> return rejectedCount
                }
            } else {
                val response = traktListRemoteDataSource.addShowToList(
                    userSlug = slug,
                    listId = listTraktId,
                    showId = showTraktId,
                )
                when (response) {
                    is ApiResponse.Success -> {
                        rejectedCount += response.body.notFound.shows.size
                        listShowDao.updatePendingAction(
                            listId = entry.listId,
                            tmdbId = entry.tmdbId,
                            pendingAction = PendingAction.NOTHING.value,
                        )
                    }
                    else -> return rejectedCount
                }
            }
        }
        return rejectedCount
    }

    override suspend fun countPendingListShows(): Long = listShowDao.countPendingActions()

    override suspend fun countPendingLists(): Long = listDao.countPendingChanges()

    override fun observePagedListShows(listId: Long): Flow<PagingData<ListShowItem>> =
        Pager(
            config = pagingConfig,
            pagingSourceFactory = { listShowDao.getPagedShows(listId) },
        ).flow

    override suspend fun getTmdbIdsMissingPoster(listId: Long): List<Long> =
        listShowDao.getTmdbIdsMissingPoster(listId)

    private companion object {
        private const val HTTP_NOT_FOUND = 404
    }
}
