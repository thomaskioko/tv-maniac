package com.thomaskioko.tvmaniac.followedshows.implementation

import com.thomaskioko.tvmaniac.db.DroppedShowsQueries
import com.thomaskioko.tvmaniac.db.ShowIdResolver
import com.thomaskioko.tvmaniac.db.TvManiacDatabase
import com.thomaskioko.tvmaniac.followedshows.api.DroppedShowEntry
import com.thomaskioko.tvmaniac.followedshows.api.DroppedShowsDao
import com.thomaskioko.tvmaniac.followedshows.api.PendingAction
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import kotlin.time.Instant

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
public class DefaultDroppedShowsDao(
    private val database: TvManiacDatabase,
    private val showIdResolver: ShowIdResolver,
) : DroppedShowsDao {

    private val queries: DroppedShowsQueries
        get() = database.droppedShowsQueries

    override fun getEntryWithTmdbId(tmdbId: Long): DroppedShowEntry? {
        val showId = showIdResolver.showIdForTmdbId(tmdbId) ?: return null
        return queries.entryWithShowId(showId)
            .executeAsOneOrNull()
            ?.let {
                DroppedShowEntry(
                    id = it.dropped_id,
                    showId = it.tmdb_id.id,
                    droppedAt = Instant.fromEpochMilliseconds(it.dropped_at),
                    pendingAction = PendingAction.fromValue(it.pending_action),
                )
            }
    }

    override fun hasWatchedEpisodes(tmdbId: Long): Boolean {
        val showId = showIdResolver.showIdForTmdbId(tmdbId) ?: return false
        return queries.hasWatchedEpisodes(showId).executeAsOne()
    }

    override fun upsert(entry: DroppedShowEntry): Long {
        val showId = showIdResolver.showIdForTmdbId(entry.showId) ?: return 0
        queries.upsert(
            showId = showId,
            droppedAt = entry.droppedAt.toEpochMilliseconds(),
            pendingAction = entry.pendingAction.value,
        )
        return queries.entryWithShowId(showId).executeAsOneOrNull()?.dropped_id ?: 0
    }

    override fun updatePendingAction(id: Long, action: PendingAction) {
        val _ = queries.updatePendingAction(pendingAction = action.value, id = id)
    }

    override fun deleteById(id: Long) {
        val _ = queries.deleteById(id)
    }

    override fun entriesWithUploadPendingAction(): List<DroppedShowEntry> =
        entriesWithPendingAction(PendingAction.UPLOAD)

    override fun entriesWithDeletePendingAction(): List<DroppedShowEntry> =
        entriesWithPendingAction(PendingAction.DELETE)

    override fun countPendingActions(): Long = queries.countEntriesWithPendingAction().executeAsOne()

    override fun changePendingAction(id: Long, from: PendingAction, to: PendingAction) {
        val _ = queries.changePendingAction(toPendingAction = to.value, id = id, fromPendingAction = from.value)
    }

    override fun deleteByIdWithPendingAction(id: Long, action: PendingAction) {
        val _ = queries.deleteByIdWithPendingAction(id = id, pendingAction = action.value)
    }

    override fun replaceEntriesWithNoPendingAction(entries: List<DroppedShowEntry>) {
        queries.transaction {
            queries.deleteEntriesWithNoPendingAction()
            entries.forEach { entry ->
                val showId = showIdResolver.showIdForTmdbId(entry.showId) ?: return@forEach
                queries.insertIfAbsent(showId = showId, droppedAt = entry.droppedAt.toEpochMilliseconds())
            }
        }
    }

    override fun deleteAll() {
        queries.deleteAll()
    }

    private fun entriesWithPendingAction(action: PendingAction): List<DroppedShowEntry> =
        queries.entriesWithPendingAction(action.value)
            .executeAsList()
            .map {
                DroppedShowEntry(
                    id = it.dropped_id,
                    showId = it.tmdb_id.id,
                    traktId = it.trakt_id,
                    simklId = it.simkl_id,
                    droppedAt = Instant.fromEpochMilliseconds(it.dropped_at),
                    pendingAction = PendingAction.fromValue(it.pending_action),
                )
            }
}
