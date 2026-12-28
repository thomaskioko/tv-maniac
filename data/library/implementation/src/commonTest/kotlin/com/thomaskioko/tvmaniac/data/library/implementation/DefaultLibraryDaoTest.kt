package com.thomaskioko.tvmaniac.data.library.implementation

import app.cash.turbine.test
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.database.test.BaseDatabaseTest
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.LibraryShows
import com.thomaskioko.tvmaniac.db.TmdbId
import com.thomaskioko.tvmaniac.util.testing.FakeDateTimeProvider
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

internal class DefaultLibraryDaoTest : BaseDatabaseTest() {

    private val testDispatcher = StandardTestDispatcher()
    private val dateTimeProvider = FakeDateTimeProvider()
    private val dao = DefaultLibraryDao(
        database = database,
        dispatchers = AppCoroutineDispatchers(
            main = testDispatcher,
            io = testDispatcher,
            computation = testDispatcher,
            databaseWrite = testDispatcher,
            databaseRead = testDispatcher,
        ),
        dateTimeProvider = dateTimeProvider,
    )

    @BeforeTest
    fun setUp() {
        dateTimeProvider.setCurrentTimeMillis(NOW)
        addShow(tmdbId = 1L)
        val showId = database.tvShowQueries.getShowIdByTmdbId(Id(1L)).executeAsOne()
        database.seasonsQueries.upsert(
            id = Id(10L),
            show_id = showId,
            season_number = 1L,
            episode_count = 1L,
            title = "Season 1",
            overview = "",
            image_url = null,
        )
        database.episodesQueries.upsert(
            id = Id(100L),
            season_id = Id(10L),
            show_id = showId,
            title = "Tomorrow",
            overview = "",
            runtime = null,
            vote_count = 0L,
            ratings = 0.0,
            episode_number = 1L,
            image_url = null,
            first_aired = NOW + DAY_MILLIS,
        )
        database.followedShowsQueries.upsert(
            showId = showId,
            tmdbId = Id(1L),
            followedAt = NOW,
            pendingAction = "NOTHING",
        )
    }

    @AfterTest
    fun tearDown() {
        closeDb()
    }

    @Test
    fun `should count an episode that airs while the library is open given the database changes`() = runTest(testDispatcher) {
        expectEpisodeCountedAfterChange(dao.observeLibrary(followedOnly = true))
    }

    @Test
    fun `should count an episode that airs while a search is open given the database changes`() = runTest(testDispatcher) {
        expectEpisodeCountedAfterChange(dao.searchLibrary("Show 1"))
    }

    private suspend fun expectEpisodeCountedAfterChange(library: Flow<List<LibraryShows>>) {
        library.test {
            awaitItem().single().total_count shouldBe 0L

            dateTimeProvider.setCurrentTimeMillis(NOW + 2 * DAY_MILLIS)
            addShow(tmdbId = 2L)

            awaitItem().single().total_count shouldBe 1L
            cancelAndIgnoreRemainingEvents()
        }
    }

    private fun addShow(tmdbId: Long) {
        database.tvShowQueries.upsert(
            tmdb_id = Id<TmdbId>(tmdbId),
            name = "Show $tmdbId",
            overview = "",
            language = "en",
            year = "2025",
            ratings = 8.0,
            vote_count = 100,
            genres = null,
            status = "Returning Series",
            episode_numbers = null,
            season_numbers = null,
            poster_path = null,
            backdrop_path = null,
        )
    }

    private companion object {
        private const val NOW = 1_750_000_000_000L
        private const val DAY_MILLIS = 86_400_000L
    }
}
