package com.thomaskioko.tvmaniac.data.people.implementation

import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.database.test.BaseDatabaseTest
import com.thomaskioko.tvmaniac.db.DatabaseTransactionRunner
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.Person
import com.thomaskioko.tvmaniac.db.PersonShowCredits
import com.thomaskioko.tvmaniac.requestmanager.testing.FakeRequestManagerRepository
import com.thomaskioko.tvmaniac.resourcemanager.api.RequestTypeConfig.PERSON_DETAILS
import com.thomaskioko.tvmaniac.shows.testing.FakeTvShowsDao
import com.thomaskioko.tvmaniac.tmdb.api.model.TmdbPersonCreditResponse
import com.thomaskioko.tvmaniac.tmdb.api.model.TmdbPersonResponse
import com.thomaskioko.tvmaniac.tmdb.api.model.TmdbPersonTvCreditsResponse
import com.thomaskioko.tvmaniac.tmdb.testing.FakeTmdbPersonNetworkDataSource
import com.thomaskioko.tvmaniac.util.testing.FakeDateTimeProvider
import com.thomaskioko.tvmaniac.util.testing.FakeFormatterUtil
import io.kotest.assertions.throwables.shouldThrowAny
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class PersonStoreTest : BaseDatabaseTest() {

    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = AppCoroutineDispatchers(
        main = testDispatcher,
        io = testDispatcher,
        computation = testDispatcher,
        databaseWrite = testDispatcher,
        databaseRead = testDispatcher,
    )
    private val tmdbSource = FakeTmdbPersonNetworkDataSource()
    private val requestManager = FakeRequestManagerRepository(isRecordingRequests = true)
    private val formatterUtil = FakeFormatterUtil()
    private val dateTimeProvider = FakeDateTimeProvider()
    private val tvShowsDao = FakeTvShowsDao()
    private lateinit var repository: DefaultPersonRepository

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        formatterUtil.setFormattedPosterPath(IMAGE_URL)
        val personDao = DefaultPersonDao(database = database, dispatcher = dispatchers)
        repository = DefaultPersonRepository(
            personDao = personDao,
            personStore = PersonStore(
                tmdbNetworkDataSource = tmdbSource,
                personDao = personDao,
                tvShowsDao = tvShowsDao,
                formatterUtil = formatterUtil,
                dateTimeProvider = dateTimeProvider,
                requestManagerRepository = requestManager,
                databaseTransactionRunner = ImmediateTransactionRunner,
                dispatchers = dispatchers,
            ),
        )
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        closeDb()
    }

    @Test
    fun `should save the person given the request succeeds`() = runTest(testDispatcher) {
        setPerson(
            TmdbPersonResponse(
                id = PERSON_ID,
                name = "Jared Harris",
                biography = "Born in London.",
                birthday = "1961-08-24",
                deathday = "2099-01-01",
                placeOfBirth = "London, England, UK",
                profilePath = "/jared.jpg",
                knownForDepartment = "Acting",
            ),
        )

        repository.fetchPerson(PERSON_ID)

        savedPerson() shouldBe Person(
            id = Id(PERSON_ID),
            name = "Jared Harris",
            biography = "Born in London.",
            birthday = "1961-08-24",
            deathday = "2099-01-01",
            place_of_birth = "London, England, UK",
            profile_path = IMAGE_URL,
            known_for_department = "Acting",
        )
    }

    @Test
    fun `should save the title poster year role and episode count given a cast credit`() = runTest(testDispatcher) {
        dateTimeProvider.setExtractYearResult("2021")
        setCredits(cast = listOf(credit(showId = 93740, character = "Hari Seldon", episodeCount = 30)))

        repository.fetchPerson(PERSON_ID)

        savedCredits() shouldBe listOf(
            PersonShowCredits(
                show_tmdb_id = 93740,
                title = "Show 93740",
                poster_path = IMAGE_URL,
                role = "Hari Seldon",
                episode_count = 30,
                first_air_year = 2021,
            ),
        )
    }

    @Test
    fun `should save no first air year given the air date has no year`() = runTest(testDispatcher) {
        dateTimeProvider.setExtractYearResult("--")
        setCredits(cast = listOf(credit(showId = 1, character = "Self")))

        repository.fetchPerson(PERSON_ID)

        savedCredits().single().first_air_year shouldBe null
    }

    @Test
    fun `should replace the stored credits given the person is fetched again`() = runTest(testDispatcher) {
        setCredits(cast = listOf(credit(showId = 1, character = "First"), credit(showId = 2, character = "Second")))
        repository.fetchPerson(PERSON_ID)

        setCredits(cast = listOf(credit(showId = 3, character = "Third")))
        repository.fetchPerson(PERSON_ID, forceRefresh = true)

        savedCredits().map { it.show_tmdb_id } shouldBe listOf(3L)
    }

    @Test
    fun `should leave out a credit given it has no poster`() = runTest(testDispatcher) {
        setCredits(
            cast = listOf(
                credit(showId = 1, character = "Kept"),
                credit(showId = 2, character = "No poster", posterPath = null),
                credit(showId = 3, character = "Empty poster", posterPath = ""),
            ),
        )

        repository.fetchPerson(PERSON_ID)

        savedCredits().map { it.show_tmdb_id } shouldBe listOf(1L)
    }

    @Test
    fun `should leave out a credit given it has no show id`() = runTest(testDispatcher) {
        setCredits(cast = listOf(credit(showId = 1, character = "Kept"), credit(showId = 2, character = "No id").copy(id = null)))

        repository.fetchPerson(PERSON_ID)

        savedCredits().map { it.show_tmdb_id } shouldBe listOf(1L)
    }

    @Test
    fun `should keep the cast credit given a show has a cast credit and a crew credit`() = runTest(testDispatcher) {
        setCredits(
            cast = listOf(credit(showId = 1104, character = "Lane Pryce", episodeCount = 1)),
            crew = listOf(credit(showId = 1104, job = "Director", episodeCount = 9)),
        )

        repository.fetchPerson(PERSON_ID)

        savedCredits().map { it.role to it.episode_count } shouldBe listOf("Lane Pryce" to 1L)
    }

    @Test
    fun `should save the character or the job as the role given a cast credit or a crew credit`() = runTest(testDispatcher) {
        setCredits(
            cast = listOf(credit(showId = 1, character = "Lane Pryce", episodeCount = 2)),
            crew = listOf(credit(showId = 2, job = "Director", episodeCount = 1)),
        )

        repository.fetchPerson(PERSON_ID)

        savedCredits().map { it.show_tmdb_id to it.role } shouldBe listOf(1L to "Lane Pryce", 2L to "Director")
    }

    @Test
    fun `should keep the credit with the most episodes given a show is listed twice in the cast or the crew`() =
        runTest(testDispatcher) {
            setCredits(
                cast = listOf(
                    credit(showId = 1, character = "Guest", episodeCount = null),
                    credit(showId = 1, character = "Lead", episodeCount = 8),
                    credit(showId = 1, character = "Cameo", episodeCount = 1),
                ),
                crew = listOf(
                    credit(showId = 2, job = "Writer", episodeCount = 2),
                    credit(showId = 2, job = "Producer", episodeCount = 6),
                ),
            )

            repository.fetchPerson(PERSON_ID)

            savedCredits().map { it.role to it.episode_count } shouldBe listOf("Lead" to 8L, "Producer" to 6L)
        }

    @Test
    fun `should keep the first listed credit given two credits of a show have the same episode count`() = runTest(testDispatcher) {
        setCredits(
            crew = listOf(
                credit(showId = 1, job = "Writer", episodeCount = 3),
                credit(showId = 1, job = "Director", episodeCount = 3),
            ),
        )

        repository.fetchPerson(PERSON_ID)

        savedCredits().map { it.role } shouldBe listOf("Writer")
    }

    @Test
    fun `should order the credits by episode count given the person has several shows`() = runTest(testDispatcher) {
        setCredits(
            cast = listOf(
                credit(showId = 1, character = "Few", episodeCount = 2),
                credit(showId = 2, character = "Unknown", episodeCount = null),
                credit(showId = 3, character = "Many", episodeCount = 35),
            ),
            crew = listOf(credit(showId = 4, job = "Director", episodeCount = 9)),
        )

        repository.fetchPerson(PERSON_ID)

        savedCredits().map { it.show_tmdb_id } shouldBe listOf(3L, 4L, 1L, 2L)
    }

    @Test
    fun `should save no credits given the reply has no tv credits`() = runTest(testDispatcher) {
        setPerson(TmdbPersonResponse(id = PERSON_ID, name = "Person"))

        repository.fetchPerson(PERSON_ID)

        savedCredits().shouldBeEmpty()
    }

    @Test
    fun `should send no request given a fresh entry of the person details`() = runTest(testDispatcher) {
        setPerson(TmdbPersonResponse(name = "First name"))
        repository.fetchPerson(PERSON_ID)

        requestManager.setRequestAge(PERSON_ID, PERSON_DETAILS.name, age = 6.days - 1.seconds)
        setPerson(TmdbPersonResponse(name = "Second name"))
        repository.fetchPerson(PERSON_ID)

        savedPerson()?.name shouldBe "First name"
    }

    @Test
    fun `should send a request given an expired entry of the person details`() = runTest(testDispatcher) {
        setPerson(TmdbPersonResponse(name = "First name"))
        repository.fetchPerson(PERSON_ID)

        requestManager.setRequestAge(PERSON_ID, PERSON_DETAILS.name, age = 6.days + 1.seconds)
        setPerson(TmdbPersonResponse(name = "Second name"))
        repository.fetchPerson(PERSON_ID)

        savedPerson()?.name shouldBe "Second name"
    }

    @Test
    fun `should send a request given a forced refresh of a fresh entry`() = runTest(testDispatcher) {
        setPerson(TmdbPersonResponse(name = "First name"))
        repository.fetchPerson(PERSON_ID)

        setPerson(TmdbPersonResponse(name = "Second name"))
        repository.fetchPerson(PERSON_ID, forceRefresh = true)

        savedPerson()?.name shouldBe "Second name"
    }

    @Test
    fun `should fail and record no request given the request fails`() = runTest(testDispatcher) {
        tmdbSource.setPerson(ApiResponse.Error.HttpError(code = 500, errorBody = null, errorMessage = "error"))

        shouldThrowAny { repository.fetchPerson(PERSON_ID) }

        savedPerson() shouldBe null
        requestManager.isRequestExpired(PERSON_ID, PERSON_DETAILS.name, PERSON_DETAILS.duration) shouldBe true
    }

    @Test
    fun `should clear the credits of one person only given their new reply has no tv credits`() = runTest(testDispatcher) {
        setCredits(cast = listOf(credit(showId = 1, character = "First")))
        repository.fetchPerson(PERSON_ID)
        setCredits(cast = listOf(credit(showId = 2, character = "Second")))
        repository.fetchPerson(OTHER_PERSON_ID)

        setPerson(TmdbPersonResponse(name = "Person"))
        repository.fetchPerson(PERSON_ID, forceRefresh = true)

        savedCredits().shouldBeEmpty()
        repository.observePersonShowCredits(OTHER_PERSON_ID).first().map { it.show_tmdb_id } shouldBe listOf(2L)
    }

    @Test
    fun `should save each show given the person has credits`() = runTest(testDispatcher) {
        dateTimeProvider.setExtractYearResult("2021")
        setCredits(
            cast = listOf(credit(showId = 1, character = "Hari Seldon"), credit(showId = 2, character = "Self", posterPath = null)),
            crew = listOf(credit(showId = 3, job = "Director")),
        )

        repository.fetchPerson(PERSON_ID)

        val shows = tvShowsDao.entries()
        shows.map { it.tmdb_id.id } shouldBe listOf(3L, 1L)
        shows.last().name shouldBe "Show 1"
        shows.last().overview shouldBe "Overview 1"
        shows.last().year shouldBe "2021"
        shows.last().poster_path shouldBe IMAGE_URL
        shows.last().ratings shouldBe 7.5
        shows.last().vote_count shouldBe 12L
    }

    private fun setPerson(response: TmdbPersonResponse) {
        tmdbSource.setPerson(ApiResponse.Success(response))
    }

    private fun setCredits(
        cast: List<TmdbPersonCreditResponse> = emptyList(),
        crew: List<TmdbPersonCreditResponse> = emptyList(),
    ) {
        setPerson(TmdbPersonResponse(id = PERSON_ID, name = "Person", tvCredits = TmdbPersonTvCreditsResponse(cast, crew)))
    }

    private fun credit(
        showId: Long,
        character: String? = null,
        job: String? = null,
        episodeCount: Int? = 1,
        posterPath: String? = "/$showId.jpg",
    ) = TmdbPersonCreditResponse(
        id = showId,
        name = "Show $showId",
        overview = "Overview $showId",
        voteAverage = 7.5,
        voteCount = 12,
        posterPath = posterPath,
        firstAirDate = "2021-09-23",
        character = character,
        job = job,
        episodeCount = episodeCount,
    )

    private suspend fun savedPerson(): Person? = repository.observePerson(PERSON_ID).first()

    private suspend fun savedCredits(): List<PersonShowCredits> = repository.observePersonShowCredits(PERSON_ID).first()

    private companion object {
        const val PERSON_ID = 15440L
        const val OTHER_PERSON_ID = 1L
        const val IMAGE_URL = "https://image.tmdb.org/t/p/original/image.jpg"
    }
}

private object ImmediateTransactionRunner : DatabaseTransactionRunner {
    override fun <T> invoke(block: () -> T): T = block()
}
