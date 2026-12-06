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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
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

        val run = launch {
            scheduler.runTask("task-network", HangingWorker, recorder::submit, recorder::complete)
        }
        runCurrent()
        run.cancelAndJoin()

        recorder.events shouldBe listOf("submit task-network $SIX_HOURS_SECONDS", "submit task-network 300.0", "complete false")
    }

    @Test
    fun `should not run the worker and not submit the task given the task stays unknown`() = runTest {
        val events = runTask(ThrowingWorker(IllegalStateException("must not run")))

        events shouldBe listOf("complete false")
        logger.recordedErrors.size shouldBe 0
    }

    @Test
    fun `should run the worker given the task becomes known while the scheduler waits for it`() = runTest {
        val recorder = TaskEventRecorder()

        val run = launch {
            scheduler.runTask("task-network", RecordingWorker(WorkerResult.Success), recorder::submit, recorder::complete)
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

    private suspend fun runTask(worker: BackgroundWorker, taskId: String = "task-network"): List<String> {
        val recorder = TaskEventRecorder()
        scheduler.runTask(taskId, worker, recorder::submit, recorder::complete)
        return recorder.events
    }
}

private const val SIX_HOURS_SECONDS = 21_600.0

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

private object HangingWorker : BackgroundWorker {
    override val workerName: String = "hanging"
    override suspend fun doWork(): WorkerResult = awaitCancellation()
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
