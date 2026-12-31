package com.thomaskioko.tvmaniac.whatsnew.presenter

import app.cash.turbine.test
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.destroy
import com.arkivanov.essenty.lifecycle.resume
import com.thomaskioko.tvmaniac.appconfig.WhatsNewConfig
import com.thomaskioko.tvmaniac.core.base.coroutines.FakeAppScopeLauncher
import com.thomaskioko.tvmaniac.datastore.testing.FakeDatastoreRepository
import com.thomaskioko.tvmaniac.domain.whatsnew.WhatsNewInteractor
import com.thomaskioko.tvmaniac.i18n.StringResourceKey
import com.thomaskioko.tvmaniac.i18n.testing.FakeLocalizer
import com.thomaskioko.tvmaniac.i18n.testing.util.BaseLocalizerTest
import com.thomaskioko.tvmaniac.navigation.testing.FakeNavigator
import com.thomaskioko.tvmaniac.util.testing.FakeAppMetadata
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

private const val NEW_LINE = "Meet the cast | Tap a person to see their other shows."
private val MORE_NEW_LINES = List(4) { "Highlight $it | Sentence $it." }
private const val SEEN_LINE = "Episode shortcuts | Hold an episode to see what you can do."

internal class WhatsNewPresenterTest : BaseLocalizerTest() {

    private val lifecycle = LifecycleRegistry()
    private val testDispatcher = StandardTestDispatcher()
    private val localizer = FakeLocalizer()
    private val datastoreRepository = FakeDatastoreRepository().apply { setSeenHighlights(setOf(SEEN_LINE)) }
    private val navigator = FakeNavigator()
    private var buildLines = listOf(NEW_LINE, SEEN_LINE)
    private val whatsNewConfig = object : WhatsNewConfig {
        override val highlights: String get() = buildLines.joinToString(separator = "\n")
        override val changeLog: String = ""
    }
    private val whatsNewInteractor = WhatsNewInteractor(whatsNewConfig, datastoreRepository)

    private val newHighlight = WhatsNewHighlight(title = "Meet the cast", subtitle = "Tap a person to see their other shows.")
    private val seenHighlight = WhatsNewHighlight(title = "Episode shortcuts", subtitle = "Hold an episode to see what you can do.")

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
    fun `should show the texts and every highlight of the build given the screen opens from settings`() = runTest {
        val presenter = createPresenter(unseenOnly = false)

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.title shouldBe localizer.getString(StringResourceKey.LabelWhatsNewTitle)
            state.version shouldBe localizer.getString(StringResourceKey.SettingsAboutVersion, FakeAppMetadata.DEFAULT.versionName)
            state.continueLabel shouldBe localizer.getString(StringResourceKey.ButtonWhatsNewContinue)
            val settingsPage = localizer.getString(StringResourceKey.LabelSettingsTitle)
            val behaviorPage = localizer.getString(StringResourceKey.LabelSettingsSectionBehavior)
            state.settingsHint shouldBe
                localizer.getString(StringResourceKey.LabelWhatsNewSettingsHint, settingsPage, behaviorPage)
            state.settingsHint shouldContain settingsPage
            state.settingsHint shouldContain behaviorPage
            state.closeLabel shouldBe localizer.getString(StringResourceKey.CdDismiss)
            state.highlights shouldBe listOf(newHighlight, seenHighlight)
        }
    }

    @Test
    fun `should show only the unseen highlights given the screen opens after an update`() = runTest {
        val presenter = createPresenter(unseenOnly = true)

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().highlights shouldBe listOf(newHighlight)
        }
    }

    @Test
    fun `should save the highlights and close the screen given the viewer dismisses it`() = runTest {
        val presenter = createPresenter(unseenOnly = true)

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            expectMostRecentItem().highlights shouldBe listOf(newHighlight)

            presenter.dispatch(WhatsNewAction.Dismissed)
            testDispatcher.scheduler.advanceUntilIdle()

            datastoreRepository.observeSeenHighlights().first() shouldBe setOf(SEEN_LINE, NEW_LINE)
            navigator.overlayDismissCount shouldBe 1
            expectNoEvents()
        }
    }

    @Test
    fun `should save every new highlight only when the viewer dismisses the screen given five are unseen`() = runTest {
        buildLines = MORE_NEW_LINES + NEW_LINE
        val presenter = createPresenter(unseenOnly = true)

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            expectMostRecentItem().highlights.size shouldBe 4
            datastoreRepository.observeSeenHighlights().first() shouldBe setOf(SEEN_LINE)

            presenter.dispatch(WhatsNewAction.Dismissed)
            testDispatcher.scheduler.advanceUntilIdle()

            datastoreRepository.observeSeenHighlights().first() shouldBe setOf(SEEN_LINE, NEW_LINE) + MORE_NEW_LINES
            whatsNewInteractor.shouldShow() shouldBe false
        }
    }

    @Test
    fun `should save the highlights given the screen is gone before the save ends`() = runTest {
        val presenter = createPresenter(unseenOnly = true)
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.dispatch(WhatsNewAction.Dismissed)
        lifecycle.destroy()
        testDispatcher.scheduler.advanceUntilIdle()

        datastoreRepository.observeSeenHighlights().first() shouldBe setOf(SEEN_LINE, NEW_LINE)
    }

    private fun createPresenter(unseenOnly: Boolean): WhatsNewPresenter = WhatsNewPresenter(
        unseenOnly = unseenOnly,
        componentContext = DefaultComponentContext(lifecycle = lifecycle),
        whatsNewInteractor = whatsNewInteractor,
        navigator = navigator,
        appScopeLauncher = FakeAppScopeLauncher(CoroutineScope(testDispatcher)),
        localizer = localizer,
        appMetadata = FakeAppMetadata.DEFAULT,
    )
}
