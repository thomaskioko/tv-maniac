package com.thomaskioko.tvmaniac.episodes.implementation

import app.cash.turbine.test
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.database.test.BaseDatabaseTest
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.episodes.api.model.SeasonWatchProgress
import com.thomaskioko.tvmaniac.episodes.api.model.ShowWatchProgress
import com.thomaskioko.tvmaniac.episodes.implementation.dao.DefaultEpisodesDao
import com.thomaskioko.tvmaniac.episodes.implementation.dao.DefaultWatchedEpisodeDao
import com.thomaskioko.tvmaniac.util.testing.FakeDateTimeProvider
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test

@OptIn(ExperimentalCoroutinesApi::class)
internal class MissingShowTest : BaseDatabaseTest() {

    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = AppCoroutineDispatchers(
        main = testDispatcher,
        io = testDispatcher,
        computation = testDispatcher,
        databaseWrite = testDispatcher,
        databaseRead = testDispatcher,
    )
    private val dateTimeProvider = FakeDateTimeProvider().apply { setCurrentTimeMillis(NOW) }
    private val episodesDao by lazy {
        DefaultEpisodesDao(
            database = database,
            showIdResolver = showIdResolver,
            dispatchers = dispatchers,
            dateTimeProvider = dateTimeProvider,
        )
    }
    private val watchedEpisodeDao by lazy {
        DefaultWatchedEpisodeDao(
            database = database,
            showIdResolver = showIdResolver,
            dispatchers = dispatchers,
            dateTimeProvider = dateTimeProvider,
        )
    }

    @AfterTest
    fun tearDown() {
        closeDb()
    }

    @Test
    fun `should show the next episode given the show is saved after the screen opens`() = shouldUpdate(
        flow = { episodesDao.observeNextEpisodeForShow(SHOW_ID, includeSpecials = false).map { it?.episode_number } },
        before = null,
        after = 2L,
    )

    @Test
    fun `should show the latest season given the show is saved after the screen opens`() = shouldUpdate(
        flow = { episodesDao.observeLatestSeasonForShow(SHOW_ID, includeSpecials = false).map { it?.season_number } },
        before = null,
        after = 2L,
    )

    @Test
    fun `should show the watched episodes given the show is saved after the screen opens`() = shouldUpdate(
        flow = { watchedEpisodeDao.observeWatchedEpisodes(SHOW_ID).map { watched -> watched.map { it.episode_number } } },
        before = emptyList(),
        after = listOf(1L),
    )

    @Test
    fun `should show the progress of a season given the show is saved after the screen opens`() = shouldUpdate(
        flow = { watchedEpisodeDao.observeSeasonWatchProgress(SHOW_ID, seasonNumber = 1L) },
        before = SeasonWatchProgress(showId = SHOW_ID, seasonNumber = 1L, watchedCount = 0, totalCount = 0),
        after = SeasonWatchProgress(showId = SHOW_ID, seasonNumber = 1L, watchedCount = 1, totalCount = 2),
    )

    @Test
    fun `should show the progress of the show given it is saved after the screen opens`() = shouldUpdate(
        flow = { watchedEpisodeDao.observeShowWatchProgress(SHOW_ID) },
        before = ShowWatchProgress(showId = SHOW_ID, watchedCount = 0, totalCount = 0),
        after = ShowWatchProgress(showId = SHOW_ID, watchedCount = 1, totalCount = 3),
    )

    @Test
    fun `should show the progress of each season given the show is saved after the screen opens`() = shouldUpdate(
        flow = { watchedEpisodeDao.observeAllSeasonsWatchProgress(SHOW_ID).map { seasons -> seasons.map { it.totalCount } } },
        before = emptyList(),
        after = listOf(2, 1),
    )

    @Test
    fun `should count the unwatched episodes of earlier seasons given the show is saved after the screen opens`() = shouldUpdate(
        flow = { watchedEpisodeDao.observeUnwatchedCountInPreviousSeasons(showId = SHOW_ID, seasonNumber = 2L, includeSpecials = false) },
        before = 0L,
        after = 1L,
    )

    private fun <T> shouldUpdate(flow: () -> Flow<T>, before: T, after: T) = runTest(testDispatcher) {
        flow().test {
            awaitItem() shouldBe before

            addTrackedShow()
            advanceUntilIdle()

            expectMostRecentItem() shouldBe after
        }
    }

    private fun addTrackedShow() {
        database.tvShowQueries.upsert(
            tmdb_id = Id(SHOW_ID),
            name = "New Show",
            overview = "Overview",
            language = "en",
            year = "2023",
            ratings = 8.0,
            vote_count = 100,
            genres = null,
            status = "Returning Series",
            episode_numbers = null,
            season_numbers = null,
            poster_path = null,
            backdrop_path = null,
        )
        val showId = database.tvShowQueries.getShowIdByTmdbId(Id(SHOW_ID)).executeAsOne()
        database.followedShowsQueries.upsert(showId = showId, tmdbId = Id(SHOW_ID), followedAt = NOW, pendingAction = "NOTHING")
        listOf(1L to 1L, 1L to 2L, 2L to 1L).forEach { (season, episode) ->
            database.seasonsQueries.upsert(
                id = Id(season),
                show_id = showId,
                season_number = season,
                title = "Season $season",
                overview = null,
                episode_count = if (season == 1L) 2L else 1L,
                image_url = null,
            )
            database.episodesQueries.upsert(
                id = Id(season * 100 + episode),
                season_id = Id(season),
                show_id = showId,
                title = "Episode $episode",
                overview = "Overview",
                episode_number = episode,
                runtime = 45L,
                image_url = null,
                ratings = 8.0,
                vote_count = 100L,
                first_aired = NOW - 1_000L,
            )
        }
        database.watchedEpisodesQueries.upsert(
            show_id = showId,
            episode_id = Id(101L),
            season_number = 1L,
            episode_number = 1L,
            watched_at = NOW,
            pending_action = "NOTHING",
        )
    }

    private companion object {
        private const val SHOW_ID = 4242L
        private const val NOW = 1_700_000_000_000L
    }
}
