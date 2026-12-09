package com.thomaskioko.tvmaniac.core.tasks.implementation

import com.thomaskioko.tvmaniac.core.connectivity.testing.FakeInternetConnectionChecker
import com.thomaskioko.tvmaniac.core.logger.CrashReportKeys
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeLogger
import com.thomaskioko.tvmaniac.core.tasks.api.BackgroundWorker
import com.thomaskioko.tvmaniac.core.tasks.api.PeriodicTaskRequest
import com.thomaskioko.tvmaniac.core.tasks.api.TaskConstraints
import com.thomaskioko.tvmaniac.core.tasks.api.WorkerFactory
import com.thomaskioko.tvmaniac.core.tasks.api.WorkerResult
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlinx.atomicfu.locks.reentrantLock
import kotlinx.atomicfu.locks.withLock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import platform.Foundation.NSThread
import kotlin.test.Test

class IosTaskSchedulerTest {

    private val logger = FakeLogger()
    private val connectionChecker = FakeInternetConnectionChecker()
    private val scheduler = IosTaskScheduler(
        workerFactory = EmptyWorkerFactory,
        appCoroutineScope = TestScope(),
        internetConnectionChecker = connectionChecker,
        logger = logger,
    )

    @Test
    fun `should record an error with worker and attempt keys given the worker fails with a cause`() = runTest {
        val cause = IllegalStateException("gone")

        val success = scheduler.runWorker("task-failure", RecordingWorker(WorkerResult.Failure("gone", cause)))

        success shouldBe false
        logger.recordedErrors.size shouldBe 1
        logger.recordedErrors[0].throwable shouldBe cause
        logger.recordedErrors[0].keys shouldBe mapOf(
            CrashReportKeys.WORKER to "task-failure",
            CrashReportKeys.ATTEMPT to "1",
            CrashReportKeys.RESULT to "failure",
        )
    }

    @Test
    fun `should record an error with worker and attempt keys given the worker throws`() = runTest {
        val cause = IllegalStateException("boom")

        val success = scheduler.runWorker("task-threw", ThrowingWorker(cause))

        success shouldBe false
        logger.recordedErrors.size shouldBe 1
        logger.recordedErrors[0].throwable shouldBe cause
        logger.recordedErrors[0].keys shouldBe mapOf(
            CrashReportKeys.WORKER to "task-threw",
            CrashReportKeys.ATTEMPT to "1",
            CrashReportKeys.RESULT to "threw",
        )
    }

    @Test
    fun `should leave the error message out of the logged text given the worker throws`() = runTest {
        scheduler.runWorker("task-threw", ThrowingWorker(IllegalStateException("boom")))

        logger.recordedErrors[0].message shouldBe "Task [task-threw] threw"
    }

    @Test
    fun `should write a breadcrumb only given the worker requests a retry`() = runTest {
        val cause = IllegalStateException("later")

        val success = scheduler.runWorker("task-retry", RecordingWorker(WorkerResult.Retry("later", cause)))

        success shouldBe false
        logger.recordedErrors.size shouldBe 0
        logger.recordedWarnings.size shouldBe 1
        logger.recordedWarnings[0].throwable shouldBe cause
        logger.recordedWarnings[0].keys shouldBe mapOf(
            CrashReportKeys.WORKER to "task-retry",
            CrashReportKeys.ATTEMPT to "1",
            CrashReportKeys.RESULT to "retry",
        )
    }

    @Test
    fun `should let a cancellation through and record nothing given the worker is cancelled`() = runTest {
        val outcome = runCatching { scheduler.runWorker("task-cancelled", ThrowingWorker(CancellationException("stopped"))) }

        outcome.exceptionOrNull().let { it is CancellationException } shouldBe true
        logger.recordedErrors.size shouldBe 0
        logger.recordedWarnings.size shouldBe 0
    }

    @Test
    fun `should increment the attempt on each run and clear it on success`() = runTest {
        val cause = IllegalStateException("later")

        scheduler.runWorker("task-attempts", RecordingWorker(WorkerResult.Retry("later", cause)))
        scheduler.runWorker("task-attempts", RecordingWorker(WorkerResult.Retry("later", cause)))
        logger.recordedWarnings[1].keys[CrashReportKeys.ATTEMPT] shouldBe "2"

        scheduler.runWorker("task-attempts", RecordingWorker(WorkerResult.Success))
        scheduler.runWorker("task-attempts", RecordingWorker(WorkerResult.Retry("later", cause)))
        logger.recordedWarnings[2].keys[CrashReportKeys.ATTEMPT] shouldBe "1"
    }

    @Test
    fun `should clear the attempt after a failure`() = runTest {
        val cause = IllegalStateException("later")

        scheduler.runWorker("task-failure", RecordingWorker(WorkerResult.Retry("later", cause)))
        scheduler.runWorker("task-failure", RecordingWorker(WorkerResult.Failure("gone", cause)))
        logger.recordedErrors.last().keys[CrashReportKeys.ATTEMPT] shouldBe "2"

        scheduler.runWorker("task-failure", RecordingWorker(WorkerResult.Retry("later", cause)))
        logger.recordedWarnings.last().keys[CrashReportKeys.ATTEMPT] shouldBe "1"
    }

    @Test
    fun `should not run the worker and report no error given the task needs a network and there is none`() = runTest {
        connectionChecker.setConnected(false)
        val worker = ThrowingWorker(IllegalStateException("uploads failed offline"))

        val outcome = scheduler.runWorkerForOutcome("task-network", worker, NETWORK_REQUEST)

        outcome shouldBe WorkerRunOutcome.RetryLater
        logger.recordedErrors.size shouldBe 0
        logger.recordedWarnings.size shouldBe 0
        logger.breadcrumbs.size shouldBe 0
    }

    @Test
    fun `should leave the changes pending given the task needs a network and there is none`() = runTest {
        connectionChecker.setConnected(false)
        val worker = UploadingWorker()

        scheduler.runWorker("task-network", worker, NETWORK_REQUEST)

        worker.pendingChanges shouldBe 3
    }

    @Test
    fun `should run the worker given the task needs a network and there is one`() = runTest {
        val worker = UploadingWorker()

        val outcome = scheduler.runWorkerForOutcome("task-network", worker, NETWORK_REQUEST)

        outcome shouldBe WorkerRunOutcome.Completed
        worker.pendingChanges shouldBe 0
    }

    @Test
    fun `should run the worker given the task needs no network and there is none`() = runTest {
        connectionChecker.setConnected(false)
        val worker = UploadingWorker()

        val outcome = scheduler.runWorkerForOutcome("task-local", worker, LOCAL_REQUEST)

        outcome shouldBe WorkerRunOutcome.Completed
        worker.pendingChanges shouldBe 0
    }

    @Test
    fun `should not count the run as an attempt given the task waits for a network`() = runTest {
        val cause = IllegalStateException("later")
        connectionChecker.setConnected(false)
        scheduler.runWorkerForOutcome("task-attempts", RecordingWorker(WorkerResult.Retry("later", cause)), NETWORK_REQUEST)
        connectionChecker.setConnected(true)

        scheduler.runWorkerForOutcome("task-attempts", RecordingWorker(WorkerResult.Retry("later", cause)), NETWORK_REQUEST)

        logger.recordedWarnings.single().keys[CrashReportKeys.ATTEMPT] shouldBe "1"
    }

    @Test
    fun `should retry later given the worker requests a retry`() = runTest {
        val outcome = scheduler.runWorkerForOutcome("task-retry", RecordingWorker(WorkerResult.Retry("later")), LOCAL_REQUEST)

        outcome shouldBe WorkerRunOutcome.RetryLater
    }

    @Test
    fun `should not retry later given the worker fails or throws or succeeds`() = runTest {
        scheduler.runWorkerForOutcome("task-failure", RecordingWorker(WorkerResult.Failure("gone")), LOCAL_REQUEST) shouldBe
            WorkerRunOutcome.Failed
        scheduler.runWorkerForOutcome("task-threw", ThrowingWorker(IllegalStateException("boom")), LOCAL_REQUEST) shouldBe
            WorkerRunOutcome.Failed
        scheduler.runWorkerForOutcome("task-success", RecordingWorker(WorkerResult.Success), LOCAL_REQUEST) shouldBe
            WorkerRunOutcome.Completed
    }

    @Test
    fun `should submit the task again after 300 seconds given the run ends in a retry`() {
        scheduler.resubmitDelaySeconds(WorkerRunOutcome.RetryLater) shouldBe 300.0
    }

    @Test
    fun `should keep the full interval given the run does not end in a retry`() {
        scheduler.resubmitDelaySeconds(WorkerRunOutcome.Completed).shouldBeNull()
        scheduler.resubmitDelaySeconds(WorkerRunOutcome.Failed).shouldBeNull()
    }

    @Test
    fun `should submit the task again after 300 seconds before it completes given the worker requests a retry`() = runTest {
        scheduler.trackRequest(NETWORK_REQUEST)

        val events = runTask(RecordingWorker(WorkerResult.Retry("later")))

        events shouldBe listOf("submit task-network $SIX_HOURS_SECONDS", "submit task-network 300.0", "complete false")
    }

    @Test
    fun `should not run the worker and submit the task again after 300 seconds before it completes given there is no network`() = runTest {
        connectionChecker.setConnected(false)
        scheduler.trackRequest(NETWORK_REQUEST)

        val events = runTask(ThrowingWorker(IllegalStateException("uploads failed offline")))

        events shouldBe listOf("submit task-network $SIX_HOURS_SECONDS", "submit task-network 300.0", "complete false")
        logger.recordedErrors.size shouldBe 0
    }

    @Test
    fun `should submit the task only once with the full interval given the worker succeeds`() = runTest {
        scheduler.trackRequest(NETWORK_REQUEST)

        val events = runTask(RecordingWorker(WorkerResult.Success))

        events shouldBe listOf("submit task-network $SIX_HOURS_SECONDS", "complete true")
    }

    @Test
    fun `should submit the task only once with the full interval given the worker fails`() = runTest {
        scheduler.trackRequest(NETWORK_REQUEST)

        val events = runTask(RecordingWorker(WorkerResult.Failure("gone")))

        events shouldBe listOf("submit task-network $SIX_HOURS_SECONDS", "complete false")
    }

    @Test
    fun `should submit the task only once with the full interval given the worker throws`() = runTest {
        scheduler.trackRequest(NETWORK_REQUEST)

        val events = runTask(ThrowingWorker(IllegalStateException("boom")))

        events shouldBe listOf("submit task-network $SIX_HOURS_SECONDS", "complete false")
    }

    @Test
    fun `should not submit the task again given the task is cancelled while the worker runs`() = runTest {
        scheduler.trackRequest(NETWORK_REQUEST)

        val events = runTask(CancellingWorker(scheduler, "task-network"))

        events shouldBe listOf("submit task-network $SIX_HOURS_SECONDS", "complete false")
    }

    @Test
    fun `should submit the task again after 300 seconds before it completes given the coroutine is cancelled`() = runTest {
        scheduler.trackRequest(NETWORK_REQUEST)
        val recorder = TaskEventRecorder()
        val window = scheduler.windowFor("task-network", recorder::submit, recorder::complete)

        val run = launch {
            scheduler.runTask("task-network", HangingWorker(), window)
        }
        runCurrent()
        run.cancelAndJoin()

        recorder.events shouldBe listOf("submit task-network $SIX_HOURS_SECONDS", "submit task-network 300.0", "complete false")
    }

    @Test
    fun `should run the worker and submit nothing given the task stays unknown and there is a network`() = runTest {
        connectionChecker.setConnected(true)
        val worker = UploadingWorker()

        val events = runTask(worker)

        events shouldBe listOf("complete true")
        worker.pendingChanges shouldBe 0
    }

    @Test
    fun `should not run the worker given the task stays unknown and there is no network`() = runTest {
        connectionChecker.setConnected(false)
        val worker = UploadingWorker()

        val events = runTask(worker)

        events shouldBe listOf("complete false")
        worker.pendingChanges shouldBe 3
    }

    @Test
    fun `should report no error given the task stays unknown and there is no network`() = runTest {
        connectionChecker.setConnected(false)

        runTask(ThrowingWorker(IllegalStateException("uploads failed offline")))

        logger.recordedErrors.size shouldBe 0
        logger.recordedWarnings.size shouldBe 0
    }

    @Test
    fun `should not submit the task given the task stays unknown and the worker requests a retry`() = runTest {
        val events = runTask(RecordingWorker(WorkerResult.Retry("later")))

        events shouldBe listOf("complete false")
    }

    @Test
    fun `should submit the task again after 300 seconds given the task becomes known while the worker runs and requests a retry`() = runTest {
        val events = runTask(TrackingWorker(scheduler, NETWORK_REQUEST, WorkerResult.Retry("later")))

        events shouldBe listOf("submit task-network 300.0", "complete false")
    }

    @Test
    fun `should run the worker given the task becomes known while the scheduler waits for it`() = runTest {
        val recorder = TaskEventRecorder()
        val window = scheduler.windowFor("task-network", recorder::submit, recorder::complete)

        val run = launch {
            scheduler.runTask("task-network", RecordingWorker(WorkerResult.Success), window)
        }
        delay(2_000)
        scheduler.trackRequest(NETWORK_REQUEST)
        run.join()

        recorder.events shouldBe listOf("submit task-network $SIX_HOURS_SECONDS", "complete true")
    }

    @Test
    fun `should run a worker with no network constraint given there is no network`() = runTest {
        connectionChecker.setConnected(false)
        scheduler.trackRequest(LOCAL_REQUEST)

        val events = runTask(RecordingWorker(WorkerResult.Success), taskId = "task-local")

        events shouldBe listOf("submit task-local $SIX_HOURS_SECONDS", "complete true")
    }

    @Test
    fun `should submit the task again after 300 seconds and complete it given iOS ends the task while the worker runs`() = runTest {
        scheduler.trackRequest(NETWORK_REQUEST)
        val recorder = TaskEventRecorder()
        val worker = HangingWorker()
        val window = scheduler.windowFor("task-network", recorder::submit, recorder::complete)
        window.launchIn(this) { scheduler.runTask("task-network", worker, window) }
        runCurrent()

        window.expire()
        runCurrent()

        recorder.events shouldBe listOf("submit task-network $SIX_HOURS_SECONDS", "submit task-network 300.0", "complete false")
        worker.isCancelled shouldBe true
    }

    @Test
    fun `should submit nothing and complete the task given iOS ends the task while the worker runs and the task is unknown`() = runTest {
        val recorder = TaskEventRecorder()
        val worker = HangingWorker()
        val window = scheduler.windowFor("task-network", recorder::submit, recorder::complete)
        window.launchIn(this) { scheduler.runTask("task-network", worker, window) }
        advanceTimeBy(REQUEST_WAIT_MS + 1)
        runCurrent()

        window.expire()
        runCurrent()

        recorder.events shouldBe listOf("complete false")
        worker.isCancelled shouldBe true
    }

    @Test
    fun `should not run the worker given iOS ends the task while the scheduler waits for the request`() = runTest {
        val recorder = TaskEventRecorder()
        val worker = UploadingWorker()
        val window = scheduler.windowFor("task-network", recorder::submit, recorder::complete)
        window.launchIn(this) { scheduler.runTask("task-network", worker, window) }
        runCurrent()

        window.expire()
        scheduler.trackRequest(NETWORK_REQUEST)
        advanceUntilIdle()

        recorder.events shouldBe listOf("complete false")
        worker.pendingChanges shouldBe 3
    }

    @Test
    fun `should not run the worker given iOS ended the task before the worker started`() = runTest {
        scheduler.trackRequest(NETWORK_REQUEST)
        val recorder = TaskEventRecorder()
        val worker = UploadingWorker()
        val window = scheduler.windowFor("task-network", recorder::submit, recorder::complete)

        window.expire()
        window.launchIn(this) { scheduler.runTask("task-network", worker, window) }
        advanceUntilIdle()

        recorder.events shouldBe listOf("submit task-network 300.0", "complete false")
        worker.pendingChanges shouldBe 3
    }

    @Test
    fun `should not submit the task or complete it again given the worker ends after iOS ended the task`() = runTest {
        scheduler.trackRequest(NETWORK_REQUEST)
        val recorder = TaskEventRecorder()
        val release = CompletableDeferred<Unit>()
        val window = scheduler.windowFor("task-network", recorder::submit, recorder::complete)
        window.launchIn(this) { scheduler.runTask("task-network", LateWorker(release, WorkerResult.Retry("later")), window) }
        runCurrent()

        window.expire()
        release.complete(Unit)
        advanceUntilIdle()

        recorder.events shouldBe listOf("submit task-network $SIX_HOURS_SECONDS", "submit task-network 300.0", "complete false")
    }

    @Test
    fun `should not submit the task with the full interval given iOS ended the task`() = runTest {
        scheduler.trackRequest(NETWORK_REQUEST)
        val recorder = TaskEventRecorder()
        val window = scheduler.windowFor("task-network", recorder::submit, recorder::complete)

        window.expire()
        window.submitFullInterval(SIX_HOURS_SECONDS)

        recorder.events shouldBe listOf("submit task-network 300.0", "complete false")
    }

    @Test
    fun `should not submit the task given the task is cancelled before iOS ends it`() = runTest {
        scheduler.trackRequest(NETWORK_REQUEST)
        val recorder = TaskEventRecorder()
        val window = scheduler.windowFor("task-network", recorder::submit, recorder::complete)
        window.launchIn(this) { scheduler.runTask("task-network", HangingWorker(), window) }
        runCurrent()

        scheduler.cancel("task-network")
        window.expire()
        runCurrent()

        recorder.events shouldBe listOf("submit task-network $SIX_HOURS_SECONDS", "complete false")
    }

    @Test
    fun `should not submit the task or complete it again given iOS ends the task after the worker succeeded`() = runTest {
        scheduler.trackRequest(NETWORK_REQUEST)
        val recorder = TaskEventRecorder()
        val window = scheduler.windowFor("task-network", recorder::submit, recorder::complete)
        scheduler.runTask("task-network", RecordingWorker(WorkerResult.Success), window)

        window.expire()

        recorder.events shouldBe listOf("submit task-network $SIX_HOURS_SECONDS", "complete true")
    }

    @Test
    fun `should finish the submission before the cancel given the task is cancelled while it is submitted`() = runTest {
        cancelWhileSubmitting { scheduler.cancel("task-network") } shouldBe
            listOf("submit started", "submit ended", "cancelled")
    }

    @Test
    fun `should finish the submission before the cancel of all tasks given the tasks are cancelled while one is submitted`() = runTest {
        cancelWhileSubmitting { scheduler.cancelAll() } shouldBe
            listOf("submit started", "submit ended", "cancelled")
    }

    private suspend fun cancelWhileSubmitting(cancel: () -> Unit): List<String> = withContext(Dispatchers.Default) {
        scheduler.trackRequest(NETWORK_REQUEST)
        val order = OrderedEvents()
        val submitting = launch {
            scheduler.submitIfActive("task-network", 300.0) { _, _ ->
                order.add("submit started")
                NSThread.sleepForTimeInterval(SUBMIT_SECONDS)
                order.add("submit ended")
            }
        }
        while (order.snapshot().isEmpty()) delay(POLL_MS)
        cancel()
        order.add("cancelled")
        submitting.join()
        order.snapshot()
    }

    private suspend fun runTask(worker: BackgroundWorker, taskId: String = "task-network"): List<String> {
        val recorder = TaskEventRecorder()
        scheduler.runTask(taskId, worker, scheduler.windowFor(taskId, recorder::submit, recorder::complete))
        return recorder.events
    }
}

private const val SIX_HOURS_SECONDS = 21_600.0
private const val REQUEST_WAIT_MS = 10_000L
private const val SUBMIT_SECONDS = 0.3
private const val POLL_MS = 10L

private class OrderedEvents {
    private val lock = reentrantLock()
    private val events = mutableListOf<String>()

    fun add(event: String) {
        lock.withLock { events += event }
    }

    fun snapshot(): List<String> = lock.withLock { events.toList() }
}

private class TaskEventRecorder {
    val events = mutableListOf<String>()

    fun submit(request: PeriodicTaskRequest, delaySeconds: Double) {
        events += "submit ${request.id} $delaySeconds"
    }

    fun complete(success: Boolean) {
        events += "complete $success"
    }
}

private class CancellingWorker(private val scheduler: IosTaskScheduler, private val taskId: String) : BackgroundWorker {
    override val workerName: String = "cancelling"
    override suspend fun doWork(): WorkerResult {
        scheduler.cancel(taskId)
        return WorkerResult.Retry("later")
    }
}

private class TrackingWorker(
    private val scheduler: IosTaskScheduler,
    private val request: PeriodicTaskRequest,
    private val workerResult: WorkerResult,
) : BackgroundWorker {
    override val workerName: String = "tracking"
    override suspend fun doWork(): WorkerResult {
        scheduler.trackRequest(request)
        return workerResult
    }
}

private class HangingWorker : BackgroundWorker {
    var isCancelled: Boolean = false
        private set
    override val workerName: String = "hanging"
    override suspend fun doWork(): WorkerResult = try {
        awaitCancellation()
    } catch (e: CancellationException) {
        isCancelled = true
        throw e
    }
}

private class LateWorker(private val release: CompletableDeferred<Unit>, private val workerResult: WorkerResult) : BackgroundWorker {
    override val workerName: String = "late"
    override suspend fun doWork(): WorkerResult {
        withContext(NonCancellable) { release.await() }
        return workerResult
    }
}

private val NETWORK_REQUEST = PeriodicTaskRequest(
    id = "task-network",
    intervalMs = 6L * 60 * 60 * 1000,
    constraints = TaskConstraints(requiresNetwork = true),
)

private val LOCAL_REQUEST = PeriodicTaskRequest(id = "task-local", intervalMs = 6L * 60 * 60 * 1000)

private object EmptyWorkerFactory : WorkerFactory {
    override val workerNames: Set<String> = emptySet()
    override fun createWorker(workerName: String): BackgroundWorker? = null
}

private class RecordingWorker(private val result: WorkerResult) : BackgroundWorker {
    override val workerName: String = "recording"
    override suspend fun doWork(): WorkerResult = result
}

private class UploadingWorker : BackgroundWorker {
    var pendingChanges: Int = 3
        private set
    override val workerName: String = "uploading"
    override suspend fun doWork(): WorkerResult {
        pendingChanges = 0
        return WorkerResult.Success
    }
}

private class ThrowingWorker(private val error: Throwable) : BackgroundWorker {
    override val workerName: String = "throwing"
    override suspend fun doWork(): WorkerResult = throw error
}
