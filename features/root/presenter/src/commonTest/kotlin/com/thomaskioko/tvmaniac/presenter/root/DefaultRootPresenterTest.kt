package com.thomaskioko.tvmaniac.presenter.root

import app.cash.turbine.test
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.decompose.router.slot.ChildSlot
import com.arkivanov.decompose.router.stack.ChildStack
import com.arkivanov.decompose.value.Value
import com.arkivanov.essenty.backhandler.BackCallback
import com.arkivanov.essenty.backhandler.BackDispatcher
import com.arkivanov.essenty.instancekeeper.InstanceKeeper
import com.arkivanov.essenty.instancekeeper.InstanceKeeperDispatcher
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.destroy
import com.arkivanov.essenty.lifecycle.resume
import com.arkivanov.essenty.statekeeper.SerializableContainer
import com.arkivanov.essenty.statekeeper.StateKeeper
import com.arkivanov.essenty.statekeeper.StateKeeperDispatcher
import com.thomaskioko.root.model.AppUiState
import com.thomaskioko.root.model.NotificationPermissionState
import com.thomaskioko.tvmaniac.accountmanager.api.AccountAuthState
import com.thomaskioko.tvmaniac.accountmanager.api.AuthError
import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.accountmanager.api.TokenRefreshResult
import com.thomaskioko.tvmaniac.accountmanager.api.displayName
import com.thomaskioko.tvmaniac.accountmanager.testing.FakeAccountManager
import com.thomaskioko.tvmaniac.accountmanager.testing.FakeProviderFeatures
import com.thomaskioko.tvmaniac.appconfig.AppMetadata
import com.thomaskioko.tvmaniac.appconfig.WhatsNewConfig
import com.thomaskioko.tvmaniac.core.base.coroutines.CoroutineCrashUtil
import com.thomaskioko.tvmaniac.core.base.coroutines.FakeAppScopeLauncher
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.connectivity.testing.FakeInternetConnectionChecker
import com.thomaskioko.tvmaniac.core.deeplink.api.DeepLink
import com.thomaskioko.tvmaniac.core.deeplink.testing.FakeDeepLinkParser
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeLogger
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiHttpException
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiNetworkException
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiService
import com.thomaskioko.tvmaniac.core.theme.api.Theme
import com.thomaskioko.tvmaniac.core.view.ErrorToStringMapper
import com.thomaskioko.tvmaniac.data.logout.testing.FakeLogoutHandler
import com.thomaskioko.tvmaniac.data.user.testing.FakeUserRepository
import com.thomaskioko.tvmaniac.datastore.api.AppTheme
import com.thomaskioko.tvmaniac.datastore.api.DatastoreRepository
import com.thomaskioko.tvmaniac.datastore.testing.FakeDatastoreRepository
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.TvManiacDatabase
import com.thomaskioko.tvmaniac.debug.nav.DebugRoute
import com.thomaskioko.tvmaniac.domain.episode.ResolveEpisodeIdInteractor
import com.thomaskioko.tvmaniac.domain.logout.LogoutInteractor
import com.thomaskioko.tvmaniac.domain.user.UpdateUserProfileData
import com.thomaskioko.tvmaniac.domain.whatsnew.WhatsNewInteractor
import com.thomaskioko.tvmaniac.episodedetails.nav.EpisodeDetailsParam
import com.thomaskioko.tvmaniac.episodedetails.nav.EpisodeDetailsRoute
import com.thomaskioko.tvmaniac.episodes.testing.FakeEpisodeRepository
import com.thomaskioko.tvmaniac.home.nav.HomeTabs
import com.thomaskioko.tvmaniac.home.nav.HomeTabsFactory
import com.thomaskioko.tvmaniac.i18n.PluralsResourceKey
import com.thomaskioko.tvmaniac.i18n.StringResourceKey
import com.thomaskioko.tvmaniac.i18n.testing.FakeLocalizer
import com.thomaskioko.tvmaniac.i18n.testing.util.getPlural
import com.thomaskioko.tvmaniac.i18n.testing.util.getString
import com.thomaskioko.tvmaniac.lists.testing.FakeListRepository
import com.thomaskioko.tvmaniac.moreshows.nav.MoreShowsRoute
import com.thomaskioko.tvmaniac.navigation.NavDestination
import com.thomaskioko.tvmaniac.navigation.NavRoute
import com.thomaskioko.tvmaniac.navigation.Navigator
import com.thomaskioko.tvmaniac.navigation.RootChild
import com.thomaskioko.tvmaniac.navigation.ScreenDestination
import com.thomaskioko.tvmaniac.navigation.testing.FakeNavigator
import com.thomaskioko.tvmaniac.oauth.api.AuthStateHolder
import com.thomaskioko.tvmaniac.onboarding.nav.Onboarding
import com.thomaskioko.tvmaniac.onboarding.nav.OnboardingFactory
import com.thomaskioko.tvmaniac.presenter.home.HomePresenter
import com.thomaskioko.tvmaniac.presenter.root.model.ConnectivityBannerState
import com.thomaskioko.tvmaniac.presenter.root.model.ToastState
import com.thomaskioko.tvmaniac.presenter.root.model.ToastType
import com.thomaskioko.tvmaniac.ratingsheet.nav.RatingSheetParam
import com.thomaskioko.tvmaniac.ratingsheet.nav.RatingSheetRoute
import com.thomaskioko.tvmaniac.ratingsheet.nav.RatingSheetType
import com.thomaskioko.tvmaniac.seasondetails.nav.SeasonDetailsRoute
import com.thomaskioko.tvmaniac.seasondetails.nav.SeasonDetailsUiParam
import com.thomaskioko.tvmaniac.showdetails.nav.ShowDetailsRoute
import com.thomaskioko.tvmaniac.showdetails.nav.model.ShowDetailsParam
import com.thomaskioko.tvmaniac.syncstate.api.SyncError
import com.thomaskioko.tvmaniac.syncstate.api.SyncObserver
import com.thomaskioko.tvmaniac.syncstate.testing.FakeSyncObserver
import com.thomaskioko.tvmaniac.trailers.nav.TrailersRoute
import com.thomaskioko.tvmaniac.traktauth.testing.FakeTraktAuthRepository
import com.thomaskioko.tvmaniac.util.testing.FakeAppMetadata
import com.thomaskioko.tvmaniac.whatsnew.nav.WhatsNewRoute
import com.thomaskioko.tvmaniac.whatsnew.presenter.WhatsNewAction
import com.thomaskioko.tvmaniac.whatsnew.presenter.WhatsNewPresenter
import dev.zacsweers.metro.createGraphFactory
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
abstract class DefaultRootPresenterTest {
    abstract val rootPresenterFactory: RootPresenter.Factory
    abstract val datastoreRepository: DatastoreRepository
    abstract val navigator: Navigator
    abstract val syncObserver: SyncObserver
    abstract val internetConnectionChecker: FakeInternetConnectionChecker
    abstract val authStateHolder: AuthStateHolder
    abstract val fakeTraktAuthRepository: FakeTraktAuthRepository
    abstract val database: TvManiacDatabase

    private val lifecycle = LifecycleRegistry()
    private val accountManager = FakeAccountManager()
    private val logoutHandler = FakeLogoutHandler()
    private val preferences = FakeDatastoreRepository().apply { setNotificationPermissionAskedNow(false) }
    private val rootNavigator = FakeNavigator()
    private val deepLinkParser = FakeDeepLinkParser()
    private val openedWhatsNewScreens = mutableListOf<WhatsNewPresenter>()
    protected val testDispatcher: TestDispatcher = StandardTestDispatcher()

    protected lateinit var presenter: RootPresenter

    private val RootPresenter.activeTabStack: Flow<ChildStack<*, RootChild>>
        get() = (homeTabs as HomePresenter).hostState.map { it.tabStacks.getValue(it.activeRoot) }

    @BeforeTest
    fun before() {
        Dispatchers.setMain(testDispatcher)
        lifecycle.resume()
        runTest(testDispatcher) { datastoreRepository.setOnboardingCompleted(true) }

        val componentContext = DefaultComponentContext(lifecycle = lifecycle)
        presenter = rootPresenterFactory(componentContext)
    }

    @AfterTest
    fun tearDown() {
        lifecycle.destroy()
    }

    @Test
    fun `initial active item should be the Discover tab body`() = runTest(testDispatcher) {
        presenter.activeTabStack.test { awaitItem().active.instance.shouldBeInstanceOf<RootChild>() }
    }

    @Test
    fun `should refresh only the active sign-in given another provider expires first`() =
        runTest(testDispatcher) {
            fakeTraktAuthRepository.setState(AccountAuthState.LOGGED_IN)
            fakeTraktAuthRepository.setRefreshOutcome(TokenRefreshResult.Failed("expired"))
            runCurrent()

            authStateHolder.setAuthError(SyncProviderSource.SIMKL, AuthError.TokenExpired)
            runCurrent()
            fakeTraktAuthRepository.refreshTokenCallCount() shouldBe 0

            fakeTraktAuthRepository.setAuthError(AuthError.TokenExpired)
            runCurrent()

            fakeTraktAuthRepository.refreshTokenCallCount() shouldBe 1
        }

    @Test
    fun `should save the highlights of the build and open nothing given the first start`() = runTest(testDispatcher) {
        val cast = "Meet the cast | Tap a person to see their other shows."
        val shortcuts = "Episode shortcuts | Hold an episode to see what you can do."

        createRoot(buildHighlights = "$cast\n$shortcuts\n")
        advanceUntilIdle()

        preferences.observeSeenHighlights().first() shouldBe setOf(cast, shortcuts)
        rootNavigator.activatedOverlays.shouldBeEmpty()
    }

    @Test
    fun `should clear the account data given a sign-in expires with no active provider`() = runTest(testDispatcher) {
        createRoot()
        accountManager.setActiveProvider(null)
        accountManager.setAuthErrorValue(SyncProviderSource.SIMKL, AuthError.TokenExpired)

        runCurrent()

        logoutHandler.accountDataCleared shouldBe true
    }

    @Test
    fun `should return Home as active instance`() = runTest(testDispatcher) {
        presenter.activeTabStack.test {
            awaitItem().active.instance.shouldBeInstanceOf<RootChild>()

            navigator.bringToFront(ShowDetailsRoute(ShowDetailsParam(1)))

            val moreScreen = awaitItem().active.instance

            moreScreen.shouldBeInstanceOf<RootChild>()

            navigator.navigateBack()

            awaitItem().active.instance.shouldBeInstanceOf<RootChild>()
        }
    }

    @Test
    fun `should return ShowDetails as active instance`() = runTest(testDispatcher) {
        presenter.activeTabStack.test {
            awaitItem().active.instance.shouldBeInstanceOf<RootChild>()

            navigator.bringToFront(ShowDetailsRoute(ShowDetailsParam(1)))

            val moreScreen = awaitItem().active.instance

            moreScreen.shouldBeInstanceOf<RootChild>()
        }
    }

    @Test
    fun `should return MoreShows as active instance`() = runTest(testDispatcher) {
        presenter.activeTabStack.test {
            awaitItem().active.instance.shouldBeInstanceOf<RootChild>()

            navigator.bringToFront(MoreShowsRoute(1))

            val moreScreen = awaitItem().active.instance

            moreScreen.shouldBeInstanceOf<RootChild>()
        }
    }

    @Test
    fun `should return SeasonDetails as active instance`() = runTest(testDispatcher) {
        presenter.activeTabStack.test {
            awaitItem().active.instance.shouldBeInstanceOf<RootChild>()

            val param = SeasonDetailsUiParam(
                showId = 1,
                seasonId = 2,
                seasonNumber = 3,
            )
            navigator.bringToFront(SeasonDetailsRoute(param))

            val seasonDetailsScreen = awaitItem().active.instance

            seasonDetailsScreen.shouldBeInstanceOf<RootChild>()
        }
    }

    @Test
    fun `should return Trailers as active instance`() = runTest(testDispatcher) {
        presenter.activeTabStack.test {
            awaitItem().active.instance.shouldBeInstanceOf<RootChild>()

            navigator.bringToFront(TrailersRoute(1))

            val trailersScreen = awaitItem().active.instance

            trailersScreen.shouldBeInstanceOf<RootChild>()
        }
    }

    @Test
    fun `should navigate to ShowDetails using pushNew`() = runTest(testDispatcher) {
        presenter.activeTabStack.test {
            awaitItem().active.instance.shouldBeInstanceOf<RootChild>()

            navigator.navigateTo(ShowDetailsRoute(ShowDetailsParam(1)))

            val showDetailsScreen = awaitItem().active.instance

            showDetailsScreen.shouldBeInstanceOf<RootChild>()
        }
    }

    @Test
    fun `should navigate to ShowDetails using pushToFront`() = runTest(testDispatcher) {
        presenter.activeTabStack.test {
            awaitItem().active.instance.shouldBeInstanceOf<RootChild>()

            navigator.pushToFront(ShowDetailsRoute(ShowDetailsParam(1)))

            val showDetailsScreen = awaitItem().active.instance

            showDetailsScreen.shouldBeInstanceOf<RootChild>()
        }
    }

    @Test
    fun `should navigate back to tab root using popTo`() = runTest(testDispatcher) {
        presenter.activeTabStack.test {
            awaitItem().active.instance.shouldBeInstanceOf<RootChild>()

            navigator.navigateTo(ShowDetailsRoute(ShowDetailsParam(1)))
            awaitItem().active.instance.shouldBeInstanceOf<RootChild>()

            navigator.navigateTo(MoreShowsRoute(1))
            awaitItem().active.instance.shouldBeInstanceOf<RootChild>()

            navigator.popTo(toIndex = 0)

            awaitItem().active.instance.shouldBeInstanceOf<RootChild>()
        }
    }

    @Test
    fun `should return default notification permission state`() = runTest(testDispatcher) {
        presenter.notificationPermissionState.test {
            awaitItem() shouldBe NotificationPermissionState()
        }
    }

    @Test
    fun `should set requestPermission given rationale accepted`() = runTest(testDispatcher) {
        presenter.notificationPermissionState.test {
            awaitItem() shouldBe NotificationPermissionState()

            datastoreRepository.setShowNotificationRationale(true)
            awaitItem() shouldBe NotificationPermissionState(showRationale = true)

            presenter.onRationaleAccepted()
            awaitItem() shouldBe NotificationPermissionState(showRationale = true, requestPermission = true)
            awaitItem() shouldBe NotificationPermissionState(
                showRationale = false,
                requestPermission = true,
            )
        }
    }

    @Test
    fun `should not mark permission as asked given sheet dismissed without interaction`() = runTest(testDispatcher) {
        presenter.notificationPermissionState.test {
            awaitItem() shouldBe NotificationPermissionState()

            datastoreRepository.setShowNotificationRationale(true)
            awaitItem() shouldBe NotificationPermissionState(showRationale = true)

            presenter.onRationaleDismissed()
            awaitItem() shouldBe NotificationPermissionState(showRationale = false)
        }
    }

    @Test
    fun `should show rationale again given sheet was dismissed without interaction`() = runTest(testDispatcher) {
        presenter.notificationPermissionState.test {
            awaitItem() shouldBe NotificationPermissionState()

            datastoreRepository.setShowNotificationRationale(true)
            awaitItem() shouldBe NotificationPermissionState(showRationale = true)

            presenter.onRationaleDismissed()
            awaitItem() shouldBe NotificationPermissionState(showRationale = false)

            datastoreRepository.setShowNotificationRationale(true)
            awaitItem() shouldBe NotificationPermissionState(showRationale = true)
        }
    }

    @Test
    fun `should enable notifications given permission granted`() = runTest(testDispatcher) {
        presenter.notificationPermissionState.test {
            awaitItem() shouldBe NotificationPermissionState()

            datastoreRepository.setRequestNotificationPermission(true)
            awaitItem() shouldBe NotificationPermissionState(requestPermission = true)

            presenter.onNotificationPermissionResult(granted = true)
            awaitItem() shouldBe NotificationPermissionState(requestPermission = false)
        }
    }

    @Test
    fun `should navigate to Debug given DebugMenu deep link`() = runTest(testDispatcher) {
        presenter.activeTabStack.test {
            awaitItem().active.instance.shouldBeInstanceOf<RootChild>()

            presenter.onDeepLink(DeepLink.DebugMenu)

            awaitItem().active.instance.shouldBeInstanceOf<RootChild>()
        }
    }

    @Test
    fun `should open only the episode given a link to a saved episode`() = runTest(testDispatcher) {
        insertSeasonWithTwoEpisodes()

        presenter.activeTabStack.test {
            awaitItem().active.instance.shouldBeInstanceOf<RootChild>()

            presenter.onDeepLink(linkToEpisode(episodeNumber = 1))
            runCurrent()

            val stack = expectMostRecentItem()
            stack.active.configuration shouldBe episodeRoute(episodeId = 1)
            stack.backStack.map { it.configuration } shouldNotContain showRoute
        }
    }

    @Test
    fun `should open the show given a link to an episode that is not saved`() = runTest(testDispatcher) {
        presenter.activeTabStack.test {
            awaitItem().active.instance.shouldBeInstanceOf<RootChild>()

            presenter.onDeepLink(linkToEpisode(episodeNumber = 1))
            runCurrent()

            expectMostRecentItem().active.configuration shouldBe showRoute
        }
    }

    @Test
    fun `should return to the first episode given a second link while its screen is open`() = runTest(testDispatcher) {
        insertSeasonWithTwoEpisodes()

        presenter.activeTabStack.test {
            awaitItem().active.instance.shouldBeInstanceOf<RootChild>()
            presenter.onDeepLink(linkToEpisode(episodeNumber = 1))
            runCurrent()
            expectMostRecentItem().active.configuration shouldBe episodeRoute(episodeId = 1)

            presenter.onDeepLink(linkToEpisode(episodeNumber = 2))
            runCurrent()

            val stack = expectMostRecentItem()
            stack.active.configuration shouldBe episodeRoute(episodeId = 2)
            stack.backStack.last().configuration shouldBe episodeRoute(episodeId = 1)
        }
    }

    @Test
    fun `should stay on the newest link given an episode link is still being read`() = runTest(testDispatcher) {
        insertSeasonWithTwoEpisodes()

        presenter.activeTabStack.test {
            awaitItem().active.instance.shouldBeInstanceOf<RootChild>()

            presenter.onDeepLink(linkToEpisode(episodeNumber = 1))
            presenter.onDeepLink(DeepLink.ShowDetails(showId = SHOW_ID, forceRefresh = false))
            runCurrent()

            val stack = expectMostRecentItem()
            stack.active.configuration shouldBe showRoute
            stack.backStack.map { it.configuration } shouldNotContain episodeRoute(episodeId = 1)
        }
    }

    @Test
    fun `should close the open sheet given a link to an episode`() = runTest(testDispatcher) {
        presenter.episodeSheetSlot.test {
            awaitItem().child shouldBe null
            navigator.navigateTo(RatingSheetRoute(RatingSheetParam(ratingType = RatingSheetType.EPISODE, id = 1)))
            awaitItem().child.shouldNotBeNull()

            presenter.onDeepLink(linkToEpisode(episodeNumber = 1))

            awaitItem().child shouldBe null
        }
    }

    @Test
    fun `should return initial theme state`() = runTest(testDispatcher) {
        presenter.appUiState.value shouldBe AppUiState()
    }

    @Test
    fun `should update theme to Dark when DarkTheme is set`() = runTest(testDispatcher) {
        presenter.appUiState.test {
            awaitItem() shouldBe AppUiState()
            awaitItem() shouldBe AppUiState(isFetching = false, appTheme = Theme.SYSTEM_THEME)

            datastoreRepository.saveTheme(AppTheme.DARK_THEME)

            awaitItem() shouldBe
                AppUiState(
                    isFetching = false,
                    appTheme = Theme.DARK_THEME,
                )
        }
    }

    @Test
    fun `should update theme to Light when LightTheme is set`() = runTest(testDispatcher) {
        presenter.appUiState.test {
            awaitItem() shouldBe AppUiState()
            awaitItem() shouldBe AppUiState(isFetching = false, appTheme = Theme.SYSTEM_THEME)

            datastoreRepository.saveTheme(AppTheme.LIGHT_THEME)

            awaitItem() shouldBe
                AppUiState(
                    isFetching = false,
                    appTheme = Theme.LIGHT_THEME,
                )
        }
    }

    @Test
    fun `should map every saved app theme to its theme given the setting changes`() = runTest(testDispatcher) {
        val themeBySetting = mapOf(
            AppTheme.LIGHT_THEME to Theme.LIGHT_THEME,
            AppTheme.DARK_THEME to Theme.DARK_THEME,
            AppTheme.TERMINAL_THEME to Theme.TERMINAL_THEME,
            AppTheme.AUTUMN_THEME to Theme.AUTUMN_THEME,
            AppTheme.AQUA_THEME to Theme.AQUA_THEME,
            AppTheme.AMBER_THEME to Theme.AMBER_THEME,
            AppTheme.SNOW_THEME to Theme.SNOW_THEME,
            AppTheme.CRIMSON_THEME to Theme.CRIMSON_THEME,
        )

        (themeBySetting.keys + AppTheme.SYSTEM_THEME) shouldBe AppTheme.entries.toSet()

        presenter.appUiState.test {
            awaitItem() shouldBe AppUiState()
            awaitItem().appTheme shouldBe Theme.SYSTEM_THEME

            themeBySetting.forEach { (setting, theme) ->
                datastoreRepository.saveTheme(setting)

                awaitItem().appTheme shouldBe theme
            }
        }
    }

    @Test
    fun `should carry font size percent in theme state when the preference changes`() = runTest(testDispatcher) {
        presenter.appUiState.test {
            awaitItem() shouldBe AppUiState()
            awaitItem() shouldBe AppUiState(isFetching = false, appTheme = Theme.SYSTEM_THEME)

            datastoreRepository.saveFontSizePercent(120)

            awaitItem() shouldBe
                AppUiState(
                    isFetching = false,
                    appTheme = Theme.SYSTEM_THEME,
                    fontSizePercent = 120,
                )
        }
    }

    @Test
    fun `should expose empty ToastState given idle observer`() = runTest(testDispatcher) {
        presenter.toastState.value shouldBe ToastState()
    }

    @Test
    fun `should hide sync indicator given idle observer`() = runTest(testDispatcher) {
        presenter.syncIndicatorVisible.value shouldBe false
    }

    @Test
    fun `should show sync indicator given sync is running`() = runTest(testDispatcher) {
        presenter.syncIndicatorVisible.test {
            awaitItem() shouldBe false

            val gate = CompletableDeferred<Unit>()
            val syncJob = launch { syncObserver.trackSync("test") { gate.await() } }

            awaitItem() shouldBe true

            gate.complete(Unit)
            syncJob.join()
        }
    }

    @Test
    fun `should hold sync indicator for MIN_STATUS_DISPLAY given sync completes quickly`() = runTest(testDispatcher) {
        presenter.syncIndicatorVisible.test {
            awaitItem() shouldBe false

            val gate = CompletableDeferred<Unit>()
            val syncJob = launch { syncObserver.trackSync("test") { gate.await() } }
            awaitItem() shouldBe true

            gate.complete(Unit)
            syncJob.join()
            runCurrent()
            expectNoEvents()

            advanceTimeBy(1600.milliseconds)
            runCurrent()

            awaitItem() shouldBe false
        }
    }

    @Test
    fun `should not emit toast given sync is running without errors`() = runTest(testDispatcher) {
        presenter.toastState.test {
            awaitItem() shouldBe ToastState()

            val gate = CompletableDeferred<Unit>()
            val syncJob = launch { syncObserver.trackSync("test") { gate.await() } }
            runCurrent()

            expectNoEvents()
            presenter.toastState.value shouldBe ToastState()

            gate.complete(Unit)
            syncJob.join()
        }
    }

    @Test
    fun `should expose error toast given SyncErrorChannel logs an error`() = runTest(testDispatcher) {
        presenter.toastState.test {
            awaitItem() shouldBe ToastState()

            syncObserver.log(SyncError.MarkWatchedFailed(showId = 1L, cause = RuntimeException("boom")))

            val emitted = awaitItem()
            emitted.message shouldBe "${StringResourceKey.ErrorActionMarkWatched.getString()} ${StringResourceKey.ErrorTryAgain.getString()}"
            emitted.type shouldBe ToastType.Error
            emitted.persistent shouldBe false
            (emitted.id != null) shouldBe true
        }
    }

    @Test
    fun `should show no toast given the background sync failed with a cause the app retries`() = runTest(testDispatcher) {
        presenter.toastState.test {
            awaitItem() shouldBe ToastState()

            syncObserver.log(
                SyncError.BackgroundSyncFailed(
                    operationId = "library-sync",
                    cause = ApiNetworkException(kind = ApiResponse.Error.NetworkFailure.Kind.Timeout, message = "Network failure: Timeout"),
                ),
            )
            runCurrent()

            expectNoEvents()
            presenter.toastState.value shouldBe ToastState()
        }
    }

    @Test
    fun `should ask to sign in again given the background sync failed with an expired sign-in`() = runTest(testDispatcher) {
        presenter.toastState.test {
            awaitItem() shouldBe ToastState()

            syncObserver.log(
                SyncError.BackgroundSyncFailed(
                    operationId = "library-sync",
                    cause = ApiHttpException(code = 401, message = "HTTP 401", service = ApiService.Trakt),
                ),
            )

            awaitItem().message shouldBe
                "${StringResourceKey.ErrorActionSync.getString()} ${StringResourceKey.ErrorAuthFailedService.getString("Trakt")}"
        }
    }

    @Test
    fun `should name the mark unwatched action given a failed unwatch upload has a cause the app does not retry`() =
        runTest(testDispatcher) {
            presenter.toastState.test {
                awaitItem() shouldBe ToastState()

                syncObserver.log(
                    SyncError.MarkUnwatchedFailed(
                        showId = 1L,
                        cause = ApiHttpException(code = 401, message = "HTTP 401", service = ApiService.Trakt),
                    ),
                )

                awaitItem().message shouldBe
                    "${StringResourceKey.ErrorActionMarkUnwatched.getString()} ${StringResourceKey.ErrorAuthFailedService.getString("Trakt")}"
            }
        }

    @Test
    fun `should name the mark watched action given a failed batch upload has a cause the app does not retry`() =
        runTest(testDispatcher) {
            presenter.toastState.test {
                awaitItem() shouldBe ToastState()

                syncObserver.log(
                    SyncError.BatchMarkFailed(
                        showId = 1L,
                        cause = ApiHttpException(code = 401, message = "HTTP 401", service = ApiService.Trakt),
                    ),
                )

                awaitItem().message shouldBe
                    "${StringResourceKey.ErrorActionMarkWatched.getString()} ${StringResourceKey.ErrorAuthFailedService.getString("Trakt")}"
            }
        }

    @Test
    fun `should show the sync error once given two sync errors with the same text in a row`() = runTest(testDispatcher) {
        presenter.toastState.test {
            awaitItem() shouldBe ToastState()

            syncObserver.log(SyncError.MarkWatchedFailed(showId = 1L, cause = RuntimeException("boom")))
            val firstToast = awaitItem()
            firstToast.message shouldBe "${StringResourceKey.ErrorActionMarkWatched.getString()} ${StringResourceKey.ErrorTryAgain.getString()}"

            syncObserver.log(SyncError.MarkWatchedFailed(showId = 2L, cause = RuntimeException("boom")))
            runCurrent()
            expectNoEvents()

            presenter.onToastShown(firstToast.id!!)

            awaitItem() shouldBe ToastState()
        }
    }

    @Test
    fun `should show the second error once given it is sent twice while the first error shows`() = runTest(testDispatcher) {
        authStateHolder.saveTokens(
            provider = SyncProviderSource.SIMKL,
            accessToken = "access-token",
            refreshToken = "refresh-token",
            expiresAtSeconds = 4_102_444_800,
        )
        val syncFailedMessage = "${StringResourceKey.ErrorActionMarkWatched.getString()} ${StringResourceKey.ErrorTryAgain.getString()}"
        val followRejectedMessage = PluralsResourceKey.SyncFollowRejected.getPlural(
            quantity = 1,
            args = arrayOf<Any>(SyncProviderSource.SIMKL.displayName, 1),
        )

        presenter.toastState.test {
            awaitItem() shouldBe ToastState()

            syncObserver.log(SyncError.MarkWatchedFailed(showId = 1L, cause = RuntimeException("boom")))
            val syncFailedToast = awaitItem()
            syncFailedToast.message shouldBe syncFailedMessage

            syncObserver.log(SyncError.FollowRejected(showCount = 1, cause = RuntimeException("boom")))
            syncObserver.log(SyncError.FollowRejected(showCount = 1, cause = RuntimeException("boom")))
            runCurrent()
            expectNoEvents()

            presenter.onToastShown(syncFailedToast.id!!)
            val followRejectedToast = awaitItem()
            followRejectedToast.message shouldBe followRejectedMessage

            presenter.onToastShown(followRejectedToast.id!!)
            awaitItem() shouldBe ToastState()

            syncObserver.log(SyncError.FollowRejected(showCount = 1, cause = RuntimeException("boom")))
            awaitItem().message shouldBe followRejectedMessage
        }
    }

    @Test
    fun `should expose error toast given error logged while sync is running`() = runTest(testDispatcher) {
        presenter.toastState.test {
            awaitItem() shouldBe ToastState()

            val gate = CompletableDeferred<Unit>()
            val syncJob = launch { syncObserver.trackSync("test") { gate.await() } }

            syncObserver.log(SyncError.MarkWatchedFailed(showId = 1L, cause = RuntimeException("boom")))
            awaitItem().type shouldBe ToastType.Error

            gate.complete(Unit)
            syncJob.join()
        }
    }

    @Test
    fun `should clear error toast given onToastShown while sync is running`() = runTest(testDispatcher) {
        presenter.toastState.test {
            awaitItem() shouldBe ToastState()

            val gate = CompletableDeferred<Unit>()
            val syncJob = launch { syncObserver.trackSync("test") { gate.await() } }

            syncObserver.log(SyncError.MarkWatchedFailed(showId = 1L, cause = RuntimeException("boom")))
            val errorToast = awaitItem()
            errorToast.type shouldBe ToastType.Error

            presenter.onToastShown(errorToast.id!!)
            awaitItem() shouldBe ToastState()

            gate.complete(Unit)
            syncJob.join()
        }
    }

    @Test
    fun `should expose error toast given trackSync block throws while syncing`() = runTest(testDispatcher) {
        presenter.toastState.test {
            awaitItem() shouldBe ToastState()

            val gate = CompletableDeferred<Unit>()
            val syncJob = launch {
                try {
                    syncObserver.trackSync("library-sync") {
                        gate.await()
                        throw RuntimeException("simulated 429")
                    }
                } catch (_: RuntimeException) {
                    // expected; the rethrow surfaces the failure to the dispatcher in production
                }
            }

            gate.complete(Unit)
            syncJob.join()

            val errorToast = awaitItem()
            errorToast.type shouldBe ToastType.Error
            errorToast.message shouldBe "${StringResourceKey.ErrorActionSync.getString()} ${StringResourceKey.ErrorTryAgain.getString()}"
            errorToast.persistent shouldBe false
        }
    }

    @Test
    fun `should show the rejected follow message given the provider does not find a followed show`() =
        runTest(testDispatcher) {
            authStateHolder.saveTokens(
                provider = SyncProviderSource.SIMKL,
                accessToken = "access-token",
                refreshToken = "refresh-token",
                expiresAtSeconds = 4_102_444_800,
            )

            presenter.toastState.test {
                awaitItem() shouldBe ToastState()

                syncObserver.log(SyncError.FollowRejected(showCount = 1, cause = RuntimeException("boom")))

                val emitted = awaitItem()
                emitted.message shouldBe PluralsResourceKey.SyncFollowRejected.getPlural(
                    quantity = 1,
                    SyncProviderSource.SIMKL.displayName,
                    1,
                )
                emitted.type shouldBe ToastType.Error
                emitted.persistent shouldBe false
            }
        }

    @Test
    fun `should show the rejected follow message once given two rejected follows with the same text in a row`() =
        runTest(testDispatcher) {
            authStateHolder.saveTokens(
                provider = SyncProviderSource.SIMKL,
                accessToken = "access-token",
                refreshToken = "refresh-token",
                expiresAtSeconds = 4_102_444_800,
            )

            presenter.toastState.test {
                awaitItem() shouldBe ToastState()

                syncObserver.log(SyncError.FollowRejected(showCount = 1, cause = RuntimeException("boom")))
                val firstToast = awaitItem()

                syncObserver.log(SyncError.FollowRejected(showCount = 1, cause = RuntimeException("boom")))
                runCurrent()
                expectNoEvents()

                presenter.onToastShown(firstToast.id!!)

                awaitItem() shouldBe ToastState()
            }
        }

    @Test
    fun `should show no toast given no provider is signed in when a follow is rejected`() =
        runTest(testDispatcher) {
            presenter.toastState.test {
                awaitItem() shouldBe ToastState()

                syncObserver.log(SyncError.FollowRejected(showCount = 1, cause = RuntimeException("boom")))
                runCurrent()

                expectNoEvents()
                presenter.toastState.value shouldBe ToastState()
            }
        }

    @Test
    fun `should show the rejected list show message given Trakt does not add two shows to a list`() =
        runTest(testDispatcher) {
            fakeTraktAuthRepository.setState(AccountAuthState.LOGGED_IN)

            presenter.toastState.test {
                awaitItem() shouldBe ToastState()

                syncObserver.log(SyncError.ListShowRejected(showCount = 2, cause = RuntimeException("boom")))

                val emitted = awaitItem()
                emitted.message shouldBe PluralsResourceKey.SyncListShowRejected.getPlural(
                    quantity = 2,
                    SyncProviderSource.TRAKT.displayName,
                    2,
                )
                emitted.type shouldBe ToastType.Error
                emitted.persistent shouldBe false
            }
        }

    @Test
    fun `should show the rejected list show message once given two rejected list shows with the same text in a row`() =
        runTest(testDispatcher) {
            fakeTraktAuthRepository.setState(AccountAuthState.LOGGED_IN)

            presenter.toastState.test {
                awaitItem() shouldBe ToastState()

                syncObserver.log(SyncError.ListShowRejected(showCount = 2, cause = RuntimeException("boom")))
                val firstToast = awaitItem()

                syncObserver.log(SyncError.ListShowRejected(showCount = 2, cause = RuntimeException("boom")))
                runCurrent()
                expectNoEvents()

                presenter.onToastShown(firstToast.id!!)

                awaitItem() shouldBe ToastState()
            }
        }

    @Test
    fun `should show no toast given no provider is signed in when a list show is rejected`() =
        runTest(testDispatcher) {
            presenter.toastState.test {
                awaitItem() shouldBe ToastState()

                syncObserver.log(SyncError.ListShowRejected(showCount = 2, cause = RuntimeException("boom")))
                runCurrent()

                expectNoEvents()
                presenter.toastState.value shouldBe ToastState()
            }
        }

    @Test
    fun `should show account limit banner given limit error occurs`() = runTest(testDispatcher) {
        presenter.accountLimitBannerVisible.test {
            awaitItem() shouldBe false

            syncObserver.log(SyncError.AccountLimitExceeded(message = "limit", cause = RuntimeException("boom")))

            awaitItem() shouldBe true
        }
    }

    @Test
    fun `should keep account limit banner hidden for the session given limit error fires again after dismiss`() =
        runTest(testDispatcher) {
            presenter.accountLimitBannerVisible.test {
                awaitItem() shouldBe false

                syncObserver.log(SyncError.AccountLimitExceeded(message = "limit", cause = RuntimeException("boom")))
                awaitItem() shouldBe true

                presenter.onDismissAccountLimitBanner()
                awaitItem() shouldBe false

                syncObserver.log(SyncError.AccountLimitExceeded(message = "limit", cause = RuntimeException("boom")))
                runCurrent()

                expectNoEvents()
                presenter.accountLimitBannerVisible.value shouldBe false
            }
        }

    @Test
    fun `should show offline banner given connection is lost`() = runTest(testDispatcher) {
        presenter.connectivityBannerState.test {
            awaitItem() shouldBe ConnectivityBannerState.Hidden

            internetConnectionChecker.setConnected(false)
            advanceTimeBy(301.milliseconds)
            runCurrent()

            awaitItem() shouldBe ConnectivityBannerState.Offline
        }
    }

    @Test
    fun `should hide offline banner given it is dismissed`() = runTest(testDispatcher) {
        presenter.connectivityBannerState.test {
            awaitItem() shouldBe ConnectivityBannerState.Hidden

            internetConnectionChecker.setConnected(false)
            advanceTimeBy(301.milliseconds)
            runCurrent()
            awaitItem() shouldBe ConnectivityBannerState.Offline

            presenter.onDismissOfflineBanner()

            awaitItem() shouldBe ConnectivityBannerState.Hidden
        }
    }

    @Test
    fun `should show offline banner again given device goes offline after a dismissed reconnect`() =
        runTest(testDispatcher) {
            presenter.connectivityBannerState.test {
                awaitItem() shouldBe ConnectivityBannerState.Hidden

                internetConnectionChecker.setConnected(false)
                advanceTimeBy(301.milliseconds)
                runCurrent()
                awaitItem() shouldBe ConnectivityBannerState.Offline

                presenter.onDismissOfflineBanner()
                awaitItem() shouldBe ConnectivityBannerState.Hidden

                internetConnectionChecker.setConnected(true)
                advanceTimeBy(301.milliseconds)
                runCurrent()
                expectNoEvents()

                internetConnectionChecker.setConnected(false)
                advanceTimeBy(301.milliseconds)
                runCurrent()

                awaitItem() shouldBe ConnectivityBannerState.Offline
            }
        }

    @Test
    fun `should flash back online given connection returns while banner is visible`() = runTest(testDispatcher) {
        presenter.connectivityBannerState.test {
            awaitItem() shouldBe ConnectivityBannerState.Hidden

            internetConnectionChecker.setConnected(false)
            advanceTimeBy(301.milliseconds)
            runCurrent()
            awaitItem() shouldBe ConnectivityBannerState.Offline

            internetConnectionChecker.setConnected(true)
            advanceTimeBy(301.milliseconds)
            runCurrent()
            awaitItem() shouldBe ConnectivityBannerState.BackOnline

            advanceTimeBy(2_501.milliseconds)
            runCurrent()

            awaitItem() shouldBe ConnectivityBannerState.Hidden
        }
    }

    @Test
    fun `should keep banner hidden given app starts online`() = runTest(testDispatcher) {
        presenter.connectivityBannerState.test {
            awaitItem() shouldBe ConnectivityBannerState.Hidden

            advanceTimeBy(400.milliseconds)
            runCurrent()

            expectNoEvents()
        }
    }

    @Test
    fun `should keep banner hidden given connection flaps within the debounce window`() = runTest(testDispatcher) {
        presenter.connectivityBannerState.test {
            awaitItem() shouldBe ConnectivityBannerState.Hidden

            internetConnectionChecker.setConnected(false)
            advanceTimeBy(100.milliseconds)
            internetConnectionChecker.setConnected(true)
            advanceTimeBy(400.milliseconds)
            runCurrent()

            expectNoEvents()
        }
    }

    @Test
    fun `should show onboarding given a signed out user has not finished it`() = runTest(testDispatcher) {
        val root = createRoot()
        advanceUntilIdle()

        root.onboardingSlot.value.child.shouldNotBeNull()
        root.onboardingSlotValue.value.child.shouldNotBeNull()
    }

    @Test
    fun `should show onboarding given a signed in user has not finished it`() = runTest(testDispatcher) {
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)

        val root = createRoot()
        advanceUntilIdle()

        root.onboardingSlot.value.child.shouldNotBeNull()
    }

    @Test
    fun `should not show onboarding given the user has finished it`() = runTest(testDispatcher) {
        preferences.setOnboardingCompleted(true)

        val root = createRoot()
        advanceUntilIdle()

        root.onboardingSlot.value.child.shouldBeNull()
        root.appUiState.value.isFetching shouldBe false
    }

    @Test
    fun `should keep fetching given the stored logins are not read yet`() = runTest(testDispatcher) {
        accountManager.setStoredLoginsRead(false)

        val root = createRoot()
        advanceUntilIdle()

        root.appUiState.value.isFetching shouldBe true
        root.onboardingSlot.value.child.shouldBeNull()

        accountManager.setStoredLoginsRead(true)
        advanceUntilIdle()

        root.appUiState.value.isFetching shouldBe false
        root.onboardingSlot.value.child.shouldNotBeNull()
    }

    @Test
    fun `should stop fetching without waiting for the stored logins given the user has finished onboarding`() = runTest(testDispatcher) {
        preferences.setOnboardingCompleted(true)
        accountManager.setStoredLoginsRead(false)

        val root = createRoot()
        advanceUntilIdle()

        root.appUiState.value.isFetching shouldBe false
    }

    @Test
    fun `should stop fetching and report the error given the launch check fails`() = runTest(testDispatcher) {
        val failures = mutableListOf<Throwable>()
        val failure = IllegalStateException("storage cannot be read")
        CoroutineCrashUtil.setUncaughtException { failures.add(it) }
        try {
            val root = createRoot(
                datastoreRepository = object : DatastoreRepository by preferences {
                    override fun observeOnboardingCompleted(): Flow<Boolean> = flow { throw failure }
                },
            )
            advanceUntilIdle()

            root.appUiState.value.isFetching shouldBe false
            root.onboardingSlot.value.child.shouldBeNull()
            failures.map { it.message } shouldContainExactly listOf(failure.message)
        } finally {
            CoroutineCrashUtil.setUncaughtException { it.printStackTrace() }
        }
    }

    @Test
    fun `should close onboarding given the user finishes it`() = runTest(testDispatcher) {
        val root = createRoot()
        advanceUntilIdle()
        root.onboardingSlot.value.child.shouldNotBeNull()

        preferences.setOnboardingCompleted(true)
        advanceUntilIdle()

        root.onboardingSlot.value.child.shouldBeNull()
    }

    @Test
    fun `should not open a deep link given onboarding shows`() = runTest(testDispatcher) {
        val root = createRoot()
        advanceUntilIdle()

        root.onDeepLink(DeepLink.DebugMenu)
        advanceUntilIdle()

        rootNavigator.navigatedRoutes.shouldBeEmpty()
    }

    @Test
    fun `should open only the newest deep link given onboarding ends`() = runTest(testDispatcher) {
        deepLinkParser.setResult("tvmaniac://show/2", DeepLink.ShowDetails(showId = 2))
        val root = createRoot()
        advanceUntilIdle()

        root.onDeepLink(DeepLink.DebugMenu)
        root.onDeepLinkUrl("tvmaniac://show/2")
        preferences.setOnboardingCompleted(true)
        advanceUntilIdle()

        rootNavigator.navigatedRoutes shouldContainExactly
            listOf(ShowDetailsRoute(ShowDetailsParam(showId = 2, forceRefresh = true)))
    }

    @Test
    fun `should open a deep link at once given onboarding does not show`() = runTest(testDispatcher) {
        preferences.setOnboardingCompleted(true)
        val root = createRoot()
        advanceUntilIdle()

        root.onDeepLink(DeepLink.DebugMenu)

        rootNavigator.navigatedRoutes shouldContainExactly listOf(DebugRoute)
    }

    @Test
    fun `should not show the notification rationale given onboarding shows`() = runTest(testDispatcher) {
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)

        val root = createRoot()
        advanceUntilIdle()

        root.onboardingSlot.value.child.shouldNotBeNull()
        root.notificationPermissionState.value.showRationale shouldBe false
    }

    @Test
    fun `should not show the notification rationale given the launch check has not ended`() = runTest(testDispatcher) {
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        accountManager.setStoredLoginsRead(false)

        val root = createRoot()
        advanceUntilIdle()

        root.notificationPermissionState.value.showRationale shouldBe false
    }

    @Test
    fun `should show the notification rationale after a delay given onboarding ends for a signed in user`() =
        runTest(testDispatcher) {
            accountManager.setActiveProvider(SyncProviderSource.TRAKT)
            val root = createRoot()
            advanceUntilIdle()

            preferences.setOnboardingCompleted(true)

            assertRationaleShowsAfterDelay(root)
        }

    @Test
    fun `should show the notification rationale after a delay given a signed in user has finished onboarding`() =
        runTest(testDispatcher) {
            preferences.setOnboardingCompleted(true)
            accountManager.setActiveProvider(SyncProviderSource.TRAKT)

            val root = createRoot()

            assertRationaleShowsAfterDelay(root)
        }

    @Test
    fun `should not show the notification rationale given a stored permission request is answered`() = runTest(testDispatcher) {
        preferences.setOnboardingCompleted(true)
        preferences.setRequestNotificationPermission(true)
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        val root = createRoot()
        advanceUntilIdle()

        root.notificationPermissionState.value.showRationale shouldBe false

        root.onNotificationPermissionResult(granted = true)
        advanceUntilIdle()

        root.notificationPermissionState.value.showRationale shouldBe false
        root.notificationPermissionState.value.requestPermission shouldBe false
    }

    @Test
    fun `should not show the notification rationale given the user answered during onboarding`() = runTest(testDispatcher) {
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        val root = createRoot()
        advanceUntilIdle()

        preferences.setNotificationPermissionAsked(true)
        preferences.setOnboardingCompleted(true)
        advanceUntilIdle()

        root.onboardingSlot.value.child.shouldBeNull()
        root.notificationPermissionState.value.showRationale shouldBe false
    }

    @Test
    fun `should request the notification permission given onboarding asks for it`() = runTest(testDispatcher) {
        val root = createRoot()
        advanceUntilIdle()

        preferences.setRequestNotificationPermission(true)
        advanceUntilIdle()

        root.onboardingSlot.value.child.shouldNotBeNull()
        root.notificationPermissionState.value.requestPermission shouldBe true
    }

    @Test
    fun `should clear a stored notification rationale given onboarding shows`() = runTest(testDispatcher) {
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        preferences.setShowNotificationRationale(true)
        val root = createRoot()
        advanceUntilIdle()
        root.onboardingSlot.value.child.shouldNotBeNull()
        root.notificationPermissionState.value.showRationale shouldBe false

        preferences.setNotificationPermissionAsked(true)
        preferences.setOnboardingCompleted(true)
        advanceUntilIdle()

        root.notificationPermissionState.value.showRationale shouldBe false
    }

    @Test
    fun `should hold a deep link given the launch check has not ended`() = runTest(testDispatcher) {
        accountManager.setStoredLoginsRead(false)
        val root = createRoot()
        root.onDeepLink(DeepLink.DebugMenu)
        advanceUntilIdle()

        accountManager.setStoredLoginsRead(true)
        advanceUntilIdle()
        root.onboardingSlot.value.child.shouldNotBeNull()
        rootNavigator.navigatedRoutes.shouldBeEmpty()

        preferences.setOnboardingCompleted(true)
        advanceUntilIdle()

        rootNavigator.navigatedRoutes shouldContainExactly listOf(DebugRoute)
    }

    @Test
    fun `should open a held deep link given the launch check ends without onboarding`() = runTest(testDispatcher) {
        preferences.setOnboardingCompleted(true)
        val root = createRoot()
        root.onDeepLink(DeepLink.DebugMenu)
        rootNavigator.navigatedRoutes.shouldBeEmpty()

        advanceUntilIdle()

        rootNavigator.navigatedRoutes shouldContainExactly listOf(DebugRoute)
    }

    @Test
    fun `should keep the held deep link given the device rotates`() = runTest(testDispatcher) {
        val instanceKeeper = InstanceKeeperDispatcher()
        val beforeRotation = LifecycleRegistry()
        val root = createRoot(componentContext = rootContext(beforeRotation, instanceKeeper = instanceKeeper))
        advanceUntilIdle()
        root.onDeepLink(DeepLink.DebugMenu)
        beforeRotation.destroy()

        createRoot(componentContext = rootContext(instanceKeeper = instanceKeeper))
        advanceUntilIdle()
        preferences.setOnboardingCompleted(true)
        advanceUntilIdle()

        rootNavigator.navigatedRoutes shouldContainExactly listOf(DebugRoute)
    }

    @Test
    fun `should show onboarding again before the launch check given the activity is recreated`() = runTest(testDispatcher) {
        val stateKeeper = StateKeeperDispatcher()
        val beforeRotation = LifecycleRegistry()
        createRoot(componentContext = rootContext(beforeRotation, stateKeeper = stateKeeper))
        advanceUntilIdle()
        val saved = stateKeeper.save()
        beforeRotation.destroy()
        accountManager.setStoredLoginsRead(false)

        val restored = createRoot(componentContext = rootContext(stateKeeper = StateKeeperDispatcher(saved)))
        advanceUntilIdle()

        restored.onboardingSlot.value.child.shouldNotBeNull()
    }

    @Test
    fun `should close a restored onboarding given the user has finished it`() = runTest(testDispatcher) {
        val stateKeeper = StateKeeperDispatcher()
        val beforeRestart = LifecycleRegistry()
        createRoot(componentContext = rootContext(beforeRestart, stateKeeper = stateKeeper))
        advanceUntilIdle()
        val saved = stateKeeper.save()
        beforeRestart.destroy()
        preferences.setOnboardingCompleted(true)

        val restored = createRoot(componentContext = rootContext(stateKeeper = StateKeeperDispatcher(saved)))
        advanceUntilIdle()

        restored.onboardingSlot.value.child.shouldBeNull()
    }

    @Test
    fun `should give back to onboarding before the home tabs`() = runTest(testDispatcher) {
        val backDispatcher = BackDispatcher()
        val handledBy = mutableListOf<String>()
        createRoot(
            componentContext = rootContext(backDispatcher = backDispatcher),
            homeTabsFactory = HomeTabsFactory { context ->
                context.backHandler.register(BackCallback { handledBy.add("home") })
                object : HomeTabs {
                    override fun onMyShowsClicked() = Unit
                }
            },
            onboardingFactory = OnboardingFactory { context ->
                context.backHandler.register(BackCallback { handledBy.add("onboarding") })
                object : Onboarding {}
            },
        )
        advanceUntilIdle()

        backDispatcher.back()

        handledBy shouldContainExactly listOf("onboarding")
    }

    @Test
    fun `should close onboarding given the stored notification rationale cannot be cleared`() = runTest(testDispatcher) {
        val failures = mutableListOf<Throwable>()
        CoroutineCrashUtil.setUncaughtException { failures.add(it) }
        try {
            val root = createRoot(
                datastoreRepository = object : DatastoreRepository by preferences {
                    override suspend fun setShowNotificationRationale(show: Boolean): Unit = throw IllegalStateException("storage is full")
                },
            )
            advanceUntilIdle()
            root.onboardingSlot.value.child.shouldNotBeNull()

            preferences.setOnboardingCompleted(true)
            advanceUntilIdle()

            root.onboardingSlot.value.child.shouldBeNull()
            failures.map { it.message } shouldContainExactly listOf("storage is full")
        } finally {
            CoroutineCrashUtil.setUncaughtException { it.printStackTrace() }
        }
    }

    @Test
    fun `should open What's New a second after the stored logins are read given an update with a new highlight`() =
        runTest(testDispatcher) {
            insertViewerOfTheOldBuild()
            accountManager.setStoredLoginsRead(false)
            createRoot(buildHighlights = UPDATED_BUILD)
            advanceUntilIdle()
            rootNavigator.activatedOverlays.shouldBeEmpty()

            accountManager.setStoredLoginsRead(true)
            advanceTimeBy(999.milliseconds)
            runCurrent()
            rootNavigator.activatedOverlays.shouldBeEmpty()

            advanceTimeBy(2.milliseconds)
            runCurrent()
            rootNavigator.activatedOverlays shouldContainExactly listOf(whatsNewRoute)
        }

    @Test
    fun `should not open What's New again given the viewer dismisses it and starts the app again`() = runTest(testDispatcher) {
        insertViewerOfTheOldBuild()
        val firstStart = LifecycleRegistry()
        createRoot(componentContext = rootContext(firstStart), buildHighlights = UPDATED_BUILD)
        advanceUntilIdle()

        openedWhatsNewScreens.single().dispatch(WhatsNewAction.Dismissed)
        advanceUntilIdle()
        firstStart.destroy()
        createRoot(buildHighlights = UPDATED_BUILD)
        advanceUntilIdle()

        rootNavigator.activatedOverlays shouldContainExactly listOf(whatsNewRoute)
        preferences.observeSeenHighlights().first() shouldBe setOf(OLD_HIGHLIGHT, NEW_HIGHLIGHT)
    }

    @Test
    fun `should not open What's New given a new install ends onboarding during the wait`() = runTest(testDispatcher) {
        val root = createRoot(buildHighlights = UPDATED_BUILD)
        advanceTimeBy(500.milliseconds)
        root.onboardingSlot.value.child.shouldNotBeNull()

        preferences.setOnboardingCompleted(true)
        advanceUntilIdle()

        root.onboardingSlot.value.child.shouldBeNull()
        rootNavigator.activatedOverlays.shouldBeEmpty()
        preferences.observeSeenHighlights().first() shouldBe setOf(OLD_HIGHLIGHT, NEW_HIGHLIGHT)
    }

    @Test
    fun `should not open What's New given the build has no new highlight`() = runTest(testDispatcher) {
        insertViewerOfTheOldBuild()

        createRoot(buildHighlights = OLD_HIGHLIGHT)
        advanceUntilIdle()

        rootNavigator.activatedOverlays.shouldBeEmpty()
    }

    @Test
    fun `should not open What's New given the switch is off`() = runTest(testDispatcher) {
        insertViewerOfTheOldBuild()
        preferences.saveWhatsNewEnabled(false)

        createRoot(buildHighlights = UPDATED_BUILD)
        advanceUntilIdle()

        rootNavigator.activatedOverlays.shouldBeEmpty()
    }

    @Test
    fun `should not open What's New given a link opens a show before the wait`() = runTest(testDispatcher) {
        insertViewerOfTheOldBuild()
        val root = createRoot(buildHighlights = UPDATED_BUILD)

        root.onDeepLink(DeepLink.ShowDetails(showId = SHOW_ID))
        advanceUntilIdle()

        rootNavigator.navigatedRoutes shouldContainExactly listOf(linkedShowRoute)
        rootNavigator.activatedOverlays.shouldBeEmpty()
        preferences.observeSeenHighlights().first() shouldBe setOf(OLD_HIGHLIGHT)
    }

    @Test
    fun `should not open What's New given a link URL arrives during the wait`() = runTest(testDispatcher) {
        insertViewerOfTheOldBuild()
        deepLinkParser.setResult(SHOW_LINK_URL, DeepLink.ShowDetails(showId = SHOW_ID))
        val root = createRoot(buildHighlights = UPDATED_BUILD)
        advanceTimeBy(500.milliseconds)

        root.onDeepLinkUrl(SHOW_LINK_URL)
        advanceUntilIdle()

        rootNavigator.navigatedRoutes shouldContainExactly listOf(linkedShowRoute)
        rootNavigator.activatedOverlays.shouldBeEmpty()
        preferences.observeSeenHighlights().first() shouldBe setOf(OLD_HIGHLIGHT)
    }

    @Test
    fun `should open What's New given a URL that opens no screen`() = runTest(testDispatcher) {
        insertViewerOfTheOldBuild()
        val root = createRoot(buildHighlights = UPDATED_BUILD)

        root.onDeepLinkUrl("tvmaniac://unknown")
        advanceUntilIdle()

        rootNavigator.activatedOverlays shouldContainExactly listOf(whatsNewRoute)
    }

    @Test
    fun `should not open What's New given a sheet is open`() = runTest(testDispatcher) {
        insertViewerOfTheOldBuild()
        createRoot(buildHighlights = UPDATED_BUILD)
        advanceTimeBy(500.milliseconds)

        rootNavigator.navigateTo(ratingSheetRoute)
        advanceUntilIdle()

        rootNavigator.activatedOverlays shouldContainExactly listOf(ratingSheetRoute)
        preferences.observeSeenHighlights().first() shouldBe setOf(OLD_HIGHLIGHT)
    }

    @Test
    fun `should not open What's New given the notification prompt shows`() = runTest(testDispatcher) {
        insertViewerOfTheOldBuild()
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)

        val root = createRoot(buildHighlights = UPDATED_BUILD)
        advanceUntilIdle()

        root.notificationPermissionState.value.showRationale shouldBe true
        rootNavigator.activatedOverlays.shouldBeEmpty()
        preferences.observeSeenHighlights().first() shouldBe setOf(OLD_HIGHLIGHT)
    }

    @Test
    fun `should not open What's New given the system asks for the notification permission`() = runTest(testDispatcher) {
        insertViewerOfTheOldBuild()
        preferences.setRequestNotificationPermission(true)

        createRoot(buildHighlights = UPDATED_BUILD)
        advanceUntilIdle()

        rootNavigator.activatedOverlays.shouldBeEmpty()
        preferences.observeSeenHighlights().first() shouldBe setOf(OLD_HIGHLIGHT)
    }

    @Test
    fun `should not open What's New given onboarding shows`() = runTest(testDispatcher) {
        insertViewerOfTheOldBuild()
        preferences.setOnboardingCompleted(false)

        val root = createRoot(buildHighlights = UPDATED_BUILD)
        advanceUntilIdle()

        root.onboardingSlot.value.child.shouldNotBeNull()
        rootNavigator.activatedOverlays.shouldBeEmpty()
        preferences.observeSeenHighlights().first() shouldBe setOf(OLD_HIGHLIGHT)
    }

    @Test
    fun `should not open What's New given the switch is turned off during the wait`() = runTest(testDispatcher) {
        insertViewerOfTheOldBuild()
        createRoot(buildHighlights = UPDATED_BUILD)
        advanceTimeBy(500.milliseconds)

        preferences.saveWhatsNewEnabled(false)
        advanceUntilIdle()

        rootNavigator.activatedOverlays.shouldBeEmpty()
    }

    @Test
    fun `should not open What's New given the viewer closes it from Settings during the wait`() = runTest(testDispatcher) {
        insertViewerOfTheOldBuild()
        createRoot(buildHighlights = UPDATED_BUILD)
        advanceTimeBy(500.milliseconds)

        rootNavigator.navigateTo(settingsWhatsNewRoute)
        openedWhatsNewScreens.single().dispatch(WhatsNewAction.Dismissed)
        advanceUntilIdle()

        rootNavigator.activatedOverlays shouldContainExactly listOf(settingsWhatsNewRoute)
    }

    @Test
    fun `should save the highlights of a new install given a link stops the check`() = runTest(testDispatcher) {
        val root = createRoot(buildHighlights = UPDATED_BUILD)

        root.onDeepLink(DeepLink.DebugMenu)
        advanceUntilIdle()

        rootNavigator.activatedOverlays.shouldBeEmpty()
        preferences.observeSeenHighlights().first() shouldBe setOf(OLD_HIGHLIGHT, NEW_HIGHLIGHT)
    }

    @Test
    fun `should not open What's New given the rationale is accepted and only the first write is done`() = runTest(testDispatcher) {
        insertViewerOfTheOldBuild()
        preferences.setShowNotificationRationale(true)
        val firstWriteOnly = Mutex()
        val root = createRoot(
            buildHighlights = UPDATED_BUILD,
            datastoreRepository = object : DatastoreRepository by preferences {
                override suspend fun setShowNotificationRationale(show: Boolean) {
                    firstWriteOnly.lock()
                    preferences.setShowNotificationRationale(show)
                }

                override suspend fun setRequestNotificationPermission(request: Boolean) {
                    firstWriteOnly.lock()
                    preferences.setRequestNotificationPermission(request)
                }
            },
        )
        advanceTimeBy(500.milliseconds)

        root.onRationaleAccepted()
        advanceUntilIdle()

        rootNavigator.activatedOverlays.shouldBeEmpty()
    }

    @Test
    fun `should close What's New and open the show given a link arrives while it shows`() = runTest(testDispatcher) {
        insertViewerOfTheOldBuild()
        deepLinkParser.setResult(SHOW_LINK_URL, DeepLink.ShowDetails(showId = SHOW_ID))
        var overlaySlot: Value<ChildSlot<*, Any>>? = null
        val overlayWhenTheShowOpens = mutableListOf<Any?>()
        val root = createRoot(
            buildHighlights = UPDATED_BUILD,
            navigator = object : Navigator by rootNavigator {
                override fun <T : Any> buildOverlaySlot(
                    componentContext: ComponentContext,
                    childFactory: (NavRoute, ComponentContext) -> T,
                ): Value<ChildSlot<*, T>> = rootNavigator.buildOverlaySlot(componentContext, childFactory)
                    .also { overlaySlot = it }

                override fun navigateTo(route: NavRoute) {
                    if (route == linkedShowRoute) overlayWhenTheShowOpens.add(overlaySlot?.value?.child?.configuration)
                    rootNavigator.navigateTo(route)
                }
            },
        )
        advanceUntilIdle()
        root.episodeSheetSlot.value.child.shouldNotBeNull()

        root.onDeepLinkUrl(SHOW_LINK_URL)
        advanceUntilIdle()

        root.episodeSheetSlot.value.child.shouldBeNull()
        overlayWhenTheShowOpens shouldContainExactly listOf(null)
        rootNavigator.navigatedRoutes shouldContainExactly listOf(linkedShowRoute)
        preferences.observeSeenHighlights().first() shouldBe setOf(OLD_HIGHLIGHT)
    }

    @Test
    fun `should keep another sheet open given a link to a show`() = runTest(testDispatcher) {
        preferences.setOnboardingCompleted(true)
        val root = createRoot()
        advanceUntilIdle()
        rootNavigator.navigateTo(ratingSheetRoute)
        advanceUntilIdle()

        root.onDeepLink(DeepLink.ShowDetails(showId = SHOW_ID))
        advanceUntilIdle()

        root.episodeSheetSlot.value.child.shouldNotBeNull()
        rootNavigator.navigatedRoutes shouldContainExactly listOf(linkedShowRoute)
    }

    @Test
    fun `should open What's New only once given the activity is recreated while it shows`() = runTest(testDispatcher) {
        insertViewerOfTheOldBuild()
        val stateKeeper = StateKeeperDispatcher()
        val beforeRotation = LifecycleRegistry()
        createRoot(componentContext = rootContext(beforeRotation, stateKeeper = stateKeeper), buildHighlights = UPDATED_BUILD)
        advanceUntilIdle()
        val saved = stateKeeper.save()
        beforeRotation.destroy()

        createRoot(componentContext = rootContext(stateKeeper = StateKeeperDispatcher(saved)), buildHighlights = UPDATED_BUILD)
        advanceUntilIdle()

        rootNavigator.activatedOverlays shouldContainExactly listOf(whatsNewRoute)
    }

    @Test
    fun `should open What's New given the activity is recreated during the wait`() = runTest(testDispatcher) {
        insertViewerOfTheOldBuild()
        val stateKeeper = StateKeeperDispatcher()
        val beforeRotation = LifecycleRegistry()
        createRoot(componentContext = rootContext(beforeRotation, stateKeeper = stateKeeper), buildHighlights = UPDATED_BUILD)
        advanceTimeBy(500.milliseconds)
        val saved = stateKeeper.save()
        beforeRotation.destroy()

        createRoot(componentContext = rootContext(stateKeeper = StateKeeperDispatcher(saved)), buildHighlights = UPDATED_BUILD)
        advanceUntilIdle()

        rootNavigator.activatedOverlays shouldContainExactly listOf(whatsNewRoute)
    }

    @Test
    fun `should open What's New given the app is restored after a link kept it closed`() = runTest(testDispatcher) {
        insertViewerOfTheOldBuild()
        val stateKeeper = StateKeeperDispatcher()
        val firstProcess = LifecycleRegistry()
        val root = createRoot(componentContext = rootContext(firstProcess, stateKeeper = stateKeeper), buildHighlights = UPDATED_BUILD)
        root.onDeepLink(DeepLink.DebugMenu)
        advanceUntilIdle()
        val saved = stateKeeper.save()
        firstProcess.destroy()

        createRoot(componentContext = rootContext(stateKeeper = StateKeeperDispatcher(saved)), buildHighlights = UPDATED_BUILD)
        advanceUntilIdle()

        rootNavigator.activatedOverlays shouldContainExactly listOf(whatsNewRoute)
    }

    @Test
    fun `should open What's New again given the app is restored after a link closed it`() = runTest(testDispatcher) {
        insertViewerOfTheOldBuild()
        val stateKeeper = StateKeeperDispatcher()
        val firstProcess = LifecycleRegistry()
        val root = createRoot(componentContext = rootContext(firstProcess, stateKeeper = stateKeeper), buildHighlights = UPDATED_BUILD)
        advanceUntilIdle()
        root.onDeepLink(DeepLink.DebugMenu)
        advanceUntilIdle()
        val saved = stateKeeper.save()
        firstProcess.destroy()

        createRoot(componentContext = rootContext(stateKeeper = StateKeeperDispatcher(saved)), buildHighlights = UPDATED_BUILD)
        advanceUntilIdle()

        rootNavigator.activatedOverlays shouldContainExactly listOf(whatsNewRoute, whatsNewRoute)
    }

    @Test
    fun `should not open What's New again given the device rotates after a link closed it`() = runTest(testDispatcher) {
        insertViewerOfTheOldBuild()
        val instanceKeeper = InstanceKeeperDispatcher()
        val stateKeeper = StateKeeperDispatcher()
        val beforeRotation = LifecycleRegistry()
        val root = createRoot(
            componentContext = rootContext(beforeRotation, stateKeeper = stateKeeper, instanceKeeper = instanceKeeper),
            buildHighlights = UPDATED_BUILD,
        )
        advanceUntilIdle()
        root.onDeepLink(DeepLink.DebugMenu)
        advanceUntilIdle()
        val saved = stateKeeper.save()
        beforeRotation.destroy()

        createRoot(
            componentContext = rootContext(stateKeeper = StateKeeperDispatcher(saved), instanceKeeper = instanceKeeper),
            buildHighlights = UPDATED_BUILD,
        )
        advanceUntilIdle()

        rootNavigator.activatedOverlays shouldContainExactly listOf(whatsNewRoute)
    }

    @Test
    fun `should open What's New after an update given the first start ends during the wait`() = runTest(testDispatcher) {
        preferences.setOnboardingCompleted(true)
        val firstStart = LifecycleRegistry()
        createRoot(componentContext = rootContext(firstStart), buildHighlights = OLD_HIGHLIGHT)
        advanceTimeBy(500.milliseconds)
        firstStart.destroy()

        createRoot(buildHighlights = UPDATED_BUILD)
        advanceUntilIdle()

        rootNavigator.activatedOverlays shouldContainExactly listOf(whatsNewRoute)
        preferences.observeSeenHighlights().first() shouldBe setOf(OLD_HIGHLIGHT)
    }

    @Test
    fun `should not open What's New given the device rotates after a link`() = runTest(testDispatcher) {
        insertViewerOfTheOldBuild()
        val instanceKeeper = InstanceKeeperDispatcher()
        val stateKeeper = StateKeeperDispatcher()
        val beforeRotation = LifecycleRegistry()
        val root = createRoot(
            componentContext = rootContext(beforeRotation, stateKeeper = stateKeeper, instanceKeeper = instanceKeeper),
            buildHighlights = UPDATED_BUILD,
        )
        root.onDeepLink(DeepLink.DebugMenu)
        advanceTimeBy(500.milliseconds)
        val saved = stateKeeper.save()
        beforeRotation.destroy()

        createRoot(
            componentContext = rootContext(stateKeeper = StateKeeperDispatcher(saved), instanceKeeper = instanceKeeper),
            buildHighlights = UPDATED_BUILD,
        )
        advanceUntilIdle()

        rootNavigator.activatedOverlays.shouldBeEmpty()
    }

    @Test
    fun `should open What's New given the app is restored after a sheet kept it closed`() = runTest(testDispatcher) {
        insertViewerOfTheOldBuild()
        val stateKeeper = StateKeeperDispatcher()
        val firstProcess = LifecycleRegistry()
        createRoot(componentContext = rootContext(firstProcess, stateKeeper = stateKeeper), buildHighlights = UPDATED_BUILD)
        rootNavigator.navigateTo(ratingSheetRoute)
        advanceUntilIdle()
        rootNavigator.dismissOverlay()
        val saved = stateKeeper.save()
        firstProcess.destroy()

        createRoot(componentContext = rootContext(stateKeeper = StateKeeperDispatcher(saved)), buildHighlights = UPDATED_BUILD)
        advanceUntilIdle()

        rootNavigator.activatedOverlays shouldContainExactly listOf(ratingSheetRoute, whatsNewRoute)
    }

    @Test
    fun `should not open What's New given the device rotates after a sheet kept it closed`() = runTest(testDispatcher) {
        insertViewerOfTheOldBuild()
        val instanceKeeper = InstanceKeeperDispatcher()
        val stateKeeper = StateKeeperDispatcher()
        val beforeRotation = LifecycleRegistry()
        createRoot(
            componentContext = rootContext(beforeRotation, stateKeeper = stateKeeper, instanceKeeper = instanceKeeper),
            buildHighlights = UPDATED_BUILD,
        )
        rootNavigator.navigateTo(ratingSheetRoute)
        advanceUntilIdle()
        rootNavigator.dismissOverlay()
        val saved = stateKeeper.save()
        beforeRotation.destroy()

        createRoot(
            componentContext = rootContext(stateKeeper = StateKeeperDispatcher(saved), instanceKeeper = instanceKeeper),
            buildHighlights = UPDATED_BUILD,
        )
        advanceUntilIdle()

        rootNavigator.activatedOverlays shouldContainExactly listOf(ratingSheetRoute)
    }

    @Test
    fun `should keep a What's New that Settings opened given the activity is recreated during the wait`() = runTest(testDispatcher) {
        insertViewerOfTheOldBuild()
        val stateKeeper = StateKeeperDispatcher()
        val beforeRotation = LifecycleRegistry()
        createRoot(componentContext = rootContext(beforeRotation, stateKeeper = stateKeeper), buildHighlights = UPDATED_BUILD)
        rootNavigator.navigateTo(settingsWhatsNewRoute)
        advanceTimeBy(500.milliseconds)
        val saved = stateKeeper.save()
        beforeRotation.destroy()
        rootNavigator.reset()

        val root = createRoot(
            componentContext = rootContext(stateKeeper = StateKeeperDispatcher(saved)),
            navigator = navigatorRestoring(settingsWhatsNewRoute),
            buildHighlights = UPDATED_BUILD,
        )
        advanceUntilIdle()

        root.episodeSheetSlot.value.child.shouldNotBeNull()
        rootNavigator.overlayDismissCount shouldBe 0
    }

    @Test
    fun `should not open What's New again given the viewer closes a restored one during the wait`() = runTest(testDispatcher) {
        insertViewerOfTheOldBuild()
        val saved = saveStateWhileWhatsNewShows()
        createRoot(
            componentContext = rootContext(stateKeeper = StateKeeperDispatcher(saved)),
            navigator = navigatorRestoring(whatsNewRoute),
            buildHighlights = UPDATED_BUILD,
        )
        advanceTimeBy(500.milliseconds)

        openedWhatsNewScreens.last().dispatch(WhatsNewAction.Dismissed)
        advanceUntilIdle()

        rootNavigator.activatedOverlays shouldContainExactly listOf(whatsNewRoute)
    }

    @Test
    fun `should open What's New once given an older build saved that it opened`() = runTest(testDispatcher) {
        insertViewerOfTheOldBuild()
        val saved = saveStateWhileWhatsNewShows()

        createRoot(
            componentContext = rootContext(stateKeeper = StateKeeperDispatcher(saved)),
            buildHighlights = UPDATED_BUILD,
            appMetadata = newerBuild,
        )
        advanceUntilIdle()

        rootNavigator.activatedOverlays shouldContainExactly listOf(whatsNewRoute)
    }

    @Test
    fun `should close a restored What's New given the newer build has nothing new`() = runTest(testDispatcher) {
        insertViewerOfTheOldBuild()
        val saved = saveStateWhileWhatsNewShows()

        val root = createRoot(
            componentContext = rootContext(stateKeeper = StateKeeperDispatcher(saved)),
            navigator = navigatorRestoring(whatsNewRoute),
            buildHighlights = OLD_HIGHLIGHT,
            appMetadata = newerBuild,
        )
        root.episodeSheetSlot.value.child.shouldBeNull()
        advanceUntilIdle()

        root.episodeSheetSlot.value.child.shouldBeNull()
        preferences.observeSeenHighlights().first() shouldBe setOf(OLD_HIGHLIGHT)
    }

    @Test
    fun `should show one What's New with the new highlight given the older build left it open`() = runTest(testDispatcher) {
        insertViewerOfTheOldBuild()
        val saved = saveStateWhileWhatsNewShows()

        val root = createRoot(
            componentContext = rootContext(stateKeeper = StateKeeperDispatcher(saved)),
            navigator = navigatorRestoring(whatsNewRoute),
            buildHighlights = UPDATED_BUILD,
            appMetadata = newerBuild,
        )
        val published = mutableListOf<Any?>()
        root.episodeSheetSlotValue.subscribe { slot -> published.add(slot.child?.configuration) }
        advanceUntilIdle()

        published.zipWithNext().filter { (before, after) -> before != after } shouldContainExactly listOf(null to whatsNewRoute)
        openedWhatsNewScreens.last().state.value.highlights.map { it.title } shouldContainExactly listOf("Meet the cast")
        preferences.observeSeenHighlights().first() shouldBe setOf(OLD_HIGHLIGHT)
    }

    @Test
    fun `should keep a restored What's New given the same build is recreated`() = runTest(testDispatcher) {
        insertViewerOfTheOldBuild()
        val saved = saveStateWhileWhatsNewShows()

        val root = createRoot(
            componentContext = rootContext(stateKeeper = StateKeeperDispatcher(saved)),
            navigator = navigatorRestoring(whatsNewRoute),
            buildHighlights = UPDATED_BUILD,
        )
        advanceUntilIdle()

        root.episodeSheetSlot.value.child.shouldNotBeNull()
        rootNavigator.activatedOverlays shouldContainExactly listOf(whatsNewRoute)
        rootNavigator.overlayDismissCount shouldBe 0
    }

    private fun TestScope.saveStateWhileWhatsNewShows(): SerializableContainer {
        val stateKeeper = StateKeeperDispatcher()
        val firstRun = LifecycleRegistry()
        createRoot(componentContext = rootContext(firstRun, stateKeeper = stateKeeper), buildHighlights = UPDATED_BUILD)
        advanceUntilIdle()
        rootNavigator.activatedOverlays shouldContainExactly listOf(whatsNewRoute)
        val saved = stateKeeper.save()
        firstRun.destroy()
        rootNavigator.reset()
        return saved
    }

    private fun navigatorRestoring(route: NavRoute): Navigator = object : Navigator by rootNavigator {
        override fun <T : Any> buildOverlaySlot(
            componentContext: ComponentContext,
            childFactory: (NavRoute, ComponentContext) -> T,
        ): Value<ChildSlot<*, T>> = rootNavigator.buildOverlaySlot(componentContext, childFactory)
            .also { rootNavigator.navigateTo(route) }
    }

    private val newerBuild = FakeAppMetadata.DEFAULT.copy(versionCode = FakeAppMetadata.DEFAULT.versionCode + 1)

    private fun rootContext(
        lifecycle: LifecycleRegistry = LifecycleRegistry(),
        stateKeeper: StateKeeper = StateKeeperDispatcher(),
        instanceKeeper: InstanceKeeper = InstanceKeeperDispatcher(),
        backDispatcher: BackDispatcher = BackDispatcher(),
    ): ComponentContext {
        lifecycle.resume()
        return DefaultComponentContext(
            lifecycle = lifecycle,
            stateKeeper = stateKeeper,
            instanceKeeper = instanceKeeper,
            backHandler = backDispatcher,
        )
    }

    private fun TestScope.assertRationaleShowsAfterDelay(root: RootPresenter) {
        advanceTimeBy(499.milliseconds)
        runCurrent()
        root.notificationPermissionState.value.showRationale shouldBe false

        advanceTimeBy(2.milliseconds)
        runCurrent()
        root.notificationPermissionState.value.showRationale shouldBe true
    }

    private fun createRoot(
        componentContext: ComponentContext = DefaultComponentContext(lifecycle = lifecycle),
        homeTabsFactory: HomeTabsFactory = HomeTabsFactory {
            object : HomeTabs {
                override fun onMyShowsClicked() = Unit
            }
        },
        onboardingFactory: OnboardingFactory = OnboardingFactory { object : Onboarding {} },
        datastoreRepository: DatastoreRepository = preferences,
        buildHighlights: String = "",
        navigator: Navigator = rootNavigator,
        appMetadata: AppMetadata = FakeAppMetadata.DEFAULT,
    ): RootPresenter {
        val userRepository = FakeUserRepository()
        val whatsNewConfig = object : WhatsNewConfig {
            override val highlights: String = buildHighlights
            override val changeLog: String = ""
        }
        return DefaultRootPresenter(
            componentContext = componentContext,
            navigator = navigator,
            navDestinations = setOf(
                whatsNewDestination(whatsNewConfig, datastoreRepository),
                NavDestination.Overlay(RatingSheetRoute::class) { _, _ -> ScreenDestination(Unit) },
            ),
            homeTabsFactory = homeTabsFactory,
            onboardingFactory = onboardingFactory,
            notificationRationale = DefaultNotificationRationale(preferences),
            accountManager = accountManager,
            updateUserProfileData = UpdateUserProfileData(
                userRepository = userRepository,
                listRepository = FakeListRepository(),
                activeProviderFeatures = { FakeProviderFeatures() },
                dispatchers = AppCoroutineDispatchers(
                    io = testDispatcher,
                    computation = testDispatcher,
                    databaseWrite = testDispatcher,
                    databaseRead = testDispatcher,
                    main = testDispatcher,
                ),
            ),
            logoutInteractor = LogoutInteractor(accountManager, userRepository, preferences, logoutHandler),
            resolveEpisodeIdInteractor = ResolveEpisodeIdInteractor(FakeEpisodeRepository()),
            deepLinkParser = deepLinkParser,
            logger = FakeLogger(),
            datastoreRepository = datastoreRepository,
            syncObserver = FakeSyncObserver(),
            localizer = FakeLocalizer(),
            errorToStringMapper = ErrorToStringMapper { throwable, _ -> throwable.toString() },
            internetConnectionChecker = FakeInternetConnectionChecker(),
            whatsNewInteractor = WhatsNewInteractor(
                whatsNewConfig = whatsNewConfig,
                datastoreRepository = datastoreRepository,
            ),
            appMetadata = appMetadata,
        )
    }

    private fun whatsNewDestination(
        whatsNewConfig: WhatsNewConfig,
        datastoreRepository: DatastoreRepository,
    ) = NavDestination.Overlay(WhatsNewRoute::class) { route, componentContext ->
        val screen = createGraphFactory<WhatsNewTestGraph.Factory>().create(
            componentContext = componentContext,
            navigator = rootNavigator,
            datastoreRepository = datastoreRepository,
            whatsNewConfig = whatsNewConfig,
            appScopeLauncher = FakeAppScopeLauncher(CoroutineScope(testDispatcher)),
            localizer = FakeLocalizer(),
            appMetadata = FakeAppMetadata.DEFAULT,
        ).presenterFactory.create(route.unseenOnly)
        openedWhatsNewScreens.add(screen)
        ScreenDestination(screen)
    }

    private suspend fun insertViewerOfTheOldBuild() {
        preferences.setOnboardingCompleted(true)
        preferences.setSeenHighlights(setOf(OLD_HIGHLIGHT))
    }

    private val whatsNewRoute = WhatsNewRoute(unseenOnly = true)

    private val settingsWhatsNewRoute = WhatsNewRoute(unseenOnly = false)

    private val ratingSheetRoute = RatingSheetRoute(RatingSheetParam(ratingType = RatingSheetType.EPISODE, id = 1))

    private val linkedShowRoute = ShowDetailsRoute(param = ShowDetailsParam(showId = SHOW_ID, forceRefresh = true))

    private val showRoute = ShowDetailsRoute(param = ShowDetailsParam(showId = SHOW_ID))

    private fun episodeRoute(episodeId: Long) = EpisodeDetailsRoute(EpisodeDetailsParam(episodeId = episodeId))

    private fun linkToEpisode(episodeNumber: Long) = DeepLink.Episode(showId = SHOW_ID, seasonNumber = 1, episodeNumber = episodeNumber)

    private fun insertSeasonWithTwoEpisodes() {
        database.tvShowQueries.upsert(
            tmdb_id = Id(SHOW_ID),
            name = "Game of Thrones",
            overview = "",
            language = null,
            year = null,
            ratings = 0.0,
            vote_count = 0,
            genres = null,
            status = null,
            episode_numbers = null,
            season_numbers = null,
            poster_path = null,
            backdrop_path = null,
        )
        val showId = database.tvShowQueries.getShowIdByTmdbId(Id(SHOW_ID)).executeAsOne()

        database.seasonsQueries.upsert(
            id = Id(SEASON_ID),
            show_id = showId,
            season_number = 1,
            episode_count = 2,
            title = "Season 1",
            overview = null,
            image_url = null,
        )
        listOf(1L, 2L).forEach { number ->
            database.episodesQueries.upsert(
                id = Id(number),
                season_id = Id(SEASON_ID),
                show_id = showId,
                title = "Episode $number",
                overview = "",
                runtime = null,
                vote_count = 0,
                ratings = 0.0,
                episode_number = number,
                image_url = null,
                first_aired = null,
            )
        }
    }

    private companion object {
        private const val SHOW_ID = 1399L
        private const val SEASON_ID = 3624L
        private const val SHOW_LINK_URL = "tvmaniac://show/1399"
        private const val OLD_HIGHLIGHT = "Episode shortcuts | Hold an episode to see what you can do."
        private const val NEW_HIGHLIGHT = "Meet the cast | Tap a person to see their other shows."
        private const val UPDATED_BUILD = "$NEW_HIGHLIGHT\n$OLD_HIGHLIGHT"
    }
}
