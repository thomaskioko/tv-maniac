package com.thomaskioko.tvmaniac.seasons.implementation

import app.cash.turbine.test
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.database.test.BaseDatabaseTest
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.Season
import com.thomaskioko.tvmaniac.db.TmdbId
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test

internal class DefaultSeasonsDaoTest : BaseDatabaseTest() {

    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = AppCoroutineDispatchers(
        main = testDispatcher,
        io = testDispatcher,
        computation = testDispatcher,
        databaseWrite = testDispatcher,
        databaseRead = testDispatcher,
    )
    private val dao by lazy { DefaultSeasonsDao(database, showIdResolver, dispatchers) }

    @AfterTest
    fun tearDown() {
        closeDb()
    }

    @Test
    fun `should show the seasons given the show is saved after the screen opens`() = runTest(testDispatcher) {
        dao.observeSeasonsByShowId(SHOW_TMDB_ID, includeSpecials = false).test {
            awaitItem().shouldBeEmpty()

            addShow()
            dao.upsert(
                Season(
                    id = Id(SEASON_ID),
                    show_id = showIdResolver.showIdForTmdbId(SHOW_TMDB_ID).shouldNotBeNull(),
                    season_number = 1,
                    episode_count = 10,
                    title = "Season 1",
                    overview = null,
                    image_url = null,
                ),
            )
            testScheduler.advanceUntilIdle()

            expectMostRecentItem().map { it.season_id.id } shouldBe listOf(SEASON_ID)
        }
    }

    @Test
    fun `should give the saved episode count of each season given the seasons are saved`() = runTest(testDispatcher) {
        addShow()
        val showId = showIdResolver.showIdForTmdbId(SHOW_TMDB_ID).shouldNotBeNull()
        listOf(1L to 10L, 2L to 7L).forEach { (number, episodeCount) ->
            dao.upsert(
                Season(
                    id = Id(SEASON_ID + number),
                    show_id = showId,
                    season_number = number,
                    episode_count = episodeCount,
                    title = "Season $number",
                    overview = null,
                    image_url = null,
                ),
            )
        }

        dao.observeSeasonsByShowId(SHOW_TMDB_ID, includeSpecials = false).test {
            testScheduler.advanceUntilIdle()

            expectMostRecentItem().map { it.season_number to it.episode_count } shouldBe listOf(1L to 10L, 2L to 7L)
        }
    }

    private fun addShow() {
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
    }

    private companion object {
        private const val SHOW_TMDB_ID = 1000L
        private const val SEASON_ID = 50L
    }
}
