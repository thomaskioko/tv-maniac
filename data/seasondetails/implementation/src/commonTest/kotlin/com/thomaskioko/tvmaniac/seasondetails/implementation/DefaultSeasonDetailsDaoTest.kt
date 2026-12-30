package com.thomaskioko.tvmaniac.seasondetails.implementation

import app.cash.turbine.test
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.database.test.BaseDatabaseTest
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.TmdbId
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test

internal class DefaultSeasonDetailsDaoTest : BaseDatabaseTest() {

    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = AppCoroutineDispatchers(
        main = testDispatcher,
        io = testDispatcher,
        computation = testDispatcher,
        databaseWrite = testDispatcher,
        databaseRead = testDispatcher,
    )
    private val dao by lazy { DefaultSeasonDetailsDao(database, showIdResolver, dispatchers) }

    @AfterTest
    fun tearDown() {
        closeDb()
    }

    @Test
    fun `should show the season given the show is saved after the screen opens`() = runTest(testDispatcher) {
        dao.observeSeasonWithShowInfo(SHOW_TMDB_ID, seasonNumber = 1).test {
            awaitItem().shouldBeNull()

            addShow()
            addSeason()
            testScheduler.advanceUntilIdle()

            expectMostRecentItem()?.season_id?.id shouldBe SEASON_ID
        }
    }

    @Test
    fun `should show the season details given the show is saved after the screen opens`() = runTest(testDispatcher) {
        dao.observeSeasonDetails(SHOW_TMDB_ID, seasonNumber = 1).test {
            awaitItem().shouldBeEmpty()

            addShow()
            addSeason()
            testScheduler.advanceUntilIdle()

            expectMostRecentItem().map { it.season_id.id } shouldBe listOf(SEASON_ID)
        }
    }

    @Test
    fun `should show only the episode of a synced watch as watched given it has no episode id`() = runTest(testDispatcher) {
        addShow()
        addSeason()
        addEpisode(id = 501L, number = 1L)
        addEpisode(id = 502L, number = 2L)
        database.watchedEpisodesQueries.upsert(
            show_id = showIdResolver.showIdForTmdbId(SHOW_TMDB_ID).shouldNotBeNull(),
            episode_id = null,
            season_number = 1L,
            episode_number = 2L,
            watched_at = 1000L,
            pending_action = "NOTHING",
        )

        dao.observeSeasonDetails(SHOW_TMDB_ID, seasonNumber = 1).test {
            awaitItem().associate { it.episode_id?.id to it.is_watched } shouldBe mapOf(501L to 0L, 502L to 1L)
        }
    }

    private fun addEpisode(id: Long, number: Long) {
        database.episodesQueries.upsert(
            id = Id(id),
            season_id = Id(SEASON_ID),
            show_id = showIdResolver.showIdForTmdbId(SHOW_TMDB_ID).shouldNotBeNull(),
            title = "Episode $number",
            overview = "",
            runtime = null,
            vote_count = 0L,
            ratings = 0.0,
            episode_number = number,
            image_url = null,
            first_aired = null,
        )
    }

    private fun addSeason() {
        database.seasonsQueries.upsert(
            id = Id(SEASON_ID),
            show_id = showIdResolver.showIdForTmdbId(SHOW_TMDB_ID).shouldNotBeNull(),
            season_number = 1,
            episode_count = 10,
            title = "Season 1",
            overview = null,
            image_url = null,
        )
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
