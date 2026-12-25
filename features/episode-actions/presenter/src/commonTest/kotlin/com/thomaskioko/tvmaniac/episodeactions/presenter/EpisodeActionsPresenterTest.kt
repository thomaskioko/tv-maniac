package com.thomaskioko.tvmaniac.episodeactions.presenter

import app.cash.turbine.test
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.destroy
import com.arkivanov.essenty.lifecycle.resume
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeLogger
import com.thomaskioko.tvmaniac.core.view.ErrorAction
import com.thomaskioko.tvmaniac.core.view.ErrorToStringMapper
import com.thomaskioko.tvmaniac.core.view.UiMessageManager
import com.thomaskioko.tvmaniac.data.ratings.testing.FakeRatingsRepository
import com.thomaskioko.tvmaniac.datastore.testing.FakeDatastoreRepository
import com.thomaskioko.tvmaniac.domain.episode.MarkEpisodeWatchedInteractor
import com.thomaskioko.tvmaniac.domain.episode.ShouldShowDatePickerInteractor
import com.thomaskioko.tvmaniac.domain.ratings.ShouldPromptForRatingInteractor
import com.thomaskioko.tvmaniac.episodes.testing.FakeEpisodeRepository
import com.thomaskioko.tvmaniac.episodes.testing.MarkEpisodeWatchedCall
import com.thomaskioko.tvmaniac.navigation.testing.FakeNavigator
import com.thomaskioko.tvmaniac.ratingsheet.nav.RatingSheetParam
import com.thomaskioko.tvmaniac.ratingsheet.nav.RatingSheetRoute
import com.thomaskioko.tvmaniac.ratingsheet.nav.RatingSheetType
import com.thomaskioko.tvmaniac.subscription.testing.FakeSubscriptionManager
import com.thomaskioko.tvmaniac.watchdateselection.nav.WatchDateSelectionParam
import com.thomaskioko.tvmaniac.watchdateselection.nav.WatchDateSelectionRoute
import com.thomaskioko.tvmaniac.watchdateselection.nav.WatchDateSelectionTarget
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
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

internal class EpisodeActionsPresenterTest {

    private val lifecycle = LifecycleRegistry()
    private val testDispatcher = StandardTestDispatcher()
    private val navigator = FakeNavigator()
    private val episodeRepository = FakeEpisodeRepository()
    private val datastoreRepository = FakeDatastoreRepository()
    private val ratingsRepository = FakeRatingsRepository()
    private val uiMessageManager = UiMessageManager()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        lifecycle.resume()
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `should mark the episode given a tap while custom watch date is off`() = runTest {
        val presenter = createPresenter()

        presenter.onCheckClicked(target())
        advanceUntilIdle()

        episodeRepository.lastMarkEpisodeWatchedCall shouldBe MarkEpisodeWatchedCall(
            showId = SHOW_ID,
            episodeId = EPISODE_ID,
            seasonNumber = SEASON_NUMBER,
            episodeNumber = EPISODE_NUMBER,
        )
        navigator.activatedOverlays.shouldBeEmpty()
    }

    @Test
    fun `should open the date sheet and mark nothing given a tap while custom watch date is on`() = runTest {
        datastoreRepository.saveCustomWatchDateEnabled(true)
        val presenter = createPresenter()

        presenter.onCheckClicked(target())
        advanceUntilIdle()

        navigator.activatedOverlays.shouldContainExactly(dateSheet(isEdit = false))
        episodeRepository.lastMarkEpisodeWatchedCall.shouldBeNull()
    }

    @Test
    fun `should open the date sheet given a hold on an unwatched episode while custom watch date is off`() = runTest {
        assertHoldOpensDateSheet(isWatched = false, customWatchDate = false)
    }

    @Test
    fun `should open the date sheet given a hold on an unwatched episode while custom watch date is on`() = runTest {
        assertHoldOpensDateSheet(isWatched = false, customWatchDate = true)
    }

    @Test
    fun `should open the date sheet for an edit given a hold on a once watched episode while custom watch date is off`() = runTest {
        assertHoldOpensDateSheet(isWatched = true, customWatchDate = false)
    }

    @Test
    fun `should open the date sheet for an edit given a hold on a once watched episode while custom watch date is on`() = runTest {
        assertHoldOpensDateSheet(isWatched = true, customWatchDate = true)
    }

    @Test
    fun `should open the date sheet given a hold on a twice watched episode while custom watch date is off`() = runTest {
        assertHoldOpensDateSheet(isWatched = true, customWatchDate = false)
    }

    @Test
    fun `should open the date sheet given a hold on a twice watched episode while custom watch date is on`() = runTest {
        assertHoldOpensDateSheet(isWatched = true, customWatchDate = true)
    }

    @Test
    fun `should open the rating sheet once given the mark succeeds`() = runTest {
        datastoreRepository.saveQuickRateEnabled(true)
        val presenter = createPresenter()

        presenter.onCheckClicked(target())
        advanceUntilIdle()

        navigator.activatedOverlays.shouldContainExactly(
            RatingSheetRoute(RatingSheetParam(ratingType = RatingSheetType.EPISODE, id = EPISODE_ID)),
        )
    }

    @Test
    fun `should not open the rating sheet given the mark fails`() = runTest {
        datastoreRepository.saveQuickRateEnabled(true)
        episodeRepository.setMarkEpisodeWatchedBehavior { throw IllegalStateException("upload failed") }
        val presenter = createPresenter()

        presenter.onCheckClicked(target())
        advanceUntilIdle()

        navigator.activatedOverlays.shouldBeEmpty()
        presenter.updatingEpisodeIds.value.shouldBeEmpty()
    }

    @Test
    fun `should not open the rating sheet given the tap opens the date sheet`() = runTest {
        datastoreRepository.saveQuickRateEnabled(true)
        datastoreRepository.saveCustomWatchDateEnabled(true)
        val presenter = createPresenter()

        presenter.onCheckClicked(target())
        advanceUntilIdle()

        navigator.activatedOverlays.shouldContainExactly(dateSheet(isEdit = false))
    }

    @Test
    fun `should show the mark watched error given the mark fails`() = runTest {
        episodeRepository.setMarkEpisodeWatchedBehavior { throw IllegalStateException("upload failed") }
        val presenter = createPresenter()

        presenter.message.test {
            awaitItem().shouldBeNull()

            presenter.onCheckClicked(target())

            awaitItem()?.message shouldBe ErrorAction.MarkWatched.name
        }
    }

    @Test
    fun `should hold the episode in the updating ids given the mark runs`() = runTest {
        val upload = CompletableDeferred<Unit>()
        episodeRepository.setMarkEpisodeWatchedBehavior { upload.await() }
        val presenter = createPresenter()

        presenter.onCheckClicked(target())
        runCurrent()

        presenter.updatingEpisodeIds.value.shouldContainExactly(EPISODE_ID)

        upload.complete(Unit)
        runCurrent()

        presenter.updatingEpisodeIds.value.shouldBeEmpty()
    }

    @Test
    fun `should mark once given a second tap while the mark runs`() = runTest {
        val upload = CompletableDeferred<Unit>()
        var uploads = 0
        episodeRepository.setMarkEpisodeWatchedBehavior {
            uploads++
            upload.await()
        }
        val presenter = createPresenter()

        presenter.onCheckClicked(target())
        runCurrent()
        presenter.onCheckClicked(target())
        runCurrent()
        upload.complete(Unit)
        runCurrent()

        uploads shouldBe 1
    }

    @Test
    fun `should drop the mark without a rating sheet given the screen closes while the mark runs`() = runTest {
        datastoreRepository.saveQuickRateEnabled(true)
        val upload = CompletableDeferred<Unit>()
        episodeRepository.setMarkEpisodeWatchedBehavior { upload.await() }
        val presenter = createPresenter()

        presenter.onCheckClicked(target())
        runCurrent()
        lifecycle.destroy()
        runCurrent()
        upload.complete(Unit)
        runCurrent()

        episodeRepository.lastMarkEpisodeWatchedCall.shouldBeNull()
        navigator.activatedOverlays.shouldBeEmpty()
        presenter.updatingEpisodeIds.value.shouldBeEmpty()
        presenter.message.first().shouldBeNull()
    }

    private suspend fun TestScope.assertHoldOpensDateSheet(isWatched: Boolean, customWatchDate: Boolean) {
        datastoreRepository.saveCustomWatchDateEnabled(customWatchDate)
        val presenter = createPresenter()

        presenter.onCheckHeld(target(isWatched = isWatched))
        advanceUntilIdle()

        navigator.activatedOverlays.shouldContainExactly(dateSheet(isEdit = true))
        episodeRepository.lastMarkEpisodeWatchedCall.shouldBeNull()
    }

    private fun createPresenter(): EpisodeActionsPresenter = EpisodeActionsPresenter(
        componentContext = DefaultComponentContext(lifecycle = lifecycle),
        uiMessageManager = uiMessageManager,
        navigator = navigator,
        markEpisodeWatchedInteractor = MarkEpisodeWatchedInteractor(episodeRepository),
        shouldShowDatePickerInteractor = ShouldShowDatePickerInteractor(datastoreRepository),
        shouldPromptForRatingInteractor = ShouldPromptForRatingInteractor(
            datastoreRepository = datastoreRepository,
            subscriptionManager = FakeSubscriptionManager(),
            ratingsRepository = ratingsRepository,
        ),
        errorToStringMapper = ErrorToStringMapper { _, action -> action?.name ?: "none" },
        logger = FakeLogger(),
    )

    private fun target(isWatched: Boolean = false) = EpisodeActionTarget(
        showId = SHOW_ID,
        seasonId = SEASON_ID,
        episodeId = EPISODE_ID,
        seasonNumber = SEASON_NUMBER,
        episodeNumber = EPISODE_NUMBER,
        isWatched = isWatched,
        hasAired = true,
        isShowFollowed = true,
        canOpenSeason = true,
    )

    private fun dateSheet(isEdit: Boolean) = WatchDateSelectionRoute(
        WatchDateSelectionParam(
            target = WatchDateSelectionTarget.EPISODE,
            showId = SHOW_ID,
            episodeId = EPISODE_ID,
            seasonNumber = SEASON_NUMBER,
            episodeNumber = EPISODE_NUMBER,
            isEdit = isEdit,
        ),
    )

    private companion object {
        private const val SHOW_ID = 84958L
        private const val SEASON_ID = 101L
        private const val EPISODE_ID = 1001L
        private const val SEASON_NUMBER = 1L
        private const val EPISODE_NUMBER = 2L
    }
}
