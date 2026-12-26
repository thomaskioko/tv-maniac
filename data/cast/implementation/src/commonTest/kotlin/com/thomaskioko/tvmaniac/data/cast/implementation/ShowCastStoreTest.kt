package com.thomaskioko.tvmaniac.data.cast.implementation

import app.cash.sqldelight.db.QueryResult
import app.cash.turbine.test
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.database.test.BaseDatabaseTest
import com.thomaskioko.tvmaniac.db.Casts
import com.thomaskioko.tvmaniac.db.Crew
import com.thomaskioko.tvmaniac.db.DatabaseTransactionRunner
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.TmdbId
import com.thomaskioko.tvmaniac.requestmanager.testing.FakeRequestManagerRepository
import com.thomaskioko.tvmaniac.shows.testing.FakeTvShowsDao
import com.thomaskioko.tvmaniac.tmdb.api.TmdbShowsNetworkDataSource
import com.thomaskioko.tvmaniac.tmdb.api.model.TmdbAggregateCastResponse
import com.thomaskioko.tvmaniac.tmdb.api.model.TmdbAggregateCreditsResponse
import com.thomaskioko.tvmaniac.tmdb.api.model.TmdbAggregateCrewResponse
import com.thomaskioko.tvmaniac.tmdb.api.model.TmdbGenreResult
import com.thomaskioko.tvmaniac.tmdb.api.model.TmdbJobResponse
import com.thomaskioko.tvmaniac.tmdb.api.model.TmdbRoleResponse
import com.thomaskioko.tvmaniac.tmdb.api.model.TmdbShowResult
import com.thomaskioko.tvmaniac.trakt.api.TimePeriod
import com.thomaskioko.tvmaniac.trakt.api.TraktShowsRemoteDataSource
import com.thomaskioko.tvmaniac.trakt.api.model.TraktCastMember
import com.thomaskioko.tvmaniac.trakt.api.model.TraktGenreResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktPerson
import com.thomaskioko.tvmaniac.trakt.api.model.TraktPersonIds
import com.thomaskioko.tvmaniac.trakt.api.model.TraktSearchResult
import com.thomaskioko.tvmaniac.trakt.api.model.TraktShowPeopleResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktShowResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktShowsResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktVideosResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktWatchedProgressResponse
import com.thomaskioko.tvmaniac.util.testing.FakeFormatterUtil
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.mobilenativefoundation.store.store5.StoreReadRequest
import org.mobilenativefoundation.store.store5.impl.extensions.fresh
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

@OptIn(ExperimentalCoroutinesApi::class)
internal class ShowCastStoreTest : BaseDatabaseTest() {

    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = AppCoroutineDispatchers(
        main = testDispatcher,
        io = testDispatcher,
        computation = testDispatcher,
        databaseWrite = testDispatcher,
        databaseRead = testDispatcher,
    )

    private val failedCredits: ApiResponse<TmdbAggregateCreditsResponse> =
        ApiResponse.Error.HttpError(code = 500, errorBody = null, errorMessage = "error")

    private lateinit var tvShowsDao: FakeTvShowsDao
    private lateinit var castDao: DefaultCastDao
    private lateinit var crewDao: DefaultCrewDao
    private lateinit var requestManager: FakeRequestManagerRepository
    private lateinit var traktSource: FakeTraktSource
    private lateinit var tmdbSource: FakeTmdbSource
    private val formatterUtil = FakeFormatterUtil()
    private lateinit var store: ShowCastStore

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        tvShowsDao = FakeTvShowsDao()
        castDao = DefaultCastDao(
            database = database,
            dispatcher = dispatchers,
        )
        crewDao = DefaultCrewDao(
            database = database,
            dispatcher = dispatchers,
        )
        requestManager = FakeRequestManagerRepository(initialRequestValid = false)
        traktSource = FakeTraktSource()
        tmdbSource = FakeTmdbSource()
        store = buildStore()
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        closeDb()
    }

    @Test
    fun `should show the cast given the show is saved after the screen opens`() = runTest(testDispatcher) {
        castDao.observeShowCast(SHOW_TMDB_ID).test {
            awaitItem().shouldBeEmpty()

            addShow(tmdbId = SHOW_TMDB_ID)
            insertCast(showTmdbId = SHOW_TMDB_ID, personId = CAST_TMDB_ID, displayOrder = 0, seasonId = null)
            testScheduler.advanceUntilIdle()

            expectMostRecentItem().map { it.cast_id.id } shouldBe listOf(CAST_TMDB_ID)
        }
    }

    @Test
    fun `should show the crew given the show is saved after the screen opens`() = runTest(testDispatcher) {
        crewDao.observeShowCrew(SHOW_TMDB_ID).test {
            awaitItem().shouldBeEmpty()

            addShow(tmdbId = SHOW_TMDB_ID)
            crewDao.upsert(
                Crew(
                    person_id = Id(CAST_TMDB_ID),
                    show_id = showIdResolver.showIdForTmdbId(SHOW_TMDB_ID).shouldNotBeNull(),
                    department = "Writing",
                    name = "Writer",
                    job = "Writer",
                    profile_path = null,
                    episode_count = null,
                    display_order = 0,
                ),
            )
            testScheduler.advanceUntilIdle()

            expectMostRecentItem().map { it.person_id.id } shouldBe listOf(CAST_TMDB_ID)
        }
    }

    @Test
    fun `should persist cast from trakt and tmdb given trakt id is present`() = runTest(testDispatcher) {
        addShow(tmdbId = SHOW_TMDB_ID)
        tvShowsDao.setTraktIdForTmdbId(tmdbId = SHOW_TMDB_ID, traktId = SHOW_TRAKT_ID)

        traktSource.setPeople(
            ApiResponse.Success(
                TraktShowPeopleResponse(
                    cast = listOf(
                        TraktCastMember(
                            characters = listOf("Hero"),
                            person = TraktPerson(
                                name = "Actor One",
                                ids = TraktPersonIds(trakt = 10L, tmdb = CAST_TMDB_ID),
                            ),
                        ),
                    ),
                ),
            ),
        )
        tmdbSource.setCredits(
            ApiResponse.Success(
                TmdbAggregateCreditsResponse(
                    cast = listOf(
                        TmdbAggregateCastResponse(
                            id = CAST_TMDB_ID,
                            name = "Actor One",
                            roles = listOf(TmdbRoleResponse(character = "Hero")),
                            popularity = 5.0,
                            profilePath = "/actor.jpg",
                        ),
                    ),
                ),
            ),
        )

        store.stream(StoreReadRequest.fresh(SHOW_TMDB_ID)).test {
            awaitItem()
            awaitItem()
            cancelAndConsumeRemainingEvents()
        }

        val cast = castDao.getShowCast(SHOW_TMDB_ID)
        cast shouldHaveSize 1
        cast[0].name shouldBe "Actor One"
        cast[0].character_name shouldBe "Hero"
    }

    @Test
    fun `should persist cast from tmdb only given no trakt id`() = runTest(testDispatcher) {
        addShow(tmdbId = SHOW_TMDB_ID)

        tmdbSource.setCredits(
            ApiResponse.Success(
                TmdbAggregateCreditsResponse(
                    cast = listOf(
                        TmdbAggregateCastResponse(
                            id = CAST_TMDB_ID,
                            name = "TMDB Actor",
                            roles = listOf(TmdbRoleResponse(character = "Sidekick")),
                            popularity = 3.5,
                            profilePath = null,
                        ),
                    ),
                ),
            ),
        )

        store.stream(StoreReadRequest.fresh(SHOW_TMDB_ID)).test {
            awaitItem()
            awaitItem()
            cancelAndConsumeRemainingEvents()
        }

        val cast = castDao.getShowCast(SHOW_TMDB_ID)
        cast shouldHaveSize 1
        cast[0].name shouldBe "TMDB Actor"
        cast[0].character_name shouldBe "Sidekick"
        cast[0].trakt_id shouldBe null
    }

    @Test
    fun `should persist empty cast given no trakt id and tmdb credits are empty`() = runTest(testDispatcher) {
        addShow(tmdbId = SHOW_TMDB_ID)

        tmdbSource.setCredits(
            ApiResponse.Success(TmdbAggregateCreditsResponse()),
        )

        store.stream(StoreReadRequest.fresh(SHOW_TMDB_ID)).test {
            awaitItem()
            awaitItem()
            cancelAndConsumeRemainingEvents()
        }

        val cast = castDao.getShowCast(SHOW_TMDB_ID)
        cast shouldHaveSize 0
    }

    @Test
    fun `should persist empty cast given no trakt id and tmdb credits return error`() = runTest(testDispatcher) {
        addShow(tmdbId = SHOW_TMDB_ID)

        tmdbSource.setCredits(
            ApiResponse.Error.HttpError(code = 500, errorBody = null, errorMessage = "error"),
        )

        store.stream(StoreReadRequest.fresh(SHOW_TMDB_ID)).test {
            awaitItem()
            awaitItem()
            cancelAndConsumeRemainingEvents()
        }

        val cast = castDao.getShowCast(SHOW_TMDB_ID)
        cast shouldHaveSize 0
    }

    @Test
    fun `should list each person once given trakt cast is fetched twice`() = runTest(testDispatcher) {
        addShow(tmdbId = SHOW_TMDB_ID)
        tvShowsDao.setTraktIdForTmdbId(tmdbId = SHOW_TMDB_ID, traktId = SHOW_TRAKT_ID)
        traktSource.setPeople(traktPeople(CAST_TMDB_ID, OTHER_CAST_TMDB_ID))

        store.fresh(SHOW_TMDB_ID)
        val firstCast = castDao.getShowCast(SHOW_TMDB_ID)
        store.fresh(SHOW_TMDB_ID)
        val secondCast = castDao.getShowCast(SHOW_TMDB_ID)

        firstCast.map { it.cast_id.id } shouldContainExactlyInAnyOrder listOf(CAST_TMDB_ID, OTHER_CAST_TMDB_ID)
        secondCast shouldContainExactlyInAnyOrder firstCast
    }

    @Test
    fun `should list each person once given tmdb cast is fetched twice`() = runTest(testDispatcher) {
        addShow(tmdbId = SHOW_TMDB_ID)
        tmdbSource.setCredits(tmdbCredits(CAST_TMDB_ID, OTHER_CAST_TMDB_ID))

        store.fresh(SHOW_TMDB_ID)
        val firstCast = castDao.getShowCast(SHOW_TMDB_ID)
        store.fresh(SHOW_TMDB_ID)
        val secondCast = castDao.getShowCast(SHOW_TMDB_ID)

        firstCast.map { it.cast_id.id } shouldContainExactlyInAnyOrder listOf(CAST_TMDB_ID, OTHER_CAST_TMDB_ID)
        secondCast shouldContainExactlyInAnyOrder firstCast
    }

    @Test
    fun `should remove a person given the next trakt cast leaves them out`() = runTest(testDispatcher) {
        addShow(tmdbId = SHOW_TMDB_ID)
        tvShowsDao.setTraktIdForTmdbId(tmdbId = SHOW_TMDB_ID, traktId = SHOW_TRAKT_ID)
        traktSource.setPeople(traktPeople(CAST_TMDB_ID, OTHER_CAST_TMDB_ID))
        store.fresh(SHOW_TMDB_ID)

        traktSource.setPeople(traktPeople(CAST_TMDB_ID))
        store.fresh(SHOW_TMDB_ID)

        castDao.getShowCast(SHOW_TMDB_ID).map { it.cast_id.id } shouldBe listOf(CAST_TMDB_ID)
    }

    @Test
    fun `should remove a person given the next tmdb cast leaves them out`() = runTest(testDispatcher) {
        addShow(tmdbId = SHOW_TMDB_ID)
        tmdbSource.setCredits(tmdbCredits(CAST_TMDB_ID, OTHER_CAST_TMDB_ID))
        store.fresh(SHOW_TMDB_ID)

        tmdbSource.setCredits(tmdbCredits(CAST_TMDB_ID))
        store.fresh(SHOW_TMDB_ID)

        castDao.getShowCast(SHOW_TMDB_ID).map { it.cast_id.id } shouldBe listOf(CAST_TMDB_ID)
    }

    @Test
    fun `should keep the stored cast given the next tmdb fetch fails`() = runTest(testDispatcher) {
        addShow(tmdbId = SHOW_TMDB_ID)
        tmdbSource.setCredits(tmdbCredits(CAST_TMDB_ID))
        store.fresh(SHOW_TMDB_ID)

        tmdbSource.setCredits(failedCredits)
        store.fresh(SHOW_TMDB_ID)

        castDao.getShowCast(SHOW_TMDB_ID).map { it.cast_id.id } shouldBe listOf(CAST_TMDB_ID)
    }

    @Test
    fun `should remove the last person given the next tmdb cast is empty`() = runTest(testDispatcher) {
        addShow(tmdbId = SHOW_TMDB_ID)
        tmdbSource.setCredits(tmdbCredits(CAST_TMDB_ID))
        store.fresh(SHOW_TMDB_ID)

        tmdbSource.setCredits(tmdbCredits())
        store.fresh(SHOW_TMDB_ID)

        castDao.getShowCast(SHOW_TMDB_ID).shouldBeEmpty()
    }

    @Test
    fun `should remove the last person given the next trakt cast is empty and the tmdb fetch fails`() = runTest(testDispatcher) {
        addShow(tmdbId = SHOW_TMDB_ID)
        tvShowsDao.setTraktIdForTmdbId(tmdbId = SHOW_TMDB_ID, traktId = SHOW_TRAKT_ID)
        traktSource.setPeople(traktPeople(CAST_TMDB_ID))
        store.fresh(SHOW_TMDB_ID)

        traktSource.setPeople(traktPeople())
        tmdbSource.setCredits(failedCredits)
        store.fresh(SHOW_TMDB_ID)

        castDao.getShowCast(SHOW_TMDB_ID).shouldBeEmpty()
    }

    @Test
    fun `should keep the photo of a person given the next tmdb fetch fails`() = runTest(testDispatcher) {
        addShow(tmdbId = SHOW_TMDB_ID)
        tvShowsDao.setTraktIdForTmdbId(tmdbId = SHOW_TMDB_ID, traktId = SHOW_TRAKT_ID)
        traktSource.setPeople(traktPeople(CAST_TMDB_ID))
        formatterUtil.setFormattedPosterPath(FORMATTED_PHOTO)
        tmdbSource.setCredits(tmdbCredits(CAST_TMDB_ID, profilePath = "/photo.jpg"))
        store.fresh(SHOW_TMDB_ID)
        castDao.getShowCast(SHOW_TMDB_ID).single().profile_path shouldBe FORMATTED_PHOTO

        tmdbSource.setCredits(failedCredits)
        store.fresh(SHOW_TMDB_ID)

        castDao.getShowCast(SHOW_TMDB_ID).single().profile_path shouldBe FORMATTED_PHOTO
    }

    @Test
    fun `should keep season cast and the cast of other shows given show cast is fetched again`() = runTest(testDispatcher) {
        addShow(tmdbId = SHOW_TMDB_ID)
        addShow(tmdbId = OTHER_SHOW_TMDB_ID)
        tmdbSource.setCredits(tmdbCredits(CAST_TMDB_ID))
        store.fresh(SHOW_TMDB_ID)
        store.fresh(OTHER_SHOW_TMDB_ID)
        addSeasonCast(showTmdbId = SHOW_TMDB_ID)

        store.fresh(SHOW_TMDB_ID)

        castDao.getShowCast(OTHER_SHOW_TMDB_ID).map { it.cast_id.id } shouldBe listOf(CAST_TMDB_ID)
        castDao.observeSeasonCast(SEASON_ID).first().map { it.cast_id.id } shouldBe listOf(CAST_TMDB_ID)
    }

    @Test
    fun `should save the trakt episode count given the show has a trakt id`() = runTest(testDispatcher) {
        addShow(tmdbId = SHOW_TMDB_ID)
        tvShowsDao.setTraktIdForTmdbId(tmdbId = SHOW_TMDB_ID, traktId = SHOW_TRAKT_ID)
        traktSource.setPeople(
            ApiResponse.Success(
                TraktShowPeopleResponse(
                    cast = listOf(
                        TraktCastMember(
                            characters = listOf("Hero"),
                            episodeCount = 8,
                            person = TraktPerson(name = "Actor One", ids = TraktPersonIds(trakt = 10L, tmdb = CAST_TMDB_ID)),
                        ),
                    ),
                ),
            ),
        )
        tmdbSource.setCredits(
            ApiResponse.Success(
                TmdbAggregateCreditsResponse(cast = listOf(TmdbAggregateCastResponse(id = CAST_TMDB_ID, totalEpisodeCount = 30))),
            ),
        )

        store.fresh(SHOW_TMDB_ID)

        val member = castDao.getShowCast(SHOW_TMDB_ID).single()
        member.trakt_id?.id shouldBe 10L
        member.episode_count shouldBe 8L
    }

    @Test
    fun `should save the tmdb total episode count given the show has no trakt id`() = runTest(testDispatcher) {
        addShow(tmdbId = SHOW_TMDB_ID)
        tmdbSource.setCredits(
            ApiResponse.Success(
                TmdbAggregateCreditsResponse(cast = listOf(TmdbAggregateCastResponse(id = CAST_TMDB_ID, totalEpisodeCount = 30))),
            ),
        )

        store.fresh(SHOW_TMDB_ID)

        val member = castDao.getShowCast(SHOW_TMDB_ID).single()
        member.trakt_id shouldBe null
        member.episode_count shouldBe 30L
    }

    @Test
    fun `should save the order of the trakt list given trakt and tmdb list two people differently`() = runTest(testDispatcher) {
        addShow(tmdbId = SHOW_TMDB_ID)
        tvShowsDao.setTraktIdForTmdbId(tmdbId = SHOW_TMDB_ID, traktId = SHOW_TRAKT_ID)
        traktSource.setPeople(traktPeople(OTHER_CAST_TMDB_ID, CAST_TMDB_ID))
        tmdbSource.setCredits(tmdbCredits(CAST_TMDB_ID, OTHER_CAST_TMDB_ID))

        store.fresh(SHOW_TMDB_ID)

        displayOrders() shouldBe listOf(CAST_TMDB_ID to 1L, OTHER_CAST_TMDB_ID to 0L)
    }

    @Test
    fun `should save the order of the tmdb list given the show has no trakt id`() = runTest(testDispatcher) {
        addShow(tmdbId = SHOW_TMDB_ID)
        tmdbSource.setCredits(tmdbCredits(OTHER_CAST_TMDB_ID, CAST_TMDB_ID))

        store.fresh(SHOW_TMDB_ID)

        displayOrders() shouldBe listOf(CAST_TMDB_ID to 1L, OTHER_CAST_TMDB_ID to 0L)
    }

    @Test
    fun `should list show and season cast in display order given rows are written out of order`() = runTest(testDispatcher) {
        addShow(tmdbId = SHOW_TMDB_ID)
        addSeason(showTmdbId = SHOW_TMDB_ID)
        listOf(1L to 2L, 2L to 0L, 3L to 1L).forEach { (personId, order) ->
            insertCast(showTmdbId = SHOW_TMDB_ID, personId = personId, displayOrder = order)
            insertCast(showTmdbId = SHOW_TMDB_ID, personId = personId, displayOrder = order, seasonId = SEASON_ID)
        }

        castDao.getShowCast(SHOW_TMDB_ID).map { it.cast_id.id } shouldBe listOf(2L, 3L, 1L)
        castDao.observeSeasonCast(SEASON_ID).first().map { it.cast_id.id } shouldBe listOf(2L, 3L, 1L)
    }

    @Test
    fun `should save crew of directing writing and production only given the reply has an art member`() = runTest(testDispatcher) {
        addShow(tmdbId = SHOW_TMDB_ID)
        tmdbSource.setCredits(
            tmdbCrew(
                crewMember(id = 1L, department = "Art"),
                crewMember(id = 2L, department = "Writing"),
                crewMember(id = 3L, department = "Production"),
                crewMember(id = 4L, department = "Directing"),
                crewMember(id = 4L, department = "Production"),
            ),
        )

        store.fresh(SHOW_TMDB_ID)

        storedCrew().map { it.department to it.person_id.id } shouldContainExactlyInAnyOrder listOf(
            "Directing" to 4L,
            "Production" to 3L,
            "Production" to 4L,
            "Writing" to 2L,
        )
    }

    @Test
    fun `should save the job with the most episodes given a person has two jobs`() = runTest(testDispatcher) {
        addShow(tmdbId = SHOW_TMDB_ID)
        tmdbSource.setCredits(
            tmdbCrew(
                crewMember(
                    id = 1L,
                    department = "Production",
                    totalEpisodeCount = 30,
                    jobs = listOf(
                        TmdbJobResponse(job = "Co-Executive Producer", episodeCount = 10),
                        TmdbJobResponse(job = "Executive Producer", episodeCount = 20),
                    ),
                ),
            ),
        )

        store.fresh(SHOW_TMDB_ID)

        val member = storedCrew().single()
        member.job shouldBe "Executive Producer"
        member.episode_count shouldBe 30L
    }

    @Test
    fun `should list the crew of a department by episode count given the reply lists them out of order`() = runTest(testDispatcher) {
        addShow(tmdbId = SHOW_TMDB_ID)
        tmdbSource.setCredits(
            tmdbCrew(
                crewMember(id = 1L, department = "Writing", totalEpisodeCount = 2),
                crewMember(id = 2L, department = "Writing", totalEpisodeCount = 30),
                crewMember(id = 3L, department = "Writing", totalEpisodeCount = 8),
            ),
        )

        store.fresh(SHOW_TMDB_ID)

        storedCrew().map { it.person_id.id } shouldBe listOf(2L, 3L, 1L)
    }

    @Test
    fun `should remove a crew member given the next tmdb reply leaves them out`() = runTest(testDispatcher) {
        addShow(tmdbId = SHOW_TMDB_ID)
        tmdbSource.setCredits(tmdbCrew(crewMember(id = 1L, department = "Writing"), crewMember(id = 2L, department = "Writing")))
        store.fresh(SHOW_TMDB_ID)

        tmdbSource.setCredits(tmdbCrew(crewMember(id = 1L, department = "Writing")))
        store.fresh(SHOW_TMDB_ID)

        storedCrew().map { it.person_id.id } shouldBe listOf(1L)
    }

    @Test
    fun `should keep the stored crew given the next tmdb fetch fails`() = runTest(testDispatcher) {
        addShow(tmdbId = SHOW_TMDB_ID)
        tvShowsDao.setTraktIdForTmdbId(tmdbId = SHOW_TMDB_ID, traktId = SHOW_TRAKT_ID)
        traktSource.setPeople(traktPeople(CAST_TMDB_ID))
        tmdbSource.setCredits(tmdbCrew(crewMember(id = 1L, department = "Writing")))
        store.fresh(SHOW_TMDB_ID)

        tmdbSource.setCredits(failedCredits)
        store.fresh(SHOW_TMDB_ID)

        storedCrew().map { it.person_id.id } shouldBe listOf(1L)
    }

    @Test
    fun `should read the name and formatted photo of a crew member given the reply has a profile path`() = runTest(testDispatcher) {
        addShow(tmdbId = SHOW_TMDB_ID)
        formatterUtil.setFormattedPosterPath(FORMATTED_PHOTO)
        tmdbSource.setCredits(tmdbCrew(crewMember(id = 1L, department = "Writing", profilePath = "/crew.jpg")))
        store.fresh(SHOW_TMDB_ID)

        val member = DefaultCastRepository(
            dao = castDao,
            crewDao = crewDao,
            episodeCreditDao = DefaultEpisodeCreditDao(database = database, dispatcher = dispatchers),
            showCastStore = store,
        )
            .observeShowCrew(SHOW_TMDB_ID)
            .first()
            .single()

        member.name shouldBe "Crew 1"
        member.profile_path shouldBe FORMATTED_PHOTO
    }

    @Test
    fun `should delete the cast of one season only given another season and the show have cast`() = runTest(testDispatcher) {
        addShow(tmdbId = SHOW_TMDB_ID)
        addSeason(showTmdbId = SHOW_TMDB_ID)
        addSeason(showTmdbId = SHOW_TMDB_ID, seasonId = OTHER_SEASON_ID)
        insertCast(showTmdbId = SHOW_TMDB_ID, personId = CAST_TMDB_ID, displayOrder = 0)
        insertCast(showTmdbId = SHOW_TMDB_ID, personId = CAST_TMDB_ID, displayOrder = 0, seasonId = SEASON_ID)
        insertCast(showTmdbId = SHOW_TMDB_ID, personId = OTHER_CAST_TMDB_ID, displayOrder = 0, seasonId = OTHER_SEASON_ID)

        castDao.deleteSeasonCast(Id(SEASON_ID))

        castDao.observeSeasonCast(SEASON_ID).first().shouldBeEmpty()
        castDao.observeSeasonCast(OTHER_SEASON_ID).first().map { it.cast_id.id } shouldBe listOf(OTHER_CAST_TMDB_ID)
        castDao.getShowCast(SHOW_TMDB_ID).map { it.cast_id.id } shouldBe listOf(CAST_TMDB_ID)
    }

    private fun traktPeople(vararg tmdbIds: Long) = ApiResponse.Success(
        TraktShowPeopleResponse(
            cast = tmdbIds.map { tmdbId ->
                TraktCastMember(
                    characters = listOf("Character $tmdbId"),
                    person = TraktPerson(name = "Actor $tmdbId", ids = TraktPersonIds(trakt = tmdbId + 1, tmdb = tmdbId)),
                )
            },
        ),
    )

    private fun tmdbCredits(vararg tmdbIds: Long, profilePath: String? = null) = ApiResponse.Success(
        TmdbAggregateCreditsResponse(
            cast = tmdbIds.map { tmdbId ->
                TmdbAggregateCastResponse(
                    id = tmdbId,
                    name = "Actor $tmdbId",
                    roles = listOf(TmdbRoleResponse(character = "Character $tmdbId")),
                    popularity = 5.0,
                    profilePath = profilePath,
                )
            },
        ),
    )

    private fun tmdbCrew(vararg members: TmdbAggregateCrewResponse) = ApiResponse.Success(
        TmdbAggregateCreditsResponse(crew = members.toList()),
    )

    private fun crewMember(
        id: Long,
        department: String,
        totalEpisodeCount: Int = 1,
        jobs: List<TmdbJobResponse> = listOf(TmdbJobResponse(job = "Job $id", episodeCount = totalEpisodeCount)),
        profilePath: String? = null,
    ) = TmdbAggregateCrewResponse(
        id = id,
        name = "Crew $id",
        department = department,
        totalEpisodeCount = totalEpisodeCount,
        jobs = jobs,
        profilePath = profilePath,
    )

    private fun displayOrders(): List<Pair<Long, Long>> = sqlDriver.executeQuery(
        identifier = null,
        sql = "SELECT id, display_order FROM casts ORDER BY id",
        parameters = 0,
        binders = null,
        mapper = { cursor ->
            val rows = mutableListOf<Pair<Long, Long>>()
            while (cursor.next().value) {
                rows.add(cursor.getLong(0)!! to cursor.getLong(1)!!)
            }
            QueryResult.Value(rows.toList())
        },
    ).value

    private suspend fun storedCrew() = crewDao.observeShowCrew(SHOW_TMDB_ID).first()

    private fun addShow(tmdbId: Long) {
        database.tvShowQueries.upsert(
            tmdb_id = Id<TmdbId>(tmdbId),
            name = "Test Show",
            overview = "",
            language = null,
            year = null,
            ratings = 0.0,
            vote_count = 0L,
            genres = null,
            status = null,
            episode_numbers = null,
            season_numbers = null,
            poster_path = null,
            backdrop_path = null,
        )
    }

    private fun addSeasonCast(showTmdbId: Long) {
        addSeason(showTmdbId)
        insertCast(showTmdbId = showTmdbId, personId = CAST_TMDB_ID, displayOrder = 0, seasonId = SEASON_ID)
    }

    private fun addSeason(showTmdbId: Long, seasonId: Long = SEASON_ID) {
        val showId = showIdResolver.showIdForTmdbId(showTmdbId).shouldNotBeNull()
        database.seasonsQueries.upsert(
            id = Id(seasonId),
            show_id = showId,
            season_number = 1,
            episode_count = 1,
            title = "Season 1",
            overview = null,
            image_url = null,
        )
    }

    private fun insertCast(showTmdbId: Long, personId: Long, displayOrder: Long, seasonId: Long? = null) {
        castDao.upsert(
            Casts(
                id = Id(personId),
                trakt_id = null,
                show_id = showIdResolver.showIdForTmdbId(showTmdbId).shouldNotBeNull(),
                season_id = seasonId?.let { Id(it) },
                name = "Actor $personId",
                character_name = "Character",
                profile_path = null,
                popularity = null,
                episode_count = null,
                display_order = displayOrder,
            ),
        )
    }

    private fun buildStore(): ShowCastStore = ShowCastStore(
        traktRemoteDataSource = traktSource,
        tmdbNetworkDataSource = tmdbSource,
        tvShowsDao = tvShowsDao,
        castDao = castDao,
        crewDao = crewDao,
        showIdResolver = showIdResolver,
        formatterUtil = formatterUtil,
        requestManagerRepository = requestManager,
        databaseTransactionRunner = ImmediateTransactionRunner,
        dispatchers = dispatchers,
    )

    private companion object {
        private const val SHOW_TMDB_ID = 4000L
        private const val FORMATTED_PHOTO = "https://image.example/photo.jpg"
        private const val OTHER_SHOW_TMDB_ID = 4001L
        private const val SHOW_TRAKT_ID = 700L
        private const val SEASON_ID = 50L
        private const val OTHER_SEASON_ID = 51L
        private const val CAST_TMDB_ID = 99L
        private const val OTHER_CAST_TMDB_ID = 100L
    }
}

private object ImmediateTransactionRunner : DatabaseTransactionRunner {
    override fun <T> invoke(block: () -> T): T = block()
}

private class FakeTraktSource : TraktShowsRemoteDataSource {
    private var peopleResponse: ApiResponse<TraktShowPeopleResponse>? = null

    fun setPeople(response: ApiResponse<TraktShowPeopleResponse>) {
        peopleResponse = response
    }

    override suspend fun getShowPeople(showId: Long): ApiResponse<TraktShowPeopleResponse> =
        peopleResponse ?: error("FakeTraktSource: getShowPeople not configured")
    override suspend fun getTrendingShows(page: Int, limit: Int, genres: String?): ApiResponse<List<TraktShowsResponse>> = error("not configured")
    override suspend fun getGenres(): ApiResponse<List<TraktGenreResponse>> = error("not configured")
    override suspend fun getPopularShows(page: Int, limit: Int, genres: String?): ApiResponse<List<TraktShowResponse>> = error("not configured")
    override suspend fun getFavoritedShows(page: Int, limit: Int, period: TimePeriod, genres: String?): ApiResponse<List<TraktShowsResponse>> = error("not configured")
    override suspend fun getMostWatchedShows(page: Int, limit: Int, period: TimePeriod, genres: String?): ApiResponse<List<TraktShowsResponse>> = error("not configured")
    override suspend fun getRelatedShows(showId: Long, page: Int, limit: Int): ApiResponse<List<TraktShowResponse>> = error("not configured")
    override suspend fun getShowDetails(showId: Long): ApiResponse<TraktShowResponse> = error("not configured")
    override suspend fun getShowByTmdbId(tmdbId: Long): ApiResponse<List<TraktSearchResult>> = error("not configured")
    override suspend fun searchShows(query: String, page: Int, limit: Int): ApiResponse<List<TraktSearchResult>> = error("not configured")
    override suspend fun getShowVideos(showId: Long): ApiResponse<List<TraktVideosResponse>> = error("not configured")
    override suspend fun getWatchedProgress(showId: Long): ApiResponse<TraktWatchedProgressResponse> = error("not configured")
}

private class FakeTmdbSource : TmdbShowsNetworkDataSource {
    private var creditsResponse: ApiResponse<TmdbAggregateCreditsResponse> =
        ApiResponse.Error.HttpError(code = 500, errorBody = null, errorMessage = "not configured")

    fun setCredits(response: ApiResponse<TmdbAggregateCreditsResponse>) {
        creditsResponse = response
    }

    override suspend fun getShowAggregateCredits(tmdbId: Long): ApiResponse<TmdbAggregateCreditsResponse> = creditsResponse
    override suspend fun getAiringToday(page: Long): ApiResponse<TmdbShowResult> = error("not configured")
    override suspend fun discoverShows(
        page: Long,
        sortBy: String,
        genres: String?,
        watchProviders: String?,
        screenedTheatrically: Boolean,
        voteAverageGte: Double?,
        voteCountGte: Int?,
        firstAirDateGte: String?,
        firstAirDateLte: String?,
    ): ApiResponse<TmdbShowResult> = error("not configured")
    override suspend fun getPopularShows(page: Long): ApiResponse<TmdbShowResult> = error("not configured")
    override suspend fun getTopRatedShows(page: Long): ApiResponse<TmdbShowResult> = error("not configured")
    override suspend fun getTrendingShows(timeWindow: String): ApiResponse<TmdbShowResult> = error("not configured")
    override suspend fun getUpComingShows(year: Int, page: Long, sortBy: String): ApiResponse<TmdbShowResult> = error("not configured")
    override suspend fun getUpComingShows(page: Long, firstAirDate: String, lastAirDate: String, sortBy: String): ApiResponse<TmdbShowResult> = error("not configured")
    override suspend fun searchShows(query: String): ApiResponse<TmdbShowResult> = error("not configured")
    override suspend fun getShowGenres(): ApiResponse<TmdbGenreResult> = error("not configured")
    override suspend fun findShowByExternalId(externalId: String, source: String): ApiResponse<Long?> = error("not configured")
}
