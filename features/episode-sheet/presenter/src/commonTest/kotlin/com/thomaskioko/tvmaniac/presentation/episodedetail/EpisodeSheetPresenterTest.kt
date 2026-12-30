package com.thomaskioko.tvmaniac.presentation.episodedetail

import app.cash.turbine.test
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.destroy
import com.arkivanov.essenty.lifecycle.resume
import com.thomaskioko.tvmaniac.core.base.coroutines.FakeAppScopeLauncher
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeLogger
import com.thomaskioko.tvmaniac.core.view.ErrorToStringMapper
import com.thomaskioko.tvmaniac.data.library.testing.FakeLibraryRepository
import com.thomaskioko.tvmaniac.data.ratings.api.EpisodeRating
import com.thomaskioko.tvmaniac.data.ratings.testing.FakeRatingsRepository
import com.thomaskioko.tvmaniac.data.rewatch.testing.FakeRewatchRepository
import com.thomaskioko.tvmaniac.datastore.testing.FakeDatastoreRepository
import com.thomaskioko.tvmaniac.db.EpisodeById
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.domain.episode.DefaultEpisodeMarkEvents
import com.thomaskioko.tvmaniac.domain.episode.MarkEpisodeUnwatchedInteractor
import com.thomaskioko.tvmaniac.domain.episode.MarkWatchedAtInteractor
import com.thomaskioko.tvmaniac.domain.episode.ObserveEpisodeByIdInteractor
import com.thomaskioko.tvmaniac.domain.episode.ShouldShowDatePickerInteractor
import com.thomaskioko.tvmaniac.domain.followedshows.UnfollowShowInteractor
import com.thomaskioko.tvmaniac.domain.ratings.ObserveRatingInteractor
import com.thomaskioko.tvmaniac.domain.ratings.ShouldPromptForRatingInteractor
import com.thomaskioko.tvmaniac.domain.rewatch.ObserveEpisodeRewatchesInteractor
import com.thomaskioko.tvmaniac.domain.rewatch.WatchAgainInteractor
import com.thomaskioko.tvmaniac.episodes.api.EpisodeRepository
import com.thomaskioko.tvmaniac.episodes.testing.FakeEpisodeRepository
import com.thomaskioko.tvmaniac.espisodedetails.nav.model.EpisodeSheetParam
import com.thomaskioko.tvmaniac.followedshows.api.FollowedShowsRepository
import com.thomaskioko.tvmaniac.followedshows.api.PendingAction
import com.thomaskioko.tvmaniac.followedshows.testing.FakeFollowedShowsRepository
import com.thomaskioko.tvmaniac.i18n.testing.FakeLocalizer
import com.thomaskioko.tvmaniac.navigation.Navigator
import com.thomaskioko.tvmaniac.navigation.testing.FakeNavigator
import com.thomaskioko.tvmaniac.ratingsheet.nav.RatingSheetRoute
import com.thomaskioko.tvmaniac.ratingsheet.nav.RatingSheetType
import com.thomaskioko.tvmaniac.seasondetails.nav.SeasonDetailsRoute
import com.thomaskioko.tvmaniac.showdetails.nav.ShowDetailsRoute
import com.thomaskioko.tvmaniac.subscription.testing.FakeSubscriptionManager
import com.thomaskioko.tvmaniac.util.testing.FakeDateTimeProvider
import com.thomaskioko.tvmaniac.watchdateselection.nav.WatchDateSelectionIntent
import com.thomaskioko.tvmaniac.watchdateselection.nav.WatchDateSelectionRoute
import com.thomaskioko.tvmaniac.watchdateselection.nav.WatchDateSelectionTarget
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

internal class EpisodeSheetPresenterTest {

    private val lifecycle = LifecycleRegistry()
    private val testDispatcher = StandardTestDispatcher()
    private val appCoroutineScope = CoroutineScope(testDispatcher + SupervisorJob())
    private val episodeRepository = FakeEpisodeRepository()
    private val followedShowsRepository = FakeFollowedShowsRepository()
    private val ratingsRepository = FakeRatingsRepository()
    private val localizer = FakeLocalizer()
    private val logger = FakeLogger()

    private val navigator = FakeNavigator()
    private val datastoreRepository = FakeDatastoreRepository()
    private val rewatchRepository = FakeRewatchRepository()
    private val dateTimeProvider = FakeDateTimeProvider()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        navigator.reset()
    }

    @Test
    fun `should emit loading state given no episode data`() = runTest {
        val presenter = createPresenter()

        presenter.state.test {
            val initialState = awaitItem()
            initialState.isLoading shouldBe true
            initialState.episodeTitle shouldBe ""
        }
    }

    @Test
    fun `should emit episode user rating given rating is observed`() = runTest {
        ratingsRepository.setEpisodeRating(EpisodeRating(userRating = 7, pendingAction = PendingAction.NOTHING))

        val presenter = createPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            expectMostRecentItem().userRating shouldBe 7
        }
    }

    @Test
    fun `should navigate to rating sheet given rating clicked`() = runTest {
        val presenter = createPresenter()

        presenter.dispatch(EpisodeSheetAction.RatingClicked)
        testDispatcher.scheduler.advanceUntilIdle()

        val route = navigator.lastActivatedOverlay.shouldBeInstanceOf<RatingSheetRoute>()
        route.param.ratingType shouldBe RatingSheetType.EPISODE
        route.param.id shouldBe 1L
    }

    @Test
    fun `should open the watched date sheet given MarkWatched is dispatched`() = runTest {
        datastoreRepository.saveCustomWatchDateEnabled(true)
        episodeRepository.setEpisodeById(testEpisode(isWatched = false))

        val presenter = createPresenter()

        presenter.state.test {
            awaitItem()
            testDispatcher.scheduler.advanceUntilIdle()
            awaitItem()

            presenter.dispatch(EpisodeSheetAction.MarkWatched)
            testDispatcher.scheduler.advanceUntilIdle()

            val route = navigator.lastActivatedOverlay.shouldBeInstanceOf<WatchDateSelectionRoute>()
            route.param.target shouldBe WatchDateSelectionTarget.EPISODE
            route.param.showId shouldBe 100L
            route.param.episodeId shouldBe 1L
            route.param.seasonNumber shouldBe 1L
            route.param.episodeNumber shouldBe 1L
            route.param.intent shouldBe WatchDateSelectionIntent.MARK
            episodeRepository.lastMarkEpisodeWatchedCall.shouldBeNull()
            navigator.overlayDismissCount shouldBe 0
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should open the watched date sheet for another viewing given the episode is watched`() = runTest {
        datastoreRepository.saveCustomWatchDateEnabled(true)
        episodeRepository.setEpisodeById(testEpisode(isWatched = true))

        val presenter = createPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            presenter.dispatch(EpisodeSheetAction.MarkWatched)
            testDispatcher.scheduler.advanceUntilIdle()

            val route = navigator.lastActivatedOverlay.shouldBeInstanceOf<WatchDateSelectionRoute>()
            route.param.intent shouldBe WatchDateSelectionIntent.WATCH_AGAIN
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should mark the episode watched given MarkWatched is dispatched and custom watch date is off`() = runTest {
        episodeRepository.setEpisodeById(testEpisode(isWatched = false))

        val presenter = createPresenter()

        presenter.state.test {
            awaitItem()
            testDispatcher.scheduler.advanceUntilIdle()
            awaitItem()

            presenter.dispatch(EpisodeSheetAction.MarkWatched)
            testDispatcher.scheduler.advanceUntilIdle()

            episodeRepository.lastMarkEpisodeWatchedCall.shouldNotBeNull()
            navigator.activatedOverlays.none { it is WatchDateSelectionRoute } shouldBe true
            navigator.overlayDismissCount shouldBe 1
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should mark the episode watched on a second try given the first is cancelled`() = runTest {
        episodeRepository.setEpisodeById(testEpisode(isWatched = false))
        episodeRepository.setMarkEpisodeWatchedBehavior { throw CancellationException("cancelled") }
        val presenter = createPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            presenter.dispatch(EpisodeSheetAction.MarkWatched)
            testDispatcher.scheduler.advanceUntilIdle()
            navigator.overlayDismissCount shouldBe 0
            episodeRepository.lastMarkEpisodeWatchedCall.shouldBeNull()

            episodeRepository.setMarkEpisodeWatchedBehavior {}
            presenter.dispatch(EpisodeSheetAction.MarkWatched)
            testDispatcher.scheduler.advanceUntilIdle()

            navigator.overlayDismissCount shouldBe 1
            episodeRepository.lastMarkEpisodeWatchedCall?.episodeId shouldBe 1L
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should emit episode data given episode exists`() = runTest {
        episodeRepository.setEpisodeById(testEpisode())

        val presenter = createPresenter()

        presenter.state.test {
            awaitItem()

            testDispatcher.scheduler.advanceUntilIdle()
            val state = awaitItem()

            state.isLoading shouldBe false
            state.episodeTitle shouldBe "The Pilot"
            state.showName shouldBe "Breaking Bad"
            state.seasonEpisodeNumber shouldBe "S1E1"
            state.imageUrl shouldBe "https://image.url/episode.jpg"
            state.overview shouldBe "A chemistry teacher begins cooking meth."
            state.rating shouldBe 9.5
            state.voteCount shouldBe 1000L
            state.isWatched shouldBe false
        }
    }

    @Test
    fun `should show all actions given an unwatched episode`() = runTest {
        episodeRepository.setEpisodeById(testEpisode())

        val presenter = createPresenter()

        presenter.state.test {
            awaitItem()
            testDispatcher.scheduler.advanceUntilIdle()
            val state = awaitItem()

            state.availableActions.map { it.item } shouldContainExactly listOf(
                EpisodeSheetActionItem.MARK_WATCHED,
                EpisodeSheetActionItem.OPEN_SHOW,
                EpisodeSheetActionItem.OPEN_SEASON,
                EpisodeSheetActionItem.UNFOLLOW,
            )
        }
    }

    @Test
    fun `should ask for confirmation given MarkUnwatched is dispatched`() = runTest {
        episodeRepository.setEpisodeById(testEpisode(isWatched = true))

        val presenter = createPresenter()

        presenter.state.test {
            awaitItem()
            testDispatcher.scheduler.advanceUntilIdle()
            awaitItem()

            presenter.dispatch(EpisodeSheetAction.MarkUnwatched)
            testDispatcher.scheduler.advanceUntilIdle()

            awaitItem().removeWatchConfirmation shouldNotBe null
            episodeRepository.lastMarkEpisodeUnwatchedCall shouldBe null
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should mark episode as unwatched given RemoveWatchConfirmed is dispatched`() = runTest {
        episodeRepository.setEpisodeById(testEpisode(isWatched = true))

        val presenter = createPresenter()

        presenter.state.test {
            awaitItem()
            testDispatcher.scheduler.advanceUntilIdle()
            awaitItem()

            presenter.dispatch(EpisodeSheetAction.MarkUnwatched)
            testDispatcher.scheduler.advanceUntilIdle()
            awaitItem()

            presenter.dispatch(EpisodeSheetAction.RemoveWatchConfirmed)
            testDispatcher.scheduler.advanceUntilIdle()

            val call = episodeRepository.lastMarkEpisodeUnwatchedCall
            call shouldBe com.thomaskioko.tvmaniac.episodes.testing.MarkEpisodeUnwatchedCall(
                showId = 100L,
                episodeId = 1L,
            )
            navigator.overlayDismissCount shouldBe 1
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should remove the watch on a second try given the first is cancelled before it starts`() = runTest {
        episodeRepository.setEpisodeById(testEpisode(isWatched = true))
        val presenter = createPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            presenter.dispatch(EpisodeSheetAction.RemoveWatchConfirmed)
            appCoroutineScope.coroutineContext.cancelChildren()
            testDispatcher.scheduler.advanceUntilIdle()
            navigator.overlayDismissCount shouldBe 0
            episodeRepository.lastMarkEpisodeUnwatchedCall.shouldBeNull()

            presenter.dispatch(EpisodeSheetAction.RemoveWatchConfirmed)
            testDispatcher.scheduler.advanceUntilIdle()

            navigator.overlayDismissCount shouldBe 1
            episodeRepository.lastMarkEpisodeUnwatchedCall?.episodeId shouldBe 1L
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should keep episode watched given RemoveWatchDismissed is dispatched`() = runTest {
        episodeRepository.setEpisodeById(testEpisode(isWatched = true))

        val presenter = createPresenter()

        presenter.state.test {
            awaitItem()
            testDispatcher.scheduler.advanceUntilIdle()
            awaitItem()

            presenter.dispatch(EpisodeSheetAction.MarkUnwatched)
            testDispatcher.scheduler.advanceUntilIdle()
            awaitItem()

            presenter.dispatch(EpisodeSheetAction.RemoveWatchDismissed)
            testDispatcher.scheduler.advanceUntilIdle()

            awaitItem().removeWatchConfirmation shouldBe null
            episodeRepository.lastMarkEpisodeUnwatchedCall shouldBe null
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should navigate to show details and dismiss given OpenShow is dispatched`() = runTest {
        episodeRepository.setEpisodeById(testEpisode())

        val presenter = createPresenter()

        presenter.state.test {
            awaitItem()
            testDispatcher.scheduler.advanceUntilIdle()
            awaitItem()

            presenter.dispatch(EpisodeSheetAction.OpenShow)

            (navigator.lastNavigatedRoute as ShowDetailsRoute).param.showId shouldBe 100L
            navigator.overlayDismissCount shouldBe 1
        }
    }

    @Test
    fun `should navigate to season details and dismiss given OpenSeason is dispatched`() = runTest {
        episodeRepository.setEpisodeById(testEpisode())

        val presenter = createPresenter()

        presenter.state.test {
            awaitItem()
            testDispatcher.scheduler.advanceUntilIdle()
            awaitItem()

            presenter.dispatch(EpisodeSheetAction.OpenSeason)

            val seasonRoute = navigator.lastNavigatedRoute as SeasonDetailsRoute
            seasonRoute.param.showId shouldBe 100L
            seasonRoute.param.seasonId shouldBe 10L
            seasonRoute.param.seasonNumber shouldBe 1L
            navigator.overlayDismissCount shouldBe 1
        }
    }

    @Test
    fun `should unfollow show and dismiss given Unfollow is dispatched`() = runTest {
        episodeRepository.setEpisodeById(testEpisode())

        val presenter = createPresenter()

        presenter.state.test {
            awaitItem()
            testDispatcher.scheduler.advanceUntilIdle()
            awaitItem()

            presenter.dispatch(EpisodeSheetAction.Unfollow)
            testDispatcher.scheduler.advanceUntilIdle()

            followedShowsRepository.removedShowIds shouldContainExactly listOf(100L)
            navigator.overlayDismissCount shouldBe 1
        }
    }

    @Test
    fun `should dismiss sheet given Dismiss is dispatched`() = runTest {
        episodeRepository.setEpisodeById(testEpisode())

        val presenter = createPresenter()

        presenter.state.test {
            awaitItem()
            testDispatcher.scheduler.advanceUntilIdle()
            awaitItem()

            presenter.dispatch(EpisodeSheetAction.Dismiss)

            navigator.overlayDismissCount shouldBe 1
        }
    }

    @Test
    fun `should hide zero rating and vote count`() = runTest {
        episodeRepository.setEpisodeById(testEpisode(rating = 0.0, voteCount = 0))

        val presenter = createPresenter()

        presenter.state.test {
            awaitItem()
            testDispatcher.scheduler.advanceUntilIdle()
            val state = awaitItem()

            state.rating.shouldBeNull()
            state.voteCount.shouldBeNull()
        }
    }

    @Test
    fun `should set overview to null given blank overview`() = runTest {
        episodeRepository.setEpisodeById(testEpisode(overview = ""))

        val presenter = createPresenter()

        presenter.state.test {
            awaitItem()
            testDispatcher.scheduler.advanceUntilIdle()
            val state = awaitItem()

            state.overview.shouldBeNull()
        }
    }

    @Test
    fun `should keep the sheet open with the error and allow a retry given marking watched fails`() = runTest {
        datastoreRepository.saveQuickRateEnabled(true)
        episodeRepository.setEpisodeById(testEpisode(isWatched = false))
        episodeRepository.setMarkEpisodeWatchedBehavior { throw IllegalStateException("Couldn't mark it.") }
        val presenter = createPresenter()
        backgroundScope.launch { presenter.state.collect() }
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.dispatch(EpisodeSheetAction.MarkWatched)
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.state.value.message?.message shouldBe "Couldn't mark it."
        navigator.overlayDismissCount shouldBe 0
        navigator.activatedOverlays.shouldBeEmpty()

        episodeRepository.setMarkEpisodeWatchedBehavior {}
        presenter.dispatch(EpisodeSheetAction.MarkWatched)
        testDispatcher.scheduler.advanceUntilIdle()

        navigator.overlayDismissCount shouldBe 1
        navigator.lastActivatedOverlay.shouldBeInstanceOf<RatingSheetRoute>()
    }

    @Test
    fun `should ask for a rating given marking watched closes the sheet`() = runTest {
        datastoreRepository.saveQuickRateEnabled(true)
        episodeRepository.setEpisodeById(testEpisode(isWatched = false))
        lifecycle.resume()
        val presenter = createPresenter(
            sheetNavigator = object : Navigator by navigator {
                override fun dismissOverlay() {
                    navigator.dismissOverlay()
                    lifecycle.destroy()
                }
            },
        )
        backgroundScope.launch { presenter.state.collect() }
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.dispatch(EpisodeSheetAction.MarkWatched)
        testDispatcher.scheduler.advanceUntilIdle()

        navigator.overlayDismissCount shouldBe 1
        navigator.lastActivatedOverlay.shouldBeInstanceOf<RatingSheetRoute>()
    }

    @Test
    fun `should keep the sheet open with the error and allow a retry given removing the watch fails`() = runTest {
        var isFailing = true
        episodeRepository.setEpisodeById(testEpisode(isWatched = true))
        val presenter = createPresenter(
            episodes = object : EpisodeRepository by episodeRepository {
                override suspend fun markEpisodeAsUnwatched(showId: Long, episodeId: Long) {
                    if (isFailing) throw IllegalStateException("Couldn't remove it.")
                }
            },
        )
        backgroundScope.launch { presenter.state.collect() }
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.dispatch(EpisodeSheetAction.RemoveWatchConfirmed)
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.state.value.message?.message shouldBe "Couldn't remove it."
        navigator.overlayDismissCount shouldBe 0

        isFailing = false
        presenter.dispatch(EpisodeSheetAction.RemoveWatchConfirmed)
        testDispatcher.scheduler.advanceUntilIdle()

        navigator.overlayDismissCount shouldBe 1
    }

    @Test
    fun `should keep the sheet open with the error and allow a retry given unfollowing fails`() = runTest {
        var isFailing = true
        episodeRepository.setEpisodeById(testEpisode())
        val presenter = createPresenter(
            followedShows = object : FollowedShowsRepository by followedShowsRepository {
                override suspend fun removeFollowedShow(showId: Long) {
                    if (isFailing) throw IllegalStateException("Couldn't stop tracking.")
                    followedShowsRepository.removeFollowedShow(showId)
                }
            },
        )
        backgroundScope.launch { presenter.state.collect() }
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.dispatch(EpisodeSheetAction.Unfollow)
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.state.value.message?.message shouldBe "Couldn't stop tracking."
        navigator.overlayDismissCount shouldBe 0

        isFailing = false
        presenter.dispatch(EpisodeSheetAction.Unfollow)
        testDispatcher.scheduler.advanceUntilIdle()

        followedShowsRepository.removedShowIds shouldContainExactly listOf(100L)
        navigator.overlayDismissCount shouldBe 1
    }

    private fun createPresenter(
        appScopeLauncher: FakeAppScopeLauncher = FakeAppScopeLauncher(appCoroutineScope),
        episodes: EpisodeRepository = episodeRepository,
        followedShows: FollowedShowsRepository = followedShowsRepository,
        sheetNavigator: Navigator = navigator,
    ): EpisodeSheetPresenter {
        val dispatchers = AppCoroutineDispatchers(
            main = testDispatcher,
            io = testDispatcher,
            computation = testDispatcher,
            databaseWrite = testDispatcher,
            databaseRead = testDispatcher,
        )

        return EpisodeSheetPresenter(
            componentContext = DefaultComponentContext(lifecycle = lifecycle),
            param = EpisodeSheetParam(episodeId = 1L),
            navigator = sheetNavigator,
            observeEpisodeByIdInteractor = ObserveEpisodeByIdInteractor(episodeRepository),
            observeRatingInteractor = ObserveRatingInteractor(ratingsRepository),
            markEpisodeUnwatchedInteractor = MarkEpisodeUnwatchedInteractor(episodes, rewatchRepository),
            markWatchedAtInteractor = MarkWatchedAtInteractor(
                episodeRepository = episodes,
                rewatchRepository = rewatchRepository,
                watchAgainInteractor = WatchAgainInteractor(rewatchRepository),
                dateTimeProvider = dateTimeProvider,
                episodeMarkEvents = DefaultEpisodeMarkEvents(),
            ),
            shouldPromptForRatingInteractor = ShouldPromptForRatingInteractor(
                datastoreRepository = datastoreRepository,
                subscriptionManager = FakeSubscriptionManager(),
                ratingsRepository = ratingsRepository,
            ),
            shouldShowDatePickerInteractor = ShouldShowDatePickerInteractor(datastoreRepository),
            observeEpisodeRewatchesInteractor = ObserveEpisodeRewatchesInteractor(rewatchRepository),
            datastoreRepository = datastoreRepository,
            unfollowShowInteractor = UnfollowShowInteractor(
                followedShowsRepository = followedShows,
                libraryRepository = FakeLibraryRepository(),
                appScopeLauncher = appScopeLauncher,
            ),
            errorToStringMapper = ErrorToStringMapper { throwable, _ -> throwable.message ?: "Test error" },
            localizer = localizer,
            logger = logger,
            appScopeLauncher = appScopeLauncher,
        )
    }

    @Test
    fun `should report no play count given the episode was never watched`() = runTest {
        episodeRepository.setEpisodeById(testEpisode(isWatched = false))

        val presenter = createPresenter()

        presenter.state.test {
            awaitItem()
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().playCount.shouldBeNull()
        }
    }

    @Test
    fun `should report one play given the episode was watched once`() = runTest {
        episodeRepository.setEpisodeById(testEpisode(isWatched = true))

        val presenter = createPresenter()

        presenter.state.test {
            awaitItem()
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().playCount shouldBe 1
        }
    }

    @Test
    fun `should count every viewing given the episode was watched again`() = runTest {
        episodeRepository.setEpisodeById(testEpisode(isWatched = true))
        rewatchRepository.setRewatchesForEpisode(episodeId = 1L, rewatches = 2L)

        val presenter = createPresenter()

        presenter.state.test {
            awaitItem()
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().playCount shouldBe 3
        }
    }

    @Test
    fun `should offer removing a viewing given the episode is watched`() = runTest {
        episodeRepository.setEpisodeById(testEpisode(isWatched = true))

        val presenter = createPresenter()

        presenter.state.test {
            awaitItem()
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().availableActions.map { it.item } shouldContainExactly listOf(
                EpisodeSheetActionItem.MARK_WATCHED,
                EpisodeSheetActionItem.MARK_UNWATCHED,
                EpisodeSheetActionItem.OPEN_SHOW,
                EpisodeSheetActionItem.OPEN_SEASON,
                EpisodeSheetActionItem.UNFOLLOW,
            )
        }
    }

    @Test
    fun `should hide the watched action given the episode is watched and multiple plays are off`() = runTest {
        datastoreRepository.saveMultiplePlaysEnabled(false)
        episodeRepository.setEpisodeById(testEpisode(isWatched = true))

        val presenter = createPresenter()

        presenter.state.test {
            awaitItem()
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().availableActions.map { it.item } shouldContainExactly listOf(
                EpisodeSheetActionItem.MARK_UNWATCHED,
                EpisodeSheetActionItem.OPEN_SHOW,
                EpisodeSheetActionItem.OPEN_SEASON,
                EpisodeSheetActionItem.UNFOLLOW,
            )
        }
    }

    private fun testEpisode(
        isWatched: Boolean = false,
        rating: Double = 9.5,
        voteCount: Long = 1000L,
        overview: String = "A chemistry teacher begins cooking meth.",
    ) = EpisodeById(
        episode_id = Id(1L),
        season_id = Id(10L),
        show_id = Id(100),
        episode_number = 1L,
        title = "The Pilot",
        overview = overview,
        vote_count = voteCount,
        ratings = rating,
        image_url = "https://image.url/episode.jpg",
        runtime = 45L,
        first_aired = null,
        season_number = 1L,
        show_name = "Breaking Bad",
        is_watched = if (isWatched) 1L else 0L,
        watched_at = null,
    )
}
