package com.thomaskioko.tvmaniac.discover.presenter.upnext

import app.cash.turbine.test
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.resume
import com.arkivanov.essenty.lifecycle.stop
import com.thomaskioko.tvmaniac.core.base.coroutines.FakeAppScopeLauncher
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeLogger
import com.thomaskioko.tvmaniac.data.library.testing.FakeLibraryRepository
import com.thomaskioko.tvmaniac.data.ratings.testing.FakeRatingsRepository
import com.thomaskioko.tvmaniac.data.rewatch.testing.FakeRewatchRepository
import com.thomaskioko.tvmaniac.datastore.api.DatastoreRepository
import com.thomaskioko.tvmaniac.datastore.api.EpisodeCardStyle
import com.thomaskioko.tvmaniac.datastore.testing.FakeDatastoreRepository
import com.thomaskioko.tvmaniac.discover.presenter.model.DiscoverCardStyle
import com.thomaskioko.tvmaniac.discover.presenter.model.NextEpisodeUiModel
import com.thomaskioko.tvmaniac.domain.continuewatching.ObserveUpNextInteractor
import com.thomaskioko.tvmaniac.domain.episode.DefaultEpisodeMarkEvents
import com.thomaskioko.tvmaniac.domain.episode.MarkWatchedAtInteractor
import com.thomaskioko.tvmaniac.domain.episode.MarkWatchedAtParams
import com.thomaskioko.tvmaniac.domain.rewatch.WatchAgainInteractor
import com.thomaskioko.tvmaniac.episodedetails.nav.EpisodeDetailsParam
import com.thomaskioko.tvmaniac.episodedetails.nav.EpisodeDetailsRoute
import com.thomaskioko.tvmaniac.episodes.api.WatchedDateTarget
import com.thomaskioko.tvmaniac.episodes.testing.FakeEpisodeRepository
import com.thomaskioko.tvmaniac.episodetracking.testing.testEpisodeTrackingFactory
import com.thomaskioko.tvmaniac.espisodedetails.nav.model.EpisodeSheetParam
import com.thomaskioko.tvmaniac.espisodedetails.nav.model.EpisodeSheetRoute
import com.thomaskioko.tvmaniac.followedshows.testing.FakeFollowedShowsRepository
import com.thomaskioko.tvmaniac.i18n.StringResourceKey
import com.thomaskioko.tvmaniac.i18n.testing.FakeLocalizer
import com.thomaskioko.tvmaniac.i18n.testing.util.BaseLocalizerTest
import com.thomaskioko.tvmaniac.navigation.Navigator
import com.thomaskioko.tvmaniac.navigation.testing.FakeNavigator
import com.thomaskioko.tvmaniac.navigation.testing.TestNavigator
import com.thomaskioko.tvmaniac.navigation.testing.test
import com.thomaskioko.tvmaniac.progress.nav.UpNextRoute
import com.thomaskioko.tvmaniac.subscription.testing.FakeSubscriptionManager
import com.thomaskioko.tvmaniac.upnext.api.model.NextEpisodeWithShow
import com.thomaskioko.tvmaniac.upnext.testing.FakeUpNextRepository
import com.thomaskioko.tvmaniac.util.testing.FakeDateTimeProvider
import com.thomaskioko.tvmaniac.watchdateselection.nav.WatchDateSelectionRoute
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

class DiscoverUpNextPresenterTest : BaseLocalizerTest() {

    private val testDispatcher = StandardTestDispatcher()
    private val episodeRepository = FakeEpisodeRepository()
    private val followedShowsRepository = FakeFollowedShowsRepository()
    private val datastoreRepository = FakeDatastoreRepository()
    private val ratingsRepository = FakeRatingsRepository()
    private val subscriptionManager = FakeSubscriptionManager()
    private val dateTimeProvider = FakeDateTimeProvider()
    private val episodeMarkEvents = DefaultEpisodeMarkEvents()
    private val fakeNavigator = FakeNavigator()
    private val lifecycle = LifecycleRegistry()
    private val localizer = FakeLocalizer()
    private val rewatchRepository = FakeRewatchRepository()
    private val upNextRepository = FakeUpNextRepository()
    private val observeUpNextInteractor = ObserveUpNextInteractor(upNextRepository)

    @BeforeTest
    fun before() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `should map next episodes into state`() = runTest {
        val presenter = buildPresenter()

        presenter.state.test {
            upNextRepository.setNextEpisodesForWatchlist(nextEpisodes())

            var state = awaitItem()
            while (state.nextEpisodes.isEmpty()) {
                state = awaitItem()
            }
            state.nextEpisodes.size shouldBe 1
            state.nextEpisodes.first().showId shouldBe 1L
            state.nextEpisodes.first().episodeNumberFormatted shouldBe "S1E1"
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should open the episode on a tap and its sheet on a hold given an up next card`() = runTest {
        val testNavigator = TestNavigator()
        val presenter = buildPresenter(navigator = testNavigator)

        testNavigator.test {
            presenter.dispatch(DiscoverEpisodeClicked(episodeId = 99L))
            awaitNavigateTo(EpisodeDetailsRoute(EpisodeDetailsParam(episodeId = 99L)))

            presenter.dispatch(DiscoverEpisodeLongPressed(episodeId = 99L))
            awaitNavigateTo(EpisodeSheetRoute(EpisodeSheetParam(episodeId = 99L)))
        }
    }

    @Test
    fun `should open the up next screen given more is clicked`() = runTest {
        val testNavigator = TestNavigator()
        val presenter = buildPresenter(navigator = testNavigator)

        testNavigator.test {
            presenter.dispatch(UpNextMoreClicked)

            awaitNavigateTo(UpNextRoute)
        }
    }

    @Test
    fun `should show the date runtime and score on a card given the episode has them`() = runTest {
        dateTimeProvider.setFormatDisplayDateResult("Jan 5, 2024")

        val presenter = showOnScreen(episode().copy(firstAired = 1_704_412_800_000, rating = 8.46))

        val card = presenter.card()
        card.airDate shouldBe "Jan 5, 2024"
        dateTimeProvider.lastFormattedDate shouldBe LocalDate(2024, 1, 5)
        card.runtime shouldBe "45m"
        card.rating shouldBe 8.5
    }

    @Test
    fun `should leave the date runtime and score off a card given the episode has none`() = runTest {
        val presenter = showOnScreen(episode().copy(firstAired = null, runtime = 0L, rating = 0.0))

        val card = presenter.card()
        card.airDate.shouldBeNull()
        card.runtime.shouldBeNull()
        card.rating.shouldBeNull()
    }

    @Test
    fun `should leave the score off a card given it rounds to zero`() = runTest {
        val presenter = showOnScreen(episode().copy(rating = 0.04))

        presenter.card().rating.shouldBeNull()
    }

    @Test
    fun `should show the detailed style and its label given no style is saved`() = runTest {
        val presenter = showOnScreen(episode())

        presenter.state.value.cardStyle shouldBe DiscoverCardStyle.Detailed
        presenter.state.value.cardStyleLabel shouldBe localizer.getString(StringResourceKey.CdToggleListStyle)
    }

    @Test
    fun `should go through each style and back to the first given the style is toggled three times`() = runTest {
        val presenter = showOnScreen(episode())

        val styles = List(3) {
            presenter.dispatch(DiscoverCardStyleToggled)
            testDispatcher.scheduler.advanceUntilIdle()
            presenter.state.value.cardStyle
        }

        styles shouldBe listOf(DiscoverCardStyle.Compact, DiscoverCardStyle.Poster, DiscoverCardStyle.Detailed)
    }

    @Test
    fun `should skip no style given the style is toggled again before the first save ends`() = runTest {
        val slowRepository = object : DatastoreRepository by datastoreRepository {
            override suspend fun saveEpisodeCardStyle(style: EpisodeCardStyle) {
                delay(100)
                datastoreRepository.saveEpisodeCardStyle(style)
            }
        }
        val presenter = showOnScreen(episode(), datastoreRepository = slowRepository)

        presenter.dispatch(DiscoverCardStyleToggled)
        presenter.dispatch(DiscoverCardStyleToggled)
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.state.value.cardStyle shouldBe DiscoverCardStyle.Poster
    }

    @Test
    fun `should show the new style given show details saves one`() = runTest {
        val presenter = showOnScreen(episode())

        datastoreRepository.saveEpisodeCardStyle(EpisodeCardStyle.COMPACT)
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.state.value.cardStyle shouldBe DiscoverCardStyle.Compact
    }

    @Test
    fun `should mark the episode of the card given a tap on its check`() = runTest {
        val presenter = showOnScreen(episode())

        tapCheck(presenter)

        val call = episodeRepository.lastMarkEpisodeWatchedCall.shouldNotBeNull()
        call.showId shouldBe 1L
        call.episodeId shouldBe 99L
        call.seasonNumber shouldBe 1L
        call.episodeNumber shouldBe 1L
        fakeNavigator.activatedOverlays.shouldBeEmpty()
    }

    @Test
    fun `should open the date sheet and mark nothing given a tap while custom watch date is on`() = runTest {
        datastoreRepository.saveCustomWatchDateEnabled(true)
        val presenter = showOnScreen(episode())

        tapCheck(presenter)

        fakeNavigator.lastActivatedOverlay.shouldBeInstanceOf<WatchDateSelectionRoute>().param.episodeId shouldBe 99L
        episodeRepository.lastMarkEpisodeWatchedCall.shouldBeNull()
        presenter.card().watchedLabel.shouldBeNull()
    }

    @Test
    fun `should open the date sheet and mark nothing given the check is held`() = runTest {
        val presenter = showOnScreen(episode())

        presenter.dispatch(DiscoverEpisodeCheckLongPressed(episodeId = 99L))
        testDispatcher.scheduler.runCurrent()

        fakeNavigator.lastActivatedOverlay.shouldBeInstanceOf<WatchDateSelectionRoute>().param.episodeId shouldBe 99L
        episodeRepository.lastMarkEpisodeWatchedCall.shouldBeNull()
    }

    @Test
    fun `should keep the card green for 800 milliseconds and then show the next episode given an episode is marked`() = runTest {
        val presenter = showOnScreen(episode())
        episodeRepository.setMarkEpisodeWatchedBehavior { showEpisodes(nextEpisode()) }

        tapCheck(presenter)
        testDispatcher.scheduler.advanceTimeBy(799)

        presenter.card().episodeId shouldBe 99L
        presenter.card().watchedLabel shouldBe "Watched S01E01 · Pilot"

        testDispatcher.scheduler.advanceTimeBy(1)
        testDispatcher.scheduler.runCurrent()

        presenter.card().episodeId shouldBe 100L
        presenter.card().watchedLabel.shouldBeNull()
    }

    @Test
    fun `should list the episode as updating given its mark is saving`() = runTest {
        val save = CompletableDeferred<Unit>()
        val presenter = showOnScreen(episode())
        episodeRepository.setMarkEpisodeWatchedBehavior { save.await() }

        tapCheck(presenter)

        presenter.state.value.updatingEpisodeIds shouldBe setOf(99L)

        save.complete(Unit)
        testDispatcher.scheduler.runCurrent()

        presenter.state.value.updatingEpisodeIds.shouldBeEmpty()
    }

    @Test
    fun `should set the card back given the save of the mark fails`() = runTest {
        val save = CompletableDeferred<Unit>()
        val presenter = showOnScreen(episode())
        episodeRepository.setMarkEpisodeWatchedBehavior { save.await() }

        tapCheck(presenter)

        presenter.card().watchedLabel.shouldNotBeNull()

        save.completeExceptionally(IllegalStateException("save failed"))
        testDispatcher.scheduler.runCurrent()

        presenter.card().episodeId shouldBe 99L
        presenter.card().watchedLabel.shouldBeNull()
        presenter.state.value.updatingEpisodeIds.shouldBeEmpty()
    }

    @Test
    fun `should mark one episode given the check is tapped twice 150 milliseconds apart`() = runTest {
        var saves = 0
        val presenter = showOnScreen(episode())
        episodeRepository.setMarkEpisodeWatchedBehavior {
            saves++
            showEpisodes(nextEpisode())
        }

        tapCheck(presenter)
        testDispatcher.scheduler.advanceTimeBy(150)
        tapCheck(presenter)

        saves shouldBe 1
    }

    @Test
    fun `should turn the card green and then show the next episode given the episode sheet marks it in the poster style`() = runTest {
        datastoreRepository.saveEpisodeCardStyle(EpisodeCardStyle.POSTER)
        val presenter = showOnScreen(episode())
        episodeRepository.setMarkEpisodeWatchedBehavior { showEpisodes(nextEpisode()) }

        markFromTheEpisodeSheet()
        testDispatcher.scheduler.advanceTimeBy(799)

        presenter.state.value.cardStyle shouldBe DiscoverCardStyle.Poster
        presenter.card().watchedLabel shouldBe "Watched S01E01 · Pilot"

        testDispatcher.scheduler.advanceTimeBy(1)
        testDispatcher.scheduler.runCurrent()

        presenter.card().episodeId shouldBe 100L
        presenter.card().watchedLabel.shouldBeNull()
    }

    @Test
    fun `should take the card off the row after the green wait given the last episode of the show is marked`() = runTest {
        val presenter = showOnScreen(episode())
        episodeRepository.setMarkEpisodeWatchedBehavior { showEpisodes() }

        tapCheck(presenter)
        testDispatcher.scheduler.advanceTimeBy(799)

        presenter.card().watchedLabel.shouldNotBeNull()

        testDispatcher.scheduler.advanceTimeBy(1)
        testDispatcher.scheduler.runCurrent()

        presenter.state.value.nextEpisodes.shouldBeEmpty()
    }

    @Test
    fun `should show the next episode in the same place given a card in the middle of the row is marked`() = runTest {
        val first = episode().copy(showId = 2L, episodeId = 200L, lastWatchedAt = 30L)
        val marked = episode().copy(lastWatchedAt = 20L)
        val last = episode().copy(showId = 3L, episodeId = 300L, lastWatchedAt = 10L)
        val presenter = showOnScreen(first, marked, last)
        val next = nextEpisode().copy(lastWatchedAt = 40L)
        episodeRepository.setMarkEpisodeWatchedBehavior { showEpisodes(first, next, last) }

        tapCheck(presenter)
        testDispatcher.scheduler.advanceTimeBy(800)
        testDispatcher.scheduler.runCurrent()

        presenter.episodeIds() shouldBe listOf(200L, 100L, 300L)
    }

    @Test
    fun `should sort the row again given the viewer leaves Discover and comes back after a mark`() = runTest {
        val first = episode().copy(showId = 2L, episodeId = 200L, lastWatchedAt = 30L)
        val marked = episode().copy(lastWatchedAt = 20L)
        val presenter = showOnScreen(first, marked)
        lifecycle.resume()
        episodeRepository.setMarkEpisodeWatchedBehavior { showEpisodes(first, nextEpisode().copy(lastWatchedAt = 40L)) }
        tapCheck(presenter)
        testDispatcher.scheduler.advanceTimeBy(800)
        testDispatcher.scheduler.runCurrent()

        lifecycle.stop()
        testDispatcher.scheduler.runCurrent()
        lifecycle.resume()
        testDispatcher.scheduler.runCurrent()

        presenter.episodeIds() shouldBe listOf(100L, 200L)
    }

    @Test
    fun `should put a new show at its sorted place given the row keeps its order`() = runTest {
        val first = episode().copy(showId = 2L, episodeId = 200L, lastWatchedAt = 30L)
        val second = episode().copy(lastWatchedAt = 20L)
        val presenter = showOnScreen(first, second)

        showEpisodes(first, second, episode().copy(showId = 3L, episodeId = 300L, lastWatchedAt = 40L))
        testDispatcher.scheduler.runCurrent()

        presenter.episodeIds() shouldBe listOf(300L, 200L, 99L)
    }

    @Test
    fun `should sort the row again given the sort changes`() = runTest {
        val first = episode().copy(showId = 2L, episodeId = 200L, lastWatchedAt = 30L, firstAired = 1L)
        val second = episode().copy(lastWatchedAt = 20L, firstAired = 2L)
        val presenter = showOnScreen(first, second)

        upNextRepository.saveUpNextSortOption("AIR_DATE")
        testDispatcher.scheduler.runCurrent()

        presenter.episodeIds() shouldBe listOf(99L, 200L)
    }

    private fun tapCheck(presenter: DiscoverUpNextPresenter) {
        presenter.dispatch(DiscoverEpisodeCheckClicked(episodeId = 99L))
        testDispatcher.scheduler.runCurrent()
    }

    private fun TestScope.markFromTheEpisodeSheet() {
        val interactor = MarkWatchedAtInteractor(
            episodeRepository = episodeRepository,
            rewatchRepository = rewatchRepository,
            watchAgainInteractor = WatchAgainInteractor(rewatchRepository),
            dateTimeProvider = dateTimeProvider,
            episodeMarkEvents = episodeMarkEvents,
        )
        launch {
            interactor.executeSync(
                MarkWatchedAtParams(
                    target = WatchedDateTarget.EPISODE,
                    showId = 1L,
                    episodeId = 99L,
                    seasonNumber = 1L,
                    episodeNumber = 1L,
                ),
            )
        }
        testDispatcher.scheduler.runCurrent()
    }

    private fun nextEpisode(): NextEpisodeWithShow = episode().copy(episodeId = 100L, episodeNumber = 2L)

    private fun showOnScreen(
        vararg episodes: NextEpisodeWithShow,
        datastoreRepository: DatastoreRepository = this.datastoreRepository,
    ): DiscoverUpNextPresenter {
        showEpisodes(*episodes)
        val presenter = buildPresenter(datastoreRepository = datastoreRepository)
        testDispatcher.scheduler.advanceUntilIdle()
        return presenter
    }

    private fun showEpisodes(vararg episodes: NextEpisodeWithShow) {
        upNextRepository.setNextEpisodesForWatchlist(episodes.toList())
    }

    private fun DiscoverUpNextPresenter.episodeIds(): List<Long> = state.value.nextEpisodes.map { it.episodeId }

    private fun DiscoverUpNextPresenter.card(): NextEpisodeUiModel = state.value.nextEpisodes.single()

    private fun buildPresenter(
        navigator: Navigator = fakeNavigator,
        datastoreRepository: DatastoreRepository = this.datastoreRepository,
    ): DiscoverUpNextPresenter = DiscoverUpNextPresenter(
        componentContext = DefaultComponentContext(lifecycle = lifecycle),
        navigator = navigator,
        datastoreRepository = datastoreRepository,
        localizer = localizer,
        dateTimeProvider = dateTimeProvider,
        episodeMarkEvents = episodeMarkEvents,
        observeUpNextInteractor = observeUpNextInteractor,
        episodeTrackingFactory = testEpisodeTrackingFactory(
            navigator = navigator,
            episodeRepository = episodeRepository,
            datastoreRepository = datastoreRepository,
            ratingsRepository = ratingsRepository,
            subscriptionManager = subscriptionManager,
            followedShowsRepository = followedShowsRepository,
            libraryRepository = FakeLibraryRepository(),
            appScopeLauncher = FakeAppScopeLauncher(scope = CoroutineScope(testDispatcher)),
            localizer = localizer,
            errorToStringMapper = { throwable, _ -> throwable.message ?: "Test error" },
            logger = FakeLogger(),
            episodeMarkEvents = episodeMarkEvents,
        ),
    ).also { lifecycle.resume() }

    private fun episode(): NextEpisodeWithShow = nextEpisodes().single()

    private fun nextEpisodes() = listOf(
        NextEpisodeWithShow(
            showId = 1L,
            showName = "Test Show",
            showPoster = "/poster.jpg",
            showStatus = "Ended",
            showYear = "2024",
            episodeId = 99L,
            episodeName = "Pilot",
            seasonId = 2L,
            seasonNumber = 1L,
            episodeNumber = 1L,
            runtime = 45L,
            stillPath = "/still.jpg",
            overview = "Overview",
            seasonCount = 2,
            episodeCount = 12,
            watchedCount = 0,
            totalCount = 10,
        ),
    )
}
