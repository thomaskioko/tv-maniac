package com.thomaskioko.tvmaniac.presentation.upcoming

import app.cash.turbine.test
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.resume
import com.thomaskioko.tvmaniac.domain.upcomingepisodes.ObserveUpcomingEpisodesInteractor
import com.thomaskioko.tvmaniac.episodes.api.model.TrackedShowEpisode
import com.thomaskioko.tvmaniac.episodes.testing.FakeEpisodeRepository
import com.thomaskioko.tvmaniac.i18n.PluralsResourceKey.DayCount
import com.thomaskioko.tvmaniac.i18n.PluralsResourceKey.DayLabel
import com.thomaskioko.tvmaniac.i18n.StringResourceKey.LabelCalendarToday
import com.thomaskioko.tvmaniac.i18n.StringResourceKey.LabelCalendarTomorrow
import com.thomaskioko.tvmaniac.i18n.StringResourceKey.LabelUpcomingThisWeek
import com.thomaskioko.tvmaniac.i18n.StringResourceKey.LanguageTag
import com.thomaskioko.tvmaniac.i18n.testing.FakeLocalizer
import com.thomaskioko.tvmaniac.navigation.testing.FakeNavigator
import com.thomaskioko.tvmaniac.showdetails.nav.ShowDetailsRoute
import com.thomaskioko.tvmaniac.showdetails.nav.model.ShowDetailsParam
import com.thomaskioko.tvmaniac.util.testing.FakeDateTimeProvider
import com.thomaskioko.tvmaniac.util.testing.FakeFormatterUtil
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.TimeZone
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Instant

class UpcomingPresenterTest {

    private val lifecycle = LifecycleRegistry()
    private val episodeRepository = FakeEpisodeRepository()
    private val navigator = FakeNavigator()
    private val localizer = FakeLocalizer()
    private val dateTimeProvider = FakeDateTimeProvider(currentTime = Instant.parse("2027-01-02T12:00:00Z"))

    @BeforeTest
    fun before() {
        Dispatchers.setMain(StandardTestDispatcher())
        lifecycle.resume()
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `should show the empty state given no tracked show has a future episode`() = runTest {
        val state = loadedState()

        state.isLoading shouldBe false
        state.isEmpty shouldBe true
    }

    @Test
    fun `should show the days left given the episodes air on a later day`() = runTest {
        episodeRepository.setTrackedShowEpisodes(
            listOf(episode("2027-01-14T00:00:00Z", episodeNumber = 1), episode("2027-01-14T00:00:00Z", episodeNumber = 6)),
        )

        val group = loadedState().groups.single()
        val row = group.shows.single()

        group.title shouldBe "2027-01-01T00:00:00Z MMMM ${languageTag()}"
        row.episodeText shouldBe "S02E01 - E06 · 2027-01-14T00:00:00Z MMMEd ${languageTag()}"
        row.posterUrl shouldBe "/poster.jpg"
        row.daysNumber shouldBe "12"
        row.daysText shouldBe localizer.getPlural(DayLabel, 12)
        row.contentDescription shouldBe
            "3 Body Problem, S02E01 - E06, 2027-01-14T00:00:00Z MMMEd ${languageTag()}, ${localizer.getPlural(DayCount, 12, 12)}"
    }

    @Test
    fun `should name the day and the time given the episode airs tomorrow at a known time`() = runTest {
        dateTimeProvider.setTimeZone(TimeZone.of("Africa/Nairobi"))
        episodeRepository.setTrackedShowEpisodes(listOf(episode("2027-01-03T09:00:00Z", hasAirTime = true)))

        val group = loadedState().groups.single()
        val row = group.shows.single()

        group.title shouldBe localizer.getString(LabelUpcomingThisWeek)
        row.episodeText shouldBe "S02E01 · 2027-01-03T00:00:00Z MMMEd ${languageTag()} · 2027-01-03T12:00"
        row.daysNumber shouldBe null
        row.daysText shouldBe localizer.getString(LabelCalendarTomorrow)
    }

    @Test
    fun `should name the day given the episode airs today`() = runTest {
        episodeRepository.setTrackedShowEpisodes(listOf(episode("2027-01-02T00:00:00Z")))

        val row = loadedState().groups.single().shows.single()

        row.daysNumber shouldBe null
        row.daysText shouldBe localizer.getString(LabelCalendarToday)
    }

    @Test
    fun `should open the show given its row is tapped`() = runTest {
        presenter().dispatch(UpcomingShowClicked(showId = 42))

        navigator.lastNavigatedRoute shouldBe ShowDetailsRoute(ShowDetailsParam(showId = 42))
    }

    private fun languageTag() = localizer.getString(LanguageTag)

    private suspend fun TestScope.loadedState(): UpcomingState {
        lateinit var state: UpcomingState
        presenter().state.test {
            advanceUntilIdle()
            state = expectMostRecentItem()
        }
        return state
    }

    private fun presenter() = UpcomingPresenter(
        componentContext = DefaultComponentContext(lifecycle = lifecycle),
        navigator = navigator,
        stateMapper = UpcomingStateMapper(localizer, FakeFormatterUtil(), dateTimeProvider),
        observeUpcomingEpisodesInteractor = ObserveUpcomingEpisodesInteractor(episodeRepository, dateTimeProvider),
    )

    private fun episode(airDate: String, episodeNumber: Long = 1, hasAirTime: Boolean = false) = TrackedShowEpisode(
        showId = 42,
        showName = "3 Body Problem",
        showPoster = "/poster.jpg",
        seasonNumber = 2,
        episodeNumber = episodeNumber,
        airDate = Instant.parse(airDate).toEpochMilliseconds(),
        hasAirTime = hasAirTime,
    )
}
