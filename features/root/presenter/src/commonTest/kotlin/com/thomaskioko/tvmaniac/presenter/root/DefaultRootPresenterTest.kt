package com.thomaskioko.tvmaniac.presenter.root

import app.cash.turbine.test
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.decompose.router.stack.ChildStack
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.destroy
import com.arkivanov.essenty.lifecycle.resume
import com.thomaskioko.root.model.AppUiState
import com.thomaskioko.root.model.NotificationPermissionState
import com.thomaskioko.tvmaniac.accountmanager.api.AccountAuthState
import com.thomaskioko.tvmaniac.accountmanager.api.AuthError
import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.accountmanager.api.TokenRefreshResult
import com.thomaskioko.tvmaniac.accountmanager.api.displayName
import com.thomaskioko.tvmaniac.core.connectivity.testing.FakeInternetConnectionChecker
import com.thomaskioko.tvmaniac.core.deeplink.api.DeepLink
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiHttpException
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiNetworkException
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiService
import com.thomaskioko.tvmaniac.core.theme.api.Theme
import com.thomaskioko.tvmaniac.datastore.api.AppTheme
import com.thomaskioko.tvmaniac.datastore.api.DatastoreRepository
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.TvManiacDatabase
import com.thomaskioko.tvmaniac.episodedetails.nav.EpisodeDetailsParam
import com.thomaskioko.tvmaniac.episodedetails.nav.EpisodeDetailsRoute
import com.thomaskioko.tvmaniac.i18n.PluralsResourceKey
import com.thomaskioko.tvmaniac.i18n.StringResourceKey
import com.thomaskioko.tvmaniac.i18n.testing.util.getPlural
import com.thomaskioko.tvmaniac.i18n.testing.util.getString
import com.thomaskioko.tvmaniac.moreshows.nav.MoreShowsRoute
import com.thomaskioko.tvmaniac.navigation.Navigator
import com.thomaskioko.tvmaniac.navigation.RootChild
import com.thomaskioko.tvmaniac.oauth.api.AuthStateHolder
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
import com.thomaskioko.tvmaniac.trailers.nav.TrailersRoute
import com.thomaskioko.tvmaniac.traktauth.testing.FakeTraktAuthRepository
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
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
    protected val testDispatcher: TestDispatcher = StandardTestDispatcher()

    protected lateinit var presenter: RootPresenter

    private val RootPresenter.activeTabStack: Flow<ChildStack<*, RootChild>>
        get() = (homeTabs as HomePresenter).hostState.map { it.tabStacks.getValue(it.activeRoot) }

    @BeforeTest
    fun before() {
        Dispatchers.setMain(testDispatcher)
        lifecycle.resume()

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
    fun `should refresh the sign-in again given a second provider expires while the first still has its error`() =
        runTest(testDispatcher) {
            fakeTraktAuthRepository.setState(AccountAuthState.LOGGED_IN)
            fakeTraktAuthRepository.setRefreshOutcome(TokenRefreshResult.Failed("expired"))
            runCurrent()

            authStateHolder.setAuthError(SyncProviderSource.SIMKL, AuthError.TokenExpired)
            runCurrent()
            fakeTraktAuthRepository.refreshTokenCallCount() shouldBe 1

            fakeTraktAuthRepository.setState(AccountAuthState.LOGGED_IN)
            fakeTraktAuthRepository.setAuthError(AuthError.TokenExpired)
            runCurrent()

            fakeTraktAuthRepository.refreshTokenCallCount() shouldBe 2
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
            awaitItem() shouldBe NotificationPermissionState(showRationale = false)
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
    }
}
