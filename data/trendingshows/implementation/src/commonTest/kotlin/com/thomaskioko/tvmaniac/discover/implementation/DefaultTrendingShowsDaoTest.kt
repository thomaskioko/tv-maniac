package com.thomaskioko.tvmaniac.discover.implementation

import androidx.paging.PagingSource
import androidx.paging.PagingState
import app.cash.turbine.test
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.paging.CommonPagingConfig
import com.thomaskioko.tvmaniac.database.test.BaseDatabaseTest
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.PageId
import com.thomaskioko.tvmaniac.db.ShowId
import com.thomaskioko.tvmaniac.db.TmdbId
import com.thomaskioko.tvmaniac.db.Trending_shows
import com.thomaskioko.tvmaniac.discover.api.TrendingShowsDao
import com.thomaskioko.tvmaniac.shows.api.model.ShowEntity
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

@OptIn(ExperimentalCoroutinesApi::class)
internal class DefaultTrendingShowsDaoTest : BaseDatabaseTest() {

    private val testDispatcher = StandardTestDispatcher()
    private val coroutineDispatcher = AppCoroutineDispatchers(
        main = testDispatcher,
        io = testDispatcher,
        computation = testDispatcher,
        databaseWrite = testDispatcher,
        databaseRead = testDispatcher,
    )

    private lateinit var dao: TrendingShowsDao

    private var showId1: Id<ShowId> = Id(0L)
    private var showId2: Id<ShowId> = Id(0L)

    private val trendingShowsQueries
        get() = database.trendingShowsQueries

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        dao = DefaultTrendingShowsDao(database, showIdResolver, coroutineDispatcher)
        insertTestShows()
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        closeDb()
    }

    @Test
    fun `should insert trending shows`() = runTest {
        val showId = addShow(showId = 999, name = "New Test Show", posterPath = "/new_test.jpg")

        val trendingShow = Trending_shows(
            show_id = showId,
            tmdb_id = Id<TmdbId>(999),
            page = Id<PageId>(1),
            name = "New Test Show",
            poster_path = "/new_test.jpg",
            overview = "New test overview",
            position = 1,
        )

        dao.upsert(trendingShow)

        dao.observeTrendingShows(page = 1).test {
            val shows = awaitItem()
            shows.size shouldBe 3
            shows.any { it.showId == 999L } shouldBe true
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should observe trending shows using stable query method`() = runTest {
        dao.observeTrendingShows(page = 1).test {
            val shows = awaitItem()
            shows.size shouldBe 2

            val show1 = shows.find { it.showId == 1L }
            show1?.title shouldBe "Test Show 1"
            show1?.posterPath shouldBe "/test1.jpg"
            show1?.overview shouldBe "Test overview 1"
            show1?.inLibrary shouldBe false

            val show2 = shows.find { it.showId == 2L }
            show2?.title shouldBe "Test Show 2"
            show2?.posterPath shouldBe "/test2.jpg"
            show2?.overview shouldBe "Test overview 2"
            show2?.inLibrary shouldBe false

            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `stable query should not return shows with null names`() = runTest {
        // Given - insert a show without name (simulating pre-migration data)
        val showId = addShow(showId = 999, name = "Null Name Show", posterPath = "/test999.jpg")
        trendingShowsQueries.insert(
            showId = showId,
            tmdbId = Id<TmdbId>(999),
            page = Id<PageId>(1),
            name = null,
            poster_path = "/test999.jpg",
            overview = "Test overview 999",
            position = 1,
        )

        // When & Then
        dao.observeTrendingShows(page = 1).test {
            val shows = awaitItem()
            shows.size shouldBe 2
            shows.none { it.showId == 999L } shouldBe true
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `stable query should filter by page correctly`() = runTest {
        // Given - add shows to different pages
        val showId = addShow(showId = 999, name = "Page 2 Show", posterPath = "/page2.jpg")
        trendingShowsQueries.insert(
            showId = showId,
            tmdbId = Id<TmdbId>(999),
            page = Id<PageId>(2),
            name = "Page 2 Show",
            poster_path = "/page2.jpg",
            overview = "Page 2 overview",
            position = 1,
        )

        // When & Then
        dao.observeTrendingShows(page = 1).test {
            val page1Shows = awaitItem()
            page1Shows.size shouldBe 2 // Only page 1 shows
            page1Shows.all { it.page == 1L } shouldBe true
            cancelAndConsumeRemainingEvents()
        }

        dao.observeTrendingShows(page = 2).test {
            val page2Shows = awaitItem()
            page2Shows.size shouldBe 1 // Only page 2 show
            page2Shows.all { it.page == 2L } shouldBe true
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `stable query should handle empty results`() = runTest {
        // Given - clear all data
        dao.deleteTrendingShows()

        // When & Then
        dao.observeTrendingShows(page = 1).test {
            val shows = awaitItem()
            shows.size shouldBe 0
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should check if page exists`() {
        // Given - page 1 exists from setup

        // When & Then
        dao.pageExists(1L) shouldBe true
        dao.pageExists(999L) shouldBe false
    }

    @Test
    fun `stable query should be reactive to data changes`() = runTest {
        // Given - initial state from setup

        dao.observeTrendingShows(page = 1).test {
            // Initial shows
            val initialShows = awaitItem()
            initialShows.size shouldBe 2

            // When - add a new show
            val showId = addShow(showId = 999, name = "New Reactive Show", posterPath = "/reactive.jpg")
            val newShow = Trending_shows(
                show_id = showId,
                tmdb_id = Id<TmdbId>(999),
                page = Id<PageId>(1),
                name = "New Reactive Show",
                poster_path = "/reactive.jpg",
                overview = "Reactive overview",
                position = 1,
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
    fun `should load the first show again given a refresh while the last visible card is the twelfth`() = runTest(testDispatcher) {
        (3L..40L).forEach { addTrendingShow(showId = it) }
        val config = CommonPagingConfig.pagingConfig
        val pagingSource = dao.getPagedTrendingShows()
        val firstPage = pagingSource.load(refreshParams(key = null))
            .shouldBeInstanceOf<PagingSource.LoadResult.Page<Int, ShowEntity>>()
        val scrolledState = PagingState(
            pages = listOf(firstPage),
            anchorPosition = 11,
            config = config,
            leadingPlaceholderCount = 0,
        )

        val refreshedPage = pagingSource.load(refreshParams(key = pagingSource.getRefreshKey(scrolledState)))
            .shouldBeInstanceOf<PagingSource.LoadResult.Page<Int, ShowEntity>>()

        refreshedPage.itemsBefore shouldBe 0
        refreshedPage.data.first() shouldBe firstPage.data.first()
    }

    @Test
    fun `should delete trending show by id`() = runTest {
        // Given - shows exist from setup
        dao.observeTrendingShows(page = 1).test {
            val initialShows = awaitItem()
            initialShows.size shouldBe 2

            // When
            dao.deleteTrendingShow(1L)

            // Then
            val updatedShows = awaitItem()
            updatedShows.size shouldBe 1
            updatedShows.none { it.showId == 1L } shouldBe true

            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should delete all trending shows`() = runTest {
        // Given - shows exist from setup
        dao.observeTrendingShows(page = 1).test {
            val initialShows = awaitItem()
            initialShows.size shouldBe 2

            // When
            dao.deleteTrendingShows()

            // Then
            val emptyShows = awaitItem()
            emptyShows.size shouldBe 0

            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `stable query should handle COALESCE for empty names correctly`() = runTest {
        // Given - manually insert entry with empty string name to test COALESCE
        val showId = addShow(showId = 888, name = "Empty Name Show", posterPath = "/empty.jpg")
        database.trendingShowsQueries.transaction {
            // Insert with empty name directly
            database.trendingShowsQueries.insert(
                showId = showId,
                tmdbId = Id<TmdbId>(888),
                page = Id<PageId>(1),
                name = "",
                poster_path = "/empty.jpg",
                overview = "Empty name test",
                position = 1,
            )
        }

        // When & Then
        dao.observeTrendingShows(page = 1).test {
            val shows = awaitItem()
            // Should include the show with empty name due to COALESCE
            val emptyNameShow = shows.find { it.showId == 888L }
            emptyNameShow?.title shouldBe "" // COALESCE should return empty string
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should not count shows given their rating or votes are too low for the page`() = runTest(testDispatcher) {
        val lowRating = addShow(showId = 998, name = "Low Rating", posterPath = "/low.jpg", ratings = 5.0)
        val fewVotes = addShow(showId = 999, name = "Few Votes", posterPath = "/few.jpg", votes = 49)
        listOf(998L to lowRating, 999L to fewVotes).forEach { (tmdbId, showId) ->
            trendingShowsQueries.insert(
                showId = showId,
                tmdbId = Id<TmdbId>(tmdbId),
                page = Id<PageId>(1),
                name = "Hidden Show",
                poster_path = "/hidden.jpg",
                overview = "Hidden overview",
                position = 3,
            )
        }

        val page = dao.getPagedTrendingShows()
            .load(PagingSource.LoadParams.Refresh(key = null, loadSize = 20, placeholdersEnabled = true))
            .shouldBeInstanceOf<PagingSource.LoadResult.Page<Int, ShowEntity>>()

        page.data.map { it.showId } shouldBe listOf(1L, 2L)
        page.itemsAfter shouldBe 0
    }

    private fun refreshParams(key: Int?): PagingSource.LoadParams<Int> = PagingSource.LoadParams.Refresh(
        key = key,
        loadSize = CommonPagingConfig.pagingConfig.initialLoadSize,
        placeholdersEnabled = true,
    )

    private fun addTrendingShow(showId: Long) {
        dao.upsert(
            Trending_shows(
                show_id = addShow(showId = showId, name = "Test Show $showId", posterPath = "/test$showId.jpg"),
                tmdb_id = Id<TmdbId>(showId),
                page = Id<PageId>(1),
                name = "Test Show $showId",
                poster_path = "/test$showId.jpg",
                overview = "Test overview $showId",
                position = showId,
            ),
        )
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

        dao.observeTrendingShows(page = 1).test {
            val show = awaitItem().single { it.showId == 1L }
            show.voteAverage shouldBe 7.46
            show.backdropPath shouldBe "/backdrop1.jpg"
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should read the year of each show given a page of the full list`() = runTest(testDispatcher) {
        val page = dao.getPagedTrendingShows()
            .load(PagingSource.LoadParams.Refresh(key = null, loadSize = 20, placeholdersEnabled = false))
            .shouldBeInstanceOf<PagingSource.LoadResult.Page<Int, ShowEntity>>()

        page.data.associate { it.showId to it.year } shouldBe mapOf(1L to "2023-01-01", 2L to "2023-02-01")
    }

    private fun addShow(showId: Long, name: String, posterPath: String, ratings: Double = 9.0, votes: Long = 300): Id<ShowId> {
        database.tvShowQueries.upsert(
            tmdb_id = Id<TmdbId>(showId),
            name = name,
            overview = "$name overview",
            language = "en",
            year = "2023-03-01",
            ratings = ratings,
            vote_count = votes,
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

        // Insert trending shows with show data
        trendingShowsQueries.insert(
            showId = showId1,
            tmdbId = Id<TmdbId>(1),
            page = Id<PageId>(1),
            name = "Test Show 1",
            poster_path = "/test1.jpg",
            overview = "Test overview 1",
            position = 1,
        )

        trendingShowsQueries.insert(
            showId = showId2,
            tmdbId = Id<TmdbId>(2),
            page = Id<PageId>(1),
            name = "Test Show 2",
            poster_path = "/test2.jpg",
            overview = "Test overview 2",
            position = 1,
        )
    }
}
