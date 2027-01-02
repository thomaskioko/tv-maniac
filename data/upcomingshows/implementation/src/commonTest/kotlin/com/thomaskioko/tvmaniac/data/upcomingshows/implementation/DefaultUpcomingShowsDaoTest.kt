package com.thomaskioko.tvmaniac.data.upcomingshows.implementation

import androidx.paging.PagingSource
import app.cash.turbine.test
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.data.upcomingshows.api.UpcomingList
import com.thomaskioko.tvmaniac.data.upcomingshows.api.UpcomingShowsDao
import com.thomaskioko.tvmaniac.database.test.BaseDatabaseTest
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.PageId
import com.thomaskioko.tvmaniac.db.ShowId
import com.thomaskioko.tvmaniac.db.TmdbId
import com.thomaskioko.tvmaniac.db.Upcoming_shows
import com.thomaskioko.tvmaniac.shows.api.model.ShowEntity
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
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

@OptIn(ExperimentalCoroutinesApi::class)
internal class DefaultUpcomingShowsDaoTest : BaseDatabaseTest() {

    private val testDispatcher = StandardTestDispatcher()
    private val coroutineDispatcher = AppCoroutineDispatchers(
        main = testDispatcher,
        io = testDispatcher,
        computation = testDispatcher,
        databaseWrite = testDispatcher,
        databaseRead = testDispatcher,
    )

    private lateinit var dao: UpcomingShowsDao

    private var showId1: Id<ShowId> = Id(0L)
    private var showId2: Id<ShowId> = Id(0L)

    private val upcomingShowsQueries
        get() = database.upcomingShowsQueries

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        dao = DefaultUpcomingShowsDao(database, coroutineDispatcher)
        insertTestShows()
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        closeDb()
    }

    @Test
    fun `should insert upcoming shows`() = runTest {
        // Given - first insert a show into tvshow table
        val showId = addShow(showId = 999, name = "New Test Show", posterPath = "/new_test.jpg")

        val upcomingShow = Upcoming_shows(
            list_key = "NEXT",
            show_id = showId,
            first_air_date = TODAY,
            tmdb_id = Id(999),
            page = Id(1),
            name = "New Test Show",
            poster_path = "/new_test.jpg",
            overview = "New test overview",
            page_order = 0,
        )

        // When
        dao.upsert(upcomingShow)

        // Then
        dao.observeUpcomingShows(list = UpcomingList.Next, today = TODAY, page = 1).test {
            val shows = awaitItem()
            shows.size shouldBe 3
            shows.any { it.showId == 999L } shouldBe true
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should observe upcoming shows using stable query method`() = runTest {
        // Given - shows exist from setup with show data populated

        // When & Then
        dao.observeUpcomingShows(list = UpcomingList.Next, today = TODAY, page = 1).test {
            val shows = awaitItem()
            shows.size shouldBe 2

            // Verify show data is correctly returned from stable query
            val show1 = shows.find { it.showId == 1L }
            show1?.title shouldBe "Test Show 1"
            show1?.posterPath shouldBe "/test1.jpg"
            show1?.overview shouldBe "Test overview 1"
            show1?.inLibrary shouldBe false // Always false from stable query

            val show2 = shows.find { it.showId == 2L }
            show2?.title shouldBe "Test Show 2"
            show2?.posterPath shouldBe "/test2.jpg"
            show2?.overview shouldBe "Test overview 2"
            show2?.inLibrary shouldBe false // Always false from stable query

            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `stable query should not return shows with null names`() = runTest {
        // Given - insert a show without name (simulating pre-migration data)
        val showId = addShow(showId = 999, name = "Null Name Show", posterPath = "/test999.jpg")
        upcomingShowsQueries.insert(
            list_key = "NEXT",
            showId = showId,
            first_air_date = TODAY,
            tmdbId = Id<TmdbId>(999),
            page = Id<PageId>(1),
            name = null,
            poster_path = "/test999.jpg",
            overview = "Test overview 999",
            page_order = 0,
        )

        // When & Then
        dao.observeUpcomingShows(list = UpcomingList.Next, today = TODAY, page = 1).test {
            val shows = awaitItem()
            // Should only return shows with non-null names (the 2 from setup)
            shows.size shouldBe 2
            shows.none { it.showId == 999L } shouldBe true
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `stable query should filter by page correctly`() = runTest {
        // Given - add shows to different pages
        val showId = addShow(showId = 999, name = "Page 2 Show", posterPath = "/page2.jpg")
        upcomingShowsQueries.insert(
            list_key = "NEXT",
            showId = showId,
            first_air_date = TODAY,
            tmdbId = Id<TmdbId>(999),
            page = Id<PageId>(2),
            name = "Page 2 Show",
            poster_path = "/page2.jpg",
            overview = "Page 2 overview",
            page_order = 0,
        )

        // When & Then
        dao.observeUpcomingShows(list = UpcomingList.Next, today = TODAY, page = 1).test {
            val page1Shows = awaitItem()
            page1Shows.size shouldBe 2 // Only page 1 shows
            page1Shows.all { it.page == 1L } shouldBe true
            cancelAndConsumeRemainingEvents()
        }

        dao.observeUpcomingShows(list = UpcomingList.Next, today = TODAY, page = 2).test {
            val page2Shows = awaitItem()
            page2Shows.size shouldBe 1 // Only page 2 show
            page2Shows.all { it.page == 2L } shouldBe true
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `stable query should handle empty results`() = runTest {
        // Given - clear all data
        dao.deleteUpcomingShows(UpcomingList.Next, fromPage = 1)

        // When & Then
        dao.observeUpcomingShows(list = UpcomingList.Next, today = TODAY, page = 1).test {
            val shows = awaitItem()
            shows.size shouldBe 0
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should check if page exists`() {
        // Given - page 1 exists from setup

        // When & Then
        dao.pageExists(UpcomingList.Next, 1L) shouldBe true
        dao.pageExists(UpcomingList.Next, 999L) shouldBe false
    }

    @Test
    fun `stable query should be reactive to data changes`() = runTest {
        // Given - initial state from setup

        dao.observeUpcomingShows(list = UpcomingList.Next, today = TODAY, page = 1).test {
            // Initial shows
            val initialShows = awaitItem()
            initialShows.size shouldBe 2

            // When - add a new show
            val showId = addShow(showId = 999, name = "New Reactive Show", posterPath = "/reactive.jpg")
            val newShow = Upcoming_shows(
                list_key = "NEXT",
                show_id = showId,
                first_air_date = TODAY,
                tmdb_id = Id<TmdbId>(999),
                page = Id<PageId>(1),
                name = "New Reactive Show",
                poster_path = "/reactive.jpg",
                overview = "Reactive overview",
                page_order = 0,
            )
            dao.upsert(newShow)

            // Then - should emit updated list
            val updatedShows = awaitItem()
            updatedShows.size shouldBe 3
            updatedShows.any { it.showId == 999L && it.title == "New Reactive Show" } shouldBe true

            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should delete the shows of the list`() = runTest {
        dao.observeUpcomingShows(list = UpcomingList.Next, today = TODAY, page = 1).test {
            val initialShows = awaitItem()
            initialShows.size shouldBe 2

            // When
            dao.deleteUpcomingShows(UpcomingList.Next, fromPage = 1)

            // Then
            val emptyShows = awaitItem()
            emptyShows.size shouldBe 0

            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `stable query should handle COALESCE for empty names correctly`() = runTest {
        val showId = addShow(showId = 888, name = "Empty Name Show", posterPath = "/empty.jpg")
        database.upcomingShowsQueries.transaction {
            database.upcomingShowsQueries.insert(
                list_key = "NEXT",
                showId = showId,
                first_air_date = TODAY,
                tmdbId = Id<TmdbId>(888),
                page = Id<PageId>(1),
                name = "",
                poster_path = "/empty.jpg",
                overview = "Empty name test",
                page_order = 0,
            )
        }

        // When & Then
        dao.observeUpcomingShows(list = UpcomingList.Next, today = TODAY, page = 1).test {
            val shows = awaitItem()
            // Should include the show with empty name due to COALESCE
            val emptyNameShow = shows.find { it.showId == 888L }
            emptyNameShow?.title shouldBe "" // COALESCE should return empty string
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should return the score and the backdrop of a show given they are stored`() = runTest {
        database.tvShowQueries.upsert(
            tmdb_id = Id<TmdbId>(1),
            name = "Test Show 1",
            overview = "Test overview 1",
            language = "en",
            year = "2023",
            ratings = 7.46,
            vote_count = 300,
            genres = listOf("Drama"),
            status = "Returning Series",
            episode_numbers = null,
            season_numbers = null,
            poster_path = "/test1.jpg",
            backdrop_path = "/backdrop1.jpg",
        )

        dao.observeUpcomingShows(list = UpcomingList.Next, today = TODAY, page = 1).test {
            val show = awaitItem().single { it.showId == 1L }
            show.voteAverage shouldBe 7.46
            show.backdropPath shouldBe "/backdrop1.jpg"
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should read the year of each show given a page of the full list`() = runTest(testDispatcher) {
        val page = dao.getPagedUpcomingShows(list = UpcomingList.Next, today = TODAY)
            .load(PagingSource.LoadParams.Refresh(key = null, loadSize = 20, placeholdersEnabled = false))
            .shouldBeInstanceOf<PagingSource.LoadResult.Page<Int, ShowEntity>>()

        page.data.associate { it.showId to it.year } shouldBe mapOf(1L to "2023-01-01", 2L to "2023-02-01")
    }

    @Test
    fun `should keep the same show in each list given it is stored in two lists`() = runTest {
        insertShow(list = december, showId = showId1, firstAirDate = TODAY)

        listOf(UpcomingList.Next, december).forEach { list ->
            dao.observeUpcomingShows(list = list, page = 1, today = TODAY).first().any { it.showId == 1L } shouldBe true
        }

        dao.deleteUpcomingShows(UpcomingList.Next, fromPage = 1)

        dao.observeUpcomingShows(list = UpcomingList.Next, page = 1, today = TODAY).first() shouldBe emptyList()
        dao.observeUpcomingShows(list = december, page = 1, today = TODAY).first().map { it.showId } shouldBe listOf(1L)
        dao.pageExists(UpcomingList.Next, page = 1) shouldBe false
        dao.pageExists(december, page = 1) shouldBe true
    }

    @Test
    fun `should return no show that started yesterday given it is stored`() = runTest(testDispatcher) {
        insertShow(list = december, showId = showId1, firstAirDate = "2026-12-28")
        insertShow(list = december, showId = showId2, firstAirDate = TODAY)

        dao.observeUpcomingShows(list = december, page = 1, today = TODAY).first()
            .associate { it.showId to it.firstAirDate } shouldBe mapOf(2L to TODAY)
        val page = dao.getPagedUpcomingShows(list = december, today = TODAY)
            .load(PagingSource.LoadParams.Refresh(key = null, loadSize = 20, placeholdersEnabled = true))
            .shouldBeInstanceOf<PagingSource.LoadResult.Page<Int, ShowEntity>>()
        page.data.associate { it.showId to it.firstAirDate } shouldBe mapOf(2L to TODAY)
        page.itemsAfter shouldBe 0
    }

    private val december = UpcomingList.Month("2026-12")

    private fun insertShow(list: UpcomingList, showId: Id<ShowId>, firstAirDate: String) {
        upcomingShowsQueries.insert(
            list_key = list.key,
            showId = showId,
            tmdbId = Id<TmdbId>(showId.id),
            page = Id<PageId>(1),
            name = "Test Show",
            poster_path = null,
            overview = null,
            first_air_date = firstAirDate,
            page_order = 0,
        )
    }

    private fun addShow(showId: Long, name: String, posterPath: String): Id<ShowId> {
        database.tvShowQueries.upsert(
            tmdb_id = Id<TmdbId>(showId),
            name = name,
            overview = "$name overview",
            language = "en",
            year = "2023-03-01",
            ratings = 9.0,
            vote_count = 300,
            genres = listOf("Drama", "Action"),
            status = "Returning Series",
            episode_numbers = null,
            season_numbers = null,
            poster_path = posterPath,
            backdrop_path = "/new_backdrop.jpg",
        )
        return showIdForTraktId(showId)
    }

    private fun insertTestShows() {
        // Insert test TV shows first
        database.tvShowQueries.upsert(
            tmdb_id = Id<TmdbId>(1),
            name = "Test Show 1",
            overview = "Test overview 1",
            language = "en",
            year = "2023-01-01",
            ratings = 8.0,
            vote_count = 100,
            genres = listOf("Drama", "Action"),
            status = "Returning Series",
            episode_numbers = null,
            season_numbers = null,
            poster_path = "/test1.jpg",
            backdrop_path = "/backdrop1.jpg",
        )

        database.tvShowQueries.upsert(
            tmdb_id = Id<TmdbId>(2),
            name = "Test Show 2",
            overview = "Test overview 2",
            language = "en",
            year = "2023-02-01",
            ratings = 7.5,
            vote_count = 200,
            genres = listOf("Comedy", "Drama"),
            status = "Ended",
            episode_numbers = null,
            season_numbers = null,
            poster_path = "/test2.jpg",
            backdrop_path = "/backdrop2.jpg",
        )

        showId1 = showIdForTraktId(1)
        showId2 = showIdForTraktId(2)

        // Insert upcoming shows with show data
        upcomingShowsQueries.insert(
            list_key = "NEXT",
            showId = showId1,
            first_air_date = TODAY,
            tmdbId = Id<TmdbId>(1),
            page = Id<PageId>(1),
            name = "Test Show 1",
            poster_path = "/test1.jpg",
            overview = "Test overview 1",
            page_order = 0,
        )

        upcomingShowsQueries.insert(
            list_key = "NEXT",
            showId = showId2,
            first_air_date = TODAY,
            tmdbId = Id<TmdbId>(2),
            page = Id<PageId>(1),
            name = "Test Show 2",
            poster_path = "/test2.jpg",
            overview = "Test overview 2",
            page_order = 0,
        )
    }
}

private const val TODAY = "2026-12-29"
