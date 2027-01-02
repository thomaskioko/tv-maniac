package com.thomaskioko.tvmaniac.app.test

import androidx.compose.ui.test.AndroidComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runAndroidComposeUiTest
import androidx.datastore.preferences.core.edit
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.destroy
import com.arkivanov.essenty.lifecycle.resume
import com.thomaskioko.tvmaniac.app.di.ActivityGraph
import com.thomaskioko.tvmaniac.app.test.compose.TvManiacTestActivity
import com.thomaskioko.tvmaniac.app.test.compose.robot.CalendarRobot
import com.thomaskioko.tvmaniac.app.test.compose.robot.CastListRobot
import com.thomaskioko.tvmaniac.app.test.compose.robot.ChangeLogRobot
import com.thomaskioko.tvmaniac.app.test.compose.robot.DebugRobot
import com.thomaskioko.tvmaniac.app.test.compose.robot.DiscoverRobot
import com.thomaskioko.tvmaniac.app.test.compose.robot.EpisodeActionsRobot
import com.thomaskioko.tvmaniac.app.test.compose.robot.EpisodeDetailsRobot
import com.thomaskioko.tvmaniac.app.test.compose.robot.EpisodeSheetRobot
import com.thomaskioko.tvmaniac.app.test.compose.robot.GenreShowsRobot
import com.thomaskioko.tvmaniac.app.test.compose.robot.HomeRobot
import com.thomaskioko.tvmaniac.app.test.compose.robot.ListDetailRobot
import com.thomaskioko.tvmaniac.app.test.compose.robot.ListsRobot
import com.thomaskioko.tvmaniac.app.test.compose.robot.MoreShowsRobot
import com.thomaskioko.tvmaniac.app.test.compose.robot.MyShowsRobot
import com.thomaskioko.tvmaniac.app.test.compose.robot.OnboardingRobot
import com.thomaskioko.tvmaniac.app.test.compose.robot.PersonSheetRobot
import com.thomaskioko.tvmaniac.app.test.compose.robot.ProfileRobot
import com.thomaskioko.tvmaniac.app.test.compose.robot.ProgressRobot
import com.thomaskioko.tvmaniac.app.test.compose.robot.RatingSheetRobot
import com.thomaskioko.tvmaniac.app.test.compose.robot.RootRobot
import com.thomaskioko.tvmaniac.app.test.compose.robot.SearchRobot
import com.thomaskioko.tvmaniac.app.test.compose.robot.SeasonDetailsRobot
import com.thomaskioko.tvmaniac.app.test.compose.robot.SectionBrowseRobot
import com.thomaskioko.tvmaniac.app.test.compose.robot.SettingsRobot
import com.thomaskioko.tvmaniac.app.test.compose.robot.ShowDetailsRobot
import com.thomaskioko.tvmaniac.app.test.compose.robot.ShowListRobot
import com.thomaskioko.tvmaniac.app.test.compose.robot.StatisticsRobot
import com.thomaskioko.tvmaniac.app.test.compose.robot.UpNextRobot
import com.thomaskioko.tvmaniac.app.test.compose.robot.UpcomingRobot
import com.thomaskioko.tvmaniac.app.test.compose.robot.WatchDateSelectionRobot
import com.thomaskioko.tvmaniac.app.test.compose.robot.WhatsNewRobot
import com.thomaskioko.tvmaniac.app.test.compose.stubs.Scenarios
import com.thomaskioko.tvmaniac.datastore.implementation.DefaultDatastoreRepository
import com.thomaskioko.tvmaniac.testing.integration.HttpScenarios
import com.thomaskioko.tvmaniac.testing.integration.MockEngineHandler
import com.thomaskioko.tvmaniac.testing.integration.ui.isRobolectricRuntime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [33], application = TvManiacTestApplication::class)
@OptIn(ExperimentalTestApi::class)
internal abstract class BaseAppFlowTest {

    protected fun runAppFlowTest(
        onboardingCompleted: Boolean = true,
        beforeLaunch: TestAppComponent.() -> Unit = {},
        block: AppFlowScope.() -> Unit,
    ) {
        val mockHandler = MockEngineHandler.handler
        val application = InstrumentationRegistry.getInstrumentation()
            .targetContext
            .applicationContext as TvManiacTestApplication

        application.resetAppComponent()
        application.clearPersistentTestState()
        mockHandler.reset()
        HttpScenarios(mockHandler).stubBrowseGraph()
        val requestsOfEarlierTests = mockHandler.requestsBeforeStubs
        application.graph.beforeLaunch()

        val testDispatcher = StandardTestDispatcher()
        if (isRobolectricRuntime) Dispatchers.setMain(testDispatcher)
        try {
            if (onboardingCompleted) {
                runTest(testDispatcher) {
                    application.graph.dataStore.edit { it[DefaultDatastoreRepository.KEY_ONBOARDING_COMPLETED] = true }
                }
            }
            runAndroidComposeUiTest<TvManiacTestActivity>(effectContext = testDispatcher) {
                val graph = application.graph
                graph.traktAuthRepository.logout()
                val scope = AppFlowScope(this, graph)
                try {
                    scope.block()
                    check(mockHandler.requestsBeforeStubs == requestsOfEarlierTests) {
                        "The app sent requests before the stubs were registered: ${mockHandler.requestsBeforeStubs}"
                    }
                } finally {
                    scope.tearDown()
                }
            }
        } finally {
            if (isRobolectricRuntime) Dispatchers.resetMain()
        }
    }
}

/**
 * Per-test scope handed to [BaseAppFlowTest.runAppFlowTest]. Holds the running
 * [AndroidComposeUiTest], the freshly-built [TestAppComponent], the activity-scoped graph, and
 * cached robots and scenarios that share the same [composeUi].
 */
@OptIn(ExperimentalTestApi::class)
internal class AppFlowScope(
    val composeUi: AndroidComposeUiTest<TvManiacTestActivity>,
    val graph: TestAppComponent,
) {

    private val lifecycle: LifecycleRegistry = LifecycleRegistry()

    val activityGraph: ActivityGraph
        get() = checkNotNull(composeUi.activity).activityGraph

    /** Resumed Decompose [ComponentContext] for graph factories that need one outside of an activity. */
    val componentContext: ComponentContext by lazy {
        DefaultComponentContext(lifecycle = lifecycle).also { lifecycle.resume() }
    }

    val rootRobot: RootRobot by lazy { RootRobot(composeUi) }
    val onboardingRobot: OnboardingRobot by lazy { OnboardingRobot(composeUi) }
    val homeRobot: HomeRobot by lazy { HomeRobot(composeUi) }
    val calendarRobot: CalendarRobot by lazy { CalendarRobot(composeUi) }
    val upcomingRobot: UpcomingRobot by lazy { UpcomingRobot(composeUi) }
    val discoverRobot: DiscoverRobot by lazy { DiscoverRobot(composeUi) }
    val showDetailsRobot: ShowDetailsRobot by lazy { ShowDetailsRobot(composeUi) }
    val showListRobot: ShowListRobot by lazy { ShowListRobot(composeUi) }
    val castListRobot: CastListRobot by lazy { CastListRobot(composeUi) }
    val personSheetRobot: PersonSheetRobot by lazy { PersonSheetRobot(composeUi) }
    val seasonDetailsRobot: SeasonDetailsRobot by lazy { SeasonDetailsRobot(composeUi) }
    val progressRobot: ProgressRobot by lazy { ProgressRobot(composeUi) }
    val profileRobot: ProfileRobot by lazy { ProfileRobot(composeUi) }
    val listsRobot: ListsRobot by lazy { ListsRobot(composeUi) }
    val listDetailRobot: ListDetailRobot by lazy { ListDetailRobot(composeUi) }
    val settingsRobot: SettingsRobot by lazy { SettingsRobot(composeUi) }
    val statisticsRobot: StatisticsRobot by lazy { StatisticsRobot(composeUi) }
    val debugRobot: DebugRobot by lazy { DebugRobot(composeUi) }
    val searchRobot: SearchRobot by lazy { SearchRobot(composeUi) }
    val genreShowsRobot: GenreShowsRobot by lazy { GenreShowsRobot(composeUi) }
    val episodeSheetRobot: EpisodeSheetRobot by lazy { EpisodeSheetRobot(composeUi) }
    val episodeActionsRobot: EpisodeActionsRobot by lazy { EpisodeActionsRobot(composeUi) }
    val episodeDetailsRobot: EpisodeDetailsRobot by lazy { EpisodeDetailsRobot(composeUi) }
    val watchlistRobot: MyShowsRobot by lazy { MyShowsRobot(composeUi) }
    val ratingSheetRobot: RatingSheetRobot by lazy { RatingSheetRobot(composeUi) }
    val watchDateSelectionRobot: WatchDateSelectionRobot by lazy { WatchDateSelectionRobot(composeUi) }
    val upNextRobot: UpNextRobot by lazy { UpNextRobot(composeUi) }
    val moreShowsRobot: MoreShowsRobot by lazy { MoreShowsRobot(composeUi) }
    val sectionBrowseRobot: SectionBrowseRobot by lazy { SectionBrowseRobot(composeUi) }
    val whatsNewRobot: WhatsNewRobot by lazy { WhatsNewRobot(composeUi) }
    val changeLogRobot: ChangeLogRobot by lazy { ChangeLogRobot(composeUi) }

    val scenarios: Scenarios by lazy {
        Scenarios(
            mockHandler = MockEngineHandler.handler,
            graph = graph,
            rootRobot = rootRobot,
            composeUi = composeUi,
        )
    }

    internal fun trackShow() {
        showDetailsRobot.assertTrackButtonDisplayed()
        showDetailsRobot.clickTrackButton()
        rootRobot.dismissNotificationRationale()
        showDetailsRobot.assertStopTrackingButtonDisplayed()
    }

    internal fun relaunchApp() {
        composeUi.runOnUiThread { checkNotNull(composeUi.activity).relaunch() }
        composeUi.waitForIdle()
    }

    internal fun tearDown() {
        lifecycle.destroy()
    }
}
