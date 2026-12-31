package com.thomaskioko.tvmaniac.changelog.presenter

import app.cash.turbine.test
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.resume
import com.thomaskioko.tvmaniac.appconfig.WhatsNewConfig
import com.thomaskioko.tvmaniac.domain.whatsnew.ChangeLogInteractor
import com.thomaskioko.tvmaniac.i18n.StringResourceKey
import com.thomaskioko.tvmaniac.i18n.testing.FakeLocalizer
import com.thomaskioko.tvmaniac.i18n.testing.util.BaseLocalizerTest
import com.thomaskioko.tvmaniac.navigation.testing.TestNavigator
import com.thomaskioko.tvmaniac.navigation.testing.test
import com.thomaskioko.tvmaniac.util.api.DateTimeProvider
import com.thomaskioko.tvmaniac.util.testing.FakeDateTimeProvider
import io.kotest.matchers.shouldBe
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

private val CHANGE_LOG = """
    # 0.3.0 | 2026-12-30
    New | Meet the cast | Tap a person to see their other shows.
    Improved | Faster start | The app opens sooner.
    # 0.2.0 | 2026-11-02
    Fixed | Account switch | Switching accounts no longer gets stuck.
    # 0.1.0 | 2026-10-05
    New | Your lists | Open the library to sort your lists.
""".trimIndent()

internal class ChangeLogPresenterTest : BaseLocalizerTest() {

    private val lifecycle = LifecycleRegistry()
    private val testDispatcher = StandardTestDispatcher()
    private val localizer = FakeLocalizer()
    private val navigator = TestNavigator()
    private val whatsNewConfig = object : WhatsNewConfig {
        override val highlights: String = ""
        override val changeLog: String = CHANGE_LOG
    }
    private val dateTimeProvider = object : DateTimeProvider by FakeDateTimeProvider() {
        override fun formatDisplayDate(date: LocalDate, timeZone: TimeZone): String = "shown $date"
    }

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
    fun `should show the texts and every release of the build given the screen opens`() = runTest {
        val presenter = createPresenter()

        presenter.state.test {
            val state = awaitItem()
            state.title shouldBe localizer.getString(StringResourceKey.LabelChangeLogTitle)
            state.backLabel shouldBe localizer.getString(StringResourceKey.CdBack)
            state.releases.map { it.version } shouldBe listOf("0.3.0", "0.2.0", "0.1.0")
            state.releases[0] shouldBe ChangeLogRelease(
                version = "0.3.0",
                date = "shown 2026-12-30",
                latestLabel = localizer.getString(StringResourceKey.LabelChangeLogLatest),
                changes = persistentListOf(
                    ChangeLogEntry(
                        kind = ChangeLogKind.New,
                        kindLabel = localizer.getString(StringResourceKey.LabelChangeLogNew),
                        title = "Meet the cast",
                        subtitle = "Tap a person to see their other shows.",
                    ),
                    ChangeLogEntry(
                        kind = ChangeLogKind.Improved,
                        kindLabel = localizer.getString(StringResourceKey.LabelChangeLogImproved),
                        title = "Faster start",
                        subtitle = "The app opens sooner.",
                    ),
                ),
            )
            state.releases[1].changes shouldBe persistentListOf(
                ChangeLogEntry(
                    kind = ChangeLogKind.Fixed,
                    kindLabel = localizer.getString(StringResourceKey.LabelChangeLogFixed),
                    title = "Account switch",
                    subtitle = "Switching accounts no longer gets stuck.",
                ),
            )
            state.releases[1].date shouldBe "shown 2026-11-02"
        }
    }

    @Test
    fun `should label only the first version as latest given three releases`() = runTest {
        val presenter = createPresenter()

        presenter.state.test {
            awaitItem().releases.map { it.latestLabel } shouldBe
                listOf(localizer.getString(StringResourceKey.LabelChangeLogLatest), null, null)
        }
    }

    @Test
    fun `should go back given the viewer taps back`() = runTest {
        val presenter = createPresenter()

        navigator.test {
            presenter.dispatch(ChangeLogAction.BackClicked)

            awaitNavigateBack()
        }
    }

    private fun createPresenter(): ChangeLogPresenter = ChangeLogPresenter(
        componentContext = DefaultComponentContext(lifecycle = lifecycle),
        changeLogInteractor = ChangeLogInteractor(whatsNewConfig),
        dateTimeProvider = dateTimeProvider,
        navigator = navigator,
        localizer = localizer,
    )
}
