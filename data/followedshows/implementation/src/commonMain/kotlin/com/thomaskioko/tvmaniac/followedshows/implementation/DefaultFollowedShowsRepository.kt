package com.thomaskioko.tvmaniac.followedshows.implementation

import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.logger.Logger
import com.thomaskioko.tvmaniac.db.DatabaseTransactionRunner
import com.thomaskioko.tvmaniac.followedshows.api.DroppedShowEntry
import com.thomaskioko.tvmaniac.followedshows.api.DroppedShowsDao
import com.thomaskioko.tvmaniac.followedshows.api.FollowedShowEntry
import com.thomaskioko.tvmaniac.followedshows.api.FollowedShowsDao
import com.thomaskioko.tvmaniac.followedshows.api.FollowedShowsRepository
import com.thomaskioko.tvmaniac.followedshows.api.PendingAction
import com.thomaskioko.tvmaniac.util.api.DateTimeProvider
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
public class DefaultFollowedShowsRepository(
    private val followedShowsDao: FollowedShowsDao,
    private val droppedShowsDao: DroppedShowsDao,
    private val transactionRunner: DatabaseTransactionRunner,
    private val dateTimeProvider: DateTimeProvider,
    private val dispatchers: AppCoroutineDispatchers,
    private val logger: Logger,
) : FollowedShowsRepository {

    override suspend fun getFollowedShows(): List<FollowedShowEntry> =
        withContext(dispatchers.io) { followedShowsDao.entries() }

    override fun observeIsFollowed(showId: Long): Flow<Boolean> =
        followedShowsDao.entriesObservable()
            .map { entries -> entries.any { it.showId == showId && it.pendingAction != PendingAction.DELETE } }
            .distinctUntilChanged()

    override suspend fun addFollowedShow(showId: Long) {
        withContext(dispatchers.io) {
            transactionRunner {
                val existingEntry = followedShowsDao.entryWithTmdbId(showId)
                if (existingEntry == null || existingEntry.pendingAction == PendingAction.DELETE) {
                    val _ = followedShowsDao.upsert(
                        FollowedShowEntry(
                            showId = showId,
                            tmdbId = existingEntry?.tmdbId,
                            followedAt = dateTimeProvider.now(),
                            pendingAction = PendingAction.UPLOAD,
                        ),
                    )
                    logger.debug(TAG, "Marked show $showId for upload")
                }
                restoreDroppedShow(showId)
            }
        }
    }

    override suspend fun removeFollowedShow(showId: Long) {
        withContext(dispatchers.io) {
            transactionRunner {
                followedShowsDao.entryWithTmdbId(showId)?.also { entry ->
                    if (entry.pendingAction == PendingAction.UPLOAD) {
                        followedShowsDao.deleteById(entry.id)
                        logger.debug(TAG, "Deleted local-only show $showId")
                    } else {
                        val _ = followedShowsDao.upsert(entry.copy(pendingAction = PendingAction.DELETE))
                        logger.debug(TAG, "Marked show $showId for deletion")
                    }
                    dropShow(showId)
                }
            }
        }
    }

    private fun dropShow(showId: Long) {
        if (!droppedShowsDao.hasWatchedEpisodes(showId)) return

        val droppedEntry = droppedShowsDao.getEntryWithTmdbId(showId)
        if (droppedEntry == null || droppedEntry.pendingAction == PendingAction.DELETE) {
            val _ = droppedShowsDao.upsert(
                DroppedShowEntry(
                    showId = showId,
                    droppedAt = dateTimeProvider.now(),
                    pendingAction = PendingAction.UPLOAD,
                ),
            )
            logger.debug(TAG, "Marked show $showId as dropped")
        }
    }

    private fun restoreDroppedShow(showId: Long) {
        val droppedEntry = droppedShowsDao.getEntryWithTmdbId(showId) ?: return
        when (droppedEntry.pendingAction) {
            PendingAction.UPLOAD -> droppedShowsDao.deleteById(droppedEntry.id)
            PendingAction.NOTHING -> droppedShowsDao.updatePendingAction(droppedEntry.id, PendingAction.DELETE)
            PendingAction.DELETE -> Unit
        }
    }

    private companion object {
        private const val TAG = "FollowedShowsRepository"
    }
}
