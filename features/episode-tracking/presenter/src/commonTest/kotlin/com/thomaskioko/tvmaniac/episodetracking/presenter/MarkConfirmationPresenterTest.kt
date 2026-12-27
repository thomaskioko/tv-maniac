package com.thomaskioko.tvmaniac.episodetracking.presenter

import app.cash.turbine.test
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.destroy
import com.arkivanov.essenty.lifecycle.resume
import com.thomaskioko.tvmaniac.core.base.coroutines.FakeAppScopeLauncher
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeLogger
import com.thomaskioko.tvmaniac.core.view.ErrorToStringMapper
import com.thomaskioko.tvmaniac.data.rewatch.testing.FakeRewatchRepository
import com.thomaskioko.tvmaniac.datastore.api.DatastoreRepository
import com.thomaskioko.tvmaniac.datastore.testing.FakeDatastoreRepository
import com.thomaskioko.tvmaniac.domain.episode.DefaultEpisodeMarkEvents
import com.thomaskioko.tvmaniac.domain.episode.GetMarkCountInteractor
import com.thomaskioko.tvmaniac.domain.episode.MarkEpisodeUnwatchedInteractor
import com.thomaskioko.tvmaniac.domain.episode.MarkWatchedAtInteractor
import com.thomaskioko.tvmaniac.domain.episode.ShouldShowDatePickerInteractor
import com.thomaskioko.tvmaniac.domain.rewatch.WatchAgainInteractor
import com.thomaskioko.tvmaniac.episodes.api.EpisodeRepository
import com.thomaskioko.tvmaniac.episodes.api.WatchedDateTarget
import com.thomaskioko.tvmaniac.episodes.testing.CountEpisodesToMarkCall
import com.thomaskioko.tvmaniac.episodes.testing.FakeEpisodeRepository
import com.thomaskioko.tvmaniac.episodes.testing.MarkEpisodeUnwatchedCall
import com.thomaskioko.tvmaniac.episodes.testing.MarkEpisodeWatchedCall
import com.thomaskioko.tvmaniac.episodes.testing.MarkSeasonWatchedCall
import com.thomaskioko.tvmaniac.episodetracking.nav.MarkConfirmationKind
import com.thomaskioko.tvmaniac.episodetracking.nav.MarkConfirmationParam
import com.thomaskioko.tvmaniac.i18n.testing.FakeLocalizer
import com.thomaskioko.tvmaniac.i18n.testing.util.BaseLocalizerTest
import com.thomaskioko.tvmaniac.navigation.testing.FakeNavigator
import com.thomaskioko.tvmaniac.util.testing.FakeDateTimeProvider
import com.thomaskioko.tvmaniac.watchdateselection.nav.WatchDateSelectionParam
import com.thomaskioko.tvmaniac.watchdateselection.nav.WatchDateSelectionRoute
import com.thomaskioko.tvmaniac.watchdateselection.nav.WatchDateSelectionTarget
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

internal class MarkConfirmationPresenterTest : BaseLocalizerTest() {

    private val lifecycle = LifecycleRegistry()
    private val testDispatcher = StandardTestDispatcher()
    private val navigator = FakeNavigator()
    private val episodeRepository = FakeEpisodeRepository()
    private val rewatchRepository = FakeRewatchRepository()
    private val datastoreRepository = FakeDatastoreRepository()
    private val dateTimeProvider = FakeDateTimeProvider()
    private val logger = FakeLogger()
    private val appScope = CoroutineScope(testDispatcher + SupervisorJob())

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        lifecycle.resume()
        dateTimeProvider.setCurrentTimeMillis(NOW)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `should ask with the count given the episodes up to here are marked`() = runTest {
        setUpToEpisodeCount(4)

        assertState(
            MarkConfirmationKind.UP_TO_EPISODE,
            MarkConfirmationState(
                title = "Mark up to S01E04 watched?",
                message = "Mark 4 episodes as watched?",
                confirmLabel = "Mark 4",
                cancelLabel = "Cancel",
                isConfirmEnabled = true,
            ),
        )
    }

    @Test
    fun `should ask with the count given a season is marked`() = runTest {
        setSeasonCount(8)

        assertState(
            MarkConfirmationKind.SEASON,
            MarkConfirmationState(
                title = "Mark this season watched?",
                message = "Mark 8 episodes as watched?",
                confirmLabel = "Mark 8",
                cancelLabel = "Cancel",
                isConfirmEnabled = true,
            ),
        )
    }

    @Test
    fun `should ask with the unwatch text and no count given an episode is unwatched`() = runTest {
        assertState(
            MarkConfirmationKind.UNWATCH,
            MarkConfirmationState(
                title = "Mark Episode as Unwatched?",
                message = "Are you sure you want to mark this episode as unwatched?",
                confirmLabel = "Yes",
                cancelLabel = "No",
                isConfirmEnabled = true,
            ),
        )
    }

    @Test
    fun `should disable the confirm button and mark nothing given no episode is left to mark`() = runTest {
        setSeasonCount(0)
        val presenter = createPresenter(MarkConfirmationKind.SEASON)

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem() shouldBe MarkConfirmationState(
                title = "Mark this season watched?",
                message = "You have watched every episode that has aired.",
                confirmLabel = "Mark watched",
                cancelLabel = "Cancel",
                isConfirmEnabled = false,
            )
        }

        presenter.dispatch(MarkConfirmationAction.Confirmed)
        advanceUntilIdle()

        episodeRepository.lastMarkSeasonWatchedCall.shouldBeNull()
        navigator.overlayDismissCount shouldBe 0
    }

    @Test
    fun `should show loading and keep the button disabled given the count is not read yet`() = runTest {
        setSeasonCount(8)

        val state = createPresenter(MarkConfirmationKind.SEASON).state.value

        state.isLoading shouldBe true
        state.isConfirmEnabled shouldBe false
        state.message shouldBe ""
    }

    @Test
    fun `should mark up to the episode with the current time and close given the setting is off`() = runTest {
        setUpToEpisodeCount(4)

        confirm(MarkConfirmationKind.UP_TO_EPISODE)

        episodeRepository.lastMarkEpisodeWatchedCall shouldBe MarkEpisodeWatchedCall(
            showId = SHOW_ID,
            episodeId = EPISODE_ID,
            seasonNumber = SEASON_NUMBER,
            episodeNumber = EPISODE_NUMBER,
            markPreviousEpisodes = true,
            watchedAt = NOW,
        )
        navigator.overlayDismissCount shouldBe 1
        navigator.activatedOverlays.shouldBeEmpty()
    }

    @Test
    fun `should mark the season with the current time and close given the setting is off`() = runTest {
        setSeasonCount(8)

        confirm(MarkConfirmationKind.SEASON)

        episodeRepository.lastMarkSeasonWatchedCall shouldBe MarkSeasonWatchedCall(
            showId = SHOW_ID,
            seasonNumber = SEASON_NUMBER,
            markPreviousSeasons = false,
            watchedAt = NOW,
        )
        navigator.overlayDismissCount shouldBe 1
    }

    @Test
    fun `should open the date sheet for the episodes up to here given the setting is on`() = runTest {
        datastoreRepository.saveCustomWatchDateEnabled(true)
        setUpToEpisodeCount(4)

        confirm(MarkConfirmationKind.UP_TO_EPISODE)

        navigator.activatedOverlays.shouldContainExactly(
            WatchDateSelectionRoute(
                WatchDateSelectionParam(
                    target = WatchDateSelectionTarget.EPISODE,
                    showId = SHOW_ID,
                    episodeId = EPISODE_ID,
                    seasonNumber = SEASON_NUMBER,
                    episodeNumber = EPISODE_NUMBER,
                    markPrevious = true,
                ),
            ),
        )
        navigator.overlayDismissCount shouldBe 0
        episodeRepository.lastMarkEpisodeWatchedCall.shouldBeNull()
    }

    @Test
    fun `should open the date sheet for the season given the setting is on`() = runTest {
        datastoreRepository.saveCustomWatchDateEnabled(true)
        setSeasonCount(8)

        confirm(MarkConfirmationKind.SEASON)

        navigator.activatedOverlays.shouldContainExactly(
            WatchDateSelectionRoute(
                WatchDateSelectionParam(
                    target = WatchDateSelectionTarget.SEASON,
                    showId = SHOW_ID,
                    seasonNumber = SEASON_NUMBER,
                ),
            ),
        )
        episodeRepository.lastMarkSeasonWatchedCall.shouldBeNull()
    }

    @Test
    fun `should unwatch the episode and close given the setting is on`() = runTest {
        datastoreRepository.saveCustomWatchDateEnabled(true)

        confirm(MarkConfirmationKind.UNWATCH)

        episodeRepository.lastMarkEpisodeUnwatchedCall shouldBe MarkEpisodeUnwatchedCall(SHOW_ID, EPISODE_ID)
        navigator.overlayDismissCount shouldBe 1
        navigator.activatedOverlays.shouldBeEmpty()
    }

    @Test
    fun `should save once given confirmed twice`() = runTest {
        setSeasonCount(8)
        val presenter = createPresenter(MarkConfirmationKind.SEASON)
        advanceUntilIdle()

        presenter.dispatch(MarkConfirmationAction.Confirmed)
        presenter.dispatch(MarkConfirmationAction.Confirmed)
        advanceUntilIdle()

        navigator.overlayDismissCount shouldBe 1
    }

    @Test
    fun `should run one save given confirmed twice`() = runTest {
        setSeasonCount(8)
        var saveCount = 0
        val presenter = createPresenter(
            kind = MarkConfirmationKind.SEASON,
            episodeRepository = repositoryBeforeSeasonSave { saveCount++ },
        )
        advanceUntilIdle()

        presenter.dispatch(MarkConfirmationAction.Confirmed)
        presenter.dispatch(MarkConfirmationAction.Confirmed)
        advanceUntilIdle()

        saveCount shouldBe 1
    }

    @Test
    fun `should save once and close nothing later given the sheet is dismissed during the save`() = runTest {
        setSeasonCount(8)
        val save = CompletableDeferred<Unit>()
        var saveCount = 0
        val presenter = createPresenter(
            kind = MarkConfirmationKind.SEASON,
            episodeRepository = repositoryBeforeSeasonSave {
                saveCount++
                save.await()
            },
        )
        advanceUntilIdle()
        presenter.dispatch(MarkConfirmationAction.Confirmed)
        runCurrent()

        presenter.dispatch(MarkConfirmationAction.Dismissed)
        lifecycle.destroy()
        save.complete(Unit)
        advanceUntilIdle()

        saveCount shouldBe 1
        navigator.overlayDismissCount shouldBe 1
    }

    @Test
    fun `should save the mark given the sheet closes before the save runs`() = runTest {
        setSeasonCount(8)
        val presenter = createPresenter(MarkConfirmationKind.SEASON)
        advanceUntilIdle()

        presenter.dispatch(MarkConfirmationAction.Confirmed)
        lifecycle.destroy()
        advanceUntilIdle()

        episodeRepository.lastMarkSeasonWatchedCall?.seasonNumber shouldBe SEASON_NUMBER
        navigator.overlayDismissCount shouldBe 0
    }

    @Test
    fun `should close without a mark given the sheet is dismissed`() = runTest {
        setSeasonCount(8)
        val presenter = createPresenter(MarkConfirmationKind.SEASON)
        advanceUntilIdle()

        presenter.dispatch(MarkConfirmationAction.Dismissed)
        advanceUntilIdle()

        navigator.overlayDismissCount shouldBe 1
        episodeRepository.lastMarkSeasonWatchedCall.shouldBeNull()
    }

    @Test
    fun `should log the error and stay open given the save fails`() = runTest {
        setSeasonCount(8)
        episodeRepository.setMarkSeasonWatchedError(IllegalStateException("upload failed"))
        val presenter = createPresenter(MarkConfirmationKind.SEASON)

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            presenter.dispatch(MarkConfirmationAction.Confirmed)
            testDispatcher.scheduler.advanceUntilIdle()

            val failed = expectMostRecentItem()
            failed.error?.message shouldBe "MarkWatched: upload failed"
            failed.isLoading shouldBe false
            failed.isConfirmEnabled shouldBe true
            logger.recordedErrors.map { it.throwable.message }.shouldContainExactly("upload failed")
            navigator.overlayDismissCount shouldBe 0

            episodeRepository.setMarkSeasonWatchedError(null)
            presenter.dispatch(MarkConfirmationAction.Confirmed)
            testDispatcher.scheduler.advanceUntilIdle()

            episodeRepository.lastMarkSeasonWatchedCall?.seasonNumber shouldBe SEASON_NUMBER
            navigator.overlayDismissCount shouldBe 1
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should log the error and stay open given the setting cannot be read`() = runTest {
        setSeasonCount(8)
        var isReadFailing = true
        val presenter = createPresenter(
            kind = MarkConfirmationKind.SEASON,
            datastoreRepository = SettingReadDatastoreRepository {
                if (isReadFailing) error("read failed")
                false
            },
        )

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            presenter.dispatch(MarkConfirmationAction.Confirmed)
            testDispatcher.scheduler.advanceUntilIdle()

            val failed = expectMostRecentItem()
            failed.error?.message shouldBe "MarkWatched: read failed"
            failed.isLoading shouldBe false
            failed.isConfirmEnabled shouldBe true
            logger.recordedErrors.map { it.throwable.message }.shouldContainExactly("read failed")
            episodeRepository.lastMarkSeasonWatchedCall.shouldBeNull()
            navigator.overlayDismissCount shouldBe 0

            isReadFailing = false
            presenter.dispatch(MarkConfirmationAction.Confirmed)
            testDispatcher.scheduler.advanceUntilIdle()

            episodeRepository.lastMarkSeasonWatchedCall?.seasonNumber shouldBe SEASON_NUMBER
            navigator.overlayDismissCount shouldBe 1
        }
    }

    @Test
    fun `should name the unwatch action in the error given the unwatch fails`() = runTest {
        var isUnwatchFailing = true
        val presenter = createPresenter(
            kind = MarkConfirmationKind.UNWATCH,
            episodeRepository = object : EpisodeRepository by episodeRepository {
                override suspend fun markEpisodeAsUnwatched(showId: Long, episodeId: Long) {
                    if (isUnwatchFailing) error("remove failed")
                    episodeRepository.markEpisodeAsUnwatched(showId, episodeId)
                }
            },
        )

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            presenter.dispatch(MarkConfirmationAction.Confirmed)
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().error?.message shouldBe "MarkUnwatched: remove failed"
            navigator.overlayDismissCount shouldBe 0

            isUnwatchFailing = false
            presenter.dispatch(MarkConfirmationAction.Confirmed)
            testDispatcher.scheduler.advanceUntilIdle()

            episodeRepository.lastMarkEpisodeUnwatchedCall shouldBe MarkEpisodeUnwatchedCall(SHOW_ID, EPISODE_ID)
            navigator.overlayDismissCount shouldBe 1
        }
    }

    @Test
    fun `should count again and save nothing given confirmed after the count failed`() = runTest {
        setSeasonCount(8)
        var countReads = 0
        val presenter = createPresenter(
            kind = MarkConfirmationKind.SEASON,
            episodeRepository = repositoryBeforeCount {
                countReads++
                if (countReads <= 2) error("count failed")
            },
        )

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            val failed = expectMostRecentItem()
            failed.error?.message shouldBe "MarkWatched: count failed"
            failed.isLoading shouldBe false
            failed.isConfirmEnabled shouldBe true
            failed.message shouldBe ""

            presenter.dispatch(MarkConfirmationAction.Confirmed)
            testDispatcher.scheduler.advanceUntilIdle()
            presenter.dispatch(MarkConfirmationAction.Confirmed)
            presenter.dispatch(MarkConfirmationAction.Confirmed)
            testDispatcher.scheduler.advanceUntilIdle()

            val counted = expectMostRecentItem()
            counted.message shouldBe "Mark 8 episodes as watched?"
            counted.error.shouldBeNull()
            countReads shouldBe 3
            episodeRepository.lastMarkSeasonWatchedCall.shouldBeNull()
            navigator.overlayDismissCount shouldBe 0

            presenter.dispatch(MarkConfirmationAction.Confirmed)
            testDispatcher.scheduler.advanceUntilIdle()

            episodeRepository.lastMarkSeasonWatchedCall?.seasonNumber shouldBe SEASON_NUMBER
            navigator.overlayDismissCount shouldBe 1
        }
    }

    @Test
    fun `should show no error given the count read is cancelled`() = runTest {
        val presenter = createPresenter(
            kind = MarkConfirmationKind.SEASON,
            episodeRepository = repositoryBeforeCount { throw CancellationException("cancelled") },
        )

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().error.shouldBeNull()
            logger.recordedErrors.shouldBeEmpty()
        }
    }

    @Test
    fun `should show no error given the setting read is cancelled`() = runTest {
        setSeasonCount(8)
        val presenter = createPresenter(
            kind = MarkConfirmationKind.SEASON,
            datastoreRepository = SettingReadDatastoreRepository { throw CancellationException("cancelled") },
        )

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            presenter.dispatch(MarkConfirmationAction.Confirmed)
            testDispatcher.scheduler.advanceUntilIdle()

            val cancelled = expectMostRecentItem()
            cancelled.error.shouldBeNull()
            cancelled.isLoading shouldBe false
            cancelled.isConfirmEnabled shouldBe true
            logger.recordedErrors.shouldBeEmpty()
            navigator.overlayDismissCount shouldBe 0
        }
    }

    @Test
    fun `should save on a second confirm given the account is signed out while the save waits`() = runTest {
        setSeasonCount(8)
        var saveCount = 0
        val secondSave = CompletableDeferred<Unit>()
        val presenter = createPresenter(
            kind = MarkConfirmationKind.SEASON,
            episodeRepository = repositoryBeforeSeasonSave {
                saveCount++
                if (saveCount == 1) awaitCancellation() else secondSave.await()
            },
        )

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            presenter.dispatch(MarkConfirmationAction.Confirmed)
            testDispatcher.scheduler.runCurrent()

            appScope.coroutineContext.cancelChildren()
            testDispatcher.scheduler.runCurrent()

            val cancelled = expectMostRecentItem()
            cancelled.isLoading shouldBe false
            cancelled.isConfirmEnabled shouldBe true
            cancelled.error.shouldBeNull()
            logger.recordedErrors.shouldBeEmpty()

            presenter.dispatch(MarkConfirmationAction.Confirmed)
            testDispatcher.scheduler.runCurrent()
            expectMostRecentItem().isLoading shouldBe true
            secondSave.complete(Unit)
            testDispatcher.scheduler.advanceUntilIdle()
            expectMostRecentItem().isLoading shouldBe false

            saveCount shouldBe 2
            episodeRepository.lastMarkSeasonWatchedCall?.seasonNumber shouldBe SEASON_NUMBER
            navigator.overlayDismissCount shouldBe 1
        }
    }

    @Test
    fun `should clear the error given it has been shown`() = runTest {
        setSeasonCount(8)
        episodeRepository.setMarkSeasonWatchedError(IllegalStateException("upload failed"))
        val presenter = createPresenter(MarkConfirmationKind.SEASON)

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            presenter.dispatch(MarkConfirmationAction.Confirmed)
            testDispatcher.scheduler.advanceUntilIdle()
            val error = expectMostRecentItem().error.shouldNotBeNull()

            presenter.dispatch(MarkConfirmationAction.MessageShown(error.id))
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().error.shouldBeNull()
        }
    }

    private suspend fun TestScope.assertState(kind: MarkConfirmationKind, expected: MarkConfirmationState) {
        createPresenter(kind).state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem() shouldBe expected
        }
    }

    private fun TestScope.confirm(kind: MarkConfirmationKind) {
        val presenter = createPresenter(kind)
        advanceUntilIdle()

        presenter.dispatch(MarkConfirmationAction.Confirmed)
        advanceUntilIdle()
    }

    private fun setUpToEpisodeCount(count: Int) {
        episodeRepository.setEpisodesToMarkCount(
            call = CountEpisodesToMarkCall(
                target = WatchedDateTarget.EPISODE,
                showId = SHOW_ID,
                seasonNumber = SEASON_NUMBER,
                episodeNumber = EPISODE_NUMBER,
                markPrevious = true,
            ),
            count = count,
        )
    }

    private fun setSeasonCount(count: Int) {
        episodeRepository.setEpisodesToMarkCount(
            call = CountEpisodesToMarkCall(
                target = WatchedDateTarget.SEASON,
                showId = SHOW_ID,
                seasonNumber = SEASON_NUMBER,
            ),
            count = count,
        )
    }

    private fun repositoryBeforeSeasonSave(beforeSave: suspend () -> Unit): EpisodeRepository =
        object : EpisodeRepository by episodeRepository {
            override suspend fun markSeasonWatched(showId: Long, seasonNumber: Long, watchedAt: Long?, useReleaseDate: Boolean) {
                beforeSave()
                episodeRepository.markSeasonWatched(showId, seasonNumber, watchedAt, useReleaseDate)
            }
        }

    private fun repositoryBeforeCount(beforeCount: suspend () -> Unit): EpisodeRepository =
        object : EpisodeRepository by episodeRepository {
            override suspend fun countEpisodesToMark(
                target: WatchedDateTarget,
                showId: Long,
                seasonNumber: Long,
                episodeNumber: Long,
                markPrevious: Boolean,
            ): Int {
                beforeCount()
                return episodeRepository.countEpisodesToMark(target, showId, seasonNumber, episodeNumber, markPrevious)
            }
        }

    private fun createPresenter(
        kind: MarkConfirmationKind,
        datastoreRepository: DatastoreRepository = this.datastoreRepository,
        episodeRepository: EpisodeRepository = this.episodeRepository,
    ): MarkConfirmationPresenter = MarkConfirmationPresenter(
        componentContext = DefaultComponentContext(lifecycle = lifecycle),
        param = MarkConfirmationParam(
            kind = kind,
            showId = SHOW_ID,
            episodeId = EPISODE_ID,
            seasonNumber = SEASON_NUMBER,
            episodeNumber = EPISODE_NUMBER,
        ),
        navigator = navigator,
        getMarkCountInteractor = GetMarkCountInteractor(episodeRepository),
        markWatchedAtInteractor = MarkWatchedAtInteractor(
            episodeRepository = episodeRepository,
            rewatchRepository = rewatchRepository,
            watchAgainInteractor = WatchAgainInteractor(rewatchRepository),
            dateTimeProvider = dateTimeProvider,
            episodeMarkEvents = DefaultEpisodeMarkEvents(),
        ),
        markEpisodeUnwatchedInteractor = MarkEpisodeUnwatchedInteractor(
            episodeRepository = episodeRepository,
            rewatchRepository = rewatchRepository,
        ),
        shouldShowDatePickerInteractor = ShouldShowDatePickerInteractor(datastoreRepository),
        localizer = FakeLocalizer(),
        errorToStringMapper = ErrorToStringMapper { throwable, action -> "${action?.name}: ${throwable.message}" },
        dateTimeProvider = dateTimeProvider,
        logger = logger,
        appScopeLauncher = FakeAppScopeLauncher(scope = appScope),
    )

    private companion object {
        private const val NOW = 1_700_000_000_000L
        private const val SHOW_ID = 84958L
        private const val EPISODE_ID = 1001L
        private const val SEASON_NUMBER = 1L
        private const val EPISODE_NUMBER = 4L
    }
}
