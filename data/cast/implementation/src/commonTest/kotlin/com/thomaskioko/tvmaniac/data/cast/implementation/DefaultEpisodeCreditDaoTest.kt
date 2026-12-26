package com.thomaskioko.tvmaniac.data.cast.implementation

import app.cash.turbine.test
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.data.cast.api.model.EpisodeCredit
import com.thomaskioko.tvmaniac.database.test.BaseDatabaseTest
import com.thomaskioko.tvmaniac.db.EpisodeCreditKind
import com.thomaskioko.tvmaniac.db.Episode_credit
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.TmdbId
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

internal class DefaultEpisodeCreditDaoTest : BaseDatabaseTest() {

    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = AppCoroutineDispatchers(
        main = testDispatcher,
        io = testDispatcher,
        computation = testDispatcher,
        databaseWrite = testDispatcher,
        databaseRead = testDispatcher,
    )
    private val dao by lazy { DefaultEpisodeCreditDao(database = database, dispatcher = dispatchers) }

    @BeforeTest
    fun setUp() {
        insertEpisodes()
    }

    @AfterTest
    fun tearDown() {
        closeDb()
    }

    @Test
    fun `should list the crew before the guest stars in their order given an episode with credits`() = runTest(testDispatcher) {
        dao.insert(credit(personId = 1, kind = EpisodeCreditKind.GuestStar, displayOrder = 1))
        dao.insert(credit(personId = 2, kind = EpisodeCreditKind.GuestStar, displayOrder = 0))
        dao.insert(credit(personId = 3, kind = EpisodeCreditKind.Crew, displayOrder = 0))
        dao.insert(credit(personId = 4, kind = EpisodeCreditKind.Crew, displayOrder = 0, episodeId = OTHER_EPISODE_ID))

        dao.observeEpisodeCredits(EPISODE_ID).test {
            awaitItem() shouldBe listOf(
                model(personId = 3, kind = EpisodeCreditKind.Crew),
                model(personId = 2, kind = EpisodeCreditKind.GuestStar),
                model(personId = 1, kind = EpisodeCreditKind.GuestStar),
            )
        }
    }

    @Test
    fun `should remove the credits of one episode only given two episodes with credits`() = runTest(testDispatcher) {
        dao.insert(credit(personId = 1, kind = EpisodeCreditKind.Crew, displayOrder = 0))
        dao.insert(credit(personId = 2, kind = EpisodeCreditKind.Crew, displayOrder = 0, episodeId = OTHER_EPISODE_ID))

        dao.deleteEpisodeCredits(Id(EPISODE_ID))

        dao.observeEpisodeCredits(EPISODE_ID).test { awaitItem() shouldBe emptyList() }
        dao.observeEpisodeCredits(OTHER_EPISODE_ID).test {
            awaitItem() shouldBe listOf(model(personId = 2, kind = EpisodeCreditKind.Crew))
        }
    }

    private fun credit(
        personId: Long,
        kind: EpisodeCreditKind,
        displayOrder: Long,
        episodeId: Long = EPISODE_ID,
    ) = Episode_credit(
        episode_id = Id(episodeId),
        person_id = Id(personId),
        kind = kind,
        name = "Person $personId",
        role = "Role $personId",
        profile_path = "/$personId.jpg",
        display_order = displayOrder,
    )

    private fun model(personId: Long, kind: EpisodeCreditKind) = EpisodeCredit(
        personId = personId,
        name = "Person $personId",
        role = "Role $personId",
        kind = kind,
        profilePath = "/$personId.jpg",
    )

    private fun insertEpisodes() {
        database.tvShowQueries.upsert(
            tmdb_id = Id<TmdbId>(SHOW_TMDB_ID),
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
        val showId = checkNotNull(showIdResolver.showIdForTmdbId(SHOW_TMDB_ID))
        database.seasonsQueries.upsert(
            id = Id(SEASON_ID),
            show_id = showId,
            season_number = 1,
            episode_count = 2,
            title = "Season 1",
            overview = null,
            image_url = null,
        )
        listOf(EPISODE_ID, OTHER_EPISODE_ID).forEach { episodeId ->
            database.episodesQueries.upsert(
                id = Id(episodeId),
                season_id = Id(SEASON_ID),
                show_id = showId,
                title = "Episode $episodeId",
                overview = "",
                runtime = null,
                vote_count = 0,
                ratings = 0.0,
                episode_number = 1,
                image_url = null,
                first_aired = null,
            )
        }
    }

    private companion object {
        private const val SHOW_TMDB_ID = 4000L
        private const val SEASON_ID = 50L
        private const val EPISODE_ID = 100L
        private const val OTHER_EPISODE_ID = 101L
    }
}
