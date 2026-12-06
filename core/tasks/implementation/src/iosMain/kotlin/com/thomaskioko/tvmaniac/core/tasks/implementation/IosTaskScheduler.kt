package com.thomaskioko.tvmaniac.core.tasks.implementation

import com.thomaskioko.tvmaniac.core.base.IoCoroutineScope
import com.thomaskioko.tvmaniac.core.connectivity.api.InternetConnectionChecker
import com.thomaskioko.tvmaniac.core.logger.CrashReportKeys
import com.thomaskioko.tvmaniac.core.logger.Logger
import com.thomaskioko.tvmaniac.core.tasks.api.BackgroundTaskScheduler
import com.thomaskioko.tvmaniac.core.tasks.api.BackgroundWorker
import com.thomaskioko.tvmaniac.core.tasks.api.PeriodicTaskRequest
import com.thomaskioko.tvmaniac.core.tasks.api.WorkerFactory
import com.thomaskioko.tvmaniac.core.tasks.api.WorkerResult
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import kotlinx.atomicfu.atomic
import kotlinx.atomicfu.locks.reentrantLock
import kotlinx.atomicfu.locks.withLock
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import platform.BackgroundTasks.BGAppRefreshTaskRequest
import platform.BackgroundTasks.BGProcessingTaskRequest
import platform.BackgroundTasks.BGTask
import platform.BackgroundTasks.BGTaskRequest
import platform.BackgroundTasks.BGTaskScheduler
import platform.Foundation.NSDate
import platform.Foundation.NSError
import platform.Foundation.dateWithTimeIntervalSinceNow

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
public class IosTaskScheduler(
    private val workerFactory: WorkerFactory,
    @IoCoroutineScope private val appCoroutineScope: CoroutineScope,
    private val internetConnectionChecker: InternetConnectionChecker,
    private val logger: Logger,
) : BackgroundTaskScheduler {

    private val scheduler = BGTaskScheduler.sharedScheduler
    private val lock = reentrantLock()
    private val activeRequests = mutableMapOf<String, PeriodicTaskRequest>()
    private val registeredTaskIds = mutableSetOf<String>()
    private val attemptCounts = mutableMapOf<String, Int>()

    init {
        val names = workerFactory.workerNames
        names.forEach { taskId -> ensureRegistered(taskId) }
        logger.debug(TAG, "Eagerly registered ${names.size} background task handlers: $names")
        logPendingRequests(reason = "init")
    }

    override fun schedulePeriodic(request: PeriodicTaskRequest) {
        ensureRegistered(request.id)
        trackRequest(request)
        submitRequest(request)
    }

    internal fun trackRequest(request: PeriodicTaskRequest) {
        lock.withLock { activeRequests[request.id] = request }
    }

    private fun activeRequest(taskId: String): PeriodicTaskRequest? = lock.withLock { activeRequests[taskId] }

    override fun scheduleAndExecute(request: PeriodicTaskRequest) {
        schedulePeriodic(request)
        executeImmediately(request.id)
    }

    override fun cancel(id: String) {
        lock.withLock { activeRequests.remove(id) }
        scheduler.cancelTaskRequestWithIdentifier(id)
        logger.debug(TAG, "Cancelled task [$id]")
    }

    override fun cancelAll() {
        lock.withLock { activeRequests.clear() }
        scheduler.cancelAllTaskRequests()
        logger.debug(TAG, "Cancelled all tasks")
    }

    /**
     * Resubmits any active requests that the system no longer has pending.
     *
     * The earlier implementation resubmitted every active request on every
     * backgrounding event, which reset `earliestBeginDate` to `now + 5 minutes`
     * each time and allowed rapid foreground/background cycles to push the
     * begin date forward indefinitely.
     */
    override fun rescheduleBackgroundTask() {
        scheduler.getPendingTaskRequestsWithCompletionHandler { array ->
            val pendingIds = (array ?: emptyList<Any?>())
                .filterIsInstance<BGTaskRequest>()
                .map { it.identifier }
                .toSet()
            val snapshot = lock.withLock { activeRequests.values.toList() }
            var resubmitted = 0
            snapshot.forEach { request ->
                if (request.id in pendingIds) {
                    logger.debug(TAG, "Already pending, skipping resubmit [${request.id}]")
                } else {
                    submitRequest(request)
                    resubmitted++
                }
            }
            logger.debug(
                TAG,
                "Reschedule complete. pending=${pendingIds.size}, resubmitted=$resubmitted, active=${snapshot.size}",
            )
        }
    }

    private fun ensureRegistered(taskId: String) {
        val needsRegister = lock.withLock {
            if (taskId in registeredTaskIds) {
                false
            } else {
                registeredTaskIds.add(taskId)
                true
            }
        }
        if (!needsRegister) return
        scheduler.registerForTaskWithIdentifier(
            identifier = taskId,
            usingQueue = null,
            launchHandler = ::handleTask,
        )
        logger.debug(TAG, "Registered background task [$taskId]")
    }

    // A submission with the full interval at each app open and close would move the begin date forward and the task would never run.
    @OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
    private fun submitRequest(request: PeriodicTaskRequest, delaySeconds: Double = INITIAL_DELAY_SECONDS) {
        val earliestBeginDate = NSDate.dateWithTimeIntervalSinceNow(delaySeconds)

        val bgRequest = if (request.longRunning) {
            BGProcessingTaskRequest(identifier = request.id).apply {
                this.earliestBeginDate = earliestBeginDate
                requiresNetworkConnectivity = request.constraints.requiresNetwork
                requiresExternalPower = false
            }
        } else {
            BGAppRefreshTaskRequest(identifier = request.id).apply {
                this.earliestBeginDate = earliestBeginDate
            }
        }

        val type = if (request.longRunning) "processing" else "refresh"
        memScoped {
            val errorPtr = alloc<ObjCObjectVar<NSError?>>()
            val ok = scheduler.submitTaskRequest(taskRequest = bgRequest, error = errorPtr.ptr)
            if (ok) {
                logger.debug(TAG, "Scheduled $type task [${request.id}] for $earliestBeginDate")
            } else {
                val error = errorPtr.value
                logger.error(
                    TAG,
                    "Submit failed [${request.id}] type=$type code=${error?.code} " +
                        "domain=${error?.domain} desc=${error?.localizedDescription}",
                )
            }
        }
    }

    private fun executeImmediately(taskId: String) {
        val worker = workerFactory.createWorker(taskId) ?: run {
            logger.error(TAG, "No worker found for [$taskId]")
            return
        }

        logger.debug(TAG, "Starting immediate execution of [$taskId]")
        appCoroutineScope.launch {
            if (runWorker(taskId, worker)) {
                logger.debug(TAG, "Immediate execution of [$taskId] completed")
            }
        }
    }

    private fun handleTask(bgTask: BGTask?) {
        val taskId = bgTask?.identifier ?: return
        logger.debug(TAG, "handleTask fired [$taskId]")

        val worker = workerFactory.createWorker(taskId) ?: run {
            logger.error(TAG, "Received unknown task [$taskId]")
            bgTask.setTaskCompletedWithSuccess(false)
            return
        }

        executeWithinWindow(bgTask, worker)
    }

    private fun executeWithinWindow(bgTask: BGTask, worker: BackgroundWorker) {
        val taskId = bgTask.identifier
        logger.debug(TAG, "Starting task [$taskId]")

        val taskCompleted = atomic(false)

        fun completeTask(success: Boolean) {
            if (taskCompleted.compareAndSet(expect = false, update = true)) {
                bgTask.setTaskCompletedWithSuccess(success)
            }
        }

        bgTask.expirationHandler = {
            logger.debug(TAG, "Task [$taskId] expired, cancelling")
            if (!taskCompleted.value) {
                activeRequest(taskId)?.let { submitRequest(it, delaySeconds = INITIAL_DELAY_SECONDS) }
                completeTask(false)
            }
        }

        appCoroutineScope.launch {
            runTask(
                taskId = taskId,
                worker = worker,
                submit = { request, delaySeconds ->
                    if (!taskCompleted.value) submitRequest(request, delaySeconds)
                },
                complete = ::completeTask,
            )
        }
    }

    internal suspend fun runTask(
        taskId: String,
        worker: BackgroundWorker,
        submit: (PeriodicTaskRequest, Double) -> Unit,
        complete: (Boolean) -> Unit,
    ) {
        var outcome = WorkerRunOutcome.RetryLater
        try {
            val request = awaitRequest(taskId)
            if (request == null) {
                logger.debug(TAG, "Task [$taskId] is not active, not running it")
                outcome = WorkerRunOutcome.Failed
                return
            }
            submit(request, request.intervalMs / 1000.0)
            outcome = runWorkerForOutcome(taskId, worker, request)
        } finally {
            resubmitDelaySeconds(outcome)?.let { delaySeconds ->
                activeRequest(taskId)?.let { stillActive -> submit(stillActive, delaySeconds) }
            }
            complete(outcome == WorkerRunOutcome.Completed)
            logger.debug(TAG, "Task [$taskId] completed with result: $outcome")
        }
    }

    private suspend fun awaitRequest(taskId: String): PeriodicTaskRequest? {
        repeat(REQUEST_WAIT_POLLS) {
            activeRequest(taskId)?.let { return it }
            delay(REQUEST_POLL_MS)
        }
        return activeRequest(taskId)
    }

    internal suspend fun runWorker(
        taskId: String,
        worker: BackgroundWorker,
        request: PeriodicTaskRequest? = activeRequest(taskId),
    ): Boolean = runWorkerForOutcome(taskId, worker, request) == WorkerRunOutcome.Completed

    internal fun resubmitDelaySeconds(outcome: WorkerRunOutcome): Double? =
        if (outcome == WorkerRunOutcome.RetryLater) INITIAL_DELAY_SECONDS else null

    internal suspend fun runWorkerForOutcome(
        taskId: String,
        worker: BackgroundWorker,
        request: PeriodicTaskRequest? = activeRequest(taskId),
    ): WorkerRunOutcome {
        if (request?.constraints?.requiresNetwork == true && !internetConnectionChecker.isConnected()) {
            logger.debug(TAG, "Task [$taskId] needs a network and there is none, waiting")
            return WorkerRunOutcome.RetryLater
        }

        val attempt = lock.withLock {
            val next = (attemptCounts[taskId] ?: 0) + 1
            attemptCounts[taskId] = next
            next
        }

        return try {
            when (val result = worker.doWork()) {
                is WorkerResult.Success -> {
                    lock.withLock { attemptCounts.remove(taskId) }
                    logger.debug(TAG, "Task [$taskId] completed successfully")
                    WorkerRunOutcome.Completed
                }
                is WorkerResult.Retry -> {
                    val keys = reportKeys(taskId, attempt, "retry")
                    result.cause?.let { logger.warning(TAG, "Task [$taskId] requested retry", it, keys) }
                        ?: logger.warning(TAG, "Task [$taskId] requested retry")
                    WorkerRunOutcome.RetryLater
                }
                is WorkerResult.Failure -> {
                    lock.withLock { attemptCounts.remove(taskId) }
                    val keys = reportKeys(taskId, attempt, "failure")
                    result.cause?.let { logger.error(TAG, "Task [$taskId] failed", it, keys) }
                        ?: logger.error(TAG, "Task [$taskId] failed")
                    WorkerRunOutcome.Failed
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            logger.error(TAG, "Task [$taskId] threw", e, reportKeys(taskId, attempt, "threw"))
            WorkerRunOutcome.Failed
        }
    }

    private fun reportKeys(taskId: String, attempt: Int, result: String): Map<String, String> = mapOf(
        CrashReportKeys.WORKER to taskId,
        CrashReportKeys.ATTEMPT to attempt.toString(),
        CrashReportKeys.RESULT to result,
    )

    private fun logPendingRequests(reason: String) {
        scheduler.getPendingTaskRequestsWithCompletionHandler { array ->
            val requests = (array ?: emptyList<Any?>()).filterIsInstance<BGTaskRequest>()
            if (requests.isEmpty()) {
                logger.debug(TAG, "Pending dump [$reason]: empty")
            } else {
                requests.forEach { req ->
                    logger.debug(
                        TAG,
                        "Pending dump [$reason]: id=${req.identifier} earliest=${req.earliestBeginDate}",
                    )
                }
            }
        }
    }

    private companion object {
        private const val TAG = "IosTaskScheduler"
        private const val INITIAL_DELAY_SECONDS = 300.0
        private const val REQUEST_WAIT_POLLS = 40
        private const val REQUEST_POLL_MS = 250L
    }
}

internal enum class WorkerRunOutcome { Completed, RetryLater, Failed }
