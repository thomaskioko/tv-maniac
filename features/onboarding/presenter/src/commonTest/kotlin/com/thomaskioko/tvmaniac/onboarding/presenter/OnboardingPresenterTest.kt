package com.thomaskioko.tvmaniac.onboarding.presenter

import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.backhandler.BackDispatcher
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.destroy
import com.arkivanov.essenty.lifecycle.resume
import com.arkivanov.essenty.statekeeper.StateKeeperDispatcher
import com.thomaskioko.tvmaniac.accountmanager.api.AuthError
import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.accountmanager.testing.FakeAccountManager
import com.thomaskioko.tvmaniac.accountmanager.testing.FakeAuthManager
import com.thomaskioko.tvmaniac.core.theme.api.Theme
import com.thomaskioko.tvmaniac.data.popularshows.testing.FakePopularShowsRepository
import com.thomaskioko.tvmaniac.data.trendingshows.testing.FakeTrendingShowsRepository
import com.thomaskioko.tvmaniac.datastore.api.AppTheme
import com.thomaskioko.tvmaniac.datastore.api.DatastoreRepository
import com.thomaskioko.tvmaniac.datastore.testing.FakeDatastoreRepository
import com.thomaskioko.tvmaniac.domain.discover.ObservePopularShowsInteractor
import com.thomaskioko.tvmaniac.domain.discover.ObserveTrendingShowsInteractor
import com.thomaskioko.tvmaniac.featureflags.testing.FakeFeatureFlag
import com.thomaskioko.tvmaniac.i18n.StringResourceKey
import com.thomaskioko.tvmaniac.i18n.testing.FakeLocalizer
import com.thomaskioko.tvmaniac.i18n.testing.util.BaseLocalizerTest
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingPage.NOTIFICATIONS
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingPage.PRIVACY
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingPage.SIGN_IN
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingPage.THEME
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingPage.WELCOME
import com.thomaskioko.tvmaniac.shows.api.model.ShowEntity
import com.thomaskioko.tvmaniac.subscription.api.SubscriptionFeature
import com.thomaskioko.tvmaniac.subscription.testing.FakeSubscriptionManager
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

internal class OnboardingPresenterTest : BaseLocalizerTest() {

    private val testDispatcher = StandardTestDispatcher()
    private var lifecycle = LifecycleRegistry()
    private var stateKeeper = StateKeeperDispatcher()
    private val backDispatcher = BackDispatcher()
    private val accountManager = FakeAccountManager()
    private val traktAuthManager = FakeAuthManager()
    private val simklAuthManager = FakeAuthManager(SyncProviderSource.SIMKL)
    private val datastoreRepository = FakeDatastoreRepository()
    private val simklLoginFlag = FakeFeatureFlag(initial = false)
    private val subscriptionManager = FakeSubscriptionManager()
    private val trendingShowsRepository = FakeTrendingShowsRepository()
    private val popularShowsRepository = FakePopularShowsRepository()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `should list all five pages given a signed-out user`() = runTest {
        val presenter = openOnboarding()

        presenter.state.value.pages shouldBe listOf(WELCOME, THEME, NOTIFICATIONS, PRIVACY, SIGN_IN)
        presenter.state.value.currentPage shouldBe WELCOME
    }

    @Test
    fun `should leave out the sign-in page given a signed-in user`() = runTest {
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)

        val presenter = openOnboarding()

        presenter.state.value.pages shouldBe listOf(WELCOME, THEME, NOTIFICATIONS, PRIVACY)
        datastoreRepository.getOnboardingCompleted() shouldBe false
    }

    @Test
    fun `should keep the pages given the user signs in during onboarding`() = runTest {
        val presenter = openOnboarding()

        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        testScheduler.advanceUntilIdle()

        presenter.state.value.pages shouldBe listOf(WELCOME, THEME, NOTIFICATIONS, PRIVACY, SIGN_IN)
    }

    @Test
    fun `should stay on the welcome page given the stored logins are not read yet`() = runTest {
        accountManager.setStoredLoginsRead(false)
        val presenter = openOnboarding()

        dispatch(presenter, OnboardingGetStartedClicked)

        presenter.state.value.currentPage shouldBe WELCOME
        datastoreRepository.getOnboardingCompleted() shouldBe false
    }

    @Test
    fun `should list the pages for a signed-in user given the stored logins are read late`() = runTest {
        accountManager.setStoredLoginsRead(false)
        val presenter = openOnboarding()

        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        accountManager.setStoredLoginsRead(true)
        testScheduler.advanceUntilIdle()

        presenter.state.value.pages shouldBe listOf(WELCOME, THEME, NOTIFICATIONS, PRIVACY)
        datastoreRepository.getOnboardingCompleted() shouldBe false
    }

    @Test
    fun `should list trending then popular posters given shows with a gap and a repeat`() = runTest {
        trendingShowsRepository.setTrendingShows(listOf(createShow(1), createShow(2, posterPath = null), createShow(3)))
        popularShowsRepository.setPopularShows(listOf(createShow(3), createShow(4)))

        val presenter = openOnboarding()

        presenter.state.value.posters shouldBe listOf(
            OnboardingPoster(showId = 1, posterUrl = "https://posters/1.jpg"),
            OnboardingPoster(showId = 3, posterUrl = "https://posters/3.jpg"),
            OnboardingPoster(showId = 4, posterUrl = "https://posters/4.jpg"),
        )
    }

    @Test
    fun `should list at most 40 posters given more shows`() = runTest {
        trendingShowsRepository.setTrendingShows(List(30) { createShow(it.toLong()) })
        popularShowsRepository.setPopularShows(List(30) { createShow(it + 100L) })

        val presenter = openOnboarding()

        presenter.state.value.posters.size shouldBe 40
    }

    @Test
    fun `should keep the order of the posters given new shows arrive`() = runTest {
        popularShowsRepository.setPopularShows(listOf(createShow(4), createShow(5)))
        val presenter = openOnboarding()

        trendingShowsRepository.setTrendingShows(listOf(createShow(1), createShow(5)))
        testScheduler.advanceUntilIdle()

        presenter.state.value.posters.map { it.showId } shouldBe listOf(4L, 5L, 1L)
    }

    @Test
    fun `should put a new poster in the place of a show that left the lists`() = runTest {
        popularShowsRepository.setPopularShows(listOf(createShow(4), createShow(5), createShow(6)))
        val presenter = openOnboarding()

        popularShowsRepository.setPopularShows(
            listOf(createShow(7), createShow(6), createShow(5).copy(posterPath = "new.jpg"), createShow(8)),
        )
        testScheduler.advanceUntilIdle()

        presenter.state.value.posters.map { it.showId } shouldBe listOf(7L, 5L, 6L, 8L)
        presenter.state.value.posters[1].posterUrl shouldBe "new.jpg"
    }

    @Test
    fun `should drop a poster given its show leaves the lists and no new show arrives`() = runTest {
        popularShowsRepository.setPopularShows(listOf(createShow(4), createShow(5)))
        val presenter = openOnboarding()

        popularShowsRepository.setPopularShows(listOf(createShow(5)))
        testScheduler.advanceUntilIdle()

        presenter.state.value.posters.map { it.showId } shouldBe listOf(5L)
    }

    @Test
    fun `should open the next page given each page action`() = runTest {
        val presenter = openOnboarding()

        dispatch(presenter, OnboardingGetStartedClicked)
        presenter.state.value.currentPage shouldBe THEME

        dispatch(presenter, OnboardingThemeContinueClicked)
        presenter.state.value.currentPage shouldBe NOTIFICATIONS

        dispatch(presenter, OnboardingSkipNotificationsClicked)
        presenter.state.value.currentPage shouldBe PRIVACY

        dispatch(presenter, OnboardingPrivacyContinueClicked)
        presenter.state.value.currentPage shouldBe SIGN_IN
        datastoreRepository.getOnboardingCompleted() shouldBe false
    }

    @Test
    fun `should open one page only given a page button is tapped twice`() = runTest {
        val presenter = openOnboarding()
        dispatch(presenter, OnboardingGetStartedClicked)

        presenter.dispatch(OnboardingThemeContinueClicked)
        presenter.dispatch(OnboardingThemeContinueClicked)
        testScheduler.advanceUntilIdle()

        presenter.state.value.currentPage shouldBe NOTIFICATIONS
    }

    @Test
    fun `should open the page before given back is pressed`() = runTest {
        val presenter = openOnboarding()
        openPrivacyPage(presenter)

        pressBack() shouldBe true
        presenter.state.value.currentPage shouldBe NOTIFICATIONS

        pressBack() shouldBe true
        presenter.state.value.currentPage shouldBe THEME

        pressBack() shouldBe true
        presenter.state.value.currentPage shouldBe WELCOME
    }

    @Test
    fun `should open the page before given the back button is tapped`() = runTest {
        val presenter = openOnboarding()
        openNotificationsPage(presenter)

        dispatch(presenter, OnboardingBackClicked)
        presenter.state.value.currentPage shouldBe THEME

        dispatch(presenter, OnboardingBackClicked)
        dispatch(presenter, OnboardingBackClicked)
        presenter.state.value.currentPage shouldBe WELCOME
    }

    @Test
    fun `should not handle back given the welcome page`() = runTest {
        val presenter = openOnboarding()

        pressBack() shouldBe false
        presenter.state.value.currentPage shouldBe WELCOME
    }

    @Test
    fun `should finish onboarding given a signed-in user continues from the privacy page`() = runTest {
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        val presenter = openOnboarding()
        openPrivacyPage(presenter)
        datastoreRepository.getOnboardingCompleted() shouldBe false

        dispatch(presenter, OnboardingPrivacyContinueClicked)

        datastoreRepository.getOnboardingCompleted() shouldBe true
    }

    @Test
    fun `should show the stored theme given it changes`() = runTest {
        datastoreRepository.setTheme(AppTheme.DARK_THEME)
        val presenter = openOnboarding()
        presenter.state.value.theme shouldBe Theme.DARK_THEME

        datastoreRepository.setTheme(AppTheme.LIGHT_THEME)
        testScheduler.advanceUntilIdle()

        presenter.state.value.theme shouldBe Theme.LIGHT_THEME
    }

    @Test
    fun `should save the theme given the user selects it`() = runTest {
        val presenter = openOnboarding()

        val saved = listOf(Theme.DARK_THEME, Theme.LIGHT_THEME, Theme.SYSTEM_THEME).map { theme ->
            dispatch(presenter, OnboardingThemeSelected(theme))
            presenter.state.value.theme shouldBe theme
            datastoreRepository.observeTheme().first()
        }

        saved shouldBe listOf(AppTheme.DARK_THEME, AppTheme.LIGHT_THEME, AppTheme.SYSTEM_THEME)
    }

    @Test
    fun `should offer the free themes and three custom themes given custom themes are available`() = runTest {
        val presenter = openOnboarding()

        presenter.state.value.themes shouldBe listOf(
            Theme.SYSTEM_THEME,
            Theme.LIGHT_THEME,
            Theme.DARK_THEME,
            Theme.AUTUMN_THEME,
            Theme.AQUA_THEME,
            Theme.AMBER_THEME,
        )

        dispatch(presenter, OnboardingThemeSelected(Theme.AQUA_THEME))

        presenter.state.value.theme shouldBe Theme.AQUA_THEME
        datastoreRepository.observeTheme().first() shouldBe AppTheme.AQUA_THEME
    }

    @Test
    fun `should keep the stored theme given the page does not list it`() = runTest {
        datastoreRepository.setTheme(AppTheme.CRIMSON_THEME)
        val presenter = openOnboarding()

        dispatch(presenter, OnboardingGetStartedClicked)
        dispatch(presenter, OnboardingThemeContinueClicked)

        presenter.state.value.currentPage shouldBe NOTIFICATIONS
        datastoreRepository.observeTheme().first() shouldBe AppTheme.CRIMSON_THEME
    }

    @Test
    fun `should offer and save the free themes only given custom themes are locked`() = runTest {
        subscriptionManager.setAccess(SubscriptionFeature.CustomThemes, hasAccess = false)
        val presenter = openOnboarding()

        presenter.state.value.themes shouldBe listOf(Theme.SYSTEM_THEME, Theme.LIGHT_THEME, Theme.DARK_THEME)

        dispatch(presenter, OnboardingThemeSelected(Theme.TERMINAL_THEME))

        datastoreRepository.observeTheme().first() shouldBe AppTheme.SYSTEM_THEME
    }

    @Test
    fun `should start the privacy switches at the stored values`() = runTest {
        datastoreRepository.setCrashReportingEnabled(false)
        datastoreRepository.setUsageSharingEnabled(true)

        val presenter = openOnboarding()

        presenter.state.value.crashReportsEnabled shouldBe false
        presenter.state.value.usageSharingEnabled shouldBe true
        presenter.state.value.showUsageSharing shouldBe false
        presenter.state.value.privacyPolicyUrl shouldBe
            "https://github.com/thomas-kioko/tv-maniac/blob/main/docs/privacy_policy.md"
    }

    @Test
    fun `should not store the privacy choices given only the switches change`() = runTest {
        val presenter = openOnboarding()

        dispatch(presenter, OnboardingCrashReportsToggled(false))
        dispatch(presenter, OnboardingUsageSharingToggled(true))

        presenter.state.value.crashReportsEnabled shouldBe false
        presenter.state.value.usageSharingEnabled shouldBe true
        datastoreRepository.observeCrashReportingEnabled().first() shouldBe true
        datastoreRepository.observeUsageSharingEnabled().first() shouldBe false
    }

    @Test
    fun `should keep crash reports off given the stored choices are read late`() = runTest {
        datastoreRepository.setCrashReportingEnabled(false)
        val areChoicesRead = MutableStateFlow(false)
        val slowRepository = object : DatastoreRepository by datastoreRepository {
            override fun observeCrashReportingEnabled(): Flow<Boolean> = flow {
                areChoicesRead.first { it }
                emitAll(datastoreRepository.observeCrashReportingEnabled())
            }
        }
        val presenter = openOnboarding(slowRepository)
        openPrivacyPage(presenter)
        dispatch(presenter, OnboardingPrivacyContinueClicked)
        datastoreRepository.observeCrashReportingEnabled().first() shouldBe false

        areChoicesRead.value = true
        testScheduler.advanceUntilIdle()
        openPrivacyPage(presenter)

        presenter.state.value.crashReportsEnabled shouldBe false
        presenter.state.value.currentPage shouldBe PRIVACY
    }

    @Test
    fun `should store only the crash report choice given the app usage row is hidden`() = runTest {
        datastoreRepository.setUsageSharingEnabled(true)
        val presenter = openOnboarding()
        openPrivacyPage(presenter)

        dispatch(presenter, OnboardingCrashReportsToggled(false))
        dispatch(presenter, OnboardingUsageSharingToggled(false))
        dispatch(presenter, OnboardingPrivacyContinueClicked)

        datastoreRepository.observeCrashReportingEnabled().first() shouldBe false
        datastoreRepository.observeUsageSharingEnabled().first() shouldBe true
    }

    @Test
    fun `should wait on the notifications page given the permission is requested`() = runTest {
        val presenter = openOnboarding()
        openNotificationsPage(presenter)

        dispatch(presenter, OnboardingEnableNotificationsClicked)

        datastoreRepository.observeRequestNotificationPermission().first() shouldBe true
        presenter.state.value.isRequestingPermission shouldBe true
        presenter.state.value.currentPage shouldBe NOTIFICATIONS
    }

    @Test
    fun `should open the privacy page given the permission is answered at once`() = runTest {
        val answeredRepository = object : DatastoreRepository by datastoreRepository {
            override suspend fun setRequestNotificationPermission(request: Boolean) {
                datastoreRepository.setRequestNotificationPermission(request)
                datastoreRepository.setRequestNotificationPermission(false)
            }
        }
        val presenter = openOnboarding(answeredRepository)
        openNotificationsPage(presenter)

        dispatch(presenter, OnboardingEnableNotificationsClicked)

        presenter.state.value.isRequestingPermission shouldBe false
        presenter.state.value.currentPage shouldBe PRIVACY
    }

    @Test
    fun `should open the privacy page given the permission is granted`() = runTest {
        val presenter = openOnboarding()
        openNotificationsPage(presenter)
        dispatch(presenter, OnboardingEnableNotificationsClicked)

        answerPermissionRequest(isGranted = true)

        presenter.state.value.isRequestingPermission shouldBe false
        presenter.state.value.currentPage shouldBe PRIVACY
    }

    @Test
    fun `should open the privacy page given the permission is refused`() = runTest {
        val presenter = openOnboarding()
        openNotificationsPage(presenter)
        dispatch(presenter, OnboardingEnableNotificationsClicked)

        answerPermissionRequest(isGranted = false)

        presenter.state.value.isRequestingPermission shouldBe false
        presenter.state.value.currentPage shouldBe PRIVACY
    }

    @Test
    fun `should ignore skip and back given the permission is requested`() = runTest {
        datastoreRepository.setNotificationPermissionAskedNow(false)
        val presenter = openOnboarding()
        openNotificationsPage(presenter)
        dispatch(presenter, OnboardingEnableNotificationsClicked)

        dispatch(presenter, OnboardingSkipNotificationsClicked)

        pressBack() shouldBe true
        presenter.state.value.currentPage shouldBe NOTIFICATIONS
        datastoreRepository.getNotificationPermissionAsked() shouldBe false
    }

    @Test
    fun `should store that the permission was asked given notifications are skipped`() = runTest {
        datastoreRepository.setNotificationPermissionAskedNow(false)
        val presenter = openOnboarding()
        openNotificationsPage(presenter)

        dispatch(presenter, OnboardingSkipNotificationsClicked)

        datastoreRepository.getNotificationPermissionAsked() shouldBe true
        datastoreRepository.observeRequestNotificationPermission().first() shouldBe false
        presenter.state.value.currentPage shouldBe PRIVACY
    }

    @Test
    fun `should not request the permission given notifications are already skipped`() = runTest {
        val presenter = openOnboarding()
        openNotificationsPage(presenter)

        presenter.dispatch(OnboardingSkipNotificationsClicked)
        presenter.dispatch(OnboardingEnableNotificationsClicked)
        testScheduler.advanceUntilIdle()

        datastoreRepository.observeRequestNotificationPermission().first() shouldBe false
        presenter.state.value.isRequestingPermission shouldBe false
        presenter.state.value.currentPage shouldBe PRIVACY
    }

    @Test
    fun `should ignore the notification buttons given the user went back`() = runTest {
        datastoreRepository.setNotificationPermissionAskedNow(false)
        val presenter = openOnboarding()
        openNotificationsPage(presenter)
        pressBack() shouldBe true

        dispatch(presenter, OnboardingSkipNotificationsClicked)
        dispatch(presenter, OnboardingEnableNotificationsClicked)

        presenter.state.value.currentPage shouldBe THEME
        datastoreRepository.getNotificationPermissionAsked() shouldBe false
        datastoreRepository.observeRequestNotificationPermission().first() shouldBe false
    }

    @Test
    fun `should offer Trakt only given Simkl sign-in is off`() = runTest {
        val presenter = openOnboarding()

        presenter.state.value.providers shouldBe listOf(
            OnboardingAuthProvider(OnboardingSyncProvider.TRAKT, "Continue with Trakt"),
        )
    }

    @Test
    fun `should offer Trakt then Simkl given Simkl sign-in is on`() = runTest {
        simklLoginFlag.value = true

        val presenter = openOnboarding()

        presenter.state.value.providers shouldBe listOf(
            OnboardingAuthProvider(OnboardingSyncProvider.TRAKT, "Continue with Trakt"),
            OnboardingAuthProvider(OnboardingSyncProvider.SIMKL, "Continue with Simkl"),
        )
    }

    @Test
    fun `should start the Trakt sign-in given the user picks Trakt`() = runTest {
        accountManager.setAuthErrorValue(AuthError.NetworkError)
        var traktLaunches = 0
        var simklLaunches = 0
        traktAuthManager.setOnLaunchWebView { traktLaunches++ }
        simklAuthManager.setOnLaunchWebView { simklLaunches++ }
        val presenter = openOnboarding()
        openSignInPage(presenter)

        dispatch(presenter, OnboardingProviderClicked(OnboardingSyncProvider.TRAKT))

        presenter.state.value.signingInProvider shouldBe OnboardingSyncProvider.TRAKT
        presenter.state.value.message shouldBe null
        accountManager.authError.first() shouldBe null
        traktLaunches shouldBe 1
        simklLaunches shouldBe 0
    }

    @Test
    fun `should start the Simkl sign-in given the user picks Simkl`() = runTest {
        simklLoginFlag.value = true
        var simklLaunches = 0
        simklAuthManager.setOnLaunchWebView { simklLaunches++ }
        val presenter = openOnboarding()
        openSignInPage(presenter)

        dispatch(presenter, OnboardingProviderClicked(OnboardingSyncProvider.SIMKL))

        presenter.state.value.signingInProvider shouldBe OnboardingSyncProvider.SIMKL
        simklLaunches shouldBe 1
    }

    @Test
    fun `should ignore a second sign-in and a skip and back given a sign-in runs`() = runTest {
        simklLoginFlag.value = true
        var traktLaunches = 0
        var simklLaunches = 0
        traktAuthManager.setOnLaunchWebView { traktLaunches++ }
        simklAuthManager.setOnLaunchWebView { simklLaunches++ }
        val presenter = openOnboarding()
        openSignInPage(presenter)
        dispatch(presenter, OnboardingProviderClicked(OnboardingSyncProvider.TRAKT))

        dispatch(presenter, OnboardingProviderClicked(OnboardingSyncProvider.TRAKT))
        dispatch(presenter, OnboardingProviderClicked(OnboardingSyncProvider.SIMKL))
        dispatch(presenter, OnboardingSkipSignInClicked)

        pressBack() shouldBe true
        presenter.state.value.signingInProvider shouldBe OnboardingSyncProvider.TRAKT
        presenter.state.value.currentPage shouldBe SIGN_IN
        traktLaunches shouldBe 1
        simklLaunches shouldBe 0
        datastoreRepository.getOnboardingCompleted() shouldBe false
    }

    @Test
    fun `should allow another sign-in given the sign-in fails twice with the same error`() = runTest {
        var traktLaunches = 0
        traktAuthManager.setOnLaunchWebView {
            traktLaunches++
            accountManager.setAuthErrorValue(AuthError.NoBrowserAvailable)
        }
        val presenter = openOnboarding()
        openSignInPage(presenter)
        dispatch(presenter, OnboardingProviderClicked(OnboardingSyncProvider.TRAKT))
        presenter.state.value.signingInProvider shouldBe null

        dispatch(presenter, OnboardingProviderClicked(OnboardingSyncProvider.TRAKT))

        presenter.state.value.signingInProvider shouldBe null
        presenter.state.value.message?.message shouldBe FakeLocalizer().getString(StringResourceKey.ErrorLoginNoBrowser)
        traktLaunches shouldBe 2
    }

    @Test
    fun `should show the sign-in error given the sign-in fails`() = runTest {
        val expected = mapOf(
            AuthError.OAuthFailed to StringResourceKey.ErrorLoginFailed,
            AuthError.TokenExchangeFailed to StringResourceKey.ErrorLoginFailed,
            AuthError.TokenExpired to StringResourceKey.ErrorAuthFailed,
            AuthError.NetworkError to StringResourceKey.ErrorNetwork,
            AuthError.NoBrowserAvailable to StringResourceKey.ErrorLoginNoBrowser,
            AuthError.Unknown to StringResourceKey.ErrorGeneric,
        )
        val presenter = openOnboarding()
        openSignInPage(presenter)

        expected.forEach { (error, key) ->
            dispatch(presenter, OnboardingProviderClicked(OnboardingSyncProvider.TRAKT))
            presenter.state.value.signingInProvider shouldBe OnboardingSyncProvider.TRAKT

            accountManager.setAuthErrorValue(error)
            testScheduler.advanceUntilIdle()

            presenter.state.value.signingInProvider shouldBe null
            presenter.state.value.message?.message shouldBe FakeLocalizer().getString(key)
        }
    }

    @Test
    fun `should show no message given the user cancels the sign-in`() = runTest {
        val presenter = openOnboarding()
        openSignInPage(presenter)
        dispatch(presenter, OnboardingProviderClicked(OnboardingSyncProvider.TRAKT))
        presenter.state.value.signingInProvider shouldBe OnboardingSyncProvider.TRAKT

        accountManager.setAuthErrorValue(AuthError.OAuthCancelled)
        testScheduler.advanceUntilIdle()

        presenter.state.value.signingInProvider shouldBe null
        presenter.state.value.message shouldBe null
        presenter.state.value.currentPage shouldBe SIGN_IN
        pressBack() shouldBe true
        presenter.state.value.currentPage shouldBe PRIVACY
    }

    @Test
    fun `should clear the message and the sign-in error given the message is shown`() = runTest {
        val presenter = openOnboarding()
        accountManager.setAuthErrorValue(AuthError.NetworkError)
        testScheduler.advanceUntilIdle()
        val message = presenter.state.value.message.shouldNotBeNull()

        dispatch(presenter, OnboardingMessageShown(message.id))

        presenter.state.value.message shouldBe null
        accountManager.authError.first() shouldBe null
    }

    @Test
    fun `should finish onboarding given a signed-out user signs in`() = runTest {
        val presenter = openOnboarding()
        openSignInPage(presenter)
        dispatch(presenter, OnboardingProviderClicked(OnboardingSyncProvider.TRAKT))
        datastoreRepository.getOnboardingCompleted() shouldBe false

        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        testScheduler.advanceUntilIdle()

        datastoreRepository.getOnboardingCompleted() shouldBe true
    }

    @Test
    fun `should finish onboarding and not ask for the permission given the user skips on the welcome page`() = runTest {
        datastoreRepository.setNotificationPermissionAskedNow(false)
        val presenter = openOnboarding()

        dispatch(presenter, OnboardingSkipClicked)

        datastoreRepository.getOnboardingCompleted() shouldBe true
        datastoreRepository.getNotificationPermissionAsked() shouldBe true
        datastoreRepository.observeRequestNotificationPermission().first() shouldBe false
    }

    @Test
    fun `should stay open given skip arrives after the welcome page`() = runTest {
        val presenter = openOnboarding()
        dispatch(presenter, OnboardingGetStartedClicked)

        dispatch(presenter, OnboardingSkipClicked)

        datastoreRepository.getOnboardingCompleted() shouldBe false
        presenter.state.value.currentPage shouldBe THEME
    }

    @Test
    fun `should finish onboarding given a signed-out user skips the sign-in`() = runTest {
        val presenter = openOnboarding()
        openSignInPage(presenter)
        datastoreRepository.getOnboardingCompleted() shouldBe false

        dispatch(presenter, OnboardingSkipSignInClicked)

        datastoreRepository.getOnboardingCompleted() shouldBe true
    }

    @Test
    fun `should ignore the sign-in buttons given the user went back`() = runTest {
        var traktLaunches = 0
        traktAuthManager.setOnLaunchWebView { traktLaunches++ }
        val presenter = openOnboarding()
        openSignInPage(presenter)
        pressBack() shouldBe true

        dispatch(presenter, OnboardingSkipSignInClicked)
        dispatch(presenter, OnboardingProviderClicked(OnboardingSyncProvider.TRAKT))

        presenter.state.value.currentPage shouldBe PRIVACY
        datastoreRepository.getOnboardingCompleted() shouldBe false
        traktLaunches shouldBe 0
    }

    @Test
    fun `should stay on the welcome page given back is pressed twice at once`() = runTest {
        val presenter = openOnboarding()
        dispatch(presenter, OnboardingGetStartedClicked)

        backDispatcher.back()
        backDispatcher.back()
        testScheduler.advanceUntilIdle()

        presenter.state.value.currentPage shouldBe WELCOME
    }

    @Test
    fun `should stay open given a signed-in user connects again`() = runTest {
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        openOnboarding()

        accountManager.setActiveProvider(null)
        testScheduler.advanceUntilIdle()
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        testScheduler.advanceUntilIdle()

        datastoreRepository.getOnboardingCompleted() shouldBe false
    }

    @Test
    fun `should keep the page and the unsaved switch given the activity is recreated`() = runTest {
        openPrivacyPage(openOnboarding().also { dispatch(it, OnboardingCrashReportsToggled(false)) })

        val restored = recreateOnboarding()

        restored.state.value.currentPage shouldBe PRIVACY
        restored.state.value.crashReportsEnabled shouldBe false
        restored.state.value.pages shouldBe listOf(WELCOME, THEME, NOTIFICATIONS, PRIVACY, SIGN_IN)
        datastoreRepository.observeCrashReportingEnabled().first() shouldBe true
    }

    @Test
    fun `should start the switch at the stored value given the activity is recreated on the welcome page`() = runTest {
        datastoreRepository.setCrashReportingEnabled(false)
        val unreadRepository = object : DatastoreRepository by datastoreRepository {
            override fun observeCrashReportingEnabled(): Flow<Boolean> = MutableSharedFlow()
        }
        openOnboarding(unreadRepository)

        val restored = recreateOnboarding()

        restored.state.value.crashReportsEnabled shouldBe false
    }

    @Test
    fun `should finish onboarding given the user is signed in when the sign-in page is recreated`() = runTest {
        openSignInPage(openOnboarding())

        recreateOnboarding { accountManager.setActiveProvider(SyncProviderSource.TRAKT) }

        datastoreRepository.getOnboardingCompleted() shouldBe true
    }

    @Test
    fun `should keep waiting for the permission given the activity is recreated`() = runTest {
        val presenter = openOnboarding()
        openNotificationsPage(presenter)
        dispatch(presenter, OnboardingEnableNotificationsClicked)

        val restored = recreateOnboarding()
        restored.state.value.isRequestingPermission shouldBe true
        restored.state.value.currentPage shouldBe NOTIFICATIONS

        answerPermissionRequest(isGranted = true)

        restored.state.value.currentPage shouldBe PRIVACY
    }

    @Test
    fun `should keep the unsaved switch given the user went back to the welcome page before a recreate`() = runTest {
        val presenter = openOnboarding()
        openPrivacyPage(presenter)
        dispatch(presenter, OnboardingCrashReportsToggled(false))
        repeat(3) { pressBack() }
        presenter.state.value.currentPage shouldBe WELCOME

        val restored = recreateOnboarding()

        restored.state.value.crashReportsEnabled shouldBe false
    }

    private suspend fun TestScope.recreateOnboarding(whileAway: suspend () -> Unit = {}): OnboardingPresenter {
        val saved = stateKeeper.save()
        lifecycle.destroy()
        whileAway()
        lifecycle = LifecycleRegistry()
        stateKeeper = StateKeeperDispatcher(saved)
        return openOnboarding()
    }

    private fun TestScope.openSignInPage(presenter: OnboardingPresenter) {
        openPrivacyPage(presenter)
        dispatch(presenter, OnboardingPrivacyContinueClicked)
    }

    private fun TestScope.openNotificationsPage(presenter: OnboardingPresenter) {
        dispatch(presenter, OnboardingGetStartedClicked)
        dispatch(presenter, OnboardingThemeContinueClicked)
    }

    private fun createShow(id: Long, posterPath: String? = "https://posters/$id.jpg"): ShowEntity =
        ShowEntity(showId = id, tmdbId = id, inLibrary = false, posterPath = posterPath, title = "Show $id")

    private suspend fun TestScope.answerPermissionRequest(isGranted: Boolean) {
        datastoreRepository.setRequestNotificationPermission(false)
        datastoreRepository.setNotificationPermissionAsked(true)
        datastoreRepository.setEpisodeNotificationsEnabled(isGranted)
        testScheduler.advanceUntilIdle()
    }

    private fun TestScope.openOnboarding(repository: DatastoreRepository = datastoreRepository): OnboardingPresenter {
        lifecycle.resume()
        val presenter = OnboardingPresenter(
            componentContext = DefaultComponentContext(
                lifecycle = lifecycle,
                stateKeeper = stateKeeper,
                backHandler = backDispatcher,
            ),
            accountManager = accountManager,
            authManagers = mapOf(
                SyncProviderSource.TRAKT to traktAuthManager,
                SyncProviderSource.SIMKL to simklAuthManager,
            ),
            datastoreRepository = repository,
            simklLoginFlag = simklLoginFlag,
            subscriptionManager = subscriptionManager,
            observeTrendingShowsInteractor = ObserveTrendingShowsInteractor(trendingShowsRepository),
            observePopularShowsInteractor = ObservePopularShowsInteractor(popularShowsRepository),
            localizer = FakeLocalizer(),
        )
        testScheduler.advanceUntilIdle()
        return presenter
    }

    private fun TestScope.dispatch(presenter: OnboardingPresenter, action: OnboardingAction) {
        presenter.dispatch(action)
        testScheduler.advanceUntilIdle()
    }

    private fun TestScope.openPrivacyPage(presenter: OnboardingPresenter) {
        dispatch(presenter, OnboardingGetStartedClicked)
        dispatch(presenter, OnboardingThemeContinueClicked)
        dispatch(presenter, OnboardingSkipNotificationsClicked)
    }

    private fun TestScope.pressBack(): Boolean {
        val isHandled = backDispatcher.back()
        testScheduler.advanceUntilIdle()
        return isHandled
    }
}
