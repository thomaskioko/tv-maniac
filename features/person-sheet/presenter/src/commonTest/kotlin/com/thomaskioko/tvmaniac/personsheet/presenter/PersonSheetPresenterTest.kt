package com.thomaskioko.tvmaniac.personsheet.presenter

import app.cash.turbine.test
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.resume
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeLogger
import com.thomaskioko.tvmaniac.core.view.ErrorToStringMapper
import com.thomaskioko.tvmaniac.data.cast.testing.FakeCastRepository
import com.thomaskioko.tvmaniac.data.people.api.PersonRepository
import com.thomaskioko.tvmaniac.data.people.testing.FakePersonRepository
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.Person
import com.thomaskioko.tvmaniac.db.PersonShowCredits
import com.thomaskioko.tvmaniac.domain.people.FetchPersonInteractor
import com.thomaskioko.tvmaniac.domain.people.ObservePersonInteractor
import com.thomaskioko.tvmaniac.i18n.PluralsResourceKey
import com.thomaskioko.tvmaniac.i18n.StringResourceKey
import com.thomaskioko.tvmaniac.i18n.testing.FakeLocalizer
import com.thomaskioko.tvmaniac.i18n.testing.util.BaseLocalizerTest
import com.thomaskioko.tvmaniac.navigation.NavRoute
import com.thomaskioko.tvmaniac.navigation.Navigator
import com.thomaskioko.tvmaniac.navigation.testing.FakeNavigator
import com.thomaskioko.tvmaniac.personsheet.nav.PersonSheetParam
import com.thomaskioko.tvmaniac.personsheet.nav.PersonSheetRoute
import com.thomaskioko.tvmaniac.personsheet.presenter.model.PersonShowModel
import com.thomaskioko.tvmaniac.showdetails.nav.ShowDetailsRoute
import com.thomaskioko.tvmaniac.showdetails.nav.model.ShowDetailsParam
import com.thomaskioko.tvmaniac.util.api.DateTimeProvider
import com.thomaskioko.tvmaniac.util.testing.FakeDateTimeProvider
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CompletableDeferred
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

internal class PersonSheetPresenterTest : BaseLocalizerTest() {

    private val lifecycle = LifecycleRegistry()
    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = AppCoroutineDispatchers(
        main = testDispatcher,
        io = testDispatcher,
        computation = testDispatcher,
        databaseWrite = testDispatcher,
        databaseRead = testDispatcher,
    )
    private val localizer = FakeLocalizer()
    private val personRepository = FakePersonRepository()
    private val castRepository = FakeCastRepository()
    private val navigator = FakeNavigator()
    private val dateTimeProvider = object : DateTimeProvider by FakeDateTimeProvider() {
        override fun formatDisplayDate(date: LocalDate, timeZone: TimeZone): String = "date $date"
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
    fun `should show the person given they are stored`() = runTest {
        personRepository.setPerson(person(biography = "Born in London."))
        val presenter = createPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.name shouldBe "Jared Harris"
            state.profileUrl shouldBe "/jared.jpg"
            state.biography shouldBe "Born in London."
        }
    }

    @Test
    fun `should show the role and the episode count of this show given the person has a credit in it`() = runTest {
        personRepository.setPerson(person())
        personRepository.setShowCredits(
            PERSON_ID,
            listOf(
                credit(showId = 1L, role = "Lane Pryce", episodeCount = 44L),
                credit(showId = SHOW_ID, role = "Hari Seldon", episodeCount = 30L),
            ),
        )
        val presenter = createPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.roleInShow shouldBe "Hari Seldon"
            state.episodesInShow shouldBe localizer.getPlural(PluralsResourceKey.EpisodeCount, 30)
        }
    }

    @Test
    fun `should list the other shows with a title in the stored order given the person has a credit in this show`() = runTest {
        personRepository.setPerson(person())
        personRepository.setShowCredits(
            PERSON_ID,
            listOf(
                credit(showId = 2L, role = "Lane Pryce", episodeCount = 44L, firstAirYear = 2007L),
                credit(showId = SHOW_ID, role = "Hari Seldon", episodeCount = 30L),
                credit(showId = 1L, role = null, episodeCount = 5L, firstAirYear = null),
            ),
        )
        val presenter = createPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().otherShows shouldBe listOf(
                PersonShowModel(id = 2L, title = "Show 2", posterUrl = "/poster.jpg", role = "Lane Pryce", year = "2007"),
                PersonShowModel(id = 1L, title = "Show 1", posterUrl = "/poster.jpg", role = null, year = null),
            )
        }
    }

    @Test
    fun `should leave out an other show given it has no title`() = runTest {
        personRepository.setPerson(person())
        personRepository.setShowCredits(PERSON_ID, listOf(credit(showId = 1L, title = " "), credit(showId = 2L)))
        val presenter = createPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().otherShows.map { it.id } shouldBe listOf(2L)
        }
    }

    @Test
    fun `should show no role and no episode count given the person has no credit and no cast row in this show`() = runTest {
        personRepository.setPerson(person())
        personRepository.setShowCredits(PERSON_ID, listOf(credit(showId = 1L)))
        val presenter = createPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.roleInShow.shouldBeNull()
            state.episodesInShow.shouldBeNull()
            state.otherShows.map { it.id } shouldBe listOf(1L)
        }
    }

    @Test
    fun `should show no episode count given a stored count of zero`() = runTest {
        personRepository.setPerson(person())
        personRepository.setShowCredits(PERSON_ID, listOf(credit(showId = SHOW_ID, episodeCount = 0L)))
        val presenter = createPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.roleInShow shouldBe "Role $SHOW_ID"
            state.episodesInShow.shouldBeNull()
        }
    }

    @Test
    fun `should show no born line given the person has no birthday`() = runTest {
        personRepository.setPerson(person(birthday = null, placeOfBirth = "London"))
        val presenter = createPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.name shouldBe "Jared Harris"
            state.bornLine.shouldBeNull()
        }
    }

    @Test
    fun `should show the date and the place of birth given the person has both`() = runTest {
        personRepository.setPerson(person(birthday = "1961-08-24", placeOfBirth = "London"))
        val presenter = createPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().bornLine shouldBe
                localizer.getString(StringResourceKey.LabelPersonBornIn, "date 1961-08-24", "London")
        }
    }

    @Test
    fun `should show the date of birth only given the person has no place of birth`() = runTest {
        personRepository.setPerson(person(birthday = "1961-08-24", placeOfBirth = null))
        val presenter = createPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().bornLine shouldBe
                localizer.getString(StringResourceKey.LabelPersonBorn, "date 1961-08-24")
        }
    }

    @Test
    fun `should show no born line given the birthday cannot be read`() = runTest {
        personRepository.setPerson(person(birthday = "1961", placeOfBirth = "London"))
        val presenter = createPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.name shouldBe "Jared Harris"
            state.bornLine.shouldBeNull()
        }
    }

    @Test
    fun `should name the sheet controls given the app strings`() = runTest {
        val presenter = createPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.otherShowsTitle shouldBe localizer.getString(StringResourceKey.LabelPersonOtherShows)
            state.closeLabel shouldBe localizer.getString(StringResourceKey.CdDismiss)
            state.showMoreLabel shouldBe localizer.getString(StringResourceKey.LabelLibraryFilterShowMore)
            state.showLessLabel shouldBe localizer.getString(StringResourceKey.LabelLibraryFilterShowLess)
        }
    }

    @Test
    fun `should fetch the person without a forced refresh given the sheet opens`() = runTest {
        createPresenter()

        testDispatcher.scheduler.advanceUntilIdle()

        personRepository.recordedFetches() shouldBe listOf(PERSON_ID to false)
    }

    @Test
    fun `should show loading until the request ends given no person is stored`() = runTest {
        val request = CompletableDeferred<Unit>()
        val presenter = createPresenter(repositoryAnsweringAfter(request))

        presenter.state.test {
            testDispatcher.scheduler.runCurrent()
            expectMostRecentItem().isLoading shouldBe true

            request.complete(Unit)
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().isLoading shouldBe false
        }
    }

    @Test
    fun `should show the person without loading given they are stored and the request runs`() = runTest {
        personRepository.setPerson(person())
        val presenter = createPresenter(repositoryAnsweringAfter(CompletableDeferred()))

        presenter.state.test {
            testDispatcher.scheduler.runCurrent()

            val state = expectMostRecentItem()
            state.name shouldBe "Jared Harris"
            state.isLoading shouldBe false
            state.message.shouldBeNull()
        }
    }

    @Test
    fun `should keep the stored person and show a message given the request fails`() = runTest {
        personRepository.setPerson(person(biography = "Born in London."))
        personRepository.setFetchResult(Result.failure(IllegalStateException("no connection")))
        val presenter = createPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.name shouldBe "Jared Harris"
            state.biography shouldBe "Born in London."
            state.message?.message shouldBe "no connection"
            state.isLoading shouldBe false
        }
    }

    @Test
    fun `should show only a message given no person is stored and the request fails`() = runTest {
        personRepository.setFetchResult(Result.failure(IllegalStateException("no connection")))
        val presenter = createPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.name shouldBe ""
            state.message?.message shouldBe "no connection"
            state.isLoading shouldBe false
        }
    }

    @Test
    fun `should report no success given the request succeeds`() = runTest {
        personRepository.setPerson(person())
        val presenter = createPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.name shouldBe "Jared Harris"
            state.message.shouldBeNull()
        }
    }

    @Test
    fun `should remove the message given it was shown`() = runTest {
        personRepository.setFetchResult(Result.failure(IllegalStateException("no connection")))
        val presenter = createPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            val message = expectMostRecentItem().message.shouldNotBeNull()

            presenter.dispatch(PersonSheetAction.MessageShown(message.id))
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().message.shouldBeNull()
        }
    }

    @Test
    fun `should close the sheet and open the show given another show is tapped`() = runTest {
        val presenter = createPresenter()

        presenter.dispatch(PersonSheetAction.ShowClicked(showTmdbId = 2L))

        navigator.overlayDismissCount shouldBe 1
        navigator.navigatedRoutes shouldBe listOf(ShowDetailsRoute(ShowDetailsParam(showId = 2L)))
    }

    @Test
    fun `should close the sheet without opening a screen given it is dismissed`() = runTest {
        val presenter = createPresenter()

        presenter.dispatch(PersonSheetAction.Dismissed)

        navigator.overlayDismissCount shouldBe 1
        navigator.navigatedRoutes shouldBe emptyList()
    }

    @Test
    fun `should close the sheet before the show opens given another show is tapped`() = runTest {
        val calls = mutableListOf<String>()
        val recordingNavigator = object : Navigator by navigator {
            override fun dismissOverlay() {
                calls += "close"
            }

            override fun pushToFront(route: NavRoute) {
                calls += "open"
            }
        }
        val presenter = createPresenter(navigator = recordingNavigator)

        presenter.dispatch(PersonSheetAction.ShowClicked(showTmdbId = 2L))

        calls shouldBe listOf("close", "open")
    }

    @Test
    fun `should pass the person and the show to the sheet given a route`() {
        PersonSheetRoute(1L, 2L).param shouldBe PersonSheetParam(personId = 1L, showId = 2L)
    }

    private fun repositoryAnsweringAfter(request: CompletableDeferred<Unit>): PersonRepository =
        object : PersonRepository by personRepository {
            override suspend fun fetchPerson(id: Long, forceRefresh: Boolean) {
                request.await()
                personRepository.fetchPerson(id, forceRefresh)
            }
        }

    private fun person(
        biography: String? = null,
        birthday: String? = null,
        placeOfBirth: String? = null,
    ) = Person(
        id = Id(PERSON_ID),
        name = "Jared Harris",
        biography = biography,
        birthday = birthday,
        deathday = null,
        place_of_birth = placeOfBirth,
        profile_path = "/jared.jpg",
        known_for_department = "Acting",
    )

    private fun credit(
        showId: Long,
        role: String? = "Role $showId",
        episodeCount: Long? = null,
        firstAirYear: Long? = 2021L,
        title: String = "Show $showId",
    ) = PersonShowCredits(
        show_tmdb_id = showId,
        title = title,
        poster_path = "/poster.jpg",
        role = role,
        episode_count = episodeCount,
        first_air_year = firstAirYear,
    )

    private fun createPresenter(
        repository: PersonRepository = personRepository,
        navigator: Navigator = this.navigator,
    ): PersonSheetPresenter =
        PersonSheetPresenter(
            param = PersonSheetParam(personId = PERSON_ID, showId = SHOW_ID),
            componentContext = DefaultComponentContext(lifecycle = lifecycle),
            observePersonInteractor = ObservePersonInteractor(
                personRepository = repository,
                castRepository = castRepository,
                dispatchers = dispatchers,
            ),
            fetchPersonInteractor = FetchPersonInteractor(
                personRepository = repository,
                dispatchers = dispatchers,
            ),
            navigator = navigator,
            localizer = localizer,
            dateTimeProvider = dateTimeProvider,
            errorToStringMapper = ErrorToStringMapper { throwable, _ -> throwable.message.orEmpty() },
            logger = FakeLogger(),
        )

    private companion object {
        private const val PERSON_ID = 15440L
        private const val SHOW_ID = 93740L
    }
}
