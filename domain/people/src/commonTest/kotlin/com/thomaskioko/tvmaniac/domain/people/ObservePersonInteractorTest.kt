package com.thomaskioko.tvmaniac.domain.people

import app.cash.turbine.test
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.data.cast.testing.FakeCastRepository
import com.thomaskioko.tvmaniac.data.people.testing.FakePersonRepository
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.Person
import com.thomaskioko.tvmaniac.db.PersonShowCredits
import com.thomaskioko.tvmaniac.db.ShowCast
import com.thomaskioko.tvmaniac.domain.people.model.PersonDetails
import com.thomaskioko.tvmaniac.domain.people.model.PersonShow
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

class ObservePersonInteractorTest {

    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = AppCoroutineDispatchers(
        io = testDispatcher,
        computation = testDispatcher,
        databaseWrite = testDispatcher,
        databaseRead = testDispatcher,
        main = testDispatcher,
    )
    private val personRepository = FakePersonRepository()
    private val castRepository = FakeCastRepository()
    private lateinit var interactor: ObservePersonInteractor

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        interactor = ObservePersonInteractor(
            personRepository = personRepository,
            castRepository = castRepository,
            dispatchers = dispatchers,
        )
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `should emit the person with their shows given stored data`() = runTest(testDispatcher) {
        personRepository.setPerson(person(biography = "Born in London.", birthday = "1961-08-24", placeOfBirth = "London"))
        personRepository.setShowCredits(
            PERSON_ID,
            listOf(
                PersonShowCredits(
                    show_tmdb_id = 93740L,
                    title = "Foundation",
                    poster_path = "/foundation.jpg",
                    role = "Hari Seldon",
                    episode_count = 30L,
                    first_air_year = 2021L,
                ),
            ),
        )
        interactor(PARAM)

        interactor.flow.test {
            awaitItem() shouldBe PersonDetails(
                id = PERSON_ID,
                name = "Jared Harris",
                biography = "Born in London.",
                birthday = "1961-08-24",
                placeOfBirth = "London",
                profileUrl = "/jared.jpg",
                roleInShow = "Hari Seldon",
                episodesInShow = 30L,
                shows = listOf(
                    PersonShow(
                        showTmdbId = 93740L,
                        title = "Foundation",
                        posterUrl = "/foundation.jpg",
                        role = "Hari Seldon",
                        episodeCount = 30L,
                        firstAirYear = 2021L,
                    ),
                ),
            )
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should emit no value for a text given TMDB sent it empty`() = runTest(testDispatcher) {
        personRepository.setPerson(person(biography = "", birthday = "", placeOfBirth = ""))
        personRepository.setShowCredits(
            PERSON_ID,
            listOf(
                PersonShowCredits(
                    show_tmdb_id = 2933L,
                    title = "The Riches",
                    poster_path = "/riches.jpg",
                    role = "",
                    episode_count = null,
                    first_air_year = null,
                ),
            ),
        )
        interactor(PARAM)

        interactor.flow.test {
            val details = awaitItem().shouldNotBeNull()
            details.biography shouldBe null
            details.birthday shouldBe null
            details.placeOfBirth shouldBe null
            details.shows.single().role shouldBe null
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should emit null given only another person is stored`() = runTest(testDispatcher) {
        personRepository.setPerson(person(biography = null, birthday = null, placeOfBirth = null).copy(id = Id(1L)))
        interactor(PARAM)

        interactor.flow.test {
            awaitItem() shouldBe null
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should emit the shows in the stored order given the credits change`() = runTest(testDispatcher) {
        personRepository.setPerson(person(biography = null, birthday = null, placeOfBirth = null))
        interactor(PARAM)

        interactor.flow.test {
            awaitItem()?.shows shouldBe emptyList()

            personRepository.setShowCredits(PERSON_ID, listOf(showCredit(showId = 2L), showCredit(showId = 1L)))

            awaitItem()?.shows?.map { it.showTmdbId } shouldBe listOf(2L, 1L)
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should take the role and the episode count from the cast of the show given the person is in it`() = runTest(testDispatcher) {
        personRepository.setPerson(person(biography = null, birthday = null, placeOfBirth = null))
        personRepository.setShowCredits(PERSON_ID, listOf(showCredit(showId = SHOW_ID, role = "Hari", episodeCount = 26L)))
        castRepository.setShowCast(
            listOf(
                castRow(personId = 1L, role = "Salvor Hardin", episodeCount = 20L),
                castRow(personId = PERSON_ID, role = "Hari Seldon", episodeCount = 30L),
            ),
        )
        interactor(PARAM)

        interactor.flow.test {
            val details = awaitItem().shouldNotBeNull()
            details.roleInShow shouldBe "Hari Seldon"
            details.episodesInShow shouldBe 30L
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should keep the TMDB credit given the person is not in the cast of the show`() = runTest(testDispatcher) {
        personRepository.setPerson(person(biography = null, birthday = null, placeOfBirth = null))
        personRepository.setShowCredits(PERSON_ID, listOf(showCredit(showId = SHOW_ID, role = "Director", episodeCount = 4L)))
        castRepository.setShowCast(listOf(castRow(personId = 1L, role = "Salvor Hardin", episodeCount = 20L)))
        interactor(PARAM)

        interactor.flow.test {
            val details = awaitItem().shouldNotBeNull()
            details.roleInShow shouldBe "Director"
            details.episodesInShow shouldBe 4L
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should take the role and the count from the cast given the show is missing from the person credits`() = runTest(testDispatcher) {
        personRepository.setPerson(person(biography = null, birthday = null, placeOfBirth = null))
        castRepository.setShowCast(listOf(castRow(personId = PERSON_ID, role = "Hari Seldon", episodeCount = 30L)))
        interactor(PARAM)

        interactor.flow.test {
            val details = awaitItem().shouldNotBeNull()
            details.roleInShow shouldBe "Hari Seldon"
            details.episodesInShow shouldBe 30L
            details.shows shouldBe emptyList()
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should emit no role given the cast of the show names no character`() = runTest(testDispatcher) {
        personRepository.setPerson(person(biography = null, birthday = null, placeOfBirth = null))
        personRepository.setShowCredits(PERSON_ID, listOf(showCredit(showId = SHOW_ID, role = "Hari", episodeCount = 26L)))
        castRepository.setShowCast(listOf(castRow(personId = PERSON_ID, role = "", episodeCount = null)))
        interactor(PARAM)

        interactor.flow.test {
            val details = awaitItem().shouldNotBeNull()
            details.roleInShow shouldBe null
            details.episodesInShow shouldBe null
            cancelAndConsumeRemainingEvents()
        }
    }

    private fun castRow(personId: Long, role: String, episodeCount: Long?) = ShowCast(
        cast_id = Id(personId),
        trakt_id = null,
        show_id = Id(SHOW_ID),
        name = "Jared Harris",
        profile_path = null,
        character_name = role,
        episode_count = episodeCount,
    )

    private fun showCredit(showId: Long, role: String? = null, episodeCount: Long? = null) = PersonShowCredits(
        show_tmdb_id = showId,
        title = "Show $showId",
        poster_path = null,
        role = role,
        episode_count = episodeCount,
        first_air_year = null,
    )

    private fun person(biography: String?, birthday: String?, placeOfBirth: String?) = Person(
        id = Id(PERSON_ID),
        name = "Jared Harris",
        biography = biography,
        birthday = birthday,
        deathday = null,
        place_of_birth = placeOfBirth,
        profile_path = "/jared.jpg",
        known_for_department = "Acting",
    )

    private companion object {
        const val PERSON_ID = 15440L
        const val SHOW_ID = 93740L
        val PARAM = ObservePersonInteractor.Param(personId = PERSON_ID, showId = SHOW_ID)
    }
}
