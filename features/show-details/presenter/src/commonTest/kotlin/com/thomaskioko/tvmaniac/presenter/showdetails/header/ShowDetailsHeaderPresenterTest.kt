package com.thomaskioko.tvmaniac.presenter.showdetails.header

import app.cash.turbine.test
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.destroy
import com.arkivanov.essenty.lifecycle.resume
import com.thomaskioko.root.nav.NotificationRationale
import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.accountmanager.testing.FakeAccountManager
import com.thomaskioko.tvmaniac.accountmanager.testing.FakeProviderFeatures
import com.thomaskioko.tvmaniac.core.base.coroutines.FakeAppScopeLauncher
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeLogger
import com.thomaskioko.tvmaniac.core.notifications.testing.FakeNotificationManager
import com.thomaskioko.tvmaniac.core.view.ErrorToStringMapper
import com.thomaskioko.tvmaniac.data.library.testing.FakeLibraryRepository
import com.thomaskioko.tvmaniac.data.ratings.api.ShowRating
import com.thomaskioko.tvmaniac.data.ratings.testing.FakeRatingsRepository
import com.thomaskioko.tvmaniac.data.rewatch.api.OpenRewatchSession
import com.thomaskioko.tvmaniac.data.rewatch.api.RewatchStatus
import com.thomaskioko.tvmaniac.data.rewatch.testing.FakeRewatchRepository
import com.thomaskioko.tvmaniac.data.showdetails.api.ShowDetailsRepository
import com.thomaskioko.tvmaniac.data.showdetails.testing.FakeShowDetailsRepository
import com.thomaskioko.tvmaniac.data.watchproviders.testing.FakeWatchProviderRepository
import com.thomaskioko.tvmaniac.datastore.testing.FakeDatastoreRepository
import com.thomaskioko.tvmaniac.db.TvshowDetails
import com.thomaskioko.tvmaniac.domain.episode.DefaultEpisodeMarkEvents
import com.thomaskioko.tvmaniac.domain.episode.MarkWatchedAtInteractor
import com.thomaskioko.tvmaniac.domain.episode.ObserveEpisodesToMarkCountInteractor
import com.thomaskioko.tvmaniac.domain.episode.ShouldShowDatePickerInteractor
import com.thomaskioko.tvmaniac.domain.followedshows.UnfollowShowInteractor
import com.thomaskioko.tvmaniac.domain.lists.ObserveListsForShowInteractor
import com.thomaskioko.tvmaniac.domain.notifications.interactor.ScheduleEpisodeNotificationsInteractor
import com.thomaskioko.tvmaniac.domain.notifications.interactor.SyncCalendarInteractor
import com.thomaskioko.tvmaniac.domain.ratings.ObserveCommunityRatingInteractor
import com.thomaskioko.tvmaniac.domain.ratings.ObserveRatingInteractor
import com.thomaskioko.tvmaniac.domain.ratings.RefreshCommunityRatingInteractor
import com.thomaskioko.tvmaniac.domain.rewatch.ObserveRewatchStatusInteractor
import com.thomaskioko.tvmaniac.domain.rewatch.StartRewatchSessionInteractor
import com.thomaskioko.tvmaniac.domain.rewatch.WatchAgainInteractor
import com.thomaskioko.tvmaniac.domain.showdetails.FollowShowInteractor
import com.thomaskioko.tvmaniac.domain.showdetails.ObservableShowDetailsInteractor
import com.thomaskioko.tvmaniac.domain.showdetails.ShowDetailsInteractor
import com.thomaskioko.tvmaniac.domain.showdetails.SyncShowMetadataInteractor
import com.thomaskioko.tvmaniac.episodes.api.model.ShowWatchProgress
import com.thomaskioko.tvmaniac.episodes.testing.FakeEpisodeRepository
import com.thomaskioko.tvmaniac.followedshows.api.PendingAction
import com.thomaskioko.tvmaniac.followedshows.testing.FakeFollowedShowsRepository
import com.thomaskioko.tvmaniac.i18n.StringResourceKey
import com.thomaskioko.tvmaniac.i18n.testing.FakeLocalizer
import com.thomaskioko.tvmaniac.i18n.testing.util.BaseLocalizerTest
import com.thomaskioko.tvmaniac.lists.api.UserList
import com.thomaskioko.tvmaniac.lists.testing.FakeListRepository
import com.thomaskioko.tvmaniac.navigation.testing.FakeNavigator
import com.thomaskioko.tvmaniac.presenter.showdetails.tvShowDetails
import com.thomaskioko.tvmaniac.ratingsheet.nav.RatingSheetRoute
import com.thomaskioko.tvmaniac.ratingsheet.nav.RatingSheetType
import com.thomaskioko.tvmaniac.seasondetails.testing.FakeSeasonDetailsRepository
import com.thomaskioko.tvmaniac.showlist.nav.ShowListRoute
import com.thomaskioko.tvmaniac.util.testing.FakeDateTimeProvider
import com.thomaskioko.tvmaniac.util.testing.FakeFormatterUtil
import com.thomaskioko.tvmaniac.watchdateselection.nav.WatchDateSelectionRoute
import com.thomaskioko.tvmaniac.watchdateselection.nav.WatchDateSelectionTarget
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.withIndex
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.seconds

internal class ShowDetailsHeaderPresenterTest : BaseLocalizerTest() {

    private val testDispatcher = StandardTestDispatcher()
    private val appCoroutineScope = CoroutineScope(testDispatcher + SupervisorJob())
    private val dispatchers = AppCoroutineDispatchers(
        main = testDispatcher,
        io = testDispatcher,
        computation = testDispatcher,
        databaseWrite = testDispatcher,
        databaseRead = testDispatcher,
    )

    private val showDetailsRepository = FakeShowDetailsRepository()
    private val seasonDetailsRepository = FakeSeasonDetailsRepository()
    private val watchProvidersRepository = FakeWatchProviderRepository()
    private val followedShowsRepository = FakeFollowedShowsRepository()
    private val libraryRepository = FakeLibraryRepository()
    private val ratingsRepository = FakeRatingsRepository()
    private val episodeRepository = FakeEpisodeRepository()
    private val datastoreRepository = FakeDatastoreRepository()
    private val notificationManager = FakeNotificationManager()
    private val accountManager = FakeAccountManager()
    private val listRepository = FakeListRepository()
    private val rewatchRepository = FakeRewatchRepository()
    private val localizer = FakeLocalizer()
    private val formatterUtil = FakeFormatterUtil()
    private val dateTimeProvider = FakeDateTimeProvider()
    private val navigator = FakeNavigator()

    private val isAnsweringRequests = MutableStateFlow(true)
    private val isDeliveringSavedChanges = MutableStateFlow(true)
    private val isShowSaved = MutableStateFlow(true)
    private val detailsObserverCount = MutableStateFlow(0)
    private val heldShowDetailsRepository = object : ShowDetailsRepository by showDetailsRepository {
        override suspend fun fetchShowDetails(id: Long, forceRefresh: Boolean) {
            isAnsweringRequests.first { it }
            showDetailsRepository.fetchShowDetails(id, forceRefresh)
        }

        override fun observeShowDetails(id: Long): Flow<TvshowDetails> =
            showDetailsRepository.observeShowDetails(id).withIndex().map { (index, details) ->
                isShowSaved.first { it }
                if (index > 0) isDeliveringSavedChanges.first { it }
                details
            }
                .onStart { detailsObserverCount.update { it + 1 } }
                .onCompletion { detailsObserverCount.update { it - 1 } }
    }

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        notificationManager.reset()
        showDetailsRepository.setShowDetailsResult(tvShowDetails)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `should map show details and localized status given details are available`() = runTest {
        showDetailsRepository.setShowDetailsResult(tvShowDetails)

        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.tmdbId shouldBe 84958L
            state.title shouldBe "Loki"
            state.year shouldBe "2021-06-09"
            state.language shouldBe "en"
            state.votes shouldBe 1L
            state.rating shouldBe 8.0
            state.isInLibrary shouldBe false
            state.genres shouldBe persistentListOf("Action", "Adventure", "Sci-Fi")
            state.status shouldBe localizer.getString(StringResourceKey.LabelLibraryStatusEnded)
        }
    }

    @Test
    fun `should add show to library given follow clicked and show is not in library`() = runTest {
        val presenter = buildPresenter()
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.dispatch(ShowDetailsFollowClicked(isInLibrary = false))
        testDispatcher.scheduler.advanceUntilIdle()

        followedShowsRepository.addedShowIds shouldContainExactly listOf(SHOW_ID)
    }

    @Test
    fun `should fetch the seasons before the calendar given follow clicked and show is not in library`() = runTest {
        seasonDetailsRepository.setSyncBehavior { delay(1.seconds) }
        var showIdsFetchedBeforeCalendar = emptyList<Long>()
        episodeRepository.setSyncUpcomingEpisodesBehavior {
            showIdsFetchedBeforeCalendar = seasonDetailsRepository.getSyncedShowIds()
        }
        val presenter = buildPresenter()
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.dispatch(ShowDetailsFollowClicked(isInLibrary = false))
        testDispatcher.scheduler.advanceUntilIdle()

        showIdsFetchedBeforeCalendar shouldBe listOf(SHOW_ID)
    }

    @Test
    fun `should sync the calendar given the user leaves the screen while the seasons are fetched`() = runTest {
        seasonDetailsRepository.setSyncBehavior { delay(1.seconds) }
        var calendarSyncCount = 0
        episodeRepository.setSyncUpcomingEpisodesBehavior { calendarSyncCount++ }
        val lifecycle = LifecycleRegistry()
        val presenter = buildPresenter(lifecycle = lifecycle)
        lifecycle.resume()
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.dispatch(ShowDetailsFollowClicked(isInLibrary = false))
        testDispatcher.scheduler.runCurrent()
        lifecycle.destroy()
        testDispatcher.scheduler.advanceUntilIdle()

        calendarSyncCount shouldBe 1
    }

    @Test
    fun `should remove show from library given follow clicked and show is in library`() = runTest {
        val presenter = buildPresenter()
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.dispatch(ShowDetailsFollowClicked(isInLibrary = true))
        testDispatcher.scheduler.advanceUntilIdle()

        followedShowsRepository.removedShowIds shouldContainExactly listOf(SHOW_ID)
    }

    @Test
    fun `should upload the removal given the user unfollows the show`() = runTest {
        val presenter = buildPresenter()
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.dispatch(ShowDetailsFollowClicked(isInLibrary = true))
        testDispatcher.scheduler.advanceUntilIdle()

        libraryRepository.syncPendingFollowedShowsInvocations() shouldBe 1
    }

    @Test
    fun `should expose isInList true and listed label given show belongs to a list`() = runTest {
        listRepository.setListsForShow(
            listOf(traktList(isShowInList = true)),
        )

        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            val state = expectMostRecentItem()
            state.isInList shouldBe true
            state.listActionLabel shouldBe localizer.getString(StringResourceKey.BtnInList)
        }
    }

    @Test
    fun `should expose isInList false and add label given show belongs to no list`() = runTest {
        listRepository.setListsForShow(
            listOf(traktList(isShowInList = false)),
        )

        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            val state = expectMostRecentItem()
            state.isInList shouldBe false
            state.listActionLabel shouldBe localizer.getString(StringResourceKey.BtnAddToList)
        }
    }

    @Test
    fun `should refresh show details given auth state changes to logged in`() = runTest {
        val presenter = buildPresenter()
        testDispatcher.scheduler.advanceUntilIdle()
        showDetailsRepository.clearInvocations()

        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        testDispatcher.scheduler.advanceUntilIdle()

        val invocation = showDetailsRepository.fetchInvocations().last()
        invocation.id shouldBe SHOW_ID
        invocation.forceRefresh shouldBe true
    }

    @Test
    fun `should activate show list overlay given open show list dispatched with no account`() = runTest {
        accountManager.setActiveProvider(null)

        val presenter = buildPresenter()
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.dispatch(ShowDetailsOpenShowList)

        navigator.lastActivatedOverlay.shouldBeInstanceOf<ShowListRoute>()
    }

    @Test
    fun `should activate show list overlay given open show list dispatched with a Simkl session`() = runTest {
        accountManager.setActiveProvider(SyncProviderSource.SIMKL)

        val presenter = buildPresenter()
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.dispatch(ShowDetailsOpenShowList)

        navigator.lastActivatedOverlay.shouldBeInstanceOf<ShowListRoute>()
    }

    @Test
    fun `should return no rewatches given the show has none`() = runTest {
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().rewatchCount shouldBe 0
        }
    }

    @Test
    fun `should return the finished count given the show has past rewatches`() = runTest {
        rewatchRepository.setRewatchStatusForShow(SHOW_ID, RewatchStatus(finishedCount = 2))

        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().rewatchCount shouldBe 2
        }
    }

    @Test
    fun `should offer watch again given the show is followed and multiple plays are on`() = runTest {
        showDetailsRepository.setShowDetailsResult(tvShowDetails.copy(in_library = 1))

        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().canWatchAgain shouldBe true
        }
    }

    @Test
    fun `should hide watch again given multiple plays are off`() = runTest {
        datastoreRepository.saveMultiplePlaysEnabled(false)

        showDetailsRepository.setShowDetailsResult(tvShowDetails.copy(in_library = 1))

        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().canWatchAgain shouldBe false
        }
    }

    @Test
    fun `should hide watch again given a rewatch is already under way`() = runTest {
        showDetailsRepository.setShowDetailsResult(tvShowDetails.copy(in_library = 1))
        rewatchRepository.setRewatchStatusForShow(
            SHOW_ID,
            RewatchStatus(
                finishedCount = 1,
                openSession = OpenRewatchSession(id = 1, watchedEpisodes = 2, airedEpisodes = 10),
            ),
        )

        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().canWatchAgain shouldBe false
        }
    }

    @Test
    fun `should open the menu given more is clicked`() = runTest {
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            presenter.dispatch(ShowDetailsMoreClicked)
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().showMoreSheet shouldBe true
        }
    }

    @Test
    fun `should ask before starting given watch again is clicked`() = runTest {
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            presenter.dispatch(WatchAgainClicked)
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.showWatchAgainConfirmation shouldBe true
            state.showMoreSheet shouldBe false
        }
        rewatchRepository.openSessionForShow(SHOW_ID).shouldBeNull()
    }

    @Test
    fun `should open a session given watch again is confirmed`() = runTest {
        val presenter = buildPresenter()
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.dispatch(WatchAgainClicked)
        presenter.dispatch(WatchAgainConfirmed)
        testDispatcher.scheduler.advanceUntilIdle()

        rewatchRepository.openSessionForShow(SHOW_ID).shouldNotBeNull()
    }

    @Test
    fun `should open no session given watch again is dismissed`() = runTest {
        val presenter = buildPresenter()
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.dispatch(WatchAgainClicked)
        presenter.dispatch(WatchAgainDismissed)
        testDispatcher.scheduler.advanceUntilIdle()

        rewatchRepository.openSessionForShow(SHOW_ID).shouldBeNull()
    }

    @Test
    fun `should offer marking only the aired episodes given the show has more that have not aired`() = runTest {
        showDetailsRepository.setShowDetailsResult(tvShowDetails.copy(in_library = 1))
        episodeRepository.setShowWatchProgress(ShowWatchProgress(SHOW_ID, watchedCount = 2, totalCount = 10))
        episodeRepository.setUnwatchedCountInPreviousSeasons(3L)

        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.canMarkShowWatched shouldBe true
            state.unwatchedEpisodeCount shouldBe 3
        }
    }

    @Test
    fun `should hide marking the show given each unwatched episode has not aired`() = runTest {
        showDetailsRepository.setShowDetailsResult(tvShowDetails.copy(in_library = 1))
        episodeRepository.setShowWatchProgress(ShowWatchProgress(SHOW_ID, watchedCount = 2, totalCount = 10))
        episodeRepository.setUnwatchedCountInPreviousSeasons(0L)

        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().canMarkShowWatched shouldBe false
        }
    }

    @Test
    fun `should update the number of episodes to mark given an episode is watched while the page is open`() = runTest {
        showDetailsRepository.setShowDetailsResult(tvShowDetails.copy(in_library = 1))
        episodeRepository.setUnwatchedCountInPreviousSeasons(3L)

        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            expectMostRecentItem().unwatchedEpisodeCount shouldBe 3

            episodeRepository.setUnwatchedCountInPreviousSeasons(2L)
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().unwatchedEpisodeCount shouldBe 2
        }
    }

    @Test
    fun `should hide marking the show given a rewatch is already under way`() = runTest {
        showDetailsRepository.setShowDetailsResult(tvShowDetails.copy(in_library = 1))
        episodeRepository.setUnwatchedCountInPreviousSeasons(8L)
        rewatchRepository.setRewatchStatusForShow(
            SHOW_ID,
            RewatchStatus(
                finishedCount = 1,
                openSession = OpenRewatchSession(id = 1, watchedEpisodes = 2, airedEpisodes = 10),
            ),
        )

        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().canMarkShowWatched shouldBe false
        }
    }

    @Test
    fun `should ask before marking given mark show watched is clicked`() = runTest {
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            presenter.dispatch(MarkShowWatchedClicked)
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.showMarkShowWatchedConfirmation shouldBe true
            state.showMoreSheet shouldBe false
        }
        navigator.lastActivatedOverlay.shouldBeNull()
    }

    @Test
    fun `should open the watch date sheet given mark show watched is confirmed`() = runTest {
        datastoreRepository.saveCustomWatchDateEnabled(true)
        val presenter = buildPresenter()
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.dispatch(MarkShowWatchedClicked)
        presenter.dispatch(MarkShowWatchedConfirmed)
        testDispatcher.scheduler.advanceUntilIdle()

        val route = navigator.lastActivatedOverlay.shouldBeInstanceOf<WatchDateSelectionRoute>()
        route.param.target shouldBe WatchDateSelectionTarget.SHOW
        route.param.showId shouldBe SHOW_ID
    }

    @Test
    fun `should mark the show watched given confirmed and custom watch date is off`() = runTest {
        val presenter = buildPresenter()
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.dispatch(MarkShowWatchedClicked)
        presenter.dispatch(MarkShowWatchedConfirmed)
        testDispatcher.scheduler.advanceUntilIdle()

        episodeRepository.lastMarkShowWatchedCall.shouldNotBeNull().showId shouldBe SHOW_ID
        navigator.lastActivatedOverlay.shouldBeNull()
    }

    @Test
    fun `should open nothing given mark show watched is dismissed`() = runTest {
        val presenter = buildPresenter()
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.dispatch(MarkShowWatchedClicked)
        presenter.dispatch(MarkShowWatchedDismissed)
        testDispatcher.scheduler.advanceUntilIdle()

        navigator.lastActivatedOverlay.shouldBeNull()
    }

    @Test
    fun `should show the logo and the textless poster given the artwork is checked`() = runTest {
        showDetailsRepository.setShowDetailsResult(checkedShowDetails)

        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.logoImageUrl shouldBe LOGO_URL
            state.headerImageUrl shouldBe TEXTLESS_POSTER_URL
        }
    }

    @Test
    fun `should show the backdrop given the checked artwork has no textless poster`() = runTest {
        showDetailsRepository.setShowDetailsResult(checkedShowDetails.copy(textless_poster_path = null))

        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().headerImageUrl shouldBe BACKDROP_URL
        }
    }

    @Test
    fun `should show the backdrop given the artwork is not checked and the request fails`() = runTest {
        showDetailsRepository.setShowDetailsResult(uncheckedShowDetails)
        showDetailsRepository.setFetchError(IllegalStateException("No connection"))

        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().headerImageUrl shouldBe BACKDROP_URL
        }
    }

    @Test
    fun `should show no header image given the artwork is not checked and show details are loading`() = runTest {
        showDetailsRepository.setShowDetailsResult(uncheckedShowDetails)
        isAnsweringRequests.value = false

        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.runCurrent()

            val state = expectMostRecentItem()
            state.title shouldBe "Loki"
            state.headerImageUrl.shouldBeNull()
        }
    }

    @Test
    fun `should keep the placeholder until the checked artwork arrives given the request succeeds first`() = runTest {
        showDetailsRepository.setShowDetailsResult(uncheckedShowDetails)
        isAnsweringRequests.value = false
        isDeliveringSavedChanges.value = false

        val presenter = buildPresenter()

        presenter.state.map { it.headerImageUrl }.distinctUntilChanged().test {
            testDispatcher.scheduler.runCurrent()
            awaitItem().shouldBeNull()

            showDetailsRepository.setShowDetailsResult(checkedShowDetails)
            isAnsweringRequests.value = true
            testDispatcher.scheduler.runCurrent()
            expectNoEvents()

            isDeliveringSavedChanges.value = true
            testDispatcher.scheduler.runCurrent()
            awaitItem() shouldBe TEXTLESS_POSTER_URL
        }
    }

    @Test
    fun `should show the textless poster given the request fails after the artwork was checked`() = runTest {
        showDetailsRepository.setShowDetailsResult(checkedShowDetails)
        showDetailsRepository.setFetchError(IllegalStateException("No connection"))

        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().headerImageUrl shouldBe TEXTLESS_POSTER_URL
        }
    }

    @Test
    fun `should keep the backdrop until the artwork is checked given a refresh after a failed request`() = runTest {
        showDetailsRepository.setShowDetailsResult(uncheckedShowDetails)
        showDetailsRepository.setFetchError(IllegalStateException("No connection"))

        val presenter = buildPresenter()

        presenter.state.map { it.headerImageUrl }.distinctUntilChanged().test {
            testDispatcher.scheduler.advanceUntilIdle()
            expectMostRecentItem() shouldBe BACKDROP_URL

            showDetailsRepository.setFetchError(null)
            isAnsweringRequests.value = false
            isDeliveringSavedChanges.value = false
            presenter.refresh()
            testDispatcher.scheduler.runCurrent()
            expectNoEvents()

            showDetailsRepository.setShowDetailsResult(checkedShowDetails)
            isAnsweringRequests.value = true
            testDispatcher.scheduler.runCurrent()
            expectNoEvents()

            isDeliveringSavedChanges.value = true
            testDispatcher.scheduler.runCurrent()
            awaitItem() shouldBe TEXTLESS_POSTER_URL
        }
    }

    @Test
    fun `should not bring the placeholder back given watch again is confirmed`() = runTest {
        showDetailsRepository.setShowDetailsResult(uncheckedShowDetails.copy(in_library = 1))
        showDetailsRepository.setFetchError(IllegalStateException("No connection"))
        val rewatchStart = CompletableDeferred<Unit>()
        rewatchRepository.setOpenSessionForShowBehavior { rewatchStart.await() }

        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            expectMostRecentItem().headerImageUrl shouldBe BACKDROP_URL

            presenter.dispatch(WatchAgainClicked)
            presenter.dispatch(WatchAgainConfirmed)
            testDispatcher.scheduler.runCurrent()

            val state = expectMostRecentItem()
            state.isRefreshing shouldBe true
            state.headerImageUrl shouldBe BACKDROP_URL
        }
    }

    @Test
    fun `should show the backdrop given the request succeeds and leaves the artwork unchecked`() = runTest {
        showDetailsRepository.setShowDetailsResult(uncheckedShowDetails)

        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().headerImageUrl shouldBe BACKDROP_URL
        }
    }

    @Test
    fun `should not add observers of the details given each retry fails and the show is not saved`() = runTest {
        isShowSaved.value = false
        showDetailsRepository.setFetchError(IllegalStateException("No connection"))

        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            val observerCount = detailsObserverCount.value

            repeat(3) {
                presenter.refresh()
                testDispatcher.scheduler.advanceUntilIdle()
            }

            detailsObserverCount.value shouldBe observerCount
            cancelAndIgnoreRemainingEvents()
        }
    }

    private fun buildPresenter(
        forceRefresh: Boolean = false,
        lifecycle: LifecycleRegistry = LifecycleRegistry(),
    ): ShowDetailsHeaderPresenter {
        val notificationRationale = object : NotificationRationale {
            override suspend fun showIfNeeded() = Unit
        }
        return ShowDetailsHeaderPresenter(
            componentContext = DefaultComponentContext(lifecycle = lifecycle),
            showId = SHOW_ID,
            forceRefresh = forceRefresh,
            navigator = navigator,
            notificationRationale = notificationRationale,
            followShowInteractor = FollowShowInteractor(
                followedShowsRepository = followedShowsRepository,
                libraryRepository = libraryRepository,
                syncShowMetadataInteractor = SyncShowMetadataInteractor(
                    showDetailsRepository = showDetailsRepository,
                    seasonDetailsRepository = seasonDetailsRepository,
                    watchProviderRepository = watchProvidersRepository,
                    dispatchers = dispatchers,
                ),
                appScopeLauncher = FakeAppScopeLauncher(scope = appCoroutineScope),
            ),
            unfollowShowInteractor = UnfollowShowInteractor(
                followedShowsRepository = followedShowsRepository,
                libraryRepository = libraryRepository,
                appScopeLauncher = FakeAppScopeLauncher(scope = appCoroutineScope),
            ),
            showDetailsInteractor = ShowDetailsInteractor(
                showDetailsRepository = heldShowDetailsRepository,
                dispatchers = dispatchers,
            ),
            observableShowDetailsInteractor = ObservableShowDetailsInteractor(
                showDetailsRepository = heldShowDetailsRepository,
                formatterUtil = formatterUtil,
                dispatchers = dispatchers,
            ),
            refreshCommunityRatingInteractor = RefreshCommunityRatingInteractor(showDetailsRepository, ratingsRepository),
            observeRatingInteractor = ObserveRatingInteractor(ratingsRepository),
            observeCommunityRatingInteractor = ObserveCommunityRatingInteractor(ratingsRepository),
            observeListsForShowInteractor = ObserveListsForShowInteractor(listRepository),
            observeRewatchStatusInteractor = ObserveRewatchStatusInteractor(rewatchRepository),
            observeEpisodesToMarkCountInteractor = ObserveEpisodesToMarkCountInteractor(episodeRepository),
            startRewatchSessionInteractor = StartRewatchSessionInteractor(rewatchRepository, dateTimeProvider),
            markWatchedAtInteractor = MarkWatchedAtInteractor(
                episodeRepository = episodeRepository,
                rewatchRepository = rewatchRepository,
                watchAgainInteractor = WatchAgainInteractor(rewatchRepository),
                dateTimeProvider = dateTimeProvider,
                episodeMarkEvents = DefaultEpisodeMarkEvents(),
            ),
            shouldShowDatePickerInteractor = ShouldShowDatePickerInteractor(datastoreRepository),
            datastoreRepository = datastoreRepository,
            syncCalendarInteractor = SyncCalendarInteractor(
                episodeRepository = episodeRepository,
                dateTimeProvider = dateTimeProvider,
                activeProviderFeatures = { FakeProviderFeatures(supportsCalendar = true) },
                logger = FakeLogger(),
                dispatchers = dispatchers,
            ),
            scheduleEpisodeNotificationsInteractor = ScheduleEpisodeNotificationsInteractor(
                datastoreRepository = datastoreRepository,
                episodeRepository = episodeRepository,
                notificationManager = notificationManager,
                localizer = localizer,
                dateTimeProvider = dateTimeProvider,
                logger = FakeLogger(),
                dispatchers = dispatchers,
            ),
            notificationManager = notificationManager,
            accountManager = accountManager,
            localizer = localizer,
            errorToStringMapper = ErrorToStringMapper { throwable, _ -> throwable.message ?: "Test error" },
            logger = FakeLogger(),
        )
    }

    @Test
    fun `should emit user and community rating given rating is observed`() = runTest {
        ratingsRepository.setShowRating(
            ShowRating(userRating = 9, communityRating = 8.4, communityVotes = 500, pendingAction = PendingAction.NOTHING),
        )

        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            val state = expectMostRecentItem()
            state.userRating shouldBe 9
            state.communityRating shouldBe 8.4
            state.communityVotes shouldBe 500L
        }
    }

    @Test
    fun `should keep refreshing until the community rating loads given the show details load first`() = runTest {
        val gate = CompletableDeferred<Unit>()
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            expectMostRecentItem().isRefreshing shouldBe false

            ratingsRepository.setCommunityRatingGate(gate)
            presenter.refresh()
            testDispatcher.scheduler.runCurrent()
            expectMostRecentItem().isRefreshing shouldBe true

            gate.complete(Unit)
            testDispatcher.scheduler.runCurrent()
            expectMostRecentItem().isRefreshing shouldBe false
        }
    }

    @Test
    fun `should stop refreshing given the community rating fails to load`() = runTest {
        val gate = CompletableDeferred<Unit>()
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            expectMostRecentItem().isRefreshing shouldBe false

            ratingsRepository.setCommunityRatingGate(gate)
            presenter.refresh()
            testDispatcher.scheduler.runCurrent()
            expectMostRecentItem().isRefreshing shouldBe true

            gate.completeExceptionally(IllegalStateException("No connection"))
            testDispatcher.scheduler.runCurrent()
            expectMostRecentItem().isRefreshing shouldBe false
        }
    }

    @Test
    fun `should navigate to rating sheet given show rating clicked`() = runTest {
        val presenter = buildPresenter()
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.dispatch(ShowRatingClicked)

        val route = navigator.lastActivatedOverlay.shouldBeInstanceOf<RatingSheetRoute>()
        route.param.ratingType shouldBe RatingSheetType.SHOW
        route.param.id shouldBe SHOW_ID
    }

    private companion object {
        private const val SHOW_ID = 84958L
        private const val BACKDROP_URL = "/backdrop.jpg"
        private const val LOGO_URL = "/logo.png"
        private const val TEXTLESS_POSTER_URL = "/textless.jpg"

        private val uncheckedShowDetails = tvShowDetails.copy(backdrop_path = BACKDROP_URL)
        private val checkedShowDetails = uncheckedShowDetails.copy(
            logo_path = LOGO_URL,
            textless_poster_path = TEXTLESS_POSTER_URL,
            artwork_checked = 1,
        )

        private fun traktList(isShowInList: Boolean): UserList = UserList(
            id = 1L,
            slug = "watchlist",
            name = "Watchlist",
            description = null,
            itemCount = if (isShowInList) 1L else 0L,
            isShowInList = isShowInList,
        )
    }
}
