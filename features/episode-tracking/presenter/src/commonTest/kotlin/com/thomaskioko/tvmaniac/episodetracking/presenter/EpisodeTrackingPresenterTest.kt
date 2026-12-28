package com.thomaskioko.tvmaniac.episodetracking.presenter

import app.cash.turbine.test
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.destroy
import com.arkivanov.essenty.lifecycle.resume
import com.thomaskioko.tvmaniac.core.base.coroutines.FakeAppScopeLauncher
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeLogger
import com.thomaskioko.tvmaniac.core.view.ErrorAction
import com.thomaskioko.tvmaniac.core.view.ErrorToStringMapper
import com.thomaskioko.tvmaniac.core.view.UiMessageManager
import com.thomaskioko.tvmaniac.data.library.testing.FakeLibraryRepository
import com.thomaskioko.tvmaniac.data.ratings.testing.FakeRatingsRepository
import com.thomaskioko.tvmaniac.datastore.api.DatastoreRepository
import com.thomaskioko.tvmaniac.datastore.testing.FakeDatastoreRepository
import com.thomaskioko.tvmaniac.domain.episode.DefaultEpisodeMarkEvents
import com.thomaskioko.tvmaniac.domain.episode.MarkEpisodeWatchedInteractor
import com.thomaskioko.tvmaniac.domain.episode.ShouldShowDatePickerInteractor
import com.thomaskioko.tvmaniac.domain.followedshows.UnfollowShowInteractor
import com.thomaskioko.tvmaniac.domain.ratings.ShouldPromptForRatingInteractor
import com.thomaskioko.tvmaniac.episodes.testing.FakeEpisodeRepository
import com.thomaskioko.tvmaniac.episodes.testing.MarkEpisodeWatchedCall
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeMenuItem
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeTrackingTarget
import com.thomaskioko.tvmaniac.episodetracking.nav.MarkConfirmationKind
import com.thomaskioko.tvmaniac.episodetracking.nav.MarkConfirmationParam
import com.thomaskioko.tvmaniac.episodetracking.nav.MarkConfirmationRoute
import com.thomaskioko.tvmaniac.followedshows.api.FollowedShowsRepository
import com.thomaskioko.tvmaniac.followedshows.testing.FakeFollowedShowsRepository
import com.thomaskioko.tvmaniac.i18n.testing.FakeLocalizer
import com.thomaskioko.tvmaniac.i18n.testing.util.BaseLocalizerTest
import com.thomaskioko.tvmaniac.navigation.Navigator
import com.thomaskioko.tvmaniac.navigation.testing.FakeNavigator
import com.thomaskioko.tvmaniac.navigation.testing.TestNavigator
import com.thomaskioko.tvmaniac.navigation.testing.test
import com.thomaskioko.tvmaniac.ratingsheet.nav.RatingSheetParam
import com.thomaskioko.tvmaniac.ratingsheet.nav.RatingSheetRoute
import com.thomaskioko.tvmaniac.ratingsheet.nav.RatingSheetType
import com.thomaskioko.tvmaniac.seasondetails.nav.SeasonDetailsRoute
import com.thomaskioko.tvmaniac.seasondetails.nav.SeasonDetailsUiParam
import com.thomaskioko.tvmaniac.showdetails.nav.ShowDetailsRoute
import com.thomaskioko.tvmaniac.showdetails.nav.model.ShowDetailsParam
import com.thomaskioko.tvmaniac.subscription.testing.FakeSubscriptionManager
import com.thomaskioko.tvmaniac.watchdateselection.nav.WatchDateSelectionIntent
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

internal class EpisodeTrackingPresenterTest : BaseLocalizerTest() {

    private val lifecycle = LifecycleRegistry()
    private val testDispatcher = StandardTestDispatcher()
    private val navigator = FakeNavigator()
    private val episodeRepository = FakeEpisodeRepository()
    private val datastoreRepository = FakeDatastoreRepository()
    private val ratingsRepository = FakeRatingsRepository()
    private val uiMessageManager = UiMessageManager()
    private val followedShowsRepository = FakeFollowedShowsRepository()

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

        navigator.activatedOverlays.shouldContainExactly(dateSheet(WatchDateSelectionIntent.MARK))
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
    fun `should open the date sheet for an edit given a hold on a watched episode while custom watch date is off`() = runTest {
        assertHoldOpensDateSheet(isWatched = true, customWatchDate = false)
    }

    @Test
    fun `should open the date sheet for an edit given a hold on a watched episode while custom watch date is on`() = runTest {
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

        navigator.activatedOverlays.shouldContainExactly(dateSheet(WatchDateSelectionIntent.MARK))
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

    @Test
    fun `should hold the episode in the updating ids given the setting is being read`() = runTest {
        val setting = CompletableDeferred<Boolean>()
        val presenter = createPresenter(datastoreRepository = SettingReadDatastoreRepository { setting.await() })

        presenter.onCheckClicked(target())
        runCurrent()

        presenter.updatingEpisodeIds.value.shouldContainExactly(EPISODE_ID)

        setting.complete(false)
        runCurrent()

        presenter.updatingEpisodeIds.value.shouldBeEmpty()
    }

    @Test
    fun `should mark once given a second tap while the setting is read and custom watch date is off`() = runTest {
        val firstRead = CompletableDeferred<Boolean>()
        val secondRead = CompletableDeferred<Boolean>()
        val reads = mutableListOf(firstRead, secondRead)
        var uploads = 0
        episodeRepository.setMarkEpisodeWatchedBehavior { uploads++ }
        val presenter = createPresenter(datastoreRepository = SettingReadDatastoreRepository { reads.removeAt(0).await() })

        presenter.onCheckClicked(target())
        runCurrent()
        presenter.onCheckClicked(target())
        runCurrent()
        firstRead.complete(false)
        advanceUntilIdle()
        secondRead.complete(false)
        advanceUntilIdle()

        uploads shouldBe 1
    }

    @Test
    fun `should open one date sheet given a second tap while the setting is read and custom watch date is on`() = runTest {
        val setting = CompletableDeferred<Boolean>()
        val presenter = createPresenter(datastoreRepository = SettingReadDatastoreRepository { setting.await() })

        presenter.onCheckClicked(target())
        runCurrent()
        presenter.onCheckClicked(target())
        runCurrent()
        setting.complete(true)
        advanceUntilIdle()

        navigator.activatedOverlays.shouldContainExactly(dateSheet(WatchDateSelectionIntent.MARK))
    }

    @Test
    fun `should show the error and change nothing given the setting cannot be read`() = runTest {
        val presenter = createPresenter(
            datastoreRepository = SettingReadDatastoreRepository { throw IllegalStateException("read failed") },
        )

        presenter.onCheckClicked(target())
        advanceUntilIdle()

        presenter.message.first()?.message shouldBe ErrorAction.MarkWatched.name
        presenter.updatingEpisodeIds.value.shouldBeEmpty()
        navigator.activatedOverlays.shouldBeEmpty()
        episodeRepository.lastMarkEpisodeWatchedCall.shouldBeNull()
    }

    @Test
    fun `should mark the episode given a tap after the setting could not be read`() = runTest {
        var reads = 0
        val presenter = createPresenter(
            datastoreRepository = SettingReadDatastoreRepository {
                check(++reads > 1) { "read failed" }
                false
            },
        )

        presenter.onCheckClicked(target())
        advanceUntilIdle()
        presenter.onCheckClicked(target())
        advanceUntilIdle()

        episodeRepository.lastMarkEpisodeWatchedCall.shouldNotBeNull()
    }

    @Test
    fun `should show no message given the setting read is cancelled`() = runTest {
        val presenter = createPresenter(
            datastoreRepository = SettingReadDatastoreRepository { throw CancellationException("read cancelled") },
        )

        presenter.onCheckClicked(target())
        advanceUntilIdle()

        presenter.message.first().shouldBeNull()
        presenter.updatingEpisodeIds.value.shouldBeEmpty()
    }

    @Test
    fun `should list every item in order given an aired unwatched episode`() = runTest {
        createPresenter().menuItems(target()).map { it.item }.shouldContainExactly(
            EpisodeMenuItem.MarkWatched,
            EpisodeMenuItem.MarkUpToHere,
            EpisodeMenuItem.MarkSeason,
            EpisodeMenuItem.OpenShow,
            EpisodeMenuItem.OpenSeason,
            EpisodeMenuItem.Rate,
            EpisodeMenuItem.StopTracking,
        )
    }

    @Test
    fun `should offer mark unwatched and keep mark season given a watched episode`() = runTest {
        createPresenter().menuItems(target(isWatched = true)).map { it.item }.shouldContainExactly(
            EpisodeMenuItem.MarkUnwatched,
            EpisodeMenuItem.MarkSeason,
            EpisodeMenuItem.OpenShow,
            EpisodeMenuItem.OpenSeason,
            EpisodeMenuItem.Rate,
            EpisodeMenuItem.StopTracking,
        )
    }

    @Test
    fun `should offer no mark item and no rating given an episode that has not aired`() = runTest {
        createPresenter().menuItems(target(hasAired = false)).map { it.item }.shouldContainExactly(
            EpisodeMenuItem.OpenShow,
            EpisodeMenuItem.OpenSeason,
            EpisodeMenuItem.StopTracking,
        )
    }

    @Test
    fun `should not offer to open the season given the season is open`() = runTest {
        createPresenter().menuItems(target(canOpenSeason = false)).map { it.item }.shouldContainExactly(
            EpisodeMenuItem.MarkWatched,
            EpisodeMenuItem.MarkUpToHere,
            EpisodeMenuItem.MarkSeason,
            EpisodeMenuItem.OpenShow,
            EpisodeMenuItem.Rate,
            EpisodeMenuItem.StopTracking,
        )
    }

    @Test
    fun `should not offer to open the show given the show is open`() = runTest {
        createPresenter().menuItems(target(canOpenShow = false)).map { it.item }.shouldContainExactly(
            EpisodeMenuItem.MarkWatched,
            EpisodeMenuItem.MarkUpToHere,
            EpisodeMenuItem.MarkSeason,
            EpisodeMenuItem.OpenSeason,
            EpisodeMenuItem.Rate,
            EpisodeMenuItem.StopTracking,
        )
    }

    @Test
    fun `should start no links group given neither the show nor the season can be opened`() = runTest {
        createPresenter().menuItems(target(canOpenShow = false, canOpenSeason = false))
            .filter { it.startsGroup }
            .map { it.item }
            .shouldContainExactly(EpisodeMenuItem.Rate, EpisodeMenuItem.StopTracking)
    }

    @Test
    fun `should not offer to stop tracking given the show is not followed`() = runTest {
        createPresenter().menuItems(target(isShowFollowed = false)).map { it.item }.shouldContainExactly(
            EpisodeMenuItem.MarkWatched,
            EpisodeMenuItem.MarkUpToHere,
            EpisodeMenuItem.MarkSeason,
            EpisodeMenuItem.OpenShow,
            EpisodeMenuItem.OpenSeason,
            EpisodeMenuItem.Rate,
        )
    }

    @Test
    fun `should start a group at the links the rating and stop tracking given an aired episode`() = runTest {
        val items = createPresenter().menuItems(target())

        items.filter { it.startsGroup }.map { it.item }.shouldContainExactly(
            EpisodeMenuItem.OpenShow,
            EpisodeMenuItem.Rate,
            EpisodeMenuItem.StopTracking,
        )
        items.filter { it.isDestructive }.map { it.item }.shouldContainExactly(EpisodeMenuItem.StopTracking)
    }

    @Test
    fun `should not start a group at the first item given an episode that has not aired`() = runTest {
        val items = createPresenter().menuItems(target(hasAired = false))

        items.filter { it.startsGroup }.map { it.item }.shouldContainExactly(EpisodeMenuItem.StopTracking)
    }

    @Test
    fun `should name each item with the episode code given an aired unwatched episode`() = runTest {
        createPresenter().menuItems(target()).map { it.label }.shouldContainExactly(
            "Mark S01E02 watched",
            "Mark up to here",
            "Mark season watched",
            "Open show",
            "Open season",
            "Rate episode",
            "Stop Tracking",
        )
    }

    @Test
    fun `should name the unwatch item with the episode code given a watched episode`() = runTest {
        createPresenter().menuItems(target(isWatched = true)).first().label shouldBe "Mark S01E02 unwatched"
    }

    @Test
    fun `should mark the episode given mark watched is chosen while custom watch date is off`() = runTest {
        val presenter = createPresenter()

        presenter.onMenuItemClicked(target(), EpisodeMenuItem.MarkWatched)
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
    fun `should open the date sheet given mark watched is chosen while custom watch date is on`() = runTest {
        datastoreRepository.saveCustomWatchDateEnabled(true)
        val presenter = createPresenter()

        presenter.onMenuItemClicked(target(), EpisodeMenuItem.MarkWatched)
        advanceUntilIdle()

        navigator.activatedOverlays.shouldContainExactly(dateSheet(WatchDateSelectionIntent.MARK))
        episodeRepository.lastMarkEpisodeWatchedCall.shouldBeNull()
    }

    @Test
    fun `should ask to confirm given mark unwatched is chosen`() = runTest {
        assertOpensConfirmation(EpisodeMenuItem.MarkUnwatched, MarkConfirmationKind.UNWATCH)
    }

    @Test
    fun `should ask to confirm given mark up to here is chosen`() = runTest {
        assertOpensConfirmation(EpisodeMenuItem.MarkUpToHere, MarkConfirmationKind.UP_TO_EPISODE)
    }

    @Test
    fun `should ask to confirm given mark season watched is chosen`() = runTest {
        assertOpensConfirmation(EpisodeMenuItem.MarkSeason, MarkConfirmationKind.SEASON)
    }

    @Test
    fun `should open the show over the screen given open show is chosen`() = runTest {
        val navigator = TestNavigator()

        navigator.test {
            createPresenter(navigator = navigator).onMenuItemClicked(target(), EpisodeMenuItem.OpenShow)

            awaitPushToFront(ShowDetailsRoute(ShowDetailsParam(showId = SHOW_ID)))
        }
    }

    @Test
    fun `should open the season given open season is chosen`() = runTest {
        val navigator = TestNavigator()

        navigator.test {
            createPresenter(navigator = navigator).onMenuItemClicked(target(), EpisodeMenuItem.OpenSeason)

            awaitPushToFront(
                SeasonDetailsRoute(SeasonDetailsUiParam(showId = SHOW_ID, seasonId = SEASON_ID, seasonNumber = SEASON_NUMBER)),
            )
        }
    }

    @Test
    fun `should open the rating sheet given rate is chosen`() = runTest {
        createPresenter().onMenuItemClicked(target(), EpisodeMenuItem.Rate)

        navigator.activatedOverlays.shouldContainExactly(
            RatingSheetRoute(RatingSheetParam(ratingType = RatingSheetType.EPISODE, id = EPISODE_ID)),
        )
    }

    @Test
    fun `should stop tracking the show given stop tracking is chosen`() = runTest {
        val presenter = createPresenter()

        presenter.onMenuItemClicked(target(), EpisodeMenuItem.StopTracking)
        advanceUntilIdle()

        followedShowsRepository.removedShowIds.shouldContainExactly(SHOW_ID)
        presenter.message.first().shouldBeNull()
    }

    @Test
    fun `should show the library error given stop tracking fails`() = runTest {
        val presenter = createPresenter(
            followedShowsRepository = object : FollowedShowsRepository by followedShowsRepository {
                override suspend fun removeFollowedShow(showId: Long): Unit = throw IllegalStateException("remove failed")
            },
        )

        presenter.onMenuItemClicked(target(), EpisodeMenuItem.StopTracking)
        advanceUntilIdle()

        presenter.message.first()?.message shouldBe ErrorAction.UpdateLibrary.name
    }

    private suspend fun TestScope.assertOpensConfirmation(item: EpisodeMenuItem, kind: MarkConfirmationKind) {
        val presenter = createPresenter()

        presenter.onMenuItemClicked(target(isWatched = item == EpisodeMenuItem.MarkUnwatched), item)
        advanceUntilIdle()

        navigator.activatedOverlays.shouldContainExactly(
            MarkConfirmationRoute(
                MarkConfirmationParam(
                    kind = kind,
                    showId = SHOW_ID,
                    episodeId = EPISODE_ID,
                    seasonNumber = SEASON_NUMBER,
                    episodeNumber = EPISODE_NUMBER,
                ),
            ),
        )
        episodeRepository.lastMarkEpisodeWatchedCall.shouldBeNull()
    }

    @Test
    fun `should open the date sheet for another viewing given a tap on a watched episode`() = runTest {
        datastoreRepository.saveCustomWatchDateEnabled(true)
        val presenter = createPresenter()

        presenter.onCheckClicked(target(isWatched = true))
        advanceUntilIdle()

        navigator.activatedOverlays.shouldContainExactly(dateSheet(WatchDateSelectionIntent.WATCH_AGAIN))
    }

    private suspend fun TestScope.assertHoldOpensDateSheet(isWatched: Boolean, customWatchDate: Boolean) {
        datastoreRepository.saveCustomWatchDateEnabled(customWatchDate)
        val presenter = createPresenter()

        presenter.onCheckHeld(target(isWatched = isWatched))
        advanceUntilIdle()

        val intent = if (isWatched) WatchDateSelectionIntent.EDIT else WatchDateSelectionIntent.MARK
        navigator.activatedOverlays.shouldContainExactly(dateSheet(intent))
        episodeRepository.lastMarkEpisodeWatchedCall.shouldBeNull()
    }

    private fun createPresenter(
        datastoreRepository: DatastoreRepository = this.datastoreRepository,
        followedShowsRepository: FollowedShowsRepository = this.followedShowsRepository,
        navigator: Navigator = this.navigator,
    ): EpisodeTrackingPresenter = EpisodeTrackingPresenter(
        componentContext = DefaultComponentContext(lifecycle = lifecycle),
        uiMessageManager = uiMessageManager,
        navigator = navigator,
        markEpisodeWatchedInteractor = MarkEpisodeWatchedInteractor(episodeRepository, DefaultEpisodeMarkEvents()),
        shouldShowDatePickerInteractor = ShouldShowDatePickerInteractor(datastoreRepository),
        shouldPromptForRatingInteractor = ShouldPromptForRatingInteractor(
            datastoreRepository = datastoreRepository,
            subscriptionManager = FakeSubscriptionManager(),
            ratingsRepository = ratingsRepository,
        ),
        unfollowShowInteractor = UnfollowShowInteractor(
            followedShowsRepository = followedShowsRepository,
            libraryRepository = FakeLibraryRepository(),
            appScopeLauncher = FakeAppScopeLauncher(CoroutineScope(testDispatcher)),
        ),
        localizer = FakeLocalizer(),
        errorToStringMapper = ErrorToStringMapper { _, action -> action?.name ?: "none" },
        logger = FakeLogger(),
    )

    private fun target(
        isWatched: Boolean = false,
        hasAired: Boolean = true,
        isShowFollowed: Boolean = true,
        canOpenSeason: Boolean = true,
        canOpenShow: Boolean = true,
    ) = EpisodeTrackingTarget(
        showId = SHOW_ID,
        seasonId = SEASON_ID,
        episodeId = EPISODE_ID,
        seasonNumber = SEASON_NUMBER,
        episodeNumber = EPISODE_NUMBER,
        isWatched = isWatched,
        hasAired = hasAired,
        isShowFollowed = isShowFollowed,
        canOpenSeason = canOpenSeason,
        canOpenShow = canOpenShow,
    )

    private fun dateSheet(intent: WatchDateSelectionIntent) = WatchDateSelectionRoute(
        WatchDateSelectionParam(
            target = WatchDateSelectionTarget.EPISODE,
            showId = SHOW_ID,
            episodeId = EPISODE_ID,
            seasonNumber = SEASON_NUMBER,
            episodeNumber = EPISODE_NUMBER,
            intent = intent,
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
