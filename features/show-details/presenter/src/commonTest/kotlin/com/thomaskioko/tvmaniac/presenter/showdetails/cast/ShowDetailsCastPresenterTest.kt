package com.thomaskioko.tvmaniac.presenter.showdetails.cast

import app.cash.turbine.test
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.accountmanager.testing.FakeAccountManager
import com.thomaskioko.tvmaniac.castlist.nav.CastListRoute
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeLogger
import com.thomaskioko.tvmaniac.core.view.ErrorToStringMapper
import com.thomaskioko.tvmaniac.data.cast.api.CastRepository
import com.thomaskioko.tvmaniac.data.cast.testing.FakeCastRepository
import com.thomaskioko.tvmaniac.data.showdetails.testing.FakeShowDetailsRepository
import com.thomaskioko.tvmaniac.datastore.api.ListStyle
import com.thomaskioko.tvmaniac.datastore.testing.FakeDatastoreRepository
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.ShowCast
import com.thomaskioko.tvmaniac.db.ShowCrew
import com.thomaskioko.tvmaniac.domain.showdetails.FetchCastInteractor
import com.thomaskioko.tvmaniac.domain.showdetails.ObserveCastInteractor
import com.thomaskioko.tvmaniac.domain.showdetails.ObserveCrewInteractor
import com.thomaskioko.tvmaniac.i18n.PluralsResourceKey
import com.thomaskioko.tvmaniac.i18n.StringResourceKey
import com.thomaskioko.tvmaniac.i18n.testing.FakeLocalizer
import com.thomaskioko.tvmaniac.i18n.testing.util.BaseLocalizerTest
import com.thomaskioko.tvmaniac.navigation.testing.FakeNavigator
import com.thomaskioko.tvmaniac.personsheet.nav.PersonSheetRoute
import com.thomaskioko.tvmaniac.presenter.showdetails.model.CastModel
import com.thomaskioko.tvmaniac.presenter.showdetails.model.CastTab
import com.thomaskioko.tvmaniac.presenter.showdetails.model.CrewDepartmentModel
import com.thomaskioko.tvmaniac.presenter.showdetails.model.CrewMemberModel
import com.thomaskioko.tvmaniac.presenter.showdetails.showCast
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

internal class ShowDetailsCastPresenterTest : BaseLocalizerTest() {

    private val localizer = FakeLocalizer()
    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = AppCoroutineDispatchers(
        main = testDispatcher,
        io = testDispatcher,
        computation = testDispatcher,
        databaseWrite = testDispatcher,
        databaseRead = testDispatcher,
    )

    private val castRepository = FakeCastRepository()
    private val datastoreRepository = FakeDatastoreRepository()
    private val accountManager = FakeAccountManager()
    private val navigator = FakeNavigator()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `should map cast to state given cast is available`() = runTest {
        val presenter = buildPresenter()

        presenter.state.test {
            castRepository.setShowCast(showCast)

            var state = awaitItem()
            while (state.castsList.isEmpty()) {
                state = awaitItem()
            }

            state.castsList shouldBe listOf(
                CastModel(
                    id = 1L,
                    name = "Tom Hiddleston",
                    profileUrl = "/profile.jpg",
                    characterName = "Loki",
                ),
            )
            state.isRefreshing shouldBe false
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should retain cast given auth state changes to logged in`() = runTest {
        val presenter = buildPresenter()

        presenter.state.test {
            castRepository.setShowCast(showCast)

            var state = awaitItem()
            while (state.castsList.isEmpty()) {
                state = awaitItem()
            }

            accountManager.setActiveProvider(SyncProviderSource.TRAKT)
            testDispatcher.scheduler.advanceUntilIdle()

            val settled = expectMostRecentItem()
            settled.castsList.size shouldBe 1
            settled.isRefreshing shouldBe false
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should show the episode count given a cast member with several episodes`() = runTest {
        val presenter = buildPresenter()
        castRepository.setShowCast(listOf(castMember(id = 1, episodeCount = 30)))

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().castsList.single().episodeCount shouldBe
                localizer.getPlural(PluralsResourceKey.EpisodeCount, 30)
        }
    }

    @Test
    fun `should show the singular episode count given a cast member with one episode`() = runTest {
        val presenter = buildPresenter()
        castRepository.setShowCast(listOf(castMember(id = 1, episodeCount = 1)))

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().castsList.single().episodeCount shouldBe
                localizer.getPlural(PluralsResourceKey.EpisodeCount, 1)
        }
    }

    @Test
    fun `should show no episode count given no stored count`() = runTest {
        val presenter = buildPresenter()
        castRepository.setShowCast(listOf(castMember(id = 1, episodeCount = null)))

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().castsList.single().episodeCount.shouldBeNull()
        }
    }

    @Test
    fun `should show no episode count given a stored count of zero`() = runTest {
        val presenter = buildPresenter()
        castRepository.setShowCast(listOf(castMember(id = 1, episodeCount = 0)))

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().castsList.single().episodeCount.shouldBeNull()
        }
    }

    @Test
    fun `should keep only the first twenty cast members given a larger cast`() = runTest {
        val presenter = buildPresenter()
        castRepository.setShowCast((1L..25L).map { id -> castMember(id = id, episodeCount = id) })

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().castsList.map { it.id } shouldBe (1L..20L).toList()
        }
    }

    @Test
    fun `should keep the stored cast order given members out of id order`() = runTest {
        val presenter = buildPresenter()
        castRepository.setShowCast(listOf(3L, 1L, 2L).map { id -> castMember(id = id, episodeCount = id) })

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().castsList.map { it.id } shouldBe listOf(3L, 1L, 2L)
        }
    }

    @Test
    fun `should name the section and its controls given the app strings`() = runTest {
        castRepository.setShowCast(showCast)
        val presenter = buildPresenter()

        presenter.state.value.title shouldBe localizer.getString(StringResourceKey.TitleCastAndCrew)
        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.title shouldBe localizer.getString(StringResourceKey.TitleCastAndCrew)
            state.castLabel shouldBe localizer.getString(StringResourceKey.TitleCasts)
            state.crewLabel shouldBe localizer.getString(StringResourceKey.LabelCrew)
            state.listStyleLabel shouldBe localizer.getString(StringResourceKey.CdToggleListStyle)
            state.seeAllLabel shouldBe localizer.getString(StringResourceKey.BtnSeeAll)
        }
    }

    @Test
    fun `should open the cast list sheet given see all is tapped`() = runTest {
        val presenter = buildPresenter()

        presenter.dispatch(ShowDetailsCastSeeAllClicked)

        navigator.lastActivatedOverlay shouldBe CastListRoute(showId = SHOW_ID)
    }

    @Test
    fun `should open the person sheet given a person is tapped`() = runTest {
        val presenter = buildPresenter()

        presenter.dispatch(ShowDetailsCastPersonClicked(personId = 15440L))

        navigator.lastActivatedOverlay shouldBe PersonSheetRoute(personId = 15440L, showId = SHOW_ID)
    }

    @Test
    fun `should select the crew tab given the crew chip is tapped`() = runTest {
        castRepository.setShowCast(showCast)
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            expectMostRecentItem().selectedTab shouldBe CastTab.CAST

            presenter.dispatch(ShowDetailsCastTabSelected(CastTab.CREW))
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().selectedTab shouldBe CastTab.CREW
        }
    }

    @Test
    fun `should group a crew member under their department given stored crew`() = runTest {
        castRepository.setShowCast(showCast)
        val presenter = buildPresenter()
        castRepository.setShowCrew(listOf(crewMember(id = 1, department = "Directing")))

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().crew shouldBe listOf(
                CrewDepartmentModel(
                    title = localizer.getString(StringResourceKey.LabelDepartmentDirecting),
                    members = persistentListOf(
                        CrewMemberModel(id = 1L, name = "Crew 1", profileUrl = "/crew.jpg", job = "Job 1"),
                    ),
                ),
            )
        }
    }

    @Test
    fun `should list directing before writing and production given the stored crew order`() = runTest {
        castRepository.setShowCast(showCast)
        val presenter = buildPresenter()
        castRepository.setShowCrew(
            listOf("Directing", "Production", "Writing")
                .mapIndexed { index, department -> crewMember(id = index + 1L, department = department) },
        )

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().crew.map { it.title } shouldBe listOf(
                localizer.getString(StringResourceKey.LabelDepartmentDirecting),
                localizer.getString(StringResourceKey.LabelDepartmentWriting),
                localizer.getString(StringResourceKey.LabelDepartmentProduction),
            )
        }
    }

    @Test
    fun `should keep the first five members of each department given more stored members`() = runTest {
        castRepository.setShowCast(showCast)
        val presenter = buildPresenter()
        castRepository.setShowCrew(
            (1L..7L).map { id -> crewMember(id = id, department = "Directing") } +
                (11L..17L).map { id -> crewMember(id = id, department = "Writing") },
        )

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().crew.map { department -> department.members.map { it.id } } shouldBe
                listOf((1L..5L).toList(), (11L..15L).toList())
        }
    }

    @Test
    fun `should leave out a department given it has no members`() = runTest {
        castRepository.setShowCast(showCast)
        val presenter = buildPresenter()
        castRepository.setShowCrew(listOf(crewMember(id = 1, department = "Writing")))

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().crew.map { it.title } shouldBe
                listOf(localizer.getString(StringResourceKey.LabelDepartmentWriting))
        }
    }

    @Test
    fun `should leave out a department given the app does not show it`() = runTest {
        castRepository.setShowCast(showCast)
        val presenter = buildPresenter()
        castRepository.setShowCrew(
            listOf(
                crewMember(id = 1, department = "Camera"),
                crewMember(id = 2, department = "Production"),
            ),
        )

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().crew.map { it.title } shouldBe
                listOf(localizer.getString(StringResourceKey.LabelDepartmentProduction))
        }
    }

    @Test
    fun `should list a person under both departments given they have a job in each`() = runTest {
        castRepository.setShowCast(showCast)
        val presenter = buildPresenter()
        castRepository.setShowCrew(
            listOf(
                crewMember(id = 1, department = "Directing").copy(job = "Director"),
                crewMember(id = 1, department = "Production").copy(job = "Executive Producer"),
            ),
        )

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().crew.map { department -> department.title to department.members.map { it.job } } shouldBe listOf(
                localizer.getString(StringResourceKey.LabelDepartmentDirecting) to listOf("Director"),
                localizer.getString(StringResourceKey.LabelDepartmentProduction) to listOf("Executive Producer"),
            )
        }
    }

    @Test
    fun `should keep showing the cast given the show has no crew`() = runTest {
        val presenter = buildPresenter()
        castRepository.setShowCast(showCast)

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.castsList.map { it.id } shouldBe listOf(1L)
            state.crew shouldBe persistentListOf()
        }
    }

    @Test
    fun `should keep showing the cast given the crew ends without a value`() = runTest {
        val presenter = buildPresenter(
            repository = object : CastRepository by castRepository {
                override fun observeShowCrew(showId: Long): Flow<List<ShowCrew>> = emptyFlow()
            },
        )
        castRepository.setShowCast(showCast)

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().castsList.map { it.id } shouldBe listOf(1L)
        }
    }

    @Test
    fun `should show the cast and the crew together given the crew loads after the cast`() = runTest {
        castRepository.setShowCast(showCast)
        val presenter = buildPresenter(
            repository = object : CastRepository by castRepository {
                override fun observeShowCrew(showId: Long): Flow<List<ShowCrew>> = flow {
                    delay(100)
                    emit(listOf(crewMember(id = 1, department = "Directing")))
                }
            },
        )
        val states = mutableListOf<ShowDetailsCastState>()
        val job = launch(testDispatcher) { presenter.state.toList(states) }

        testDispatcher.scheduler.advanceUntilIdle()
        job.cancel()

        states.last().castsList.map { it.id } shouldBe listOf(1L)
        states.last().crew.size shouldBe 1
        states.filter { it.castsList.isNotEmpty() && it.crew.isEmpty() } shouldBe emptyList()
    }

    @Test
    fun `should show the cast as a list given the list button is tapped on the cards`() = runTest {
        castRepository.setShowCast(showCast)
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            expectMostRecentItem().isListStyle shouldBe false

            presenter.dispatch(ShowDetailsCastListStyleToggled)
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().isListStyle shouldBe true
        }
        datastoreRepository.observeCastListStyle().first() shouldBe ListStyle.LIST
    }

    @Test
    fun `should show the cast as cards given the list button is tapped on a list`() = runTest {
        datastoreRepository.saveCastListStyle(ListStyle.LIST)
        castRepository.setShowCast(showCast)
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            expectMostRecentItem().isListStyle shouldBe true

            presenter.dispatch(ShowDetailsCastListStyleToggled)
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().isListStyle shouldBe false
        }
        datastoreRepository.observeCastListStyle().first() shouldBe ListStyle.GRID
    }

    @Test
    fun `should save the card style given the button is tapped on a stored list before the section is shown`() = runTest {
        datastoreRepository.saveCastListStyle(ListStyle.LIST)
        val presenter = buildPresenter()

        presenter.dispatch(ShowDetailsCastListStyleToggled)
        testDispatcher.scheduler.advanceUntilIdle()

        datastoreRepository.observeCastListStyle().first() shouldBe ListStyle.GRID
    }

    private fun castMember(id: Long, episodeCount: Long?): ShowCast =
        showCast.first().copy(cast_id = Id(id), episode_count = episodeCount)

    private fun crewMember(id: Long, department: String): ShowCrew =
        ShowCrew(
            person_id = Id(id),
            department = department,
            name = "Crew $id",
            job = "Job $id",
            profile_path = "/crew.jpg",
            episode_count = null,
        )

    private fun buildPresenter(
        forceRefresh: Boolean = false,
        repository: CastRepository = castRepository,
    ): ShowDetailsCastPresenter =
        ShowDetailsCastPresenter(
            componentContext = DefaultComponentContext(lifecycle = LifecycleRegistry()),
            showId = SHOW_ID,
            forceRefresh = forceRefresh,
            observeCastInteractor = ObserveCastInteractor(
                castRepository = repository,
                dispatchers = dispatchers,
            ),
            observeCrewInteractor = ObserveCrewInteractor(
                castRepository = repository,
                dispatchers = dispatchers,
            ),
            fetchCastInteractor = FetchCastInteractor(
                showDetailsRepository = FakeShowDetailsRepository(),
                castRepository = repository,
                dispatchers = dispatchers,
            ),
            navigator = navigator,
            datastoreRepository = datastoreRepository,
            accountManager = accountManager,
            localizer = localizer,
            errorToStringMapper = ErrorToStringMapper { throwable, _ -> throwable.message ?: "Test error" },
            logger = FakeLogger(),
        )

    private companion object {
        private const val SHOW_ID = 84958L
    }
}
