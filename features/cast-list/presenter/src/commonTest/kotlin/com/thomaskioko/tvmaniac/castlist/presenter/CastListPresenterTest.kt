package com.thomaskioko.tvmaniac.castlist.presenter

import app.cash.turbine.test
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.instancekeeper.InstanceKeeper
import com.arkivanov.essenty.instancekeeper.InstanceKeeperDispatcher
import com.arkivanov.essenty.lifecycle.Lifecycle
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.destroy
import com.arkivanov.essenty.lifecycle.resume
import com.thomaskioko.tvmaniac.castlist.presenter.model.CastListCastModel
import com.thomaskioko.tvmaniac.castlist.presenter.model.CastListCrewModel
import com.thomaskioko.tvmaniac.castlist.presenter.model.CastListDepartmentModel
import com.thomaskioko.tvmaniac.castlist.presenter.model.CastListTab
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.data.cast.testing.FakeCastRepository
import com.thomaskioko.tvmaniac.data.showdetails.testing.FakeShowDetailsRepository
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.ShowCast
import com.thomaskioko.tvmaniac.db.ShowCrew
import com.thomaskioko.tvmaniac.db.TvshowDetails
import com.thomaskioko.tvmaniac.domain.showdetails.ObservableShowDetailsInteractor
import com.thomaskioko.tvmaniac.domain.showdetails.ObserveCastInteractor
import com.thomaskioko.tvmaniac.domain.showdetails.ObserveCrewInteractor
import com.thomaskioko.tvmaniac.i18n.PluralsResourceKey
import com.thomaskioko.tvmaniac.i18n.StringResourceKey
import com.thomaskioko.tvmaniac.i18n.testing.FakeLocalizer
import com.thomaskioko.tvmaniac.i18n.testing.util.BaseLocalizerTest
import com.thomaskioko.tvmaniac.navigation.testing.FakeNavigator
import com.thomaskioko.tvmaniac.personsheet.nav.PersonSheetRoute
import com.thomaskioko.tvmaniac.util.testing.FakeFormatterUtil
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

internal class CastListPresenterTest : BaseLocalizerTest() {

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
    private val castRepository = FakeCastRepository()
    private val showDetailsRepository = FakeShowDetailsRepository()
    private val navigator = FakeNavigator()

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
    fun `should hold every stored cast and crew member given more than the section shows`() = runTest {
        castRepository.setShowCast((1L..25L).map { id -> castMember(id = id) })
        castRepository.setShowCrew((1L..7L).map { id -> crewMember(id = id, department = "Directing") })
        val presenter = createPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.cast.map { it.id } shouldBe (1L..25L).toList()
            state.crew.flatMap { department -> department.members.map { it.id } } shouldBe (1L..7L).toList()
        }
    }

    @Test
    fun `should map the name character and episode count given a stored cast member`() = runTest {
        castRepository.setShowCast(listOf(castMember(id = 1, name = "Tom Hiddleston", characterName = "Loki", episodeCount = 12)))
        val presenter = createPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().cast shouldBe listOf(
                CastListCastModel(
                    id = 1L,
                    name = "Tom Hiddleston",
                    profileUrl = "/cast.jpg",
                    characterName = "Loki",
                    episodeCount = localizer.getPlural(PluralsResourceKey.EpisodeCount, 12),
                ),
            )
        }
    }

    @Test
    fun `should show no episode count given a stored count of zero`() = runTest {
        castRepository.setShowCast(listOf(castMember(id = 1, episodeCount = 0)))
        val presenter = createPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().cast.single().episodeCount.shouldBeNull()
        }
    }

    @Test
    fun `should group the crew under directing then writing then production given stored crew`() = runTest {
        castRepository.setShowCast(emptyList())
        castRepository.setShowCrew(
            listOf("Production", "Writing", "Camera", "Directing")
                .mapIndexed { index, department -> crewMember(id = index + 1L, department = department) },
        )
        val presenter = createPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().crew shouldBe listOf(
                department(StringResourceKey.LabelDepartmentDirecting, crewModel(id = 4)),
                department(StringResourceKey.LabelDepartmentWriting, crewModel(id = 2)),
                department(StringResourceKey.LabelDepartmentProduction, crewModel(id = 1)),
            )
        }
    }

    @Test
    fun `should keep a row in both departments given a person has a job in each`() = runTest {
        castRepository.setShowCast(emptyList())
        castRepository.setShowCrew(
            listOf(
                crewMember(id = 1, department = "Directing", job = "Director"),
                crewMember(id = 1, department = "Production", job = "Executive Producer"),
            ),
        )
        val presenter = createPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().crew.flatMap { it.members }.map { it.id to it.job } shouldBe
                listOf(1L to "Director", 1L to "Executive Producer")
        }
    }

    @Test
    fun `should keep the cast with a matching name given a query in another case`() = runTest {
        insertSearchableCastAndCrew()
        val presenter = createPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            presenter.dispatch(CastListAction.QueryChanged("hIDDle"))
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().cast.map { it.id } shouldBe listOf(1L)
        }
    }

    @Test
    fun `should keep the cast with a matching character given a query`() = runTest {
        insertSearchableCastAndCrew()
        val presenter = createPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            presenter.dispatch(CastListAction.QueryChanged("sylv"))
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().cast.map { it.id } shouldBe listOf(2L)
        }
    }

    @Test
    fun `should keep the crew with a matching name given a query in another case`() = runTest {
        insertSearchableCastAndCrew()
        val presenter = createPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            presenter.dispatch(CastListAction.QueryChanged("WALDRON"))
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().crew.flatMap { it.members }.map { it.id } shouldBe listOf(4L)
        }
    }

    @Test
    fun `should leave out the other departments given a query that matches one job`() = runTest {
        insertSearchableCastAndCrew()
        val presenter = createPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            presenter.dispatch(CastListAction.QueryChanged("direct"))
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().crew.map { it.title } shouldBe
                listOf(localizer.getString(StringResourceKey.LabelDepartmentDirecting))
        }
    }

    @Test
    fun `should filter without the spaces and keep them in the text field given a padded query`() = runTest {
        insertSearchableCastAndCrew()
        val presenter = createPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            presenter.dispatch(CastListAction.QueryChanged("  loki "))
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.query shouldBe "  loki "
            state.cast.map { it.id } shouldBe listOf(1L)
        }
    }

    @Test
    fun `should show every row given the query is cleared`() = runTest {
        insertSearchableCastAndCrew()
        val presenter = createPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            presenter.dispatch(CastListAction.QueryChanged("loki"))
            testDispatcher.scheduler.advanceUntilIdle()

            presenter.dispatch(CastListAction.QueryChanged(""))
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.cast.map { it.id } shouldBe listOf(1L, 2L)
            state.crew.flatMap { it.members }.map { it.id } shouldBe listOf(3L, 4L)
            state.emptyLabel.shouldBeNull()
        }
    }

    @Test
    fun `should show the empty label given a query with no match`() = runTest {
        insertSearchableCastAndCrew()
        val presenter = createPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            presenter.dispatch(CastListAction.QueryChanged("nobody"))
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.cast shouldBe emptyList()
            state.crew shouldBe emptyList()
            state.emptyLabel shouldBe localizer.getString(StringResourceKey.LabelCastSearchEmpty)
        }
    }

    @Test
    fun `should show the empty label only on the cast tab given a query that matches only the crew`() = runTest {
        insertSearchableCastAndCrew()
        val presenter = createPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            presenter.dispatch(CastListAction.QueryChanged("waldron"))
            testDispatcher.scheduler.advanceUntilIdle()
            expectMostRecentItem().emptyLabel shouldBe localizer.getString(StringResourceKey.LabelCastSearchEmpty)

            presenter.dispatch(CastListAction.TabSelected(CastListTab.Crew))
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.emptyLabel.shouldBeNull()
            state.query shouldBe "waldron"
            state.selectedTab shouldBe CastListTab.Crew
        }
    }

    @Test
    fun `should open on the cast with both chips given the show has cast and crew`() = runTest {
        insertSearchableCastAndCrew()
        val presenter = createPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.selectedTab shouldBe CastListTab.Cast
            state.isShowingTabs shouldBe true
        }
    }

    @Test
    fun `should open on the crew without chips given the show has crew and no cast`() = runTest {
        castRepository.setShowCast(emptyList())
        castRepository.setShowCrew(listOf(crewMember(id = 1, department = "Directing")))
        val presenter = createPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.selectedTab shouldBe CastListTab.Crew
            state.isShowingTabs shouldBe false
        }
    }

    @Test
    fun `should open on the cast without chips given the show has cast and no crew`() = runTest {
        castRepository.setShowCast(listOf(castMember(id = 1)))
        val presenter = createPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.cast.map { it.id } shouldBe listOf(1L)
            state.selectedTab shouldBe CastListTab.Cast
            state.isShowingTabs shouldBe false
        }
    }

    @Test
    fun `should keep the chips and the cast tab given a query that matches only the crew`() = runTest {
        insertSearchableCastAndCrew()
        val presenter = createPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            presenter.dispatch(CastListAction.QueryChanged("waldron"))
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.selectedTab shouldBe CastListTab.Cast
            state.isShowingTabs shouldBe true
        }
    }

    @Test
    fun `should keep the query and filter the crew given the tab changes`() = runTest {
        insertSearchableCastAndCrew()
        val presenter = createPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            presenter.dispatch(CastListAction.QueryChanged("waldron"))
            testDispatcher.scheduler.advanceUntilIdle()

            presenter.dispatch(CastListAction.TabSelected(CastListTab.Crew))
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.query shouldBe "waldron"
            state.crew.flatMap { department -> department.members.map { it.id } } shouldBe listOf(4L)
        }
    }

    @Test
    fun `should show the show title given the show is stored`() = runTest {
        insertSearchableCastAndCrew()
        showDetailsRepository.setShowDetailsResult(storedShow(name = "Loki"))
        val presenter = createPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().showTitle shouldBe "Loki"
        }
        showDetailsRepository.fetchInvocations() shouldBe emptyList()
    }

    @Test
    fun `should show the rows without a title given the show is not stored`() = runTest {
        insertSearchableCastAndCrew()
        val presenter = createPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.showTitle shouldBe ""
            state.cast.map { it.id } shouldBe listOf(1L, 2L)
        }
    }

    @Test
    fun `should name the sheet and its controls given the app strings`() = runTest {
        insertSearchableCastAndCrew()
        val presenter = createPresenter()

        presenter.state.value.title shouldBe localizer.getString(StringResourceKey.TitleCastAndCrew)
        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.title shouldBe localizer.getString(StringResourceKey.TitleCastAndCrew)
            state.castLabel shouldBe localizer.getString(StringResourceKey.TitleCasts)
            state.crewLabel shouldBe localizer.getString(StringResourceKey.LabelCrew)
            state.searchHint shouldBe localizer.getString(StringResourceKey.LabelCastSearchHint)
            state.closeLabel shouldBe localizer.getString(StringResourceKey.CdDismiss)
            state.clearLabel shouldBe localizer.getString(StringResourceKey.CdClearText)
        }
    }

    @Test
    fun `should close the sheet given it is dismissed`() = runTest {
        val presenter = createPresenter()

        presenter.dispatch(CastListAction.Dismissed)

        navigator.overlayDismissCount shouldBe 1
    }

    @Test
    fun `should open the person sheet in place of the list given a person is tapped`() = runTest {
        val presenter = createPresenter()

        presenter.dispatch(CastListAction.PersonClicked(id = 1L))

        navigator.overlayDismissCount shouldBe 0
        navigator.activatedOverlays shouldBe listOf(PersonSheetRoute(personId = 1L, showId = SHOW_ID))
        navigator.navigatedRoutes shouldBe emptyList()
    }

    @Test
    fun `should keep the search text and the tab given the screen rotates`() = runTest {
        castRepository.setShowCast(listOf(castMember(id = 1)))
        castRepository.setShowCrew(listOf(crewMember(id = 2, department = "Directing", name = "Kate Herron")))
        val instanceKeeper = InstanceKeeperDispatcher()
        val lifecycleBeforeRotation = LifecycleRegistry().apply { resume() }
        val beforeRotation = createPresenter(instanceKeeper, lifecycleBeforeRotation)
        beforeRotation.dispatch(CastListAction.QueryChanged("kate"))
        beforeRotation.dispatch(CastListAction.TabSelected(CastListTab.Crew))

        lifecycleBeforeRotation.destroy()

        createPresenter(instanceKeeper).state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.query shouldBe "kate"
            state.selectedTab shouldBe CastListTab.Crew
        }
    }

    private fun storedShow(name: String): TvshowDetails =
        TvshowDetails(
            trakt_id = SHOW_ID,
            tmdb_id = Id(SHOW_ID),
            name = name,
            overview = "Overview",
            language = "en",
            year = "2021",
            ratings = 8.0,
            status = "Ended",
            vote_count = 1,
            poster_path = "/poster.jpg",
            backdrop_path = "/backdrop.jpg",
            logo_path = null,
            textless_poster_path = null,
            artwork_checked = 0,
            genres = emptyList(),
            season_numbers = "2",
            in_library = 0,
        )

    private suspend fun insertSearchableCastAndCrew() {
        castRepository.setShowCast(
            listOf(
                castMember(id = 1, name = "Tom Hiddleston", characterName = "Loki"),
                castMember(id = 2, name = "Sophia Di Martino", characterName = "Sylvie"),
            ),
        )
        castRepository.setShowCrew(
            listOf(
                crewMember(id = 3, department = "Directing", name = "Kate Herron", job = "Director"),
                crewMember(id = 4, department = "Writing", name = "Michael Waldron", job = "Writer"),
            ),
        )
    }

    private fun department(titleKey: StringResourceKey, vararg members: CastListCrewModel): CastListDepartmentModel =
        CastListDepartmentModel(title = localizer.getString(titleKey), members = persistentListOf(*members))

    private fun crewModel(id: Long): CastListCrewModel =
        CastListCrewModel(id = id, name = "Crew $id", profileUrl = "/crew.jpg", job = "Job $id")

    private fun castMember(
        id: Long,
        name: String = "Actor $id",
        characterName: String = "Character $id",
        episodeCount: Long? = null,
    ): ShowCast =
        ShowCast(
            cast_id = Id(id),
            trakt_id = Id(id),
            show_id = Id(SHOW_ID),
            name = name,
            profile_path = "/cast.jpg",
            character_name = characterName,
            episode_count = episodeCount,
        )

    private fun crewMember(
        id: Long,
        department: String,
        name: String = "Crew $id",
        job: String = "Job $id",
    ): ShowCrew =
        ShowCrew(
            person_id = Id(id),
            department = department,
            name = name,
            job = job,
            profile_path = "/crew.jpg",
            episode_count = null,
        )

    private fun createPresenter(
        instanceKeeper: InstanceKeeper = InstanceKeeperDispatcher(),
        lifecycle: Lifecycle = this.lifecycle,
    ): CastListPresenter =
        CastListPresenter(
            showId = SHOW_ID,
            componentContext = DefaultComponentContext(lifecycle = lifecycle, instanceKeeper = instanceKeeper),
            observeCastInteractor = ObserveCastInteractor(
                castRepository = castRepository,
                dispatchers = dispatchers,
            ),
            observeCrewInteractor = ObserveCrewInteractor(
                castRepository = castRepository,
                dispatchers = dispatchers,
            ),
            observableShowDetailsInteractor = ObservableShowDetailsInteractor(
                showDetailsRepository = showDetailsRepository,
                formatterUtil = FakeFormatterUtil(),
                dispatchers = dispatchers,
            ),
            navigator = navigator,
            localizer = localizer,
        )

    private companion object {
        private const val SHOW_ID = 84958L
    }
}
