package com.thomaskioko.tvmaniac.presentation.calendar

import app.cash.turbine.test
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.resume
import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.accountmanager.testing.FakeAccountManager
import com.thomaskioko.tvmaniac.core.base.coroutines.FakeAppScopeLauncher
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeLogger
import com.thomaskioko.tvmaniac.data.calendar.CalendarEntry
import com.thomaskioko.tvmaniac.data.calendar.testing.FakeCalendarRepository
import com.thomaskioko.tvmaniac.data.library.testing.FakeLibraryRepository
import com.thomaskioko.tvmaniac.data.ratings.testing.FakeRatingsRepository
import com.thomaskioko.tvmaniac.datastore.testing.FakeDatastoreRepository
import com.thomaskioko.tvmaniac.domain.calendar.CalendarEpisodeFormatter
import com.thomaskioko.tvmaniac.domain.calendar.CalendarWeekCalculator
import com.thomaskioko.tvmaniac.domain.calendar.FetchCalendarInteractor
import com.thomaskioko.tvmaniac.domain.calendar.ObserveCalendarInteractor
import com.thomaskioko.tvmaniac.episodedetails.nav.EpisodeDetailsParam
import com.thomaskioko.tvmaniac.episodedetails.nav.EpisodeDetailsRoute
import com.thomaskioko.tvmaniac.episodes.testing.FakeEpisodeRepository
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeMenuItem
import com.thomaskioko.tvmaniac.episodetracking.nav.MarkConfirmationKind
import com.thomaskioko.tvmaniac.episodetracking.nav.MarkConfirmationParam
import com.thomaskioko.tvmaniac.episodetracking.nav.MarkConfirmationRoute
import com.thomaskioko.tvmaniac.episodetracking.testing.testEpisodeTrackingFactory
import com.thomaskioko.tvmaniac.followedshows.testing.FakeFollowedShowsRepository
import com.thomaskioko.tvmaniac.i18n.StringResourceKey
import com.thomaskioko.tvmaniac.i18n.testing.FakeLocalizer
import com.thomaskioko.tvmaniac.navigation.testing.FakeNavigator
import com.thomaskioko.tvmaniac.showdetails.nav.ShowDetailsRoute
import com.thomaskioko.tvmaniac.showdetails.nav.model.ShowDetailsParam
import com.thomaskioko.tvmaniac.subscription.api.SubscriptionFeature
import com.thomaskioko.tvmaniac.subscription.testing.FakeSubscriptionManager
import com.thomaskioko.tvmaniac.util.testing.FakeDateTimeProvider
import com.thomaskioko.tvmaniac.util.testing.FakeFormatterUtil
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldEndWith
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.days

internal class CalendarPresenterTest {

    private val subscriptionManager = FakeSubscriptionManager()

    private val lifecycle = LifecycleRegistry()
    private val testDispatcher = StandardTestDispatcher()
    private val calendarRepository = FakeCalendarRepository()
    private val accountManager = FakeAccountManager()
    private val dateTimeProvider = FakeDateTimeProvider()
    private val formatterUtil = FakeFormatterUtil()
    private val logger = FakeLogger()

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
    fun `should emit initial loading state given no data`() = runTest {
        val presenter = createPresenter()

        presenter.state.test {
            val initialState = awaitItem()
            initialState.isLoading shouldBe true
            initialState.dateGroups.shouldBeEmpty()
            initialState.isLoggedIn shouldBe false
        }
    }

    @Test
    fun `should display grouped episodes given entries are available`() = runTest {
        val airDate = todayEpochMillis()
        calendarRepository.setCalendarEntries(
            listOf(
                createTestEntry(showId = 1, episodeId = 10, airDate = airDate),
                createTestEntry(showId = 2, episodeId = 20, airDate = airDate),
            ),
        )

        val presenter = createPresenter()

        presenter.state.test {
            skipItems(1) // Skip initial loading state
            val state = awaitItem()
            state.dateGroups shouldHaveSize 1
            state.dateGroups[0].episodes shouldHaveSize 2
            state.isLoading shouldBe false
        }
    }

    @Test
    fun `should group multiple episodes of the same show given same date`() = runTest {
        val airDate = todayEpochMillis()
        calendarRepository.setCalendarEntries(
            listOf(
                createTestEntry(
                    showId = 1,
                    episodeId = 10,
                    seasonNumber = 1,
                    episodeNumber = 1,
                    airDate = airDate,
                ),
                createTestEntry(
                    showId = 1,
                    episodeId = 11,
                    seasonNumber = 1,
                    episodeNumber = 2,
                    airDate = airDate,
                ),
            ),
        )

        val presenter = createPresenter()

        presenter.state.test {
            skipItems(1) // Skip initial loading state
            val state = awaitItem()
            state.dateGroups shouldHaveSize 1
            state.dateGroups[0].episodes shouldHaveSize 1
            state.dateGroups[0].episodes[0].additionalEpisodesCount shouldBe 1
        }
    }

    @Test
    fun `should separate entries into different date groups given different air dates`() = runTest {
        val todayEpoch = todayEpochMillis()
        val tomorrowEpoch = tomorrowEpochMillis()
        calendarRepository.setCalendarEntries(
            listOf(
                createTestEntry(showId = 1, episodeId = 10, airDate = todayEpoch),
                createTestEntry(showId = 2, episodeId = 20, airDate = tomorrowEpoch),
            ),
        )

        val presenter = createPresenter()

        presenter.state.test {
            skipItems(1) // Skip initial loading state
            val state = awaitItem()
            state.dateGroups shouldHaveSize 2
            state.dateGroups[0].episodes shouldHaveSize 1
            state.dateGroups[1].episodes shouldHaveSize 1
        }
    }

    @Test
    fun `should format episode info correctly given season and episode numbers`() = runTest {
        val airDate = todayEpochMillis()
        calendarRepository.setCalendarEntries(
            listOf(
                createTestEntry(
                    showId = 1,
                    episodeId = 10,
                    seasonNumber = 2,
                    episodeNumber = 5,
                    episodeTitle = "The One",
                    airDate = airDate,
                ),
            ),
        )

        val presenter = createPresenter()

        presenter.state.test {
            skipItems(1) // Skip initial loading state
            val state = awaitItem()
            state.dateGroups[0].episodes[0].episodeInfo shouldBe "S02E05 · The One"
        }
    }

    @Test
    fun `should format episode info without title given title is null`() = runTest {
        val airDate = todayEpochMillis()
        calendarRepository.setCalendarEntries(
            listOf(
                createTestEntry(
                    showId = 1,
                    episodeId = 10,
                    seasonNumber = 1,
                    episodeNumber = 3,
                    episodeTitle = null,
                    airDate = airDate,
                ),
            ),
        )

        val presenter = createPresenter()

        presenter.state.test {
            skipItems(1) // Skip initial loading state
            val state = awaitItem()
            state.dateGroups[0].episodes[0].episodeInfo shouldBe "S01E03"
        }
    }

    @Test
    fun `should set canNavigateNext to true given user is logged in`() = runTest {
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        val presenter = createPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.isLoggedIn shouldBe true
            state.canNavigateNext shouldBe true
            state.isRefreshing shouldBe false
        }
    }

    @Test
    fun `should set canNavigateNext to false given user is not logged in`() = runTest {
        accountManager.setActiveProvider(null)
        val presenter = createPresenter()

        presenter.state.test {
            skipItems(1) // Skip initial loading state
            val state = awaitItem()
            state.isLoggedIn shouldBe false
            state.canNavigateNext shouldBe false
        }
    }

    @Test
    fun `should set canNavigatePrevious to false given week offset is zero`() = runTest {
        val presenter = createPresenter()

        presenter.state.test {
            val state = awaitItem()
            state.canNavigatePrevious shouldBe false
        }
    }

    @Test
    fun `should set canNavigatePrevious to true given user navigated to next week`() = runTest {
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        val presenter = createPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            expectMostRecentItem() // Consume settled initial state

            presenter.dispatch(NavigateToNextWeek)
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.canNavigatePrevious shouldBe true
            state.isRefreshing shouldBe false
        }
    }

    @Test
    fun `should not navigate to previous week given offset is already zero`() = runTest {
        val presenter = createPresenter()

        presenter.state.test {
            awaitItem()

            presenter.dispatch(NavigateToPreviousWeek)
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.canNavigatePrevious shouldBe false
        }
    }

    @Test
    fun `should decrement week offset given NavigateToPreviousWeek is dispatched after navigating forward`() = runTest {
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        val presenter = createPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            expectMostRecentItem() // Consume settled initial state

            presenter.dispatch(NavigateToNextWeek)
            testDispatcher.scheduler.advanceUntilIdle()

            val afterNext = expectMostRecentItem()
            afterNext.canNavigatePrevious shouldBe true

            presenter.dispatch(NavigateToPreviousWeek)
            testDispatcher.scheduler.advanceUntilIdle()

            val afterPrev = expectMostRecentItem()
            afterPrev.canNavigatePrevious shouldBe false
            afterPrev.isRefreshing shouldBe false
        }
    }

    @Test
    fun `should open the episode given a calendar card is clicked`() = runTest {
        val navigator = FakeNavigator()
        val presenter = createPresenter(navigator = navigator)

        presenter.state.test { awaitItem() }

        presenter.dispatch(EpisodeCardClicked(showId = 5, episodeId = 42))

        navigator.lastNavigatedRoute shouldBe EpisodeDetailsRoute(EpisodeDetailsParam(episodeId = 42))
    }

    @Test
    fun `should open the episode given the clicked card is not in the week`() = runTest {
        val navigator = FakeNavigator()
        val presenter = createPresenter(navigator = navigator)

        presenter.state.test { awaitItem() }

        presenter.dispatch(EpisodeCardClicked(showId = 5, episodeId = 999))

        navigator.lastNavigatedRoute shouldBe EpisodeDetailsRoute(EpisodeDetailsParam(episodeId = 999))
    }

    @Test
    fun `should open the show given the clicked card has no episode id`() = runTest {
        val navigator = FakeNavigator()
        val presenter = createPresenter(navigator = navigator)

        presenter.state.test { awaitItem() }

        presenter.dispatch(EpisodeCardClicked(showId = 5, episodeId = null))

        navigator.lastNavigatedRoute shouldBe ShowDetailsRoute(ShowDetailsParam(showId = 5))
    }

    @Test
    fun `should settle to not refreshing given RefreshCalendar is dispatched`() = runTest {
        val presenter = createPresenter()

        presenter.state.test {
            expectMostRecentItem() // Consume settled initial state

            presenter.dispatch(RefreshCalendar)
            testDispatcher.scheduler.advanceUntilIdle()

            val settled = expectMostRecentItem()
            settled.isRefreshing shouldBe false
        }
    }

    @Test
    fun `should show the fetched week given a refresh after midnight`() = runTest {
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        val presenter = createPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            val firstWeek = calendarRepository.observedWeek
            dateTimeProvider.setCurrentTime(dateTimeProvider.now() + 1.days)

            presenter.dispatch(RefreshCalendar)
            testDispatcher.scheduler.advanceUntilIdle()

            (calendarRepository.fetchedWeek == firstWeek) shouldBe false
            calendarRepository.observedWeek shouldBe calendarRepository.fetchedWeek
            expectMostRecentItem().isRefreshing shouldBe false
        }
    }

    @Test
    fun `should map show metadata to episode item given entries are available`() = runTest {
        val airDate = todayEpochMillis()
        calendarRepository.setCalendarEntries(
            listOf(
                createTestEntry(
                    showId = 1,
                    episodeId = 10,
                    showTitle = "Breaking Bad",
                    showPosterPath = "/poster.jpg",
                    network = "AMC",
                    overview = "A great episode",
                    rating = 9.5,
                    votes = 1000,
                    runtime = 45,
                    airDate = airDate,
                ),
            ),
        )

        val presenter = createPresenter()

        presenter.state.test {
            skipItems(1) // Skip initial loading state
            val state = awaitItem()
            val episode = state.dateGroups[0].episodes[0]
            episode.showId shouldBe 1L
            episode.episodeId shouldBe 10L
            episode.showTitle shouldBe "Breaking Bad"
            episode.posterUrl shouldBe "/poster.jpg"
            episode.airTime shouldEndWith " on AMC"
            episode.overview shouldBe "A great episode"
            episode.rating shouldBe 9.5
            episode.votes shouldBe 1000
            episode.runtime shouldBe 45
        }
    }

    @Test
    fun `should show loading false given data is available`() = runTest {
        val airDate = todayEpochMillis()
        calendarRepository.setCalendarEntries(
            listOf(createTestEntry(showId = 1, episodeId = 10, airDate = airDate)),
        )

        val presenter = createPresenter()

        presenter.state.test {
            skipItems(1) // Skip initial loading state
            val state = awaitItem()
            state.isLoading shouldBe false
            state.dateGroups shouldHaveSize 1
        }
    }

    @Test
    fun `should expose locked state with resolved copy given calendar access is revoked`() = runTest {
        subscriptionManager.setAccess(SubscriptionFeature.Calendar, false)
        val presenter = createPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            val state = expectMostRecentItem()
            state.isLocked shouldBe true
            state.lockedTitle shouldBe FakeLocalizer().getString(StringResourceKey.LabelCalendarLockedTitle)
            state.lockedMessage shouldBe FakeLocalizer().getString(StringResourceKey.LabelCalendarLockedMessage)
        }
    }

    @Test
    fun `should ignore week navigation and refresh while locked`() = runTest {
        subscriptionManager.setAccess(SubscriptionFeature.Calendar, false)
        val navigator = FakeNavigator()
        val presenter = createPresenter(navigator = navigator)
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.dispatch(NavigateToNextWeek)
        presenter.dispatch(RefreshCalendar)
        presenter.dispatch(EpisodeCardClicked(showId = 5L, episodeId = 42L))
        presenter.dispatch(CalendarUpgradeClicked)
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.state.test {
            expectMostRecentItem().weekOffset shouldBe 0
        }
        navigator.lastNavigatedRoute shouldBe null
        calendarRepository.fetchCalendarInvocations shouldBe 0
    }

    @Test
    fun `should clear the lock given access is granted`() = runTest {
        subscriptionManager.setAccess(SubscriptionFeature.Calendar, false)
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        val presenter = createPresenter()
        testDispatcher.scheduler.advanceUntilIdle()

        subscriptionManager.setAccess(SubscriptionFeature.Calendar, true)

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            expectMostRecentItem().isLocked shouldBe false
        }
        calendarRepository.fetchCalendarInvocations shouldBe 1
    }

    @Test
    fun `should show the Progress loading indicator given no entries have loaded yet`() = runTest {
        val presenter = createPresenter()

        presenter.showLoadingIndicator.test {
            awaitItem() shouldBe true
        }
    }

    @Test
    fun `should hide the Progress loading indicator given entries are available`() = runTest {
        calendarRepository.setCalendarEntries(
            listOf(createTestEntry(showId = 1, episodeId = 10, airDate = todayEpochMillis())),
        )
        val presenter = createPresenter()

        presenter.showLoadingIndicator.test {
            testDispatcher.scheduler.advanceUntilIdle()
            expectMostRecentItem() shouldBe false
        }
    }

    @Test
    fun `should give each row its menu items given an aired episode of a followed show`() = runTest {
        calendarRepository.setCalendarEntries(listOf(createTestEntry(seasonId = 100, airDate = todayEpochMillis())))
        val presenter = createPresenter()
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.state.value.dateGroups.single().episodes.single().menuItems.map { it.item }.shouldContainExactly(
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
    fun `should offer to unwatch and not to stop tracking given a watched episode of a show that is not followed`() = runTest {
        calendarRepository.setCalendarEntries(
            listOf(createTestEntry(seasonId = 100, airDate = todayEpochMillis(), isWatched = true, isShowFollowed = false)),
        )
        val presenter = createPresenter()
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.state.value.dateGroups.single().episodes.single().menuItems.map { it.item }.shouldContainExactly(
            EpisodeMenuItem.MarkUnwatched,
            EpisodeMenuItem.MarkSeason,
            EpisodeMenuItem.OpenShow,
            EpisodeMenuItem.OpenSeason,
            EpisodeMenuItem.Rate,
        )
    }

    @Test
    fun `should give a row no menu given the episode has no season`() = runTest {
        calendarRepository.setCalendarEntries(listOf(createTestEntry(seasonId = null, airDate = todayEpochMillis())))
        val presenter = createPresenter()
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.state.value.dateGroups.single().episodes.single().menuItems.shouldBeEmpty()
    }

    @Test
    fun `should ask to confirm the first episode of a grouped row given mark season watched is chosen`() = runTest {
        val airDate = todayEpochMillis()
        calendarRepository.setCalendarEntries(
            listOf(
                createTestEntry(episodeId = 10, seasonId = 100, episodeNumber = 1, airDate = airDate),
                createTestEntry(episodeId = 11, seasonId = 100, episodeNumber = 2, airDate = airDate),
            ),
        )
        val navigator = FakeNavigator()
        val presenter = createPresenter(navigator = navigator)
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.dispatch(CalendarAction.EpisodeMenuItemClicked(episodeId = 10, item = EpisodeMenuItem.MarkSeason))

        navigator.activatedOverlays.shouldContainExactly(
            MarkConfirmationRoute(
                MarkConfirmationParam(
                    kind = MarkConfirmationKind.SEASON,
                    showId = 1,
                    episodeId = 10,
                    seasonNumber = 1,
                    episodeNumber = 1,
                ),
            ),
        )
    }

    private fun createPresenter(
        navigator: FakeNavigator = FakeNavigator(),
    ): CalendarPresenter {
        val dispatchers = AppCoroutineDispatchers(
            main = testDispatcher,
            io = testDispatcher,
            computation = testDispatcher,
            databaseWrite = testDispatcher,
            databaseRead = testDispatcher,
        )

        val calendarWeekCalculator = CalendarWeekCalculator(
            dateTimeProvider = dateTimeProvider,
        )

        val calendarEpisodeFormatter = CalendarEpisodeFormatter(
            formatterUtil = formatterUtil,
        )

        val observeCalendarInteractor = ObserveCalendarInteractor(
            repository = calendarRepository,
            calendarWeekCalculator = calendarWeekCalculator,
            calendarEpisodeFormatter = calendarEpisodeFormatter,
            dateTimeProvider = dateTimeProvider,
        )

        val fetchCalendarInteractor = FetchCalendarInteractor(
            repository = calendarRepository,
            dispatchers = dispatchers,
        )

        val calendarStateMapper = CalendarStateMapper(
            localizer = FakeLocalizer(),
        )

        return CalendarPresenter(
            componentContext = DefaultComponentContext(lifecycle = lifecycle),
            navigator = navigator,
            observeCalendarInteractor = observeCalendarInteractor,
            fetchCalendarInteractor = fetchCalendarInteractor,
            accountManager = accountManager,
            subscriptionManager = subscriptionManager,
            calendarWeekCalculator = calendarWeekCalculator,
            calendarStateMapper = calendarStateMapper,
            errorToStringMapper = { throwable, _ -> throwable.message ?: "Test error" },
            logger = logger,
            episodeTrackingFactory = testEpisodeTrackingFactory(
                navigator = navigator,
                episodeRepository = FakeEpisodeRepository(),
                datastoreRepository = FakeDatastoreRepository(),
                ratingsRepository = FakeRatingsRepository(),
                subscriptionManager = subscriptionManager,
                followedShowsRepository = FakeFollowedShowsRepository(),
                libraryRepository = FakeLibraryRepository(),
                appScopeLauncher = FakeAppScopeLauncher(scope = CoroutineScope(testDispatcher)),
                localizer = FakeLocalizer(),
                errorToStringMapper = { throwable, _ -> throwable.message ?: "Test error" },
                logger = logger,
            ),
        )
    }

    private fun todayEpochMillis(): Long {
        val timeZone = TimeZone.currentSystemDefault()
        val today = dateTimeProvider.now().toLocalDateTime(timeZone).date
        return today.atStartOfDayIn(timeZone).toEpochMilliseconds()
    }

    private fun tomorrowEpochMillis(): Long {
        val timeZone = TimeZone.currentSystemDefault()
        val today = dateTimeProvider.now().toLocalDateTime(timeZone).date
        val tomorrow = today.plus(1, DateTimeUnit.DAY)
        return tomorrow.atStartOfDayIn(timeZone).toEpochMilliseconds()
    }

    @Suppress("LongParameterList")
    private fun createTestEntry(
        showId: Long = 1,
        episodeId: Long = 10,
        seasonNumber: Int = 1,
        episodeNumber: Int = 1,
        episodeTitle: String? = "Test Episode",
        airDate: Long = 0L,
        showTitle: String = "Test Show",
        showPosterPath: String? = null,
        network: String? = "HBO",
        runtime: Int? = 60,
        overview: String? = "Test overview",
        rating: Double? = 8.0,
        votes: Int? = 100,
        seasonId: Long? = null,
        isWatched: Boolean = false,
        isShowFollowed: Boolean = true,
    ): CalendarEntry = CalendarEntry(
        showId = showId,
        episodeId = episodeId,
        seasonId = seasonId,
        seasonNumber = seasonNumber,
        episodeNumber = episodeNumber,
        episodeTitle = episodeTitle,
        airDate = airDate,
        hasAirTime = true,
        showTitle = showTitle,
        showPosterPath = showPosterPath,
        network = network,
        runtime = runtime,
        overview = overview,
        rating = rating,
        votes = votes,
        isWatched = isWatched,
        hasAired = true,
        isShowFollowed = isShowFollowed,
    )
}
