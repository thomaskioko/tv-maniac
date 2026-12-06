package com.thomaskioko.tvmaniac.domain.episode

import com.thomaskioko.tvmaniac.core.base.interactor.executeSync
import com.thomaskioko.tvmaniac.core.logger.Logger
import com.thomaskioko.tvmaniac.core.networkutil.api.model.toSyncError
import com.thomaskioko.tvmaniac.core.tasks.api.BackgroundWorker
import com.thomaskioko.tvmaniac.core.tasks.api.PeriodicTaskRequest
import com.thomaskioko.tvmaniac.core.tasks.api.TaskConstraints
import com.thomaskioko.tvmaniac.core.tasks.api.WorkerResult
import com.thomaskioko.tvmaniac.syncstate.api.SyncError
import com.thomaskioko.tvmaniac.syncstate.api.SyncObserver
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CancellationException
import com.thomaskioko.tvmaniac.core.networkutil.api.model.SyncError as NetworkSyncError

@SingleIn(AppScope::class)
@ContributesIntoSet(AppScope::class)
public class PendingUploadsWorker(
    private val syncPendingUploadsInteractor: Lazy<SyncPendingUploadsInteractor>,
    private val syncObserver: SyncObserver,
    private val logger: Logger,
) : BackgroundWorker {

    override val workerName: String = WORKER_NAME

    override suspend fun doWork(): WorkerResult {
        logger.debug(TAG, "Pending uploads worker starting")

        return try {
            syncPendingUploadsInteractor.value.executeSync()
            logger.debug(TAG, "Pending uploads sync completed successfully")
            WorkerResult.Success
        } catch (cancellation: CancellationException) {
            logger.debug(TAG, "Pending uploads sync cancelled: ${cancellation.message}")
            WorkerResult.Retry("Cancelled, will retry", cancellation)
        } catch (exception: Exception) {
            syncObserver.emit(SyncError.BackgroundSyncFailed(WORKER_NAME, exception))
            if (exception.toSyncError() is NetworkSyncError.Retryable) {
                WorkerResult.Retry(exception.message ?: "Pending uploads sync failed", exception)
            } else {
                WorkerResult.Failure(exception.message ?: "Pending uploads sync failed", exception)
            }
        }
    }

    public companion object {
        public const val WORKER_NAME: String = "com.thomaskioko.tvmaniac.pendinguploads"
        private const val TAG = "PendingUploadsWorker"
        private const val SIX_HOURS_MS = 6L * 60 * 60 * 1000

        public val REQUEST: PeriodicTaskRequest = PeriodicTaskRequest(
            id = WORKER_NAME,
            intervalMs = SIX_HOURS_MS,
            constraints = TaskConstraints(requiresNetwork = true),
        )
    }
}
