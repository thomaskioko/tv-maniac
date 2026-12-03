package com.thomaskioko.tvmaniac.debug.presenter

import app.cash.turbine.test
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.resume
import com.thomaskioko.tvmaniac.accountmanager.api.AuthState
import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.accountmanager.testing.FakeAccountManager
import com.thomaskioko.tvmaniac.accountmanager.testing.FakeProviderFeatures
import com.thomaskioko.tvmaniac.continuewatching.testing.FakeContinueWatchingRepository
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.logger.CrashReportKeys
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeLogger
import com.thomaskioko.tvmaniac.core.notifications.testing.FakeNotificationManager
import com.thomaskioko.tvmaniac.data.library.testing.FakeLibraryRepository
import com.thomaskioko.tvmaniac.data.rewatch.testing.FakeRewatchRepository
import com.thomaskioko.tvmaniac.data.showdetails.testing.FakeShowDetailsRepository
import com.thomaskioko.tvmaniac.data.watchproviders.testing.FakeWatchProviderRepository
import com.thomaskioko.tvmaniac.datastore.testing.FakeDatastoreRepository
import com.thomaskioko.tvmaniac.domain.continuewatching.SyncContinueWatchingInteractor
import com.thomaskioko.tvmaniac.domain.library.SyncLibraryInteractor
import com.thomaskioko.tvmaniac.domain.notifications.interactor.ScheduleDebugEpisodeNotificationInteractor
import com.thomaskioko.tvmaniac.domain.showdetails.ShowMetadataSyncHelper
import com.thomaskioko.tvmaniac.domain.showdetails.SyncShowMetadataInteractor
import com.thomaskioko.tvmaniac.domain.syncactivity.SyncActivityInteractor
import com.thomaskioko.tvmaniac.episodes.testing.FakeEpisodeRepository
import com.thomaskioko.tvmaniac.episodes.testing.FakeWatchedEpisodeSyncRepository
import com.thomaskioko.tvmaniac.followedshows.testing.FakeFollowedShowsRepository
import com.thomaskioko.tvmaniac.i18n.StringResourceKey
import com.thomaskioko.tvmaniac.i18n.StringResourceKey.LabelDebugNeverRefreshed
import com.thomaskioko.tvmaniac.i18n.testing.FakeLocalizer
import com.thomaskioko.tvmaniac.navigation.testing.NoOpNavigator
import com.thomaskioko.tvmaniac.requestmanager.testing.FakeRequestManagerRepository
import com.thomaskioko.tvmaniac.seasondetails.testing.FakeSeasonDetailsRepository
import com.thomaskioko.tvmaniac.subscription.api.AccountType
import com.thomaskioko.tvmaniac.syncactivity.testing.FakeActivitySyncRepository
import com.thomaskioko.tvmaniac.syncactivity.testing.FakeTraktActivityRepository
import com.thomaskioko.tvmaniac.syncstate.testing.FakeSyncObserver
import com.thomaskioko.tvmaniac.util.testing.FakeDateTimeProvider
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class DebugPresenterTest {

    private val lifecycle = LifecycleRegistry()
    private val testDispatcher = StandardTestDispatcher()
    private val datastoreRepository = FakeDatastoreRepository()
    private val accountManager = FakeAccountManager()
    private val dateTimeProvider = FakeDateTimeProvider()
    private val logger = FakeLogger()
    private val localizer = FakeLocalizer()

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
    fun `should omit token status item given logged out`() = runTest {
        accountManager.setActiveProvider(null)

        val presenter = createPresenter()

        advanceUntilIdle()

        presenter.state.test {
            val state = expectMostRecentItem()
            state.items.none { it.id == "token-status" } shouldBe true
        }
    }

    @Test
    fun `should expose expires-in subtitle on token status item given logged in with future expiry`() = runTest {
        val now = Instant.fromEpochMilliseconds(1_700_000_000_000L)
        dateTimeProvider.setCurrentTime(now)
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        accountManager.setActiveAuthState(
            AuthState(
                accessToken = "test-token",
                refreshToken = "test-refresh",
                isAuthorized = true,
                expiresAt = now + 3.hours,
            ),
        )
        datastoreRepository.setLastTokenRefreshTimestamp(1_700_000_000_000L)
        dateTimeProvider.setEpochToDisplayDateTimeResult("Mar 22, 2026 at 10:00")

        val presenter = createPresenter()

        presenter.state.test {
            advanceUntilIdle()
            val tokenItem = expectMostRecentItem().items.first { it.id == "token-status" }

            tokenItem.subtitle shouldBe localizer.getString(
                StringResourceKey.LabelDebugTokenExpiresIn,
                "Mar 22, 2026 at 10:00",
                "3h 0m",
            )
        }
    }

    @Test
    fun `should expose expired subtitle on token status item given logged in with unauthorized auth state`() = runTest {
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        accountManager.setActiveAuthState(
            AuthState(
                accessToken = "test-token",
                refreshToken = "test-refresh",
                isAuthorized = false,
            ),
        )
        datastoreRepository.setLastTokenRefreshTimestamp(1_700_000_000_000L)
        dateTimeProvider.setEpochToDisplayDateTimeResult("Mar 22, 2026 at 10:00")

        val presenter = createPresenter()

        presenter.state.test {
            advanceUntilIdle()
            val tokenItem = expectMostRecentItem().items.first { it.id == "token-status" }

            tokenItem.subtitle shouldBe localizer.getString(
                StringResourceKey.LabelDebugTokenExpired,
                "Mar 22, 2026 at 10:00",
            )
        }
    }

    @Test
    fun `should expose expired subtitle on token status item given logged in with past expiry`() = runTest {
        val now = Instant.fromEpochMilliseconds(1_700_000_000_000L)
        dateTimeProvider.setCurrentTime(now)
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        accountManager.setActiveAuthState(
            AuthState(
                accessToken = "test-token",
                refreshToken = "test-refresh",
                isAuthorized = true,
                expiresAt = now - 1.hours,
            ),
        )
        datastoreRepository.setLastTokenRefreshTimestamp(1_700_000_000_000L)
        dateTimeProvider.setEpochToDisplayDateTimeResult("Mar 22, 2026 at 10:00")

        val presenter = createPresenter()

        presenter.state.test {
            advanceUntilIdle()
            val tokenItem = expectMostRecentItem().items.first { it.id == "token-status" }

            tokenItem.subtitle shouldBe localizer.getString(
                StringResourceKey.LabelDebugTokenExpired,
                "Mar 22, 2026 at 10:00",
            )
        }
    }

    @Test
    fun `should expose never refreshed subtitle on token status item given logged in with no refresh timestamp`() = runTest {
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        accountManager.setActiveAuthState(
            AuthState(
                accessToken = "test-token",
                refreshToken = "test-refresh",
                isAuthorized = true,
            ),
        )

        val presenter = createPresenter()

        presenter.state.test {
            advanceUntilIdle()
            val tokenItem = expectMostRecentItem().items.first { it.id == "token-status" }

            tokenItem.subtitle shouldBe localizer.getString(LabelDebugNeverRefreshed)
        }
    }

    @Test
    fun `should expose default items including test crash row`() = runTest {
        val presenter = createPresenter()

        advanceUntilIdle()

        presenter.state.test {
            val state = expectMostRecentItem()
            val ids = state.items.map { it.id }
            ids shouldBe listOf(
                "feature-flags",
                "account_type",
                "notifications",
                "delayed-notification",
                "library-sync",
                "upnext-sync",
                "test-crash",
                "report-test-error",
            )
            state.items.first { it.id == "test-crash" }.role shouldBe DebugItemRole.Destructive
            state.title shouldBe localizer.getString(StringResourceKey.LabelDebugMenuTitle)
        }
    }

    @Test
    fun `should list a native crash item after the test crash item given native crashes are supported`() = runTest {
        val presenter = createPresenter(nativeCrash = NativeCrash(isSupported = true, trigger = {}))
        advanceUntilIdle()

        presenter.state.test {
            val items = expectMostRecentItem().items
            val nativeCrashItem = items.first { it.id == "native-crash" }

            items.indexOf(nativeCrashItem) shouldBe items.indexOfFirst { it.id == "test-crash" } + 1
            nativeCrashItem.icon shouldBe DebugItemIcon.Warning
            nativeCrashItem.role shouldBe DebugItemRole.Destructive
            nativeCrashItem.title shouldBe localizer.getString(StringResourceKey.LabelDebugTriggerNativeCrashTitle)
            nativeCrashItem.subtitle shouldBe localizer.getString(StringResourceKey.LabelDebugTriggerNativeCrashDescription)
            nativeCrashItem.action shouldBe TriggerNativeCrash
        }
    }

    @Test
    fun `should omit the native crash item given native crashes are not supported`() = runTest {
        val presenter = createPresenter(nativeCrash = NativeCrash(isSupported = false, trigger = {}))
        advanceUntilIdle()

        presenter.state.test {
            expectMostRecentItem().items.none { it.id == "native-crash" } shouldBe true
        }
    }

    @Test
    fun `should emit login required message given TriggerLibrarySync while logged out`() = runTest {
        accountManager.setActiveProvider(null)

        val presenter = createPresenter()
        advanceUntilIdle()

        presenter.dispatch(TriggerLibrarySync)
        advanceUntilIdle()

        presenter.state.test {
            val message = expectMostRecentItem().message
            message shouldNotBe null
            message?.message shouldBe localizer.getString(StringResourceKey.LabelDebugSyncLoginRequired)
        }
    }

    @Test
    fun `should emit login required message given TriggerUpNextSync while logged out`() = runTest {
        accountManager.setActiveProvider(null)

        val presenter = createPresenter()
        advanceUntilIdle()

        presenter.dispatch(TriggerUpNextSync)
        advanceUntilIdle()

        presenter.state.test {
            val message = expectMostRecentItem().message
            message shouldNotBe null
            message?.message shouldBe localizer.getString(StringResourceKey.LabelDebugSyncLoginRequired)
        }
    }

    @Test
    fun `should expose account type row with description subtitle and null action by default`() = runTest {
        val presenter = createPresenter()
        advanceUntilIdle()

        presenter.state.test {
            val state = expectMostRecentItem()
            val row = state.items.first { it.id == "account_type" }

            state.accountType shouldBe AccountType.None
            row.action shouldBe null
            row.title shouldBe localizer.getString(StringResourceKey.LabelDebugAccountTypeTitle)
            row.subtitle shouldBe localizer.getString(StringResourceKey.LabelDebugAccountTypeDescription)
        }
    }

    @Test
    fun `should persist and reflect the account type given SetAccountType dispatched`() = runTest {
        val presenter = createPresenter()
        advanceUntilIdle()

        presenter.dispatch(SetAccountType(AccountType.Premium))
        advanceUntilIdle()

        presenter.state.test {
            val state = expectMostRecentItem()
            state.accountType shouldBe AccountType.Premium
            state.items.first { it.id == "account_type" }.subtitle shouldBe
                localizer.getString(StringResourceKey.LabelDebugAccountTypePremium)
        }
        datastoreRepository.observeAccountType().test {
            awaitItem() shouldBe "Premium"
        }
    }

    @Test
    fun `should clear the persisted account type given None dispatched`() = runTest {
        val presenter = createPresenter()
        advanceUntilIdle()

        presenter.dispatch(SetAccountType(AccountType.Free))
        advanceUntilIdle()
        presenter.dispatch(SetAccountType(AccountType.None))
        advanceUntilIdle()

        presenter.state.test {
            expectMostRecentItem().accountType shouldBe AccountType.None
        }
        datastoreRepository.observeAccountType().test {
            awaitItem() shouldBe null
        }
    }

    @Test
    fun `should record a test error given ReportTestError`() = runTest {
        val presenter = createPresenter()
        advanceUntilIdle()

        presenter.dispatch(ReportTestError)
        advanceUntilIdle()

        logger.recordedErrors shouldHaveSize 1
        logger.recordedErrors.first().throwable.shouldBeInstanceOf<DebugTelemetryException>()
        logger.recordedErrors.first().keys shouldBe mapOf(CrashReportKeys.DEBUG_REPORT to "true")
        presenter.state.test {
            expectMostRecentItem().message?.message shouldBe localizer.getString(StringResourceKey.LabelDebugReportTestErrorSent)
        }
    }

    @Test
    fun `should throw given TriggerTestCrash`() = runTest {
        val presenter = createPresenter()
        advanceUntilIdle()

        shouldThrow<RuntimeException> {
            presenter.dispatch(TriggerTestCrash)
        }
    }

    @Test
    fun `should crash the app natively given the native crash item is selected`() = runTest {
        var hasTriggeredNativeCrash = false
        val presenter = createPresenter(
            nativeCrash = NativeCrash(isSupported = true, trigger = { hasTriggeredNativeCrash = true }),
        )
        advanceUntilIdle()

        presenter.dispatch(TriggerNativeCrash)

        hasTriggeredNativeCrash shouldBe true
    }

    @Test
    fun `should list the native crash item only given the app runs on iOS`() = runTest {
        val presenter = createPresenter(nativeCrash = NativeCrash(trigger = {}))
        advanceUntilIdle()

        presenter.state.test {
            expectMostRecentItem().items.any { it.id == "native-crash" } shouldBe isNativeCrashItemExpected
        }
    }

    private fun createPresenter(
        nativeCrash: NativeCrash = NativeCrash(isSupported = false, trigger = {}),
    ): DebugPresenter {
        val dispatchers = AppCoroutineDispatchers(
            main = testDispatcher,
            io = testDispatcher,
            computation = testDispatcher,
            databaseWrite = testDispatcher,
            databaseRead = testDispatcher,
        )

        return DebugPresenter(
            componentContext = DefaultComponentContext(lifecycle = lifecycle),
            navigator = NoOpNavigator(),
            datastoreRepository = datastoreRepository,
            scheduleDebugEpisodeNotificationInteractor = ScheduleDebugEpisodeNotificationInteractor(
                datastoreRepository = datastoreRepository,
                episodeRepository = FakeEpisodeRepository(),
                notificationManager = FakeNotificationManager(),
                localizer = localizer,
                dateTimeProvider = dateTimeProvider,
                logger = logger,
                dispatchers = dispatchers,
            ),
            syncLibraryInteractor = SyncLibraryInteractor(
                accountManager = accountManager,
                libraryRepository = FakeLibraryRepository(),
                followedShowsRepository = FakeFollowedShowsRepository(),
                syncActivityInteractor = SyncActivityInteractor(
                    traktActivityRepository = FakeTraktActivityRepository(),
                    dispatchers = dispatchers,
                ),
                syncShowMetadataInteractor = SyncShowMetadataInteractor(
                    showDetailsRepository = FakeShowDetailsRepository(),
                    seasonDetailsRepository = FakeSeasonDetailsRepository(),
                    watchProviderRepository = FakeWatchProviderRepository(),
                    dispatchers = dispatchers,
                ),
                showMetadataSyncHelper = ShowMetadataSyncHelper(FakeEpisodeRepository()),
                watchedEpisodeSyncRepository = FakeWatchedEpisodeSyncRepository(),
                rewatchRepository = FakeRewatchRepository(),
                showDetailsRepository = FakeShowDetailsRepository(),
                syncRepository = FakeActivitySyncRepository(),
                datastoreRepository = datastoreRepository,
                dateTimeProvider = dateTimeProvider,
                dispatchers = dispatchers,
                syncObserver = FakeSyncObserver(),
                logger = logger,
            ),
            syncContinueWatchingInteractor = SyncContinueWatchingInteractor(
                accountManager = accountManager,
                syncActivityInteractor = SyncActivityInteractor(
                    traktActivityRepository = FakeTraktActivityRepository(),
                    dispatchers = dispatchers,
                ),
                continueWatchingRepository = FakeContinueWatchingRepository(),
                syncShowMetadataInteractor = SyncShowMetadataInteractor(
                    showDetailsRepository = FakeShowDetailsRepository(),
                    seasonDetailsRepository = FakeSeasonDetailsRepository(),
                    watchProviderRepository = FakeWatchProviderRepository(),
                    dispatchers = dispatchers,
                ),
                showMetadataSyncHelper = ShowMetadataSyncHelper(FakeEpisodeRepository()),
                watchedEpisodeSyncRepository = FakeWatchedEpisodeSyncRepository(),
                activeProviderFeatures = { FakeProviderFeatures(supportsContinueWatchingFetch = true) },
                requestManagerRepository = FakeRequestManagerRepository(),
                dispatchers = dispatchers,
                logger = logger,
            ),
            dateTimeProvider = dateTimeProvider,
            localizer = localizer,
            errorToStringMapper = { it.message ?: "Test error" },
            logger = logger,
            accountManager = accountManager,
            nativeCrash = nativeCrash,
        )
    }
}
