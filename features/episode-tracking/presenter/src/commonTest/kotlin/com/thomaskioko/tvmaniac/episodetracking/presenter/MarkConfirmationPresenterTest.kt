package com.thomaskioko.tvmaniac.episodetracking.presenter

import app.cash.turbine.test
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.destroy
import com.arkivanov.essenty.lifecycle.resume
import com.thomaskioko.tvmaniac.core.base.coroutines.FakeAppScopeLauncher
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeLogger
import com.thomaskioko.tvmaniac.data.rewatch.testing.FakeRewatchRepository
import com.thomaskioko.tvmaniac.datastore.api.DatastoreRepository
import com.thomaskioko.tvmaniac.datastore.testing.FakeDatastoreRepository
import com.thomaskioko.tvmaniac.domain.episode.GetMarkCountInteractor
import com.thomaskioko.tvmaniac.domain.episode.MarkEpisodeUnwatchedInteractor
import com.thomaskioko.tvmaniac.domain.episode.MarkWatchedAtInteractor
import com.thomaskioko.tvmaniac.domain.episode.ShouldShowDatePickerInteractor
import com.thomaskioko.tvmaniac.domain.rewatch.WatchAgainInteractor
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
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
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
    fun `should log the error and close given the save fails`() = runTest {
        setSeasonCount(8)
        episodeRepository.setMarkSeasonWatchedError(IllegalStateException("upload failed"))

        confirm(MarkConfirmationKind.SEASON)

        logger.recordedErrors.map { it.throwable.message }.shouldContainExactly("upload failed")
        navigator.overlayDismissCount shouldBe 1
    }

    @Test
    fun `should log the error and close given the setting cannot be read`() = runTest {
        setSeasonCount(8)
        val presenter = createPresenter(
            kind = MarkConfirmationKind.SEASON,
            datastoreRepository = SettingReadDatastoreRepository { error("read failed") },
        )
        advanceUntilIdle()

        presenter.dispatch(MarkConfirmationAction.Confirmed)
        advanceUntilIdle()

        logger.recordedErrors.map { it.throwable.message }.shouldContainExactly("read failed")
        episodeRepository.lastMarkSeasonWatchedCall.shouldBeNull()
        navigator.overlayDismissCount shouldBe 1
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

    private fun createPresenter(
        kind: MarkConfirmationKind,
        datastoreRepository: DatastoreRepository = this.datastoreRepository,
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
        ),
        markEpisodeUnwatchedInteractor = MarkEpisodeUnwatchedInteractor(
            episodeRepository = episodeRepository,
            rewatchRepository = rewatchRepository,
        ),
        shouldShowDatePickerInteractor = ShouldShowDatePickerInteractor(datastoreRepository),
        localizer = FakeLocalizer(),
        dateTimeProvider = dateTimeProvider,
        logger = logger,
        appScopeLauncher = FakeAppScopeLauncher(scope = CoroutineScope(testDispatcher)),
    )

    private companion object {
        private const val NOW = 1_700_000_000_000L
        private const val SHOW_ID = 84958L
        private const val EPISODE_ID = 1001L
        private const val SEASON_NUMBER = 1L
        private const val EPISODE_NUMBER = 4L
    }
}
